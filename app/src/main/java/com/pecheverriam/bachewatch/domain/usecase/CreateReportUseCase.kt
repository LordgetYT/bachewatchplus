package com.pecheverriam.bachewatch.domain.usecase

import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.domain.repository.ReportRepository
import java.io.File
import javax.inject.Inject

class CreateReportUseCase @Inject constructor(
    private val reportRepository: ReportRepository
) {
    /**
     * Validates and creates a report. If online, it attempts to upload to Firebase immediately,
     * falling back to local Room persistence if it fails. If offline, it saves directly to Room.
     */
    suspend operator fun invoke(
        report: PotholeReport,
        imageFile: File,
        isOnline: Boolean
    ): NetworkResult<Unit> {
        // Fail Fast validations
        if (report.latitude == 0.0 && report.longitude == 0.0) {
            return NetworkResult.Error(IllegalArgumentException("Coordenadas de ubicación no válidas"))
        }
        if (report.description.length > 200) {
            return NetworkResult.Error(IllegalArgumentException("La descripción supera el límite de 200 caracteres"))
        }
        if (!imageFile.exists() || imageFile.length() == 0L) {
            return NetworkResult.Error(IllegalArgumentException("El archivo de imagen no es válido o está vacío"))
        }

        return if (isOnline) {
            val remoteResult = reportRepository.createReport(report, imageFile)
            if (remoteResult is NetworkResult.Error) {
                // Fallback to Room offline cache
                reportRepository.createReportOffline(report, imageFile)
            } else {
                remoteResult
            }
        } else {
            reportRepository.createReportOffline(report, imageFile)
        }
    }
}
