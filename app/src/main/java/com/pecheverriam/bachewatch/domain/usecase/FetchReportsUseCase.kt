package com.pecheverriam.bachewatch.domain.usecase

import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.domain.repository.ReportRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class FetchReportsUseCase @Inject constructor(
    private val reportRepository: ReportRepository
) {
    /**
     * Exposes a Flow of locally cached reports.
     */
    fun getLocalCache(): Flow<List<PotholeReport>> = reportRepository.getReportsCache()

    /**
     * Refreshes the local repository with data from Firestore for the given radius.
     */
    suspend fun refreshFromNetwork(
        latitude: Double,
        longitude: Double,
        radiusInKm: Double
    ): NetworkResult<List<PotholeReport>> {
        return reportRepository.getReportsFromNetwork(latitude, longitude, radiusInKm)
    }
}
