package com.pecheverriam.bachewatch.domain.repository

import com.pecheverriam.bachewatch.core.network.NetworkResult

interface AuthRepository {
    /**
     * Authenticates the user anonymously using Firebase Auth, returning the unique user ID (UID).
     */
    suspend fun loginAnonymously(): NetworkResult<String>

    /**
     * Gets the currently authenticated user's ID, or null if not authenticated.
     */
    fun getCurrentUserId(): String?
}
