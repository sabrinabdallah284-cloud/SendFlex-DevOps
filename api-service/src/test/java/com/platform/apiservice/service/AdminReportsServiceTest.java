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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminReportsServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @Mock
    private ServiceRequestRepository serviceRequestRepository;

    @Mock
    private ActivityHistoryRepository activityHistoryRepository;

    @InjectMocks
    private AdminReportsService service;

    private void preparerDonneesVides() {
        lenient().when(applicationRepository.findAll()).thenReturn(List.of());
        lenient().when(apiKeyRepository.findAll()).thenReturn(List.of());
        lenient().when(serviceRequestRepository.findAll()).thenReturn(List.of());
        lenient().when(activityHistoryRepository.count()).thenReturn(0L);
    }

    @Test
    void getStatisticsDoitCalculerToutesLesStatistiques() {
        Application active = new Application();
        active.setStatut("ACTIVE");

        Application inactive = new Application();
        inactive.setStatut("INACTIVE");

        ApiKey activeKey = new ApiKey();
        activeKey.setStatut("ACTIVE");

        ApiKey futureKey = new ApiKey();
        futureKey.setStatut("ACTIVE");
        futureKey.setExpiresAt(LocalDateTime.now().plusDays(5));

        ApiKey expiredKey = new ApiKey();
        expiredKey.setStatut("ACTIVE");
        expiredKey.setExpiresAt(LocalDateTime.now().minusDays(5));

        ApiKey revokedKey = new ApiKey();
        revokedKey.setStatut("REVOQUEE");

        ServiceRequest submitted = creerDemande(
                StatutDemande.SOUMISE, 1000L, true);

        ServiceRequest pending = creerDemande(
                StatutDemande.EN_VALIDATION, 2000L, false);

        ServiceRequest approved = creerDemande(
                StatutDemande.APPROUVEE, 3000L, true);

        ServiceRequest rejected = creerDemande(
                StatutDemande.REJETEE, 4000L, false);

        ServiceRequest executed = creerDemande(
                StatutDemande.EXECUTEE, 5000L, false);

        when(applicationRepository.findAll())
                .thenReturn(List.of(active, inactive));

        when(apiKeyRepository.findAll())
                .thenReturn(List.of(activeKey, futureKey, expiredKey, revokedKey));

        when(serviceRequestRepository.findAll())
                .thenReturn(List.of(submitted, pending, approved, rejected, executed));

        when(activityHistoryRepository.count()).thenReturn(7L);

        AdminReportsStatsResponse resultat = service.getStatistics();

        assertEquals(2, resultat.totalApplications());
        assertEquals(1, resultat.activeApplications());
        assertEquals(1, resultat.inactiveApplications());

        assertEquals(4, resultat.totalApiKeys());
        assertEquals(2, resultat.activeApiKeys());
        assertEquals(1, resultat.revokedApiKeys());
        assertEquals(1, resultat.expiredApiKeys());

        assertEquals(5, resultat.totalRequests());
        assertEquals(1, resultat.submittedRequests());
        assertEquals(1, resultat.pendingRequests());
        assertEquals(1, resultat.approvedRequests());
        assertEquals(1, resultat.rejectedRequests());
        assertEquals(1, resultat.executedRequests());

        assertEquals(2, resultat.flaggedRequests());
        assertEquals(15000, resultat.totalAmountMillimes());
        assertEquals(7, resultat.totalActivities());
    }

    @Test
    void getStatisticsDoitRetournerDesZerosQuandLesTablesSontVides() {
        preparerDonneesVides();

        AdminReportsStatsResponse resultat = service.getStatistics();

        assertEquals(0, resultat.totalApplications());
        assertEquals(0, resultat.activeApplications());
        assertEquals(0, resultat.inactiveApplications());
        assertEquals(0, resultat.totalApiKeys());
        assertEquals(0, resultat.activeApiKeys());
        assertEquals(0, resultat.revokedApiKeys());
        assertEquals(0, resultat.expiredApiKeys());
        assertEquals(0, resultat.totalRequests());
        assertEquals(0, resultat.flaggedRequests());
        assertEquals(0, resultat.totalAmountMillimes());
        assertEquals(0, resultat.totalActivities());
    }

    @Test
    void getStatisticsDoitCompterLesApplicationsSansTenirCompteDeLaCasse() {
        preparerDonneesVides();

        Application active = new Application();
        active.setStatut("active");

        Application inactive = new Application();
        inactive.setStatut("inactive");

        Application unknown = new Application();
        unknown.setStatut("EN_ATTENTE");

        when(applicationRepository.findAll())
                .thenReturn(List.of(active, inactive, unknown));

        AdminReportsStatsResponse resultat = service.getStatistics();

        assertEquals(3, resultat.totalApplications());
        assertEquals(1, resultat.activeApplications());
        assertEquals(1, resultat.inactiveApplications());
    }

    @Test
    void getStatisticsDoitVerifierExpirationEtRevoquationDesCles() {
        preparerDonneesVides();

        ApiKey activeWithoutExpiration = new ApiKey();
        activeWithoutExpiration.setStatut("ACTIVE");

        ApiKey activeWithFutureExpiration = new ApiKey();
        activeWithFutureExpiration.setStatut("ACTIVE");
        activeWithFutureExpiration.setExpiresAt(LocalDateTime.now().plusDays(2));

        ApiKey activeExpired = new ApiKey();
        activeExpired.setStatut("ACTIVE");
        activeExpired.setExpiresAt(LocalDateTime.now().minusDays(2));

        ApiKey revoked = new ApiKey();
        revoked.setStatut("REVOQUEE");

        when(apiKeyRepository.findAll()).thenReturn(List.of(
                activeWithoutExpiration,
                activeWithFutureExpiration,
                activeExpired,
                revoked
        ));

        AdminReportsStatsResponse resultat = service.getStatistics();

        assertEquals(4, resultat.totalApiKeys());
        assertEquals(2, resultat.activeApiKeys());
        assertEquals(1, resultat.expiredApiKeys());
        assertEquals(1, resultat.revokedApiKeys());
    }

    @Test
    void getStatisticsDoitCompterLesStatutsEtLesDemandesSignalees() {
        preparerDonneesVides();

        ServiceRequest submitted = creerDemande(
                StatutDemande.SOUMISE, 1000L, true);

        ServiceRequest pending = creerDemande(
                StatutDemande.EN_VALIDATION, 2000L, false);

        ServiceRequest approved = creerDemande(
                StatutDemande.APPROUVEE, 3000L, true);

        ServiceRequest rejected = creerDemande(
                StatutDemande.REJETEE, 4000L, false);

        ServiceRequest executed = creerDemande(
                StatutDemande.EXECUTEE, 5000L, false);

        when(serviceRequestRepository.findAll()).thenReturn(List.of(
                submitted, pending, approved, rejected, executed
        ));

        AdminReportsStatsResponse resultat = service.getStatistics();

        assertEquals(5, resultat.totalRequests());
        assertEquals(1, resultat.submittedRequests());
        assertEquals(1, resultat.pendingRequests());
        assertEquals(1, resultat.approvedRequests());
        assertEquals(1, resultat.rejectedRequests());
        assertEquals(1, resultat.executedRequests());
        assertEquals(2, resultat.flaggedRequests());
        assertEquals(15000, resultat.totalAmountMillimes());
    }

    @Test
    void getStatisticsDoitRetournerLeNombreTotalActivites() {
        preparerDonneesVides();

        when(activityHistoryRepository.count()).thenReturn(12L);

        AdminReportsStatsResponse resultat = service.getStatistics();

        assertEquals(12, resultat.totalActivities());
        verify(activityHistoryRepository).count();
    }

    private ServiceRequest creerDemande(
            StatutDemande statut,
            Long montant,
            boolean signalee) {

        ServiceRequest request = new ServiceRequest();
        request.setStatut(statut);
        request.setMontantMillimes(montant);
        request.setSignalee(signalee);

        return request;
    }
}