
package com.platform.apiservice.service;

import com.platform.apiservice.dto.AdminReportsStatsResponse;
import com.platform.apiservice.model.ApiKey;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.model.ServiceRequest;
import com.platform.apiservice.model.StatutDemande;
import com.platform.apiservice.repository.ActivityHistoryRepository;
import com.platform.apiservice.repository.ApiKeyRepository;
import com.platform.apiservice.repository.ApplicationRepository;
import com.platform.apiservice.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminReportsService {

    private final ApplicationRepository applicationRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final ActivityHistoryRepository activityHistoryRepository;

    public AdminReportsStatsResponse getStatistics() {

        List<Application> applications = applicationRepository.findAll();
        List<ApiKey> apiKeys = apiKeyRepository.findAll();
        List<ServiceRequest> requests = serviceRequestRepository.findAll();

        LocalDateTime now = LocalDateTime.now();

        long activeApplications = applications.stream()
                .filter(app -> "ACTIVE".equalsIgnoreCase(app.getStatut()))
                .count();

        long inactiveApplications = applications.stream()
                .filter(app -> "INACTIVE".equalsIgnoreCase(app.getStatut()))
                .count();

        long activeApiKeys = apiKeys.stream()
                .filter(key -> "ACTIVE".equalsIgnoreCase(key.getStatut()))
                .filter(key -> key.getExpiresAt() == null
                        || !key.getExpiresAt().isBefore(now))
                .count();

        long revokedApiKeys = apiKeys.stream()
                .filter(key -> "REVOQUEE".equalsIgnoreCase(key.getStatut()))
                .count();

        long expiredApiKeys = apiKeys.stream()
                .filter(key -> key.getExpiresAt() != null
                        && key.getExpiresAt().isBefore(now)
                        && "ACTIVE".equalsIgnoreCase(key.getStatut()))
                .count();

        long submittedRequests = countByStatus(requests, StatutDemande.SOUMISE);

        long pendingRequests = countByStatus(requests, StatutDemande.EN_VALIDATION);

        long approvedRequests = countByStatus(requests, StatutDemande.APPROUVEE);

        long rejectedRequests = countByStatus(requests, StatutDemande.REJETEE);

        long executedRequests = countByStatus(requests, StatutDemande.EXECUTEE);

        long flaggedRequests = requests.stream()
                .filter(ServiceRequest::isSignalee)
                .count();

        long totalAmountMillimes = requests.stream()
                .mapToLong(ServiceRequest::getMontantMillimes)
                .sum();

        return new AdminReportsStatsResponse(
                applications.size(),
                activeApplications,
                inactiveApplications,
                apiKeys.size(),
                activeApiKeys,
                revokedApiKeys,
                expiredApiKeys,
                requests.size(),
                submittedRequests,
                pendingRequests,
                approvedRequests,
                rejectedRequests,
                executedRequests,
                flaggedRequests,
                totalAmountMillimes,
                activityHistoryRepository.count()
        );
    }

    private long countByStatus(
            List<ServiceRequest> requests,
            StatutDemande statut) {

        return requests.stream()
                .filter(request -> request.getStatut() == statut)
                .count();
    }
}
