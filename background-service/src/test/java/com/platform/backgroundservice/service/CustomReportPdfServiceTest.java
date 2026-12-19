package com.platform.backgroundservice.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class CustomReportPdfServiceTest {

    private CustomReportPdfService service;

    @BeforeEach
    void setUp() {
        service = new CustomReportPdfService();
    }

    @Test
    void genererUnRapportPdfValide() throws Exception {
        byte[] pdf = service.generer(
                "Rapport de performance",
                "PERFORMANCE",
                "NONE",
                Map.of("Taux de succes", "95%"),
                Map.of(
                        "totalRequests", 100,
                        "successRate", 95,
                        "failedRequests", 5,
                        "averageResponseTimeMs", 120
                ),
                Collections.emptyList(),
                false,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );

        assertNotNull(pdf);
        assertTrue(pdf.length > 0);

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertFalse(document.isEncrypted());
            assertTrue(document.getNumberOfPages() >= 2);

            String text = new PDFTextStripper().getText(document);

            assertTrue(text.contains("SENDFLEX"));
            assertTrue(text.contains("Rapport de performance"));
            assertTrue(text.contains("PERFORMANCE"));
            assertTrue(text.contains("95%"));
        }
    }

    @Test
    void genererUnGraphiqueEnBarres() throws Exception {
        byte[] pdf = service.generer(
                "Rapport securite",
                "SECURITY",
                "BAR",
                Map.of("Alertes", "3"),
                Map.of(
                        "totalApiKeys", 10,
                        "revokedApiKeys", 2,
                        "expiredApiKeys", 1,
                        "flaggedRequests", 3
                ),
                Collections.emptyList(),
                false,
                null,
                null
        );

        verifierPdf(pdf, "Rapport securite");
    }

    @Test
    void genererUnGraphiqueDonut() throws Exception {
        byte[] pdf = service.generer(
                "Rapport IA",
                "AI",
                "DONUT",
                Map.of("Evaluations", "20"),
                Map.of(
                        "totalEvaluations", 20,
                        "signalees", 5,
                        "nonSignalees", 15,
                        "repartitionNiveaux", Map.of("1", 10, "2", 10)
                ),
                Collections.emptyList(),
                false,
                null,
                null
        );

        verifierPdf(pdf, "Rapport IA");
    }

    @Test
    void genererUnGraphiqueLineaire() throws Exception {
        List<Map<String, Object>> details = List.of(
                Map.of("date", "2026-01-01", "responseTimeMs", 100),
                Map.of("date", "2026-01-02", "responseTimeMs", 150),
                Map.of("date", "2026-01-03", "responseTimeMs", 120)
        );

        byte[] pdf = service.generer(
                "Rapport performance journalier",
                "PERFORMANCE",
                "LINE",
                Map.of("Temps moyen", "123 ms"),
                Map.of(
                        "totalRequests", 3,
                        "successRate", 100,
                        "failedRequests", 0,
                        "averageResponseTimeMs", 123
                ),
                details,
                false,
                null,
                null
        );

        verifierPdf(pdf, "Rapport performance journalier");
    }

    @Test
    void ajouterUnTableauDeDetails() throws Exception {
        List<Map<String, Object>> details = List.of(
                Map.of(
                        "titre", "Demande mobilier",
                        "montantMillimes", 500000,
                        "niveauxRequis", 2,
                        "signalee", true,
                        "date", "2026-01-15"
                )
        );

        byte[] pdf = service.generer(
                "Rapport detaille IA",
                "AI",
                "NONE",
                Map.of("Evaluations", "1"),
                Map.of(
                        "totalEvaluations", 1,
                        "signalees", 1,
                        "nonSignalees", 0,
                        "repartitionNiveaux", Map.of("2", 1)
                ),
                details,
                true,
                null,
                null
        );

        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);

            assertTrue(text.contains("Detail des donnees"));
            assertTrue(text.contains("Demande mobilier"));
            assertTrue(text.contains("500,000 millimes"));
        }
    }

    @Test
    void gererUnGraphiqueSansDonnees() throws Exception {
        byte[] pdf = service.generer(
                "Rapport sans donnees",
                "PERFORMANCE",
                "BAR",
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyList(),
                false,
                null,
                null
        );

        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);

            assertTrue(text.contains("Donnees insuffisantes"));
        }
    }

    @Test
    void gererUneCourbeAvecDatesInsuffisantes() throws Exception {
        List<Map<String, Object>> details = List.of(
                Map.of("date", "2026-01-01", "responseTimeMs", 100)
        );

        byte[] pdf = service.generer(
                "Rapport courbe incomplete",
                "PERFORMANCE",
                "LINE",
                Map.of("Temps moyen", "100 ms"),
                Map.of(
                        "totalRequests", 1,
                        "successRate", 100,
                        "failedRequests", 0,
                        "averageResponseTimeMs", 100
                ),
                details,
                false,
                null,
                null
        );

        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);

            assertTrue(text.contains("Donnees datees insuffisantes"));
        }
    }

    private void verifierPdf(byte[] pdf, String titre) throws Exception {
        assertNotNull(pdf);
        assertTrue(pdf.length > 0);

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertFalse(document.isEncrypted());
            assertTrue(document.getNumberOfPages() >= 2);

            String text = new PDFTextStripper().getText(document);

            assertTrue(text.contains("SENDFLEX"));
            assertTrue(text.contains(titre));
        }
    }
}