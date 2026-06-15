package com.pecheverriam.bachewatch.data.datasource

import com.google.firebase.firestore.FirebaseFirestore
import com.pecheverriam.bachewatch.data.model.FirestoreReport
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val reportsCollection = firestore.collection("reports")

    /**
     * Saves or overwrites a report document in the Firestore "reports" collection.
     */
    suspend fun saveReport(report: FirestoreReport) {
        reportsCollection.document(report.id).set(report).await()
    }

    /**
     * Fetches reports that fall within a specific geohash string range (start boundary to end boundary).
     */
    suspend fun getReportsInGeohashRange(geohashStart: String, geohashEnd: String): List<FirestoreReport> {
        return reportsCollection
            .orderBy("geohash")
            .startAt(geohashStart)
            .endAt(geohashEnd)
            .get()
            .await()
            .toObjects(FirestoreReport::class.java)
    }

    /**
     * Atomically increments the vote counter for a specific report in Firestore.
     */
    suspend fun incrementVote(reportId: String, stillThere: Boolean) {
        val field = if (stillThere) "votesStillThere" else "votesNotThere"
        reportsCollection.document(reportId)
            .update(field, com.google.firebase.firestore.FieldValue.increment(1))
            .await()
    }
}
