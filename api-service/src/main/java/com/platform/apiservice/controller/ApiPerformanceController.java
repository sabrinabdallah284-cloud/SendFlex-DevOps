
package com.platform.apiservice.controller;

import com.platform.apiservice.dto.ApiPerformanceStatsResponse;
import com.platform.apiservice.service.ApiPerformanceService;
import com.platform.apiservice.service.ApiPerformanceReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/admin/reports/performance")
@RequiredArgsConstructor
public class ApiPerformanceController {

    private final ApiPerformanceService apiPerformanceService;
    private final ApiPerformanceReportService reportService;

    @GetMapping
    public ApiPerformanceStatsResponse getStatistics() {
        return apiPerformanceService.getStatistics();
    }

    @PostMapping("/generate")
    public ResponseEntity<byte[]> genererRapport(
            @RequestParam(defaultValue = "PDF") String format,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateDebut,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFin) throws IOException {

        String formatNormalise = format.trim().toUpperCase();

        byte[] fichier = reportService.genererRapport(
                formatNormalise,
                dateDebut,
                dateFin
        );

        boolean pdf = formatNormalise.equals("PDF");

        String nomFichier = "sendflex-rapport-performance."
                + (pdf ? "pdf" : "csv");

        MediaType mediaType = pdf
                ? MediaType.APPLICATION_PDF
                : new MediaType("text", "csv", StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nomFichier + "\""
                )
                .contentType(mediaType)
                .contentLength(fichier.length)
                .body(fichier);
    }
}
