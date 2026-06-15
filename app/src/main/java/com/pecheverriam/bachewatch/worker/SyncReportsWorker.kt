package com.pecheverriam.bachewatch.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.repository.AuthRepository
import com.pecheverriam.bachewatch.domain.repository.ReportRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class SyncReportsWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SyncReportsWorkerEntryPoint {
        fun reportRepository(): ReportRepository
        fun authRepository(): AuthRepository
    }

    override suspend fun doWork(): Result {
        val appContext = applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            SyncReportsWorkerEntryPoint::class.java
        )
        val reportRepository = entryPoint.reportRepository()
        val authRepository = entryPoint.authRepository()

        val currentUid = authRepository.getCurrentUserId() ?: return Result.retry()
        val unsynced = reportRepository.getUnsyncedReports()

        if (unsynced.isEmpty()) {
            return Result.success()
        }

        var hasFailure = false

        for (report in unsynced) {
            val reportToSync = report.copy(reporterId = currentUid)
            val result = reportRepository.syncReport(reportToSync)
            if (result is NetworkResult.Error) {
                hasFailure = true
            }
        }

        return if (hasFailure) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}
