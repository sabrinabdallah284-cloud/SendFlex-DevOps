package com.platform.backgroundservice.controller;

import com.platform.backgroundservice.dto.EvaluationRequest;
import com.platform.backgroundservice.dto.EvaluationResponse;
import com.platform.backgroundservice.dto.EvaluationStatistiquesResponse;
import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import com.platform.backgroundservice.service.EvaluationService;
import com.platform.backgroundservice.service.EvaluationStatistiquesService;
import com.platform.backgroundservice.service.RapportGenerationService;
import com.platform.backgroundservice.service.RapportGenereService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EvaluationControllerTest {

    @Mock
    private EvaluationService evaluationService;

    @Mock
    private EvaluationDemandeRepository evaluationDemandeRepository;

    @Mock
    private EvaluationStatistiquesService statistiquesService;

    @Mock
    private RapportGenerationService rapportGenerationService;

    @Mock
    private RapportGenereService rapportGenereService;

    @InjectMocks
    private EvaluationController controller;

    @Test
    void evaluerUneDemande() {
        EvaluationRequest request = new EvaluationRequest(
                100L, 1L, 3000L, 10L, "Achat matériel"
        );

        EvaluationResponse response = new EvaluationResponse(
                100L, 1, false, "", "Analyse IA"
        );

        when(evaluationService.evaluerDemande(request))
                .thenReturn(response);

        ResponseEntity<EvaluationResponse> result =
                controller.evaluer(request);

        assertEquals(200, result.getStatusCode().value());
        assertEquals(response, result.getBody());

        verify(evaluationService).evaluerDemande(request);
    }

    @Test
    void recupererToutesLesEvaluations() {
        EvaluationDemande evaluation = new EvaluationDemande();
        evaluation.setDemandeId(100L);

        when(evaluationDemandeRepository.findAll())
                .thenReturn(List.of(evaluation));

        ResponseEntity<List<EvaluationDemande>> result =
                controller.getAllEvaluations();

        assertEquals(200, result.getStatusCode().value());
        assertEquals(1, result.getBody().size());
        assertEquals(100L, result.getBody().get(0).getDemandeId());

        verify(evaluationDemandeRepository).findAll();
    }

    @Test
    void recupererLesStatistiques() {
        EvaluationStatistiquesResponse statistiques =
                new EvaluationStatistiquesResponse(
                        3, 1, 2, 2, 6000,
                        Map.of(1, 2L, 2, 1L),
                        Map.of(1L, 3L)
                );

        when(statistiquesService.calculerStatistiques())
                .thenReturn(statistiques);

        ResponseEntity<EvaluationStatistiquesResponse> result =
                controller.getStatistiques();

        assertEquals(200, result.getStatusCode().value());
        assertEquals(statistiques, result.getBody());

        verify(statistiquesService).calculerStatistiques();
    }

    @Test
    void genererUnRapportPdf() throws Exception {
        byte[] fichier = "PDF-TEST".getBytes();

        when(rapportGenerationService.genererRapport(
                "PDF", null, null, null
        )).thenReturn(fichier);

        ResponseEntity<byte[]> result =
                controller.genererRapport("pdf", null, null, null);

        assertEquals(200, result.getStatusCode().value());
        assertArrayEquals(fichier, result.getBody());
        assertEquals(MediaType.APPLICATION_PDF, result.getHeaders().getContentType());
        assertTrue(result.getHeaders()
                .getFirst(HttpHeaders.CONTENT_DISPOSITION)
                .contains(".pdf"));

        verify(rapportGenereService).enregistrerRapport(
                eq("AI"),
                eq("Rapport des evaluations IA"),
                eq("PDF"),
                isNull(),
                isNull(),
                isNull(),
                eq(fichier)
        );
    }

    @Test
    void genererUnRapportCsv() throws Exception {
        byte[] fichier = "CSV-TEST".getBytes();

        when(rapportGenerationService.genererRapport(
                "CSV", null, null, null
        )).thenReturn(fichier);

        ResponseEntity<byte[]> result =
                controller.genererRapport("csv", null, null, null);

        assertEquals(200, result.getStatusCode().value());
        assertArrayEquals(fichier, result.getBody());
        assertEquals("text/csv;charset=UTF-8",
                result.getHeaders().getContentType().toString());
        assertTrue(result.getHeaders()
                .getFirst(HttpHeaders.CONTENT_DISPOSITION)
                .contains(".csv"));

        verify(rapportGenereService).enregistrerRapport(
                eq("AI"),
                eq("Rapport des evaluations IA"),
                eq("CSV"),
                isNull(),
                isNull(),
                isNull(),
                eq(fichier)
        );
    }

    @Test
    void telechargerUnRapportPdf() throws Exception {
        byte[] fichier = "PDF-TELECHARGEMENT".getBytes();

        LocalDate debut = LocalDate.of(2026, 1, 1);
        LocalDate fin = LocalDate.of(2026, 12, 31);

        when(rapportGenerationService.genererRapport(
                "PDF", debut, fin, 1L
        )).thenReturn(fichier);

        ResponseEntity<byte[]> result =
                controller.telechargerRapport("pdf", debut, fin, 1L);

        assertEquals(200, result.getStatusCode().value());
        assertArrayEquals(fichier, result.getBody());
        assertEquals(MediaType.APPLICATION_PDF, result.getHeaders().getContentType());

        verify(rapportGenerationService).genererRapport(
                "PDF", debut, fin, 1L
        );

        verifyNoInteractions(rapportGenereService);
    }
}