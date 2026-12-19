
package com.platform.apiservice.service;

import com.platform.apiservice.dto.CustomReportDataResponse;
import com.platform.apiservice.model.*;
import com.platform.apiservice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CustomReportDataService {

    private final ApplicationRepository applicationRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final ActivityHistoryRepository activityHistoryRepository;
    private final ApiRequestMetricRepository apiRequestMetricRepository;

    public CustomReportDataResponse getData(
            LocalDate debut, LocalDate fin) {

        if (debut != null && fin != null && debut.isAfter(fin)) {
            throw new IllegalArgumentException(
                    "La date de debut doit preceder la date de fin.");
        }

        LocalDateTime debutTime =
                debut == null ? null : debut.atStartOfDay();
        LocalDateTime finTime =
                fin == null ? null : fin.plusDays(1).atStartOfDay();

        List<ApiRequestMetric> metrics =
                apiRequestMetricRepository.findAll().stream()
                        .filter(m -> dansPeriode(m.getCreatedAt(), debutTime, finTime))
                        .toList();

        List<ApiKey> keys = apiKeyRepository.findAll().stream()
                .filter(k -> dansPeriode(k.getCreatedAt(), debutTime, finTime))
                .toList();

        List<ServiceRequest> requests = serviceRequestRepository.findAll()
                .stream()
                .filter(r -> dansPeriode(r.getCreatedAt(), debutTime, finTime))
                .toList();

        List<ActivityHistory> activities =
                activityHistoryRepository.findAll().stream()
                        .filter(a -> dansPeriode(a.getCreatedAt(), debutTime, finTime))
                        .toList();

        List<Application> applications = applicationRepository.findAll();

        long successful = metrics.stream()
                .filter(m -> m.getStatusCode() >= 200 && m.getStatusCode() < 300)
                .count();

        long failed = metrics.stream()
                .filter(m -> m.getStatusCode() >= 400)
                .count();

        double averageTime = metrics.stream()
                .mapToLong(ApiRequestMetric::getResponseTimeMs)
                .average().orElse(0);

        Map<String, Long> methods = new LinkedHashMap<>();
        metrics.forEach(m ->
                methods.merge(m.getMethod(), 1L, Long::sum));

        Map<String, Object> performance = new LinkedHashMap<>();
        performance.put("totalRequests", metrics.size());
        performance.put("successfulRequests", successful);
        performance.put("failedRequests", failed);
        performance.put("successRate", metrics.isEmpty() ? 0 : successful * 100.0 / metrics.size());
        performance.put("failureRate", metrics.isEmpty() ? 0 : failed * 100.0 / metrics.size());
        performance.put("averageResponseTimeMs", averageTime);
        performance.put("requestsByMethod", methods);

        List<Map<String, Object>> performanceDetails = new ArrayList<>();
        for (ApiRequestMetric m : metrics) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("method", m.getMethod());
            row.put("endpoint", m.getEndpoint());
            row.put("statusCode", m.getStatusCode());
            row.put("responseTimeMs", m.getResponseTimeMs());
            row.put("date", m.getCreatedAt());
            performanceDetails.add(row);
        }

        LocalDateTime now = LocalDateTime.now();

        long revoked = keys.stream()
                .filter(k -> "REVOQUEE".equalsIgnoreCase(k.getStatut()))
                .count();

        long expired = keys.stream()
                .filter(k -> k.getExpiresAt() != null && k.getExpiresAt().isBefore(now))
                .count();

        long flagged = requests.stream()
                .filter(ServiceRequest::isSignalee)
                .count();

        Map<String, Object> security = new LinkedHashMap<>();
        security.put("totalApiKeys", keys.size());
        security.put("revokedApiKeys", revoked);
        security.put("expiredApiKeys", expired);
        security.put("flaggedRequests", flagged);
        security.put("totalActivities", activities.size());

        List<Map<String, Object>> securityDetails = new ArrayList<>();

        for (ApiKey k : keys) {
            if ("REVOQUEE".equalsIgnoreCase(k.getStatut())
                    || (k.getExpiresAt() != null && k.getExpiresAt().isBefore(now))) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", k.getId());
                row.put("prefix", k.getPrefix());
                row.put("status", k.getStatut());
                row.put("expiresAt", k.getExpiresAt());
                securityDetails.add(row);
            }
        }

        for (ServiceRequest r : requests) {
            if (r.isSignalee()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", r.getId());
                row.put("title", r.getTitre());
                row.put("amountMillimes", r.getMontantMillimes());
                row.put("reasons", r.getRaisons());
                row.put("date", r.getCreatedAt());
                securityDetails.add(row);
            }
        }

        for (ActivityHistory a : activities) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", a.getId());
            row.put("action", a.getAction());
            row.put("status", a.getStatut());
            row.put("description", a.getDescription());
            row.put("date", a.getCreatedAt());
            securityDetails.add(row);
        }

        long amount = requests.stream()
                .mapToLong(ServiceRequest::getMontantMillimes).sum();

        Map<String, Long> statuses = new LinkedHashMap<>();
        for (StatutDemande status : StatutDemande.values()) {
            statuses.put(status.name(), requests.stream()
                    .filter(r -> r.getStatut() == status).count());
        }

        Map<String, Long> requestsByApplication = new LinkedHashMap<>();
        Map<String, Long> amountByApplication = new LinkedHashMap<>();

        for (ServiceRequest r : requests) {
            Application application = r.getApplication();

            if (application != null) {
                String applicationName = application.getNom();

                requestsByApplication.merge(
                        applicationName, 1L, Long::sum);

                amountByApplication.merge(
                        applicationName,
                        r.getMontantMillimes(),
                        Long::sum);
            }
        }

        Map<String, Object> usage = new LinkedHashMap<>();
        usage.put("totalApplications", applications.size());
        usage.put("activeApplications", applications.stream()
                .filter(a -> "ACTIVE".equalsIgnoreCase(a.getStatut())).count());
        usage.put("inactiveApplications", applications.stream()
                .filter(a -> "INACTIVE".equalsIgnoreCase(a.getStatut())).count());
        usage.put("apiKeysCreated", keys.size());
        usage.put("totalRequests", requests.size());
        usage.put("totalActivities", activities.size());
        usage.put("totalAmountMillimes", amount);
        usage.put("requestsByStatus", statuses);
        usage.put("requestsByApplication", requestsByApplication);
        usage.put("amountByApplication", amountByApplication);

        List<Map<String, Object>> usageDetails = new ArrayList<>();
        for (ServiceRequest r : requests) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", r.getId());
            row.put("title", r.getTitre());
            row.put("status", r.getStatut());
            row.put("amountMillimes", r.getMontantMillimes());
            row.put("date", r.getCreatedAt());

            Application application = r.getApplication();

            if (application != null) {
                row.put("applicationId", application.getId());
                row.put("applicationName", application.getNom());
            }

            usageDetails.add(row);
        }

        return new CustomReportDataResponse(
                debutTime,
                fin == null ? null : fin.atTime(23, 59, 59),
                performance,
                security,
                usage,
                performanceDetails,
                securityDetails,
                usageDetails
        );
    }

    private boolean dansPeriode(
            LocalDateTime date,
            LocalDateTime debut,
            LocalDateTime fin) {

        return date != null
                && (debut == null || !date.isBefore(debut))
                && (fin == null || date.isBefore(fin));
    }
}
