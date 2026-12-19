package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.RapportPlanifie;
import com.platform.backgroundservice.repository.RapportPlanifieRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RapportPlanifieSchedulerTest {

    @Mock
    private RapportPlanifieRepository repository;

    @Mock
    private RapportGenerationService generationService;

    @Mock
    private RapportGenereService rapportGenereService;

    @Mock
    private ApiServiceClient apiServiceClient;

    @InjectMocks
    private RapportPlanifieScheduler scheduler;

    private RapportPlanifie creerRapport(String type, String frequence) {
        RapportPlanifie rapport = new RapportPlanifie();
        rapport.setId(1L);
        rapport.setNom("Rapport test");
        rapport.setType(type);
        rapport.setFormat("PDF");
        rapport.setFrequence(frequence);
        rapport.setEntrepriseId(1L);
        rapport.setDateDebut(LocalDateTime.of(2026, 12, 1, 0, 0));
        rapport.setDateFin(LocalDateTime.of(2026, 12, 18, 0, 0));
        rapport.setProchaineExecution(LocalDateTime.of(2026, 12, 18, 10, 0));
        return rapport;
    }

    @Test
    void genererUnRapportAI() throws Exception {
        RapportPlanifie rapport = creerRapport("AI", "DAILY");
        byte[] fichier = {1, 2, 3};

        when(repository.findByActifTrueAndProchaineExecutionLessThanEqual(any()))
                .thenReturn(List.of(rapport));
        when(generationService.genererRapport("PDF",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 18), 1L))
                .thenReturn(fichier);

        scheduler.executerRapportsPlanifies();

        verify(generationService).genererRapport("PDF",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 18), 1L);
        verify(rapportGenereService).enregistrerRapport("AI", "Rapport test", "PDF",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 18), 1L, fichier);

        assertEquals(LocalDateTime.of(2026, 12, 19, 10, 0),
                rapport.getProchaineExecution());
        verify(repository).save(rapport);
    }

    @Test
    void genererUnRapportPerformance() throws Exception {
        testerRapportApi("PERFORMANCE");
    }

    @Test
    void genererUnRapportSecurity() throws Exception {
        testerRapportApi("SECURITY");
    }

    @Test
    void genererUnRapportUsage() throws Exception {
        testerRapportApi("USAGE");
    }

    private void testerRapportApi(String type) throws Exception {
        RapportPlanifie rapport = creerRapport(type, "DAILY");
        byte[] fichier = {1, 2, 3};

        when(repository.findByActifTrueAndProchaineExecutionLessThanEqual(any()))
                .thenReturn(List.of(rapport));

        if (type.equals("PERFORMANCE")) {
            when(apiServiceClient.genererRapportPerformance(any(), any(), any()))
                    .thenReturn(fichier);
        } else if (type.equals("SECURITY")) {
            when(apiServiceClient.genererRapportSecurity(any(), any(), any()))
                    .thenReturn(fichier);
        } else {
            when(apiServiceClient.genererRapportUsage(any(), any(), any()))
                    .thenReturn(fichier);
        }

        scheduler.executerRapportsPlanifies();

        if (type.equals("PERFORMANCE")) {
            verify(apiServiceClient).genererRapportPerformance("PDF",
                    LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 18));
        } else if (type.equals("SECURITY")) {
            verify(apiServiceClient).genererRapportSecurity("PDF",
                    LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 18));
        } else {
            verify(apiServiceClient).genererRapportUsage("PDF",
                    LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 18));
        }

        verify(rapportGenereService).enregistrerRapport(type, "Rapport test", "PDF",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 18), 1L, fichier);
        verify(repository).save(rapport);
    }

    @Test
    void calculerProchaineExecutionHebdomadaire() throws Exception {
        verifierFrequence("WEEKLY", LocalDateTime.of(2026, 12, 25, 10, 0));
    }

    @Test
    void calculerProchaineExecutionMensuelle() throws Exception {
        verifierFrequence("MONTHLY", LocalDateTime.of(2027, 1, 18, 10, 0));
    }

    private void verifierFrequence(String frequence, LocalDateTime dateAttendue) throws Exception {
        RapportPlanifie rapport = creerRapport("AI", frequence);

        when(repository.findByActifTrueAndProchaineExecutionLessThanEqual(any()))
                .thenReturn(List.of(rapport));
        when(generationService.genererRapport(any(), any(), any(), any()))
                .thenReturn(new byte[]{1});

        scheduler.executerRapportsPlanifies();

        assertEquals(dateAttendue, rapport.getProchaineExecution());
        verify(repository).save(rapport);
    }

    @Test
    void nePasEnregistrerUnRapportVide() throws Exception {
        RapportPlanifie rapport = creerRapport("AI", "DAILY");

        when(repository.findByActifTrueAndProchaineExecutionLessThanEqual(any()))
                .thenReturn(List.of(rapport));
        when(generationService.genererRapport(any(), any(), any(), any()))
                .thenReturn(new byte[0]);

        scheduler.executerRapportsPlanifies();

        verify(rapportGenereService, never()).enregistrerRapport(
                any(), any(), any(), any(), any(), any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void neRienFaireSiAucunRapportNestAExecuter() throws Exception {
        when(repository.findByActifTrueAndProchaineExecutionLessThanEqual(any()))
                .thenReturn(List.of());

        scheduler.executerRapportsPlanifies();

        verifyNoInteractions(generationService, rapportGenereService, apiServiceClient);
        verify(repository, never()).save(any());
    }
}