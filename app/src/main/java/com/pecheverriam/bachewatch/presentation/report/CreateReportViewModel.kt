package com.pecheverriam.bachewatch.presentation.report

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.core.utils.GeohashUtils
import com.pecheverriam.bachewatch.core.utils.ImageCompressor
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.domain.model.PotholeStatus
import com.pecheverriam.bachewatch.domain.usecase.CreateReportUseCase
import com.pecheverriam.bachewatch.domain.usecase.ResolveAddressUseCase
import com.pecheverriam.bachewatch.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class CreateReportViewModel @Inject constructor(
    private val createReportUseCase: CreateReportUseCase,
    private val resolveAddressUseCase: ResolveAddressUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _creationState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val creationState: StateFlow<NetworkResult<Unit>?> = _creationState

    private val _resolvedCoordinates = MutableStateFlow<Pair<Double, Double>?>(null)
    val resolvedCoordinates: StateFlow<Pair<Double, Double>?> = _resolvedCoordinates

    private val _isGeocodingLoading = MutableStateFlow(false)
    val isGeocodingLoading: StateFlow<Boolean> = _isGeocodingLoading

    /**
     * Clears the current operation status.
     */
    fun clearState() {
        _creationState.value = null
    }

    /**
     * Resolves written address text into coordinates.
     */
    fun geocodeAddress(addressText: String) {
        if (addressText.isBlank()) return
        viewModelScope.launch {
            _isGeocodingLoading.value = true
            val coords = resolveAddressUseCase(addressText)
            _resolvedCoordinates.value = coords
            _isGeocodingLoading.value = false
        }
    }

    /**
     * Rescales and compresses the photo, builds the domain model, and executes the UseCase.
     */
    fun createReport(
        context: Context,
        latitude: Double,
        longitude: Double,
        severity: String,
        description: String,
        imageUri: Uri,
        isOnline: Boolean
    ) {
        viewModelScope.launch {
            _creationState.value = NetworkResult.Loading

            val reporterId = authRepository.getCurrentUserId() ?: ""

            // Client-side image compression (Fail-Fast fallback if image compression fails)
            val compressedFile = ImageCompressor.compressImage(context, imageUri)
            if (compressedFile == null) {
                _creationState.value = NetworkResult.Error(Exception("Error al comprimir o leer la fotografía del reporte."))
                return@launch
            }

            val reportId = UUID.randomUUID().toString()
            val report = PotholeReport(
                id = reportId,
                latitude = latitude,
                longitude = longitude,
                geohash = GeohashUtils.encode(latitude, longitude),
                imageUrl = "",
                description = description,
                status = PotholeStatus.REPORTED,
                severity = severity.uppercase(),
                timestamp = System.currentTimeMillis(),
                reporterId = reporterId,
                localImagePath = compressedFile.absolutePath,
                isSynced = false
            )

            val result = createReportUseCase(report, compressedFile, isOnline)
            _creationState.value = result
        }
    }
}
