package com.platform.backgroundservice.controller;

import com.platform.backgroundservice.dto.CustomReportRequest;
import com.platform.backgroundservice.dto.RapportGenereRequest;
import com.platform.backgroundservice.entity.RapportGenere;
import com.platform.backgroundservice.service.CustomReportGenerationService;
import com.platform.backgroundservice.service.RapportGenereService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RapportGenereControllerTest {

    @Mock
    private RapportGenereService service;

    @Mock
    private CustomReportGenerationService customReportGenerationService;

    @InjectMocks
    private RapportGenereController controller;

    @Test
    void recupererTousLesRapports() {
        RapportGenere rapport = new RapportGenere();
        rapport.setNom("Rapport test");

        when(service.recupererRapports()).thenReturn(List.of(rapport));

        ResponseEntity<List<RapportGenere>> response =
                controller.getAllRapports();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("Rapport test", response.getBody().get(0).getNom());

        verify(service).recupererRapports();
    }

    @Test
    void enregistrerUnRapport() {
        RapportGenereRequest request = new RapportGenereRequest(
                "AI",
                "Rapport IA",
                "PDF",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 18),
                1L
        );

        RapportGenere rapport = new RapportGenere();
        rapport.setNom("Rapport IA");

        when(service.enregistrerRapport(
                "AI",
                "Rapport IA",
                "PDF",
                request.dateDebut(),
                request.dateFin(),
                1L
        )).thenReturn(rapport);

        ResponseEntity<RapportGenere> response =
                controller.enregistrerRapport(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("Rapport IA", response.getBody().getNom());

        verify(service).enregistrerRapport(
                "AI",
                "Rapport IA",
                "PDF",
                request.dateDebut(),
                request.dateFin(),
                1L
        );
    }

    @Test
    void genererUnRapportPersonnalise() throws Exception {
        CustomReportRequest request = new CustomReportRequest(
                "Rapport personnalisé",
                "PERFORMANCE",
                List.of("totalEvaluations", "montantTotalMillimes"),
                "BAR",
                true,
                "PDF",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 18),
                1L
        );

        RapportGenere rapport = new RapportGenere();
        rapport.setNom("Rapport personnalisé");

        when(customReportGenerationService.generer(request))
                .thenReturn(rapport);

        ResponseEntity<RapportGenere> response =
                controller.genererRapportPersonnalise(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("Rapport personnalisé", response.getBody().getNom());

        verify(customReportGenerationService).generer(request);
    }

    @Test
    void telechargerUnRapportPdf() {
        byte[] contenu = "contenu PDF".getBytes();

        RapportGenere rapport = new RapportGenere();
        rapport.setFormat("PDF");
        rapport.setNomFichier("rapport.pdf");
        rapport.setContenuFichier(contenu);

        when(service.recupererRapport(1L)).thenReturn(rapport);

        ResponseEntity<byte[]> response =
                controller.telechargerRapport(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertArrayEquals(contenu, response.getBody());
        assertEquals(
                "attachment; filename=\"rapport.pdf\"",
                response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)
        );
    }

    @Test
    void telechargerUnRapportCsv() {
        byte[] contenu = "id,total\n1,10".getBytes();

        RapportGenere rapport = new RapportGenere();
        rapport.setFormat("CSV");
        rapport.setNomFichier("rapport.csv");
        rapport.setContenuFichier(contenu);

        when(service.recupererRapport(2L)).thenReturn(rapport);

        ResponseEntity<byte[]> response =
                controller.telechargerRapport(2L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(
                MediaType.parseMediaType("text/csv"),
                response.getHeaders().getContentType()
        );
        assertArrayEquals(contenu, response.getBody());
    }

    @Test
    void retourner404SiLeFichierEstAbsent() {
        RapportGenere rapport = new RapportGenere();
        rapport.setFormat("PDF");
        rapport.setContenuFichier(null);

        when(service.recupererRapport(3L)).thenReturn(rapport);

        ResponseEntity<byte[]> response =
                controller.telechargerRapport(3L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void supprimerUnRapport() {
        ResponseEntity<Void> response =
                controller.supprimerRapport(1L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(service).supprimerRapport(1L);
    }
}