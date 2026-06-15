package com.pecheverriam.bachewatch.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "potholes_table")
data class LocalReportEntity(
    @PrimaryKey
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val localImagePath: String,
    val imageUrl: String? = null,
    val description: String,
    val status: String,
    val severity: String,
    val timestamp: Long,
    val isSynced: Boolean = false,
    val votesStillThere: Int = 0,
    val votesNotThere: Int = 0
)
