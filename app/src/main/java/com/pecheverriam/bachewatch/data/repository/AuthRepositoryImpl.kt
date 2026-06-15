package com.pecheverriam.bachewatch.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.repository.AuthRepository
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    override suspend fun loginAnonymously(): NetworkResult<String> {
        return try {
            val authResult = firebaseAuth.signInAnonymously().await()
            val uid = authResult.user?.uid ?: throw Exception("El usuario retornado por Firebase es nulo.")
            NetworkResult.Success(uid)
        } catch (e: Exception) {
            NetworkResult.Error(e)
        }
    }

    override fun getCurrentUserId(): String? {
        return firebaseAuth.currentUser?.uid
    }
}
