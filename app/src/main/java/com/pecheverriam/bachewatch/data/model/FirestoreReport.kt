package com.pecheverriam.bachewatch.data.model

import com.google.firebase.Timestamp
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.domain.model.PotholeStatus
import java.util.Date

data class FirestoreReport(
    val id: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val geohash: String = "",
    val imageUrl: String = "",
    val description: String = "",
    val status: String = "REPORTED",
    val severity: String = "LOW",
    val timestamp: Timestamp = Timestamp(Date()),
    val reporterId: String = "",
    val votesStillThere: Int = 0,
    val votesNotThere: Int = 0
) {
    /**
     * Converts this DTO to a domain-level [PotholeReport].
     */
    fun toDomain(): PotholeReport {
        return PotholeReport(
            id = id,
            latitude = latitude,
            longitude = longitude,
            geohash = geohash,
            imageUrl = imageUrl,
            description = description,
            status = try { PotholeStatus.valueOf(status) } catch (e: Exception) { PotholeStatus.REPORTED },
            severity = severity,
            timestamp = timestamp.seconds * 1000, // Convert to epoch milliseconds
            reporterId = reporterId,
            isSynced = true,
            votesStillThere = votesStillThere,
            votesNotThere = votesNotThere
        )
    }

    companion object {
        /**
         * Creates a [FirestoreReport] from a domain-level [PotholeReport].
         */
        fun fromDomain(domain: PotholeReport): FirestoreReport {
            return FirestoreReport(
                id = domain.id,
                latitude = domain.latitude,
                longitude = domain.longitude,
                geohash = domain.geohash,
                imageUrl = domain.imageUrl,
                description = domain.description,
                status = domain.status.name,
                severity = domain.severity,
                timestamp = Timestamp(Date(domain.timestamp)),
                reporterId = domain.reporterId,
                votesStillThere = domain.votesStillThere,
                votesNotThere = domain.votesNotThere
            )
        }
    }
}
