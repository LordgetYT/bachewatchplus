package com.pecheverriam.bachewatch.domain.usecase

import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.repository.ReportRepository
import javax.inject.Inject

class VoteReportUseCase @Inject constructor(
    private val reportRepository: ReportRepository
) {
    /**
     * Executes the voting operation on a report.
     */
    suspend operator fun invoke(reportId: String, stillThere: Boolean): NetworkResult<Unit> {
        return reportRepository.voteReport(reportId, stillThere)
    }
}
