
package com.platform.apiservice.controller;

import com.platform.apiservice.dto.AdminReportsStatsResponse;
import com.platform.apiservice.dto.CustomReportDataResponse;
import com.platform.apiservice.dto.ReportComparisonResponse;
import com.platform.apiservice.service.AdminReportsGenerationService;
import com.platform.apiservice.service.CustomReportDataService;
import com.platform.apiservice.service.AdminReportsService;
import com.platform.apiservice.service.ReportComparisonService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;

@RestController
@RequestMapping("/admin/reports")
@RequiredArgsConstructor
public class AdminReportsController {

    private final AdminReportsService adminReportsService;
    private final AdminReportsGenerationService generationService;
    private final ReportComparisonService reportComparisonService;
    private final CustomReportDataService customReportDataService;

    @GetMapping("/statistiques")
    public AdminReportsStatsResponse getStatistics() {
        return adminReportsService.getStatistics();
    }

    @GetMapping("/comparison")
    public ReportComparisonResponse comparerRapports(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateDebut1,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFin1,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateDebut2,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFin2) {

        return reportComparisonService.comparer(
                dateDebut1, dateFin1, dateDebut2, dateFin2);
    }

    @PostMapping("/security/generate")
    public ResponseEntity<byte[]> genererRapportSecurity(
            @RequestParam(defaultValue = "PDF") String format,
            @RequestParam(required = false) LocalDate dateDebut,
            @RequestParam(required = false) LocalDate dateFin)
            throws IOException {

        return genererFichier("SECURITY", format, dateDebut, dateFin);
    }

    @PostMapping("/usage/generate")
    public ResponseEntity<byte[]> genererRapportUsage(
            @RequestParam(defaultValue = "PDF") String format,
            @RequestParam(required = false) LocalDate dateDebut,
            @RequestParam(required = false) LocalDate dateFin)
            throws IOException {

        return genererFichier("USAGE", format, dateDebut, dateFin);
    }

    private ResponseEntity<byte[]> genererFichier(
            String type,
            String format,
            LocalDate dateDebut,
            LocalDate dateFin) throws IOException {

        byte[] fichier = generationService.genererRapport(
                type, format, dateDebut, dateFin);

        String extension = format.toUpperCase(Locale.ROOT);
        String nomFichier = "SendFlex_" + type + "_Report."
                + extension.toLowerCase(Locale.ROOT);

        MediaType mediaType = extension.equals("PDF")
                ? MediaType.APPLICATION_PDF
                : MediaType.parseMediaType("text/csv;charset=UTF-8");

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nomFichier + "\"")
                .body(fichier);
    }

    @GetMapping("/custom/data")
    public CustomReportDataResponse getCustomReportData(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateDebut,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dateFin) {

        return customReportDataService.getData(dateDebut, dateFin);
    }
}
