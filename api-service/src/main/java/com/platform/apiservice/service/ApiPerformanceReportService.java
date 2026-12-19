
package com.platform.apiservice.service;

import com.platform.apiservice.model.ApiRequestMetric;
import com.platform.apiservice.repository.ApiRequestMetricRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ApiPerformanceReportService {

    private final ApiRequestMetricRepository repository;

    public ApiPerformanceReportService(ApiRequestMetricRepository repository) {
        this.repository = repository;
    }

    public byte[] genererRapport(
            String format,
            LocalDate dateDebut,
            LocalDate dateFin) throws IOException {

        if (format == null || format.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Format obligatoire : PDF ou CSV");
        }

        if (dateDebut != null && dateFin != null
                && dateDebut.isAfter(dateFin)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de debut doit etre anterieure a la date de fin.");
        }

        List<ApiRequestMetric> metrics = repository.findAll()
                .stream()
                .filter(m -> dateDebut == null
                        || (m.getCreatedAt() != null
                        && !m.getCreatedAt().isBefore(dateDebut.atStartOfDay())))
                .filter(m -> dateFin == null
                        || (m.getCreatedAt() != null
                        && m.getCreatedAt().isBefore(
                        dateFin.plusDays(1).atStartOfDay())))
                .toList();

        return switch (format.trim().toUpperCase()) {
            case "CSV" -> genererCsv(metrics);
            case "PDF" -> genererPdf(metrics);
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Format non supporte. Utilisez PDF ou CSV.");
        };
    }

    private byte[] genererCsv(List<ApiRequestMetric> metrics) {
        StringBuilder csv = new StringBuilder();

        csv.append('\uFEFF');
        csv.append("ID;Methode;Endpoint;Code HTTP;Temps de reponse (ms);Date\n");

        for (ApiRequestMetric metric : metrics) {
            csv.append(metric.getId()).append(';')
                    .append(csvValue(metric.getMethod())).append(';')
                    .append(csvValue(metric.getEndpoint())).append(';')
                    .append(metric.getStatusCode()).append(';')
                    .append(metric.getResponseTimeMs()).append(';')
                    .append(metric.getCreatedAt())
                    .append('\n');
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvValue(String value) {
        if (value == null) {
            return "\"\"";
        }

        return "\"" + value.replace("\"", "\"\"")
                .replace("\r", " ")
                .replace("\n", " ") + "\"";
    }

    private byte[] genererPdf(List<ApiRequestMetric> metrics)
            throws IOException {

        long total = metrics.size();

        long successful = metrics.stream()
                .filter(m -> m.getStatusCode() >= 200
                        && m.getStatusCode() < 300)
                .count();

        long failed = metrics.stream()
                .filter(m -> m.getStatusCode() >= 400)
                .count();

        double successRate = total == 0
                ? 0 : successful * 100.0 / total;

        double failureRate = total == 0
                ? 0 : failed * 100.0 / total;

        double averageTime = metrics.stream()
                .mapToLong(ApiRequestMetric::getResponseTimeMs)
                .average()
                .orElse(0);

        Map<String, Long> requestsByMethod = metrics.stream()
                .collect(Collectors.groupingBy(
                        ApiRequestMetric::getMethod,
                        LinkedHashMap::new,
                        Collectors.counting()
                ));

        List<String> lines = new ArrayList<>();

        lines.add("SENDFLEX - API PERFORMANCE REPORT");
        lines.add("Generation date : " +
                LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        lines.add("");
        lines.add("PERFORMANCE SUMMARY");
        lines.add("Total requests : " + total);
        lines.add("Successful requests : " + successful);
        lines.add("Failed requests : " + failed);
        lines.add(String.format("Success rate : %.2f %%", successRate));
        lines.add(String.format("Failure rate : %.2f %%", failureRate));
        lines.add(String.format("Average response time : %.2f ms", averageTime));
        lines.add("");
        lines.add("REQUESTS BY METHOD");

        requestsByMethod.forEach((method, count) ->
                lines.add(method + " : " + count));

        lines.add("");
        lines.add("REQUEST DETAILS");
        lines.add("------------------------------------------------------------");

        for (ApiRequestMetric metric : metrics) {
            lines.add("ID : " + metric.getId()
                    + " | Method : " + metric.getMethod());

            lines.add("Endpoint : " + safeText(metric.getEndpoint()));

            lines.add("HTTP Status : " + metric.getStatusCode()
                    + " | Response time : "
                    + metric.getResponseTimeMs() + " ms");

            lines.add("Date : " + metric.getCreatedAt());

            lines.add("------------------------------------------------------------");
        }

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDType1Font font =
                    new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            PDType1Font boldFont =
                    new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDPageContentStream content =
                    new PDPageContentStream(document, page);

            float y = 790;

            for (String line : lines) {
                if (y < 50) {
                    content.close();

                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);

                    content = new PDPageContentStream(document, page);
                    y = 790;
                }

                content.beginText();

                content.setFont(
                        line.equals("SENDFLEX - API PERFORMANCE REPORT")
                                || line.equals("PERFORMANCE SUMMARY")
                                || line.equals("REQUESTS BY METHOD")
                                || line.equals("REQUEST DETAILS")
                                ? boldFont : font,
                        10
                );

                content.newLineAtOffset(50, y);
                content.showText(safeText(line));
                content.endText();

                y -= 16;
            }

            content.close();

            document.save(output);

            return output.toByteArray();
        }
    }

    private String safeText(String value) {
        if (value == null) {
            return "Non disponible";
        }

        return value.replace("\r", " ")
                .replace("\n", " ")
                .replace("\t", " ")
                .replaceAll("[^\\x20-\\x7E]", "?");
    }
}
