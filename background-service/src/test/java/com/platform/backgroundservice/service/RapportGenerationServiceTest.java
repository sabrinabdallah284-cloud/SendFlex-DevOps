package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class RapportGenerationServiceTest {

    @Mock
    private EvaluationDemandeRepository repository;

    private RapportGenerationService service;

    @BeforeEach
    void setUp() {
        service = new RapportGenerationService(repository);
    }

    private EvaluationDemande creerEvaluation(
            Long demandeId,
            Long entrepriseId,
            LocalDateTime dateCreation,
            boolean signalee
    ) {
        EvaluationDemande evaluation = new EvaluationDemande();
        evaluation.setDemandeId(demandeId);
        evaluation.setEntrepriseId(entrepriseId);
        evaluation.setFournisseurId(10L);
        evaluation.setMontantMillimes(500000L);
        evaluation.setTitre("Achat de mobilier");
        evaluation.setNiveauxRequis(2);
        evaluation.setSignalee(signalee);
        evaluation.setRaisons("Montant inhabituel");
        evaluation.setAvisIa("Verification recommandee");
        evaluation.setDateCreation(dateCreation);
        return evaluation;
    }

    @Test
    void genererRapportCsv() throws IOException {
        EvaluationDemande evaluation = creerEvaluation(
                1L, 100L, LocalDateTime.of(2026, 12, 10, 10, 0), true
        );

        when(repository.findAll()).thenReturn(List.of(evaluation));

        byte[] resultat = service.genererRapport("CSV");

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertTrue(csv.contains("ID Demande"));
        assertTrue(csv.contains("Achat de mobilier"));
        assertTrue(csv.contains("500.000"));
        assertTrue(csv.contains("Oui"));
        assertTrue(csv.contains("Verification recommandee"));
        verify(repository).findAll();
    }

    @Test
    void genererRapportPdf() throws IOException {
        EvaluationDemande evaluation = creerEvaluation(
                2L, 100L, LocalDateTime.now(), false
        );

        when(repository.findAll()).thenReturn(List.of(evaluation));

        byte[] resultat = service.genererRapport("PDF");

        assertNotNull(resultat);
        assertTrue(resultat.length > 0);
        assertEquals('%', (char) resultat[0]);
        assertEquals('P', (char) resultat[1]);
        assertEquals('D', (char) resultat[2]);
        assertEquals('F', (char) resultat[3]);
        verify(repository).findAll();
    }

    @Test
    void filtrerParEntreprise() throws IOException {
        EvaluationDemande evaluation1 = creerEvaluation(
                1L, 100L, LocalDateTime.now(), false
        );

        EvaluationDemande evaluation2 = creerEvaluation(
                2L, 200L, LocalDateTime.now(), true
        );

        when(repository.findAll()).thenReturn(List.of(evaluation1, evaluation2));

        byte[] resultat = service.genererRapport("CSV", null, null, 100L);

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertTrue(csv.contains("Achat de mobilier"));
        assertTrue(csv.contains("1;100;"));
        assertFalse(csv.contains("2;200;"));
    }

    @Test
    void filtrerParDates() throws IOException {
        EvaluationDemande avant = creerEvaluation(
                1L, 100L, LocalDateTime.of(2026, 12, 1, 10, 0), false
        );

        EvaluationDemande pendant = creerEvaluation(
                2L, 100L, LocalDateTime.of(2026, 12, 10, 10, 0), true
        );

        EvaluationDemande apres = creerEvaluation(
                3L, 100L, LocalDateTime.of(2026, 12, 20, 10, 0), false
        );

        when(repository.findAll()).thenReturn(List.of(avant, pendant, apres));

        byte[] resultat = service.genererRapport(
                "CSV",
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 15),
                null
        );

        String csv = new String(resultat, StandardCharsets.UTF_8);

        assertFalse(csv.contains("1;100;"));
        assertTrue(csv.contains("2;100;"));
        assertFalse(csv.contains("3;100;"));
    }

    @Test
    void refuserFormatVide() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.genererRapport(" ")
        );

        verifyNoInteractions(repository);
    }

    @Test
    void refuserFormatInvalide() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.genererRapport("XML")
        );
    }

    @Test
    void refuserPeriodeInvalide() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.genererRapport(
                        "CSV",
                        LocalDate.of(2026, 12, 20),
                        LocalDate.of(2026, 12, 10),
                        null
                )
        );

        verifyNoInteractions(repository);
    }
}