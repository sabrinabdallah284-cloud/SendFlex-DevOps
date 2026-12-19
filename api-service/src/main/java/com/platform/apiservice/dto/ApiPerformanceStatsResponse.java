package com.platform.apiservice.dto;

import java.util.Map;

public record ApiPerformanceStatsResponse(
        long totalRequests,
        long successfulRequests,
        long failedRequests,
        double successRate,
        double failureRate,
        double averageResponseTimeMs,
        Map<String, Long> requestsByMethod
) {
}
