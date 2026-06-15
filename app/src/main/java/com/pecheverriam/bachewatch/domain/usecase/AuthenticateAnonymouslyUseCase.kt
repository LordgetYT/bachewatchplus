package com.pecheverriam.bachewatch.domain.usecase

import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.repository.AuthRepository
import javax.inject.Inject

class AuthenticateAnonymouslyUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    /**
     * Checks if a user session is active. If not, signs in anonymously and returns the Firebase UID.
     */
    suspend operator fun invoke(): NetworkResult<String> {
        val currentUid = authRepository.getCurrentUserId()
        if (currentUid != null) {
            return NetworkResult.Success(currentUid)
        }
        return authRepository.loginAnonymously()
    }
}
