package com.pecheverriam.bachewatch.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pecheverriam.bachewatch.data.model.LocalReportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: LocalReportEntity)

    @Query("SELECT * FROM potholes_table ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<LocalReportEntity>>

    @Query("SELECT * FROM potholes_table WHERE isSynced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedReports(): List<LocalReportEntity>

    @Query("UPDATE potholes_table SET isSynced = 1, imageUrl = :imageUrl WHERE id = :id")
    suspend fun markAsSynced(id: String, imageUrl: String)

    @Query("UPDATE potholes_table SET votesStillThere = votesStillThere + 1 WHERE id = :id")
    suspend fun incrementVotesStillThere(id: String)

    @Query("UPDATE potholes_table SET votesNotThere = votesNotThere + 1 WHERE id = :id")
    suspend fun incrementVotesNotThere(id: String)

    @Query("DELETE FROM potholes_table WHERE id = :id")
    suspend fun deleteReport(id: String)
}
