package com.pecheverriam.bachewatch.data.datasource

import com.pecheverriam.bachewatch.data.database.ReportDao
import com.pecheverriam.bachewatch.data.model.LocalReportEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportLocalDataSource @Inject constructor(
    private val reportDao: ReportDao
) {
    /**
     * Live stream of all local report entities in SQLite database.
     */
    fun getAllReports(): Flow<List<LocalReportEntity>> = reportDao.getAllReports()
    
    /**
     * Inserts a report into local cache.
     */
    suspend fun insertReport(report: LocalReportEntity) = reportDao.insertReport(report)
    
    /**
     * Gets a list of reports that are flagged as unsynced.
     */
    suspend fun getUnsyncedReports(): List<LocalReportEntity> = reportDao.getUnsyncedReports()
    
    /**
     * Updates local cache to flag a report as synchronized.
     */
    suspend fun markAsSynced(id: String, imageUrl: String) = reportDao.markAsSynced(id, imageUrl)

    /**
     * Increments still-there votes count locally.
     */
    suspend fun incrementVotesStillThere(id: String) = reportDao.incrementVotesStillThere(id)

    /**
     * Increments not-there votes count locally.
     */
    suspend fun incrementVotesNotThere(id: String) = reportDao.incrementVotesNotThere(id)
    
    /**
     * Deletes a report from local database.
     */
    suspend fun deleteReport(id: String) = reportDao.deleteReport(id)
}
