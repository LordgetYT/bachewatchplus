package com.pecheverriam.bachewatch

import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.domain.model.PotholeStatus
import com.pecheverriam.bachewatch.domain.repository.ReportRepository
import com.pecheverriam.bachewatch.domain.usecase.CreateReportUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

class CreateReportUseCaseTest {

    private lateinit var createReportUseCase: CreateReportUseCase
    private lateinit var fakeRepository: FakeReportRepository
    private lateinit var tempFile: File

    @Before
    fun setUp() {
        fakeRepository = FakeReportRepository()
        createReportUseCase = CreateReportUseCase(fakeRepository)
        
        tempFile = File.createTempFile("dummy_image", ".jpg")
        tempFile.writeText("dummy image content")
    }

    @Test
    fun testValidationFailsForZeroCoordinates() = runBlocking {
        val invalidReport = PotholeReport(
            id = "1",
            latitude = 0.0,
            longitude = 0.0,
            geohash = "123",
            imageUrl = "",
            description = "Un bache",
            status = PotholeStatus.REPORTED,
            severity = "LOW",
            timestamp = System.currentTimeMillis(),
            reporterId = "user_1"
        )
        val result = createReportUseCase(invalidReport, tempFile, isOnline = true)
        assertTrue(result is NetworkResult.Error)
        assertEquals("Coordenadas de ubicación no válidas", (result as NetworkResult.Error).message)
    }

    @Test
    fun testValidationFailsForExcessiveDescriptionLength() = runBlocking {
        val longDescription = "a".repeat(201)
        val invalidReport = PotholeReport(
            id = "1",
            latitude = 19.4326,
            longitude = -99.1332,
            geohash = "123",
            imageUrl = "",
            description = longDescription,
            status = PotholeStatus.REPORTED,
            severity = "LOW",
            timestamp = System.currentTimeMillis(),
            reporterId = "user_1"
        )
        val result = createReportUseCase(invalidReport, tempFile, isOnline = true)
        assertTrue(result is NetworkResult.Error)
        assertEquals("La descripción supera el límite de 200 caracteres", (result as NetworkResult.Error).message)
    }

    @Test
    fun testSuccessfulReportOnline() = runBlocking {
        val validReport = PotholeReport(
            id = "1",
            latitude = 19.4326,
            longitude = -99.1332,
            geohash = "123",
            imageUrl = "",
            description = "Un bache",
            status = PotholeStatus.REPORTED,
            severity = "LOW",
            timestamp = System.currentTimeMillis(),
            reporterId = "user_1"
        )
        val result = createReportUseCase(validReport, tempFile, isOnline = true)
        assertTrue(result is NetworkResult.Success)
        assertTrue(fakeRepository.createReportCalled)
    }

    @Test
    fun testSuccessfulReportOffline() = runBlocking {
        val validReport = PotholeReport(
            id = "1",
            latitude = 19.4326,
            longitude = -99.1332,
            geohash = "123",
            imageUrl = "",
            description = "Un bache",
            status = PotholeStatus.REPORTED,
            severity = "LOW",
            timestamp = System.currentTimeMillis(),
            reporterId = "user_1"
        )
        val result = createReportUseCase(validReport, tempFile, isOnline = false)
        assertTrue(result is NetworkResult.Success)
        assertTrue(fakeRepository.createReportOfflineCalled)
    }

    private class FakeReportRepository : ReportRepository {
        var createReportCalled = false
        var createReportOfflineCalled = false

        override fun getReportsCache(): Flow<List<PotholeReport>> = flowOf(emptyList())

        override suspend fun getReportsFromNetwork(
            latitude: Double,
            longitude: Double,
            radiusInKm: Double
        ): NetworkResult<List<PotholeReport>> = NetworkResult.Success(emptyList())

        override suspend fun createReport(report: PotholeReport, imageFile: File): NetworkResult<Unit> {
            createReportCalled = true
            return NetworkResult.Success(Unit)
        }

        override suspend fun createReportOffline(report: PotholeReport, imageFile: File): NetworkResult<Unit> {
            createReportOfflineCalled = true
            return NetworkResult.Success(Unit)
        }

        override suspend fun getUnsyncedReports(): List<PotholeReport> = emptyList()

        override suspend fun syncReport(report: PotholeReport): NetworkResult<Unit> = NetworkResult.Success(Unit)
    }
}
