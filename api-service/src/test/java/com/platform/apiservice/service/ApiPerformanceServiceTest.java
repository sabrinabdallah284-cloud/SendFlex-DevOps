package com.platform.apiservice.service;

import com.platform.apiservice.dto.ApiPerformanceStatsResponse;
import com.platform.apiservice.model.ApiRequestMetric;
import com.platform.apiservice.repository.ApiRequestMetricRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiPerformanceServiceTest {

    @Mock
    private ApiRequestMetricRepository metricRepository;

    @InjectMocks
    private ApiPerformanceService performanceService;

    private ApiRequestMetric creerMetric(
            String method, int statusCode, long responseTime) {
        ApiRequestMetric metric = new ApiRequestMetric();
        metric.setMethod(method);
        metric.setEndpoint("/api/test");
        metric.setStatusCode(statusCode);
        metric.setResponseTimeMs(responseTime);
        return metric;
    }

    @Test
    void getStatisticsSansRequetes() {
        when(metricRepository.findAll()).thenReturn(List.of());

        ApiPerformanceStatsResponse response =
                performanceService.getStatistics();

        assertEquals(0, response.totalRequests());
        assertEquals(0, response.successfulRequests());
        assertEquals(0, response.failedRequests());
        assertEquals(0.0, response.successRate());
        assertEquals(0.0, response.failureRate());
        assertEquals(0.0, response.averageResponseTimeMs());
        assertTrue(response.requestsByMethod().isEmpty());
    }

    @Test
    void getStatisticsAvecToutesLesRequetesReussies() {
        when(metricRepository.findAll()).thenReturn(List.of(
                creerMetric("GET", 200, 100),
                creerMetric("POST", 201, 200),
                creerMetric("GET", 204, 300)
        ));

        ApiPerformanceStatsResponse response =
                performanceService.getStatistics();

        assertEquals(3, response.totalRequests());
        assertEquals(3, response.successfulRequests());
        assertEquals(0, response.failedRequests());
        assertEquals(100.0, response.successRate());
        assertEquals(0.0, response.failureRate());
        assertEquals(200.0, response.averageResponseTimeMs());
    }

    @Test
    void getStatisticsAvecRequetesReussiesEtEchouees() {
        when(metricRepository.findAll()).thenReturn(List.of(
                creerMetric("GET", 200, 100),
                creerMetric("POST", 400, 200),
                creerMetric("PUT", 500, 300),
                creerMetric("GET", 404, 400)
        ));

        ApiPerformanceStatsResponse response =
                performanceService.getStatistics();

        assertEquals(4, response.totalRequests());
        assertEquals(1, response.successfulRequests());
        assertEquals(3, response.failedRequests());
        assertEquals(25.0, response.successRate());
        assertEquals(75.0, response.failureRate());
        assertEquals(250.0, response.averageResponseTimeMs());
    }

    @Test
    void getStatisticsCalculeLesTauxCorrectement() {
        when(metricRepository.findAll()).thenReturn(List.of(
                creerMetric("GET", 200, 50),
                creerMetric("GET", 201, 100),
                creerMetric("GET", 500, 150),
                creerMetric("GET", 503, 200)
        ));

        ApiPerformanceStatsResponse response =
                performanceService.getStatistics();

        assertEquals(50.0, response.successRate());
        assertEquals(50.0, response.failureRate());
    }

    @Test
    void getStatisticsCalculeLeTempsMoyen() {
        when(metricRepository.findAll()).thenReturn(List.of(
                creerMetric("GET", 200, 100),
                creerMetric("POST", 201, 300),
                creerMetric("DELETE", 204, 500)
        ));

        ApiPerformanceStatsResponse response =
                performanceService.getStatistics();

        assertEquals(300.0, response.averageResponseTimeMs());
    }

    @Test
    void getStatisticsRepartitLesRequetesParMethode() {
        when(metricRepository.findAll()).thenReturn(List.of(
                creerMetric("GET", 200, 100),
                creerMetric("GET", 200, 120),
                creerMetric("POST", 201, 150),
                creerMetric("DELETE", 204, 180),
                creerMetric("POST", 400, 200)
        ));

        ApiPerformanceStatsResponse response =
                performanceService.getStatistics();

        assertEquals(3, response.requestsByMethod().size());
        assertEquals(2L, response.requestsByMethod().get("GET"));
        assertEquals(2L, response.requestsByMethod().get("POST"));
        assertEquals(1L, response.requestsByMethod().get("DELETE"));
    }
}