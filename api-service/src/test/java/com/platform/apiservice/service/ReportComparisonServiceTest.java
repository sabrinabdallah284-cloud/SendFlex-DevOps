package com.platform.apiservice.service;

import com.platform.apiservice.dto.ReportComparisonResponse;
import com.platform.apiservice.model.ActivityHistory;
import com.platform.apiservice.model.ServiceRequest;
import com.platform.apiservice.model.StatutDemande;
import com.platform.apiservice.repository.ActivityHistoryRepository;
import com.platform.apiservice.repository.ServiceRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportComparisonServiceTest {

    @Mock
    private ServiceRequestRepository serviceRequestRepository;

    @Mock
    private ActivityHistoryRepository activityHistoryRepository;

    @InjectMocks
    private ReportComparisonService reportComparisonService;

    private LocalDate debut1;
    private LocalDate fin1;
    private LocalDate debut2;
    private LocalDate fin2;

    @BeforeEach
    void setUp() {
        debut1 = LocalDate.of(2026, 1, 1);
        fin1 = LocalDate.of(2026, 1, 31);
        debut2 = LocalDate.of(2026, 2, 1);
        fin2 = LocalDate.of(2026, 2, 28);
    }

    @Test
    void comparerDoitCalculerCorrectementLesDeuxPeriodes() {
        List<ServiceRequest> demandes1 = List.of(
                creerDemande(StatutDemande.SOUMISE, 100000L, true),
                creerDemande(StatutDemande.EN_VALIDATION, 200000L, false),
                creerDemande(StatutDemande.APPROUVEE, 300000L, true),
                creerDemande(StatutDemande.REJETEE, 400000L, false),
                creerDemande(StatutDemande.EXECUTEE, 500000L, false)
        );

        List<ServiceRequest> demandes2 = List.of(
                creerDemande(StatutDemande.SOUMISE, 150000L, false),
                creerDemande(StatutDemande.APPROUVEE, 250000L, true),
                creerDemande(StatutDemande.EXECUTEE, 350000L, true)
        );

        List<ActivityHistory> activites1 = List.of(
                new ActivityHistory(),
                new ActivityHistory()
        );

        List<ActivityHistory> activites2 = List.of(
                new ActivityHistory()
        );

        when(serviceRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        debut1.atStartOfDay(), fin1.plusDays(1).atStartOfDay()))
                .thenReturn(demandes1);

        when(activityHistoryRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        debut1.atStartOfDay(), fin1.plusDays(1).atStartOfDay()))
                .thenReturn(activites1);

        when(serviceRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        debut2.atStartOfDay(), fin2.plusDays(1).atStartOfDay()))
                .thenReturn(demandes2);

        when(activityHistoryRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        debut2.atStartOfDay(), fin2.plusDays(1).atStartOfDay()))
                .thenReturn(activites2);

        ReportComparisonResponse resultat = reportComparisonService.comparer(
                debut1, fin1, debut2, fin2
        );

        ReportComparisonResponse.PeriodStatistics periode1 = resultat.period1();
        assertEquals(debut1, periode1.dateDebut());
        assertEquals(fin1, periode1.dateFin());
        assertEquals(5, periode1.totalRequests());
        assertEquals(1, periode1.submittedRequests());
        assertEquals(1, periode1.pendingRequests());
        assertEquals(1, periode1.approvedRequests());
        assertEquals(1, periode1.rejectedRequests());
        assertEquals(1, periode1.executedRequests());
        assertEquals(2, periode1.flaggedRequests());
        assertEquals(1500000L, periode1.totalAmountMillimes());
        assertEquals(2, periode1.totalActivities());

        ReportComparisonResponse.PeriodStatistics periode2 = resultat.period2();
        assertEquals(debut2, periode2.dateDebut());
        assertEquals(fin2, periode2.dateFin());
        assertEquals(3, periode2.totalRequests());
        assertEquals(1, periode2.submittedRequests());
        assertEquals(0, periode2.pendingRequests());
        assertEquals(1, periode2.approvedRequests());
        assertEquals(0, periode2.rejectedRequests());
        assertEquals(1, periode2.executedRequests());
        assertEquals(2, periode2.flaggedRequests());
        assertEquals(750000L, periode2.totalAmountMillimes());
        assertEquals(1, periode2.totalActivities());

        verify(serviceRequestRepository, times(2))
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        any(LocalDateTime.class), any(LocalDateTime.class));

        verify(activityHistoryRepository, times(2))
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        any(LocalDateTime.class), any(LocalDateTime.class));
    }

    @Test
    void comparerDoitRetournerDesStatistiquesNullesQuandLesPeriodesSontVides() {
        when(serviceRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of());

        when(activityHistoryRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of());

        ReportComparisonResponse resultat = reportComparisonService.comparer(
                debut1, fin1, debut2, fin2
        );

        assertEquals(0, resultat.period1().totalRequests());
        assertEquals(0, resultat.period1().totalAmountMillimes());
        assertEquals(0, resultat.period1().totalActivities());

        assertEquals(0, resultat.period2().totalRequests());
        assertEquals(0, resultat.period2().totalAmountMillimes());
        assertEquals(0, resultat.period2().totalActivities());
    }

    @Test
    void comparerDoitRejeterLaDateDeDebutNulle() {
        assertThrows(IllegalArgumentException.class, () ->
                reportComparisonService.comparer(
                        null, fin1, debut2, fin2
                )
        );

        verifyNoInteractions(serviceRequestRepository, activityHistoryRepository);
    }

    @Test
    void comparerDoitRejeterLaDateDeFinNulle() {
        assertThrows(IllegalArgumentException.class, () ->
                reportComparisonService.comparer(
                        debut1, null, debut2, fin2
                )
        );

        verifyNoInteractions(serviceRequestRepository, activityHistoryRepository);
    }

    @Test
    void comparerDoitRejeterUnePremierePeriodeInversee() {
        assertThrows(IllegalArgumentException.class, () ->
                reportComparisonService.comparer(
                        fin1, debut1, debut2, fin2
                )
        );

        verifyNoInteractions(serviceRequestRepository, activityHistoryRepository);
    }

    @Test
    void comparerDoitRejeterUneDeuxiemePeriodeInversee() {
        assertThrows(IllegalArgumentException.class, () ->
                reportComparisonService.comparer(
                        debut1, fin1, fin2, debut2
                )
        );

        verifyNoInteractions(serviceRequestRepository, activityHistoryRepository);
    }

    private ServiceRequest creerDemande(
            StatutDemande statut,
            Long montant,
            boolean signalee) {

        ServiceRequest demande = new ServiceRequest();
        demande.setStatut(statut);
        demande.setMontantMillimes(montant);
        demande.setSignalee(signalee);
        return demande;
    }
}
