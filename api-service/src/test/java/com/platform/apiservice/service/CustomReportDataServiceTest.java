package com.platform.apiservice.service;

import com.platform.apiservice.dto.CustomReportDataResponse;
import com.platform.apiservice.model.*;
import com.platform.apiservice.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomReportDataServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @Mock
    private ServiceRequestRepository serviceRequestRepository;

    @Mock
    private ActivityHistoryRepository activityHistoryRepository;

    @Mock
    private ApiRequestMetricRepository apiRequestMetricRepository;

    @InjectMocks
    private CustomReportDataService service;

    private Application application;
    private ApiRequestMetric metric;
    private ApiKey activeKey;
    private ApiKey revokedKey;
    private ApiKey expiredKey;
    private ServiceRequest normalRequest;
    private ServiceRequest flaggedRequest;
    private ActivityHistory activity;

    @BeforeEach
    void setUp() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 10, 10, 0);

        application = new Application();
        application.setId(1L);
        application.setNom("SendFlex");
        application.setStatut("ACTIVE");

        metric = new ApiRequestMetric();
        metric.setId(1L);
        metric.setMethod("GET");
        metric.setEndpoint("/api/requests");
        metric.setStatusCode(200);
        metric.setResponseTimeMs(120);
        metric.setCreatedAt(date);

        activeKey = new ApiKey();
        activeKey.setId(1L);
        activeKey.setPrefix("ACTIVE01");
        activeKey.setStatut("ACTIVE");
        activeKey.setCreatedAt(date);
        activeKey.setExpiresAt(LocalDateTime.now().plusDays(10));

        revokedKey = new ApiKey();
        revokedKey.setId(2L);
        revokedKey.setPrefix("REVOKED1");
        revokedKey.setStatut("REVOQUEE");
        revokedKey.setCreatedAt(date);

        expiredKey = new ApiKey();
        expiredKey.setId(3L);
        expiredKey.setPrefix("EXPIRED1");
        expiredKey.setStatut("ACTIVE");
        expiredKey.setCreatedAt(date);
        expiredKey.setExpiresAt(LocalDateTime.now().minusDays(1));

        normalRequest = new ServiceRequest();
        normalRequest.setId(1L);
        normalRequest.setApplication(application);
        normalRequest.setTitre("Achat matériel");
        normalRequest.setMontantMillimes(100000L);
        normalRequest.setStatut(StatutDemande.APPROUVEE);
        normalRequest.setSignalee(false);
        normalRequest.setCreatedAt(date);

        flaggedRequest = new ServiceRequest();
        flaggedRequest.setId(2L);
        flaggedRequest.setApplication(application);
        flaggedRequest.setTitre("Demande suspecte");
        flaggedRequest.setMontantMillimes(200000L);
        flaggedRequest.setStatut(StatutDemande.REJETEE);
        flaggedRequest.setSignalee(true);
        flaggedRequest.setRaisons("Montant inhabituel");
        flaggedRequest.setCreatedAt(date);

        activity = new ActivityHistory();
        activity.setId(1L);
        activity.setApplication(application);
        activity.setAction("CREATE");
        activity.setStatut("SUCCESS");
        activity.setDescription("Application créée");
        activity.setCreatedAt(date);

        when(apiRequestMetricRepository.findAll())
                .thenReturn(List.of(metric));
        when(apiKeyRepository.findAll())
                .thenReturn(List.of(activeKey, revokedKey, expiredKey));
        when(serviceRequestRepository.findAll())
                .thenReturn(List.of(normalRequest, flaggedRequest));
        when(activityHistoryRepository.findAll())
                .thenReturn(List.of(activity));
        when(applicationRepository.findAll())
                .thenReturn(List.of(application));
    }

    @Test
    void retournerLesStatistiquesDePerformance() {
        CustomReportDataResponse response = service.getData(null, null);

        Map<String, Object> performance = response.performance();

        assertEquals(1, performance.get("totalRequests"));
        assertEquals(1L, performance.get("successfulRequests"));
        assertEquals(0L, performance.get("failedRequests"));
        assertEquals(100.0, performance.get("successRate"));
        assertEquals(0.0, performance.get("failureRate"));
        assertEquals(120.0, performance.get("averageResponseTimeMs"));

        assertEquals(
                1L,
                ((Map<String, Long>) performance.get("requestsByMethod")).get("GET")
        );
    }

    @Test
    void retournerLesDetailsDePerformance() {
        CustomReportDataResponse response = service.getData(null, null);

        assertEquals(1, response.performanceDetails().size());

        Map<String, Object> detail = response.performanceDetails().get(0);

        assertEquals(1L, detail.get("id"));
        assertEquals("GET", detail.get("method"));
        assertEquals("/api/requests", detail.get("endpoint"));
        assertEquals(200, detail.get("statusCode"));
        assertEquals(120L, detail.get("responseTimeMs"));
    }

    @Test
    void retournerLesStatistiquesDeSecurite() {
        CustomReportDataResponse response = service.getData(null, null);

        Map<String, Object> security = response.security();

        assertEquals(3, security.get("totalApiKeys"));
        assertEquals(1L, security.get("revokedApiKeys"));
        assertEquals(1L, security.get("expiredApiKeys"));
        assertEquals(1L, security.get("flaggedRequests"));
        assertEquals(1, security.get("totalActivities"));
    }

    @Test
    void retournerLesDetailsDeSecurite() {
        CustomReportDataResponse response = service.getData(null, null);

        assertEquals(4, response.securityDetails().size());

        assertTrue(response.securityDetails().stream()
                .anyMatch(row -> "REVOKED1".equals(row.get("prefix"))));

        assertTrue(response.securityDetails().stream()
                .anyMatch(row -> "Demande suspecte".equals(row.get("title"))));

        assertTrue(response.securityDetails().stream()
                .anyMatch(row -> "CREATE".equals(row.get("action"))));
    }

    @Test
    void retournerLesStatistiquesDUtilisation() {
        CustomReportDataResponse response = service.getData(null, null);

        Map<String, Object> usage = response.usage();

        assertEquals(1, usage.get("totalApplications"));
        assertEquals(1L, usage.get("activeApplications"));
        assertEquals(0L, usage.get("inactiveApplications"));
        assertEquals(3, usage.get("apiKeysCreated"));
        assertEquals(2, usage.get("totalRequests"));
        assertEquals(1, usage.get("totalActivities"));
        assertEquals(300000L, usage.get("totalAmountMillimes"));
    }

    @Test
    void retournerLesRepartitionsParStatutEtApplication() {
        CustomReportDataResponse response = service.getData(null, null);

        Map<String, Object> usage = response.usage();

        Map<String, Long> statuses =
                (Map<String, Long>) usage.get("requestsByStatus");

        assertEquals(1L, statuses.get("APPROUVEE"));
        assertEquals(1L, statuses.get("REJETEE"));
        assertEquals(0L, statuses.get("SOUMISE"));

        Map<String, Long> byApplication =
                (Map<String, Long>) usage.get("requestsByApplication");

        assertEquals(2L, byApplication.get("SendFlex"));

        Map<String, Long> amounts =
                (Map<String, Long>) usage.get("amountByApplication");

        assertEquals(300000L, amounts.get("SendFlex"));
    }

    @Test
    void retournerLesDetailsDUtilisation() {
        CustomReportDataResponse response = service.getData(null, null);

        assertEquals(2, response.usageDetails().size());

        Map<String, Object> detail = response.usageDetails().get(0);

        assertEquals("Achat matériel", detail.get("title"));
        assertEquals("SendFlex", detail.get("applicationName"));
        assertEquals(1L, detail.get("applicationId"));
    }

    @Test
    void filtrerToutesLesDonneesParPeriode() {
        CustomReportDataResponse response = service.getData(
                LocalDate.of(2026, 12, 11),
                LocalDate.of(2026, 12, 12)
        );

        assertEquals(0, response.performance().get("totalRequests"));
        assertEquals(0, response.security().get("totalApiKeys"));
        assertEquals(0, response.usage().get("totalRequests"));
        assertEquals(0, response.performanceDetails().size());
        assertEquals(0, response.securityDetails().size());
        assertEquals(0, response.usageDetails().size());
    }

    @Test
    void accepterLesDatesNulles() {
        CustomReportDataResponse response = service.getData(null, null);

        assertNull(response.dateDebut());
        assertNull(response.dateFin());
        assertEquals(1, response.performance().get("totalRequests"));
        assertEquals(2, response.usage().get("totalRequests"));
    }

    @Test
    void rejeterUnePeriodeInvalide() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getData(
                        LocalDate.of(2026, 12, 15),
                        LocalDate.of(2026, 12, 10)
                )
        );
    }

    @Test
    void retournerUnRapportVideSansDonnees() {
        when(apiRequestMetricRepository.findAll()).thenReturn(List.of());
        when(apiKeyRepository.findAll()).thenReturn(List.of());
        when(serviceRequestRepository.findAll()).thenReturn(List.of());
        when(activityHistoryRepository.findAll()).thenReturn(List.of());
        when(applicationRepository.findAll()).thenReturn(List.of());

        CustomReportDataResponse response = service.getData(null, null);

        assertEquals(0, response.performance().get("totalRequests"));
        assertEquals(0.0, response.performance().get("successRate"));
        assertEquals(0.0, response.performance().get("failureRate"));
        assertEquals(0.0, response.performance().get("averageResponseTimeMs"));
        assertEquals(0, response.security().get("totalApiKeys"));
        assertEquals(0, response.usage().get("totalApplications"));
        assertEquals(0L, response.usage().get("totalAmountMillimes"));
    }

    @Test
    void ignorerLesDonneesSansDate() {
        metric.setCreatedAt(null);
        activeKey.setCreatedAt(null);
        revokedKey.setCreatedAt(null);
        expiredKey.setCreatedAt(null);
        normalRequest.setCreatedAt(null);
        flaggedRequest.setCreatedAt(null);
        activity.setCreatedAt(null);

        CustomReportDataResponse response = service.getData(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31)
        );

        assertEquals(0, response.performance().get("totalRequests"));
        assertEquals(0, response.security().get("totalApiKeys"));
        assertEquals(0, response.security().get("totalActivities"));
        assertEquals(0, response.usage().get("totalRequests"));
    }
}