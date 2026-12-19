package com.platform.backgroundservice.controller;

import com.platform.backgroundservice.dto.CustomReportRequest;
import com.platform.backgroundservice.dto.RapportGenereRequest;
import com.platform.backgroundservice.entity.RapportGenere;
import com.platform.backgroundservice.service.CustomReportGenerationService;
import com.platform.backgroundservice.service.RapportGenereService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/rapports")
public class RapportGenereController {

    private final RapportGenereService service;
    private final CustomReportGenerationService customReportGenerationService;

    public RapportGenereController(
            RapportGenereService service,
            CustomReportGenerationService customReportGenerationService) {
        this.service = service;
        this.customReportGenerationService = customReportGenerationService;
    }

    @GetMapping
    public ResponseEntity<List<RapportGenere>> getAllRapports() {
        return ResponseEntity.ok(service.recupererRapports());
    }

    @PostMapping("/enregistrer")
    public ResponseEntity<RapportGenere> enregistrerRapport(
            @RequestBody RapportGenereRequest request) {

        RapportGenere rapport = service.enregistrerRapport(
                request.type(),
                request.nom(),
                request.format(),
                request.dateDebut(),
                request.dateFin(),
                request.entrepriseId()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(rapport);
    }

    @PostMapping("/custom/generate")
    public ResponseEntity<RapportGenere> genererRapportPersonnalise(
            @RequestBody CustomReportRequest request) throws IOException {

        RapportGenere rapport = customReportGenerationService.generer(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(rapport);
    }

    @GetMapping("/{id}/telecharger")
    public ResponseEntity<byte[]> telechargerRapport(
            @PathVariable Long id) {

        RapportGenere rapport = service.recupererRapport(id);

        if (rapport.getContenuFichier() == null ||
                rapport.getContenuFichier().length == 0) {
            return ResponseEntity.notFound().build();
        }

        MediaType mediaType =
                "PDF".equalsIgnoreCase(rapport.getFormat())
                        ? MediaType.APPLICATION_PDF
                        : MediaType.parseMediaType("text/csv");

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" +
                                rapport.getNomFichier() + "\""
                )
                .body(rapport.getContenuFichier());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerRapport(
            @PathVariable Long id) {

        service.supprimerRapport(id);
        return ResponseEntity.noContent().build();
    }
}