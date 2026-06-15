package com.pecheverriam.bachewatch.core.utils

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

object LocationUtils {

    /**
     * Resolves an address string into geographical coordinates (Latitude and Longitude) asynchronously.
     * Returns a [Pair] of [Double] coordinates, or null if resolution fails or the text is empty.
     */
    suspend fun resolveAddress(context: Context, addressText: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        if (addressText.isBlank()) return@withContext null
        
        val geocoder = Geocoder(context)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                try {
                    geocoder.getFromLocationName(addressText, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (addresses.isNotEmpty()) {
                                val address = addresses[0]
                                continuation.resume(Pair(address.latitude, address.longitude))
                            } else {
                                continuation.resume(null)
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            continuation.resume(null)
                        }
                    })
                } catch (e: Exception) {
                    continuation.resume(null)
                }
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName(addressText, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    Pair(address.latitude, address.longitude)
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Resolves geographical coordinates (Latitude and Longitude) into structured address fields.
     */
    suspend fun reverseGeocode(context: Context, latitude: Double, longitude: Double): AddressFields? = withContext(Dispatchers.IO) {
        val geocoder = Geocoder(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                try {
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (addresses.isNotEmpty()) {
                                val address = addresses[0]
                                val fields = AddressFields(
                                    street = buildString {
                                        append(address.thoroughfare ?: "")
                                        if (!address.subThoroughfare.isNullOrEmpty()) {
                                            append(" ").append(address.subThoroughfare)
                                        }
                                    }.trim(),
                                    neighborhood = address.subLocality ?: address.locality ?: "",
                                    city = address.subAdminArea ?: address.adminArea ?: "",
                                    zipCode = address.postalCode ?: ""
                                )
                                continuation.resume(fields)
                            } else {
                                continuation.resume(null)
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            continuation.resume(null)
                        }
                    })
                } catch (e: Exception) {
                    continuation.resume(null)
                }
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    AddressFields(
                        street = buildString {
                            append(address.thoroughfare ?: "")
                            if (!address.subThoroughfare.isNullOrEmpty()) {
                                append(" ").append(address.subThoroughfare)
                            }
                        }.trim(),
                        neighborhood = address.subLocality ?: address.locality ?: "",
                        city = address.subAdminArea ?: address.adminArea ?: "",
                        zipCode = address.postalCode ?: ""
                    )
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }
}

data class AddressFields(
    val street: String = "",
    val neighborhood: String = "",
    val city: String = "",
    val zipCode: String = ""
)
