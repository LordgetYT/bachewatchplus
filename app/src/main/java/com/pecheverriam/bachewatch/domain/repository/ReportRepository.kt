package com.pecheverriam.bachewatch.domain.repository

import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import kotlinx.coroutines.flow.Flow
import java.io.File

interface ReportRepository {
    /**
     * Gets a live stream of local cached reports from Room.
     */
    fun getReportsCache(): Flow<List<PotholeReport>>

    /**
     * Fetches reports from Firestore within a given radius using Geohashes.
     */
    suspend fun getReportsFromNetwork(latitude: Double, longitude: Double, radiusInKm: Double): NetworkResult<List<PotholeReport>>

    /**
     * Creates a report, uploading the image to Storage and the report data to Firestore.
     */
    suspend fun createReport(report: PotholeReport, imageFile: File): NetworkResult<Unit>

    /**
     * Saves a report locally to Room with standard offline metadata for background syncing.
     */
    suspend fun createReportOffline(report: PotholeReport, imageFile: File): NetworkResult<Unit>

    /**
     * Fetches reports stored locally that have not yet been synchronized with the cloud.
     */
    suspend fun getUnsyncedReports(): List<PotholeReport>

    /**
     * Syncs a single offline report to the cloud (uploading its image and document).
     */
    suspend fun syncReport(report: PotholeReport): NetworkResult<Unit>

    /**
     * Registers a vote for a report (remotely on Firestore and locally in Room cache).
     */
    suspend fun voteReport(reportId: String, stillThere: Boolean): NetworkResult<Unit>
}
