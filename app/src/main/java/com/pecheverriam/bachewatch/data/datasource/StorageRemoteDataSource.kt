package com.pecheverriam.bachewatch.data.datasource

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageRemoteDataSource @Inject constructor(
    private val storage: FirebaseStorage
) {
    private val storageRef = storage.reference

    /**
     * Uploads a local compressed image file to Firebase Storage under "reports/{userId}/{reportId}.jpg".
     * Returns the download URL string.
     */
    suspend fun uploadReportImage(userId: String, reportId: String, imageFile: File): String {
        val fileUri = Uri.fromFile(imageFile)
        val imageRef = storageRef.child("reports/$userId/$reportId.jpg")
        
        imageRef.putFile(fileUri).await()
        
        return imageRef.downloadUrl.await().toString()
    }
}
