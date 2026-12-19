package com.platform.backgroundservice.service;

import com.platform.backgroundservice.dto.CustomReportRequest;
import com.platform.backgroundservice.entity.RapportGenere;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomReportGenerationServiceTest {

    @Mock
    private ApiServiceClient apiServiceClient;

    @Mock
    private EvaluationDemandeRepository evaluationRepository;

    @Mock
    private RapportGenereService rapportGenereService;

    @Mock
    private CustomReportPdfService customReportPdfService;

    @InjectMocks
    private CustomReportGenerationService service;

    private CustomReportRequest creerRequest(
            String name,
            String type,
            String format,
            String chartType,
            List<String> metrics) {

        return new CustomReportRequest(
                name,
                type,
                metrics,
                chartType,
                false,
                format,
                null,
                null,
                null
        );
    }

    private void preparerEnregistrement() {
        when(rapportGenereService.enregistrerRapport(
                anyString(),
                anyString(),
                anyString(),
                nullable(java.time.LocalDate.class),
                nullable(java.time.LocalDate.class),
                nullable(Long.class),
                any(byte[].class)
        )).thenAnswer(invocation -> {
            RapportGenere rapport = new RapportGenere();
            rapport.setNom(invocation.getArgument(1));
            rapport.setFormat(invocation.getArgument(2));
            rapport.setContenuFichier(invocation.getArgument(6));
            return rapport;
        });
    }

    @Test
    void genererUnRapportAiEnCsv() throws Exception {
        CustomReportRequest request = creerRequest(
                "Rapport test",
                "AI",
                "CSV",
                "NONE",
                List.of("Total evaluations")
        );

        when(evaluationRepository.findAll()).thenReturn(List.of());
        preparerEnregistrement();

        RapportGenere resultat = service.generer(request);

        assertEquals("Rapport test", resultat.getNom());
        assertEquals("CSV", resultat.getFormat());
        assertNotNull(resultat.getContenuFichier());

        String contenu = new String(
                resultat.getContenuFichier(),
                StandardCharsets.UTF_8
        );

        assertTrue(contenu.contains("Rapport;"));
        assertTrue(contenu.contains("Total evaluations"));
        assertTrue(contenu.contains("0"));

        verify(evaluationRepository).findAll();
        verify(rapportGenereService).enregistrerRapport(
                eq("AI"),
                eq("Rapport test"),
                eq("CSV"),
                isNull(),
                isNull(),
                isNull(),
                any(byte[].class)
        );

        verifyNoInteractions(customReportPdfService);
    }

    @Test
    void genererUnRapportAiEnPdf() throws Exception {
        CustomReportRequest request = creerRequest(
                "Rapport test",
                "AI",
                "PDF",
                "NONE",
                List.of("Total evaluations")
        );

        byte[] contenuPdf = "PDF test".getBytes(StandardCharsets.UTF_8);

        when(evaluationRepository.findAll()).thenReturn(List.of());

        when(customReportPdfService.generer(
                eq("Rapport test"),
                eq("AI"),
                eq("NONE"),
                anyMap(),
                anyMap(),
                anyList(),
                eq(false),
                isNull(),
                isNull()
        )).thenReturn(contenuPdf);

        preparerEnregistrement();

        RapportGenere resultat = service.generer(request);

        assertEquals("PDF", resultat.getFormat());
        assertArrayEquals(contenuPdf, resultat.getContenuFichier());

        verify(customReportPdfService).generer(
                eq("Rapport test"),
                eq("AI"),
                eq("NONE"),
                anyMap(),
                anyMap(),
                anyList(),
                eq(false),
                isNull(),
                isNull()
        );
    }

    @Test
    void refuserUneRequeteNull() {
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.generer(null)
        );

        verifyNoInteractions(
                apiServiceClient,
                evaluationRepository,
                rapportGenereService,
                customReportPdfService
        );
    }

    @Test
    void refuserUnNomVide() {
        CustomReportRequest request = creerRequest(
                " ",
                "AI",
                "CSV",
                "NONE",
                List.of("Total evaluations")
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.generer(request)
        );

        verifyNoInteractions(evaluationRepository, rapportGenereService);
    }

    @Test
    void refuserUnTypeInvalide() {
        CustomReportRequest request = creerRequest(
                "Rapport test",
                "UNKNOWN",
                "CSV",
                "NONE",
                List.of("Total evaluations")
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.generer(request)
        );

        verifyNoInteractions(evaluationRepository, rapportGenereService);
    }

    @Test
    void refuserUnFormatInvalide() {
        CustomReportRequest request = creerRequest(
                "Rapport test",
                "AI",
                "DOCX",
                "NONE",
                List.of("Total evaluations")
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.generer(request)
        );

        verifyNoInteractions(evaluationRepository, rapportGenereService);
    }

    @Test
    void refuserUnTypeGraphiqueInvalide() {
        CustomReportRequest request = creerRequest(
                "Rapport test",
                "AI",
                "CSV",
                "PIE",
                List.of("Total evaluations")
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.generer(request)
        );

        verifyNoInteractions(evaluationRepository, rapportGenereService);
    }

    @Test
    void refuserDesDatesInvalides() {
        CustomReportRequest request = new CustomReportRequest(
                "Rapport test",
                "AI",
                List.of("Total evaluations"),
                "NONE",
                false,
                "CSV",
                java.time.LocalDate.of(2026, 12, 20),
                java.time.LocalDate.of(2026, 12, 10),
                null
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.generer(request)
        );

        verifyNoInteractions(evaluationRepository, rapportGenereService);
    }

    @Test
    void refuserUneListeIndicateursVide() {
        CustomReportRequest request = creerRequest(
                "Rapport test",
                "AI",
                "CSV",
                "NONE",
                List.of()
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.generer(request)
        );

        verifyNoInteractions(evaluationRepository, rapportGenereService);
    }
}