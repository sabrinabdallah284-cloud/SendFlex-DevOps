package com.platform.apiservice.service;

import com.platform.apiservice.model.*;
import com.platform.apiservice.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminReportsGenerationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @Mock
    private ServiceRequestRepository serviceRequestRepository;

    @Mock
    private ActivityHistoryRepository activityHistoryRepository;

    @InjectMocks
    private AdminReportsGenerationService service;

    @BeforeEach
    void preparerDonneesVides() {
        lenient().when(applicationRepository.findAll()).thenReturn(List.of());
        lenient().when(apiKeyRepository.findAll()).thenReturn(List.of());
        lenient().when(serviceRequestRepository.findAll()).thenReturn(List.of());
        lenient().when(activityHistoryRepository.findAll()).thenReturn(List.of());
    }

    @Test
    void genererRapportSecurityCsvDoitContenirLesIndicateursEtLesDetails()
            throws IOException {

        ApiKey revoquee = new ApiKey();
        revoquee.setId(1L);
        revoquee.setPrefix("key-sec");
        revoquee.setStatut("REVOQUEE");
        revoquee.setCreatedAt(LocalDateTime.now());

        ServiceRequest demande = new ServiceRequest();
        demande.setId(10L);
        demande.setTitre("Achat ordinateur");
        demande.setMontantMillimes(2500000L);
        demande.setSignalee(true);
        demande.setRaisons("Montant inhabituel");
        demande.setCreatedAt(LocalDateTime.now());

        ActivityHistory activite = new ActivityHistory();
        activite.setId(20L);
        activite.setAction("CREATION");
        activite.setStatut("SUCCESS");
        activite.setDescription("Creation demande");
        activite.setCreatedAt(LocalDateTime.now());

        when(apiKeyRepository.findAll()).thenReturn(List.of(revoquee));
        when(serviceRequestRepository.findAll()).thenReturn(List.of(demande));
        when(activityHistoryRepository.findAll()).thenReturn(List.of(activite));

        byte[] resultat = service.genererRapport(
                "SECURITY", "CSV", null, null);

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("SECURITY REPORT"));
        assertTrue(csv.contains("Total des cles API"));
        assertTrue(csv.contains("Cles revoquees"));
        assertTrue(csv.contains("Demandes signalees"));
        assertTrue(csv.contains("Activite #20"));
        assertTrue(csv.contains("Demande #10"));
        assertTrue(csv.contains("Achat ordinateur"));
        assertTrue(csv.contains("Montant inhabituel"));
        assertTrue(csv.contains("key-sec"));
    }

    @Test
    void genererRapportUsageCsvDoitContenirLesStatistiques()
            throws IOException {

        Application active = new Application();
        active.setNom("Application active");
        active.setStatut("ACTIVE");

        Application inactive = new Application();
        inactive.setNom("Application inactive");
        inactive.setStatut("INACTIVE");

        ServiceRequest demande = new ServiceRequest();
        demande.setId(30L);
        demande.setTitre("Achat materiel");
        demande.setMontantMillimes(1500000L);
        demande.setStatut(StatutDemande.APPROUVEE);
        demande.setCreatedAt(LocalDateTime.now());

        when(applicationRepository.findAll())
                .thenReturn(List.of(active, inactive));
        when(serviceRequestRepository.findAll())
                .thenReturn(List.of(demande));

        byte[] resultat = service.genererRapport(
                "USAGE", "CSV", null, null);

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertTrue(csv.contains("USAGE REPORT"));
        assertTrue(csv.contains("Total des applications"));
        assertTrue(csv.contains("Applications actives"));
        assertTrue(csv.contains("Applications inactives"));
        assertTrue(csv.contains("Demandes dans la periode"));
        assertTrue(csv.contains("1500000"));
        assertTrue(csv.contains("APPROUVEE"));
        assertTrue(csv.contains("DETAIL DES DEMANDES"));
        assertTrue(csv.contains("Achat materiel"));
    }

    @Test
    void genererRapportSecurityPdfDoitRetournerUnFichierPdf()
            throws IOException {

        byte[] resultat = service.genererRapport(
                "SECURITY", "PDF", null, null);

        assertNotNull(resultat);
        assertTrue(resultat.length > 0);
        assertTrue(new String(resultat, 0, 5, StandardCharsets.US_ASCII)
                .startsWith("%PDF-"));
    }

    @Test
    void genererRapportUsagePdfDoitRetournerUnFichierPdf()
            throws IOException {

        byte[] resultat = service.genererRapport(
                "USAGE", "PDF", null, null);

        assertNotNull(resultat);
        assertTrue(resultat.length > 0);
        assertTrue(new String(resultat, 0, 5, StandardCharsets.US_ASCII)
                .startsWith("%PDF-"));
    }

    @Test
    void genererRapportDoitIgnorerLesDonneesHorsPeriode()
            throws IOException {

        ApiKey ancienne = new ApiKey();
        ancienne.setPrefix("ancienne");
        ancienne.setCreatedAt(LocalDateTime.of(2025, 1, 10, 10, 0));

        ApiKey recente = new ApiKey();
        recente.setPrefix("recente");
        recente.setCreatedAt(LocalDateTime.of(2026, 5, 10, 10, 0));

        when(apiKeyRepository.findAll())
                .thenReturn(List.of(ancienne, recente));

        byte[] resultat = service.genererRapport(
                "SECURITY",
                "CSV",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 31));

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertTrue(csv.contains("\"Total des cles API\";\"1\""));
    }

    @Test
    void genererRapportUsageDoitInclureLaDateDeFin()
            throws IOException {

        ServiceRequest demande = new ServiceRequest();
        demande.setTitre("Demande du dernier jour");
        demande.setMontantMillimes(500L);
        demande.setStatut(StatutDemande.SOUMISE);
        demande.setCreatedAt(LocalDateTime.of(2026, 5, 31, 23, 59));

        when(serviceRequestRepository.findAll())
                .thenReturn(List.of(demande));

        byte[] resultat = service.genererRapport(
                "USAGE",
                "CSV",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 31));

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertTrue(csv.contains("Demande du dernier jour"));
        assertTrue(csv.contains("\"Demandes dans la periode\";\"1\""));
    }

    @Test
    void genererRapportDoitRefuserUnTypeInvalide() {

        assertThrows(ResponseStatusException.class,
                () -> service.genererRapport("AI", "CSV", null, null));

        verifyNoInteractions(
                applicationRepository,
                apiKeyRepository,
                serviceRequestRepository,
                activityHistoryRepository);
    }

    @Test
    void genererRapportDoitRefuserUnFormatInvalide() {

        assertThrows(ResponseStatusException.class,
                () -> service.genererRapport("SECURITY", "XML", null, null));

        verifyNoInteractions(
                applicationRepository,
                apiKeyRepository,
                serviceRequestRepository,
                activityHistoryRepository);
    }

    @Test
    void genererRapportDoitRefuserDesParametresNuls() {

        assertThrows(ResponseStatusException.class,
                () -> service.genererRapport(null, "CSV", null, null));

        assertThrows(ResponseStatusException.class,
                () -> service.genererRapport("SECURITY", null, null, null));
    }

    @Test
    void genererRapportDoitRefuserUneDateDebutApresLaDateFin() {

        assertThrows(ResponseStatusException.class,
                () -> service.genererRapport(
                        "USAGE",
                        "CSV",
                        LocalDate.of(2026, 6, 1),
                        LocalDate.of(2026, 5, 1)));

        verifyNoInteractions(
                applicationRepository,
                apiKeyRepository,
                serviceRequestRepository,
                activityHistoryRepository);
    }

    @Test
    void genererRapportSecurityDoitCompterLesClesExpireesEtLesRaisonsAbsentes()
            throws IOException {

        ApiKey expiree = new ApiKey();
        expiree.setId(5L);
        expiree.setPrefix("expired-key");
        expiree.setStatut("ACTIVE");
        expiree.setExpiresAt(LocalDateTime.now().minusDays(1));
        expiree.setCreatedAt(LocalDateTime.now());

        ServiceRequest demande = new ServiceRequest();
        demande.setId(6L);
        demande.setTitre("Demande sans raison");
        demande.setSignalee(true);
        demande.setRaisons(null);
        demande.setCreatedAt(LocalDateTime.now());

        when(apiKeyRepository.findAll()).thenReturn(List.of(expiree));
        when(serviceRequestRepository.findAll()).thenReturn(List.of(demande));

        byte[] resultat = service.genererRapport(
                "SECURITY", "CSV", null, null);

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertTrue(csv.contains("\"Cles expirees\";\"1\""));
        assertTrue(csv.contains("expired-key"));
        assertTrue(csv.contains("Non disponible"));
    }
}