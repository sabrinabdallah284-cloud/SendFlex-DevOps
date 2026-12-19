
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

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/evaluations")
public class EvaluationController {

    private final EvaluationService evaluationService;
    private final EvaluationDemandeRepository evaluationDemandeRepository;
    private final EvaluationStatistiquesService statistiquesService;
    private final RapportGenerationService rapportGenerationService;
    private final RapportGenereService rapportGenereService;

    public EvaluationController(
            EvaluationService evaluationService,
            EvaluationDemandeRepository evaluationDemandeRepository,
            EvaluationStatistiquesService statistiquesService,
            RapportGenerationService rapportGenerationService,
            RapportGenereService rapportGenereService) {

        this.evaluationService = evaluationService;
        this.evaluationDemandeRepository = evaluationDemandeRepository;
        this.statistiquesService = statistiquesService;
        this.rapportGenerationService = rapportGenerationService;
        this.rapportGenereService = rapportGenereService;
    }

    @PostMapping
    public ResponseEntity<EvaluationResponse> evaluer(
            @Valid @RequestBody EvaluationRequest request) {

        EvaluationResponse response = evaluationService.evaluerDemande(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<EvaluationDemande>> getAllEvaluations() {
        return ResponseEntity.ok(evaluationDemandeRepository.findAll());
    }

    @GetMapping("/statistiques")
    public ResponseEntity<EvaluationStatistiquesResponse> getStatistiques() {
        return ResponseEntity.ok(statistiquesService.calculerStatistiques());
    }

    @PostMapping("/rapport")
    public ResponseEntity<byte[]> genererRapport(
            @RequestParam(defaultValue = "PDF") String format,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateDebut,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFin,

            @RequestParam(required = false)
            Long entrepriseId) throws IOException {

        String formatNormalise = format.trim().toUpperCase();

        byte[] fichier = rapportGenerationService.genererRapport(
                formatNormalise,
                dateDebut,
                dateFin,
                entrepriseId
        );

        rapportGenereService.enregistrerRapport(
                "AI",
                "Rapport des evaluations IA",
                formatNormalise,
                dateDebut,
                dateFin,
                entrepriseId,
                fichier
        );

        boolean pdf = formatNormalise.equals("PDF");

        String nomFichier = "sendflex-rapport-evaluations."
                + (pdf ? "pdf" : "csv");

        MediaType mediaType = pdf
                ? MediaType.APPLICATION_PDF
                : new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nomFichier + "\"")
                .contentType(mediaType)
                .contentLength(fichier.length)
                .body(fichier);
    }

    @GetMapping("/rapport")
    public ResponseEntity<byte[]> telechargerRapport(
            @RequestParam(defaultValue = "PDF") String format,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateDebut,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFin,
            @RequestParam(required = false)
            Long entrepriseId) throws IOException {

        String formatNormalise = format.trim().toUpperCase();

        byte[] fichier = rapportGenerationService.genererRapport(
                formatNormalise,
                dateDebut,
                dateFin,
                entrepriseId
        );

        boolean pdf = formatNormalise.equals("PDF");

        String nomFichier = "sendflex-rapport-evaluations."
                + (pdf ? "pdf" : "csv");

        MediaType mediaType = pdf
                ? MediaType.APPLICATION_PDF
                : new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nomFichier + "\"")
                .contentType(mediaType)
                .contentLength(fichier.length)
                .body(fichier);
    }
}

