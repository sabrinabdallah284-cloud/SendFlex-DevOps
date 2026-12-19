package com.platform.apiservice.service;

import com.platform.apiservice.model.ApiRequestMetric;
import com.platform.apiservice.repository.ApiRequestMetricRepository;
import org.apache.pdfbox.Loader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiPerformanceReportServiceTest {

    @Mock
    private ApiRequestMetricRepository repository;

    @InjectMocks
    private ApiPerformanceReportService service;

    private ApiRequestMetric metric1;
    private ApiRequestMetric metric2;

    @BeforeEach
    void setUp() {
        metric1 = new ApiRequestMetric();
        metric1.setId(1L);
        metric1.setMethod("GET");
        metric1.setEndpoint("/api/requests");
        metric1.setStatusCode(200);
        metric1.setResponseTimeMs(120);
        metric1.setCreatedAt(LocalDateTime.of(2026, 12, 10, 10, 0));

        metric2 = new ApiRequestMetric();
        metric2.setId(2L);
        metric2.setMethod("POST");
        metric2.setEndpoint("/api/applications");
        metric2.setStatusCode(500);
        metric2.setResponseTimeMs(300);
        metric2.setCreatedAt(LocalDateTime.of(2026, 12, 12, 14, 30));
    }

    @Test
    void genererRapportCsvAvecSucces() throws Exception {
        when(repository.findAll()).thenReturn(List.of(metric1, metric2));

        byte[] result = service.genererRapport("CSV", null, null);
        String csv = new String(result, StandardCharsets.UTF_8);

        assertNotNull(result);
        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("ID;Methode;Endpoint;Code HTTP"));
        assertTrue(csv.contains("/api/requests"));
        assertTrue(csv.contains("/api/applications"));
        assertTrue(csv.contains("200"));
        assertTrue(csv.contains("500"));
    }

    @Test
    void genererRapportCsvEchappeLesCaracteresSpeciaux() throws Exception {
        metric1.setEndpoint("/api/test; \"special\"");

        when(repository.findAll()).thenReturn(List.of(metric1));

        byte[] result = service.genererRapport("CSV", null, null);
        String csv = new String(result, StandardCharsets.UTF_8);

        assertTrue(csv.contains("\"/api/test; \"\"special\"\"\""));
    }

    @Test
    void genererRapportPdfAvecSucces() throws Exception {
        when(repository.findAll()).thenReturn(List.of(metric1, metric2));

        byte[] result = service.genererRapport("PDF", null, null);

        assertNotNull(result);
        assertTrue(result.length > 0);

        try (var document = Loader.loadPDF(result)) {
            assertEquals(1, document.getNumberOfPages());
        }
    }

    @Test
    void genererRapportPdfSansDonnees() throws Exception {
        when(repository.findAll()).thenReturn(List.of());

        byte[] result = service.genererRapport("PDF", null, null);

        assertNotNull(result);

        try (var document = Loader.loadPDF(result)) {
            assertEquals(1, document.getNumberOfPages());
        }
    }

    @Test
    void filtrerRapportParDates() throws Exception {
        when(repository.findAll()).thenReturn(List.of(metric1, metric2));

        byte[] result = service.genererRapport(
                "CSV",
                LocalDate.of(2026, 12, 11),
                LocalDate.of(2026, 12, 12)
        );

        String csv = new String(result, StandardCharsets.UTF_8);

        assertFalse(csv.contains("/api/requests"));
        assertTrue(csv.contains("/api/applications"));
    }

    @Test
    void exclureMetricsSansDateLorsDuFiltrage() throws Exception {
        metric1.setCreatedAt(null);

        when(repository.findAll()).thenReturn(List.of(metric1, metric2));

        byte[] result = service.genererRapport(
                "CSV",
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 12)
        );

        String csv = new String(result, StandardCharsets.UTF_8);

        assertFalse(csv.contains("/api/requests"));
        assertTrue(csv.contains("/api/applications"));
    }

    @Test
    void refuserFormatManquant() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.genererRapport(null, null, null)
        );
    }

    @Test
    void refuserFormatVide() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.genererRapport("   ", null, null)
        );
    }

    @Test
    void refuserFormatNonSupporte() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.genererRapport("XML", null, null)
        );
    }

    @Test
    void refuserDateDebutApresDateFin() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.genererRapport(
                        "CSV",
                        LocalDate.of(2026, 12, 15),
                        LocalDate.of(2026, 12, 10)
                )
        );
    }

    @Test
    void accepterFormatAvecMinusculesEtEspaces() throws Exception {
        when(repository.findAll()).thenReturn(List.of(metric1));

        byte[] result = service.genererRapport(" csv ", null, null);

        assertNotNull(result);
        assertTrue(new String(result, StandardCharsets.UTF_8)
                .contains("/api/requests"));
    }
}