package com.platform.apiservice.service;

import com.platform.apiservice.dto.ApiPerformanceStatsResponse;
import com.platform.apiservice.model.ApiRequestMetric;
import com.platform.apiservice.repository.ApiRequestMetricRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApiPerformanceService {

    private final ApiRequestMetricRepository metricRepository;

    public ApiPerformanceStatsResponse getStatistics() {

        List<ApiRequestMetric> metrics = metricRepository.findAll();

        long totalRequests = metrics.size();

        long successfulRequests = metrics.stream()
                .filter(metric -> metric.getStatusCode() >= 200
                        && metric.getStatusCode() < 300)
                .count();

        long failedRequests = metrics.stream()
                .filter(metric -> metric.getStatusCode() >= 400)
                .count();

        double successRate = totalRequests == 0
                ? 0
                : successfulRequests * 100.0 / totalRequests;

        double failureRate = totalRequests == 0
                ? 0
                : failedRequests * 100.0 / totalRequests;

        double averageResponseTimeMs = totalRequests == 0
                ? 0
                : metrics.stream()
                .mapToLong(ApiRequestMetric::getResponseTimeMs)
                .average()
                .orElse(0);

        Map<String, Long> requestsByMethod = metrics.stream()
                .collect(Collectors.groupingBy(
                        ApiRequestMetric::getMethod,
                        LinkedHashMap::new,
                        Collectors.counting()
                ));

        return new ApiPerformanceStatsResponse(
                totalRequests,
                successfulRequests,
                failedRequests,
                successRate,
                failureRate,
                averageResponseTimeMs,
                requestsByMethod
        );
    }
}
