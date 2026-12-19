package com.platform.apiservice.dto;

public record AdminReportsStatsResponse(
        long totalApplications,
        long activeApplications,
        long inactiveApplications,

        long totalApiKeys,
        long activeApiKeys,
        long revokedApiKeys,
        long expiredApiKeys,

        long totalRequests,
        long submittedRequests,
        long pendingRequests,
        long approvedRequests,
        long rejectedRequests,
        long executedRequests,
        long flaggedRequests,
        long totalAmountMillimes,

        long totalActivities
) {
}