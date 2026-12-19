package com.platform.apiservice.dto;

import java.time.LocalDate;

public record ReportComparisonResponse(
        PeriodStatistics period1,
        PeriodStatistics period2
) {
    public record PeriodStatistics(
            LocalDate dateDebut,
            LocalDate dateFin,
            long totalRequests,
            long submittedRequests,
            long pendingRequests,
            long approvedRequests,
            long rejectedRequests,
            long executedRequests,
            long flaggedRequests,
            long totalAmountMillimes,
            long totalActivities
    ) {}
}