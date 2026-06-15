package com.pecheverriam.bachewatch.domain.model

data class PotholeReport(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val geohash: String,
    val imageUrl: String,
    val description: String,
    val status: PotholeStatus,
    val severity: String,
    val timestamp: Long,
    val reporterId: String,
    val localImagePath: String? = null,
    val isSynced: Boolean = true,
    val votesStillThere: Int = 0,
    val votesNotThere: Int = 0
)
