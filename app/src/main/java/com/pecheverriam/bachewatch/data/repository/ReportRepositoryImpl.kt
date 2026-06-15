package com.pecheverriam.bachewatch.data.repository

import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.core.utils.GeohashUtils
import com.pecheverriam.bachewatch.data.datasource.FirestoreRemoteDataSource
import com.pecheverriam.bachewatch.data.datasource.ReportLocalDataSource
import com.pecheverriam.bachewatch.data.datasource.StorageRemoteDataSource
import com.pecheverriam.bachewatch.data.model.FirestoreReport
import com.pecheverriam.bachewatch.data.model.LocalReportEntity
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.domain.model.PotholeStatus
import com.pecheverriam.bachewatch.domain.repository.ReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepositoryImpl @Inject constructor(
    private val localDataSource: ReportLocalDataSource,
    private val firestoreDataSource: FirestoreRemoteDataSource,
    private val storageDataSource: StorageRemoteDataSource
) : ReportRepository {

    override fun getReportsCache(): Flow<List<PotholeReport>> {
        return localDataSource.getAllReports().map { list ->
            list.map { entity ->
                PotholeReport(
                    id = entity.id,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    geohash = GeohashUtils.encode(entity.latitude, entity.longitude),
                    imageUrl = entity.imageUrl ?: "",
                    description = entity.description,
                    status = try { PotholeStatus.valueOf(entity.status) } catch (e: Exception) { PotholeStatus.REPORTED },
                    severity = entity.severity,
                    timestamp = entity.timestamp,
                    reporterId = "",
                    localImagePath = entity.localImagePath,
                    isSynced = entity.isSynced,
                    votesStillThere = entity.votesStillThere,
                    votesNotThere = entity.votesNotThere
                )
            }
        }
    }

    override suspend fun getReportsFromNetwork(
        latitude: Double,
        longitude: Double,
        radiusInKm: Double
    ): NetworkResult<List<PotholeReport>> {
        return try {
            // Estimate prefix precision based on query radius (precision 6 is approx 1.2km)
            val precision = if (radiusInKm > 5.0) 5 else 6
            val centerGeohash = GeohashUtils.encode(latitude, longitude, precision)
            val geohashStart = centerGeohash
            val geohashEnd = centerGeohash + "\uf8ff"

            val list = firestoreDataSource.getReportsInGeohashRange(geohashStart, geohashEnd)
            val domainList = list.map { it.toDomain() }

            // Sync database cache with newly fetched data
            domainList.forEach { report ->
                localDataSource.insertReport(
                    LocalReportEntity(
                        id = report.id,
                        latitude = report.latitude,
                        longitude = report.longitude,
                        localImagePath = "",
                        imageUrl = report.imageUrl,
                        description = report.description,
                        status = report.status.name,
                        severity = report.severity,
                        timestamp = report.timestamp,
                        isSynced = true,
                        votesStillThere = report.votesStillThere,
                        votesNotThere = report.votesNotThere
                    )
                )
            }
            NetworkResult.Success(domainList)
        } catch (e: Exception) {
            NetworkResult.Error(e)
        }
    }

    override suspend fun createReport(report: PotholeReport, imageFile: File): NetworkResult<Unit> {
        return try {
            // 1. Upload photo to Firebase Storage
            val downloadUrl = storageDataSource.uploadReportImage(report.reporterId, report.id, imageFile)
            
            // 2. Upload document to Firestore
            val finalReport = report.copy(imageUrl = downloadUrl)
            firestoreDataSource.saveReport(FirestoreReport.fromDomain(finalReport))

            // 3. Keep local cache updated and flag as synced
            localDataSource.insertReport(
                LocalReportEntity(
                    id = report.id,
                    latitude = report.latitude,
                    longitude = report.longitude,
                    localImagePath = imageFile.absolutePath,
                    imageUrl = downloadUrl,
                    description = report.description,
                    status = report.status.name,
                    severity = report.severity,
                    timestamp = report.timestamp,
                    isSynced = true,
                    votesStillThere = report.votesStillThere,
                    votesNotThere = report.votesNotThere
                )
            )
            NetworkResult.Success(Unit)
        } catch (e: Exception) {
            NetworkResult.Error(e)
        }
    }

    override suspend fun createReportOffline(report: PotholeReport, imageFile: File): NetworkResult<Unit> {
        return try {
            localDataSource.insertReport(
                LocalReportEntity(
                    id = report.id,
                    latitude = report.latitude,
                    longitude = report.longitude,
                    localImagePath = imageFile.absolutePath,
                    imageUrl = null,
                    description = report.description,
                    status = report.status.name,
                    severity = report.severity,
                    timestamp = report.timestamp,
                    isSynced = false,
                    votesStillThere = report.votesStillThere,
                    votesNotThere = report.votesNotThere
                )
            )
            NetworkResult.Success(Unit)
        } catch (e: Exception) {
            NetworkResult.Error(e)
        }
    }

    override suspend fun getUnsyncedReports(): List<PotholeReport> {
        return localDataSource.getUnsyncedReports().map { entity ->
            PotholeReport(
                id = entity.id,
                latitude = entity.latitude,
                longitude = entity.longitude,
                geohash = GeohashUtils.encode(entity.latitude, entity.longitude),
                imageUrl = "",
                description = entity.description,
                status = try { PotholeStatus.valueOf(entity.status) } catch (e: Exception) { PotholeStatus.REPORTED },
                severity = entity.severity,
                timestamp = entity.timestamp,
                reporterId = "",
                localImagePath = entity.localImagePath,
                isSynced = false,
                votesStillThere = entity.votesStillThere,
                votesNotThere = entity.votesNotThere
            )
        }
    }

    override suspend fun syncReport(report: PotholeReport): NetworkResult<Unit> {
        val imagePath = report.localImagePath ?: return NetworkResult.Error(IllegalArgumentException("Falta la ruta del archivo de imagen local"))
        val imageFile = File(imagePath)
        if (!imageFile.exists()) {
            return NetworkResult.Error(java.io.FileNotFoundException("El archivo de imagen local no existe: $imagePath"))
        }
        return createReport(report, imageFile)
    }

    override suspend fun voteReport(reportId: String, stillThere: Boolean): NetworkResult<Unit> {
        return try {
            firestoreDataSource.incrementVote(reportId, stillThere)
            if (stillThere) {
                localDataSource.incrementVotesStillThere(reportId)
            } else {
                localDataSource.incrementVotesNotThere(reportId)
            }
            NetworkResult.Success(Unit)
        } catch (e: Exception) {
            // Local fallback increment in case of network errors
            try {
                if (stillThere) {
                    localDataSource.incrementVotesStillThere(reportId)
                } else {
                    localDataSource.incrementVotesNotThere(reportId)
                }
            } catch (localEx: Exception) {
                // Ignore local fail if any
            }
            NetworkResult.Error(e)
        }
    }
}
