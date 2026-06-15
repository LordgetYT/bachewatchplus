package com.pecheverriam.bachewatch.domain.usecase

import android.content.Context
import com.pecheverriam.bachewatch.core.utils.LocationUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ResolveAddressUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Resolves a textual address into geographical coordinates (Latitude, Longitude).
     * Returns null if resolution fails, text is empty, or no network is active.
     */
    suspend operator fun invoke(addressText: String): Pair<Double, Double>? {
        if (addressText.isBlank()) return null
        return LocationUtils.resolveAddress(context, addressText)
    }
}
