
package com.platform.backgroundservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;

@Component
public class ApiServiceClient {

    private final RestClient restClient;
    private final String adminToken;

    public ApiServiceClient(
            @Value("${api.service.url}") String apiServiceUrl,
            @Value("${sendflex.admin.token}") String adminToken) {

        this.adminToken = adminToken;
        System.out.println("Admin token charge : " + (adminToken != null));
        System.out.println("Longueur admin token : " + (adminToken == null ? 0 : adminToken.length()));

        this.restClient = RestClient.builder()
                .baseUrl(apiServiceUrl)
                .build();
    }

    public byte[] genererRapportPerformance(
            String format,
            LocalDate dateDebut,
            LocalDate dateFin) {

        return genererRapportAdmin(
                "performance", format, dateDebut, dateFin);
    }

    public byte[] genererRapportSecurity(
            String format,
            LocalDate dateDebut,
            LocalDate dateFin) {

        return genererRapportAdmin(
                "security", format, dateDebut, dateFin);
    }

    public byte[] genererRapportUsage(
            String format,
            LocalDate dateDebut,
            LocalDate dateFin) {

        return genererRapportAdmin(
                "usage", format, dateDebut, dateFin);
    }

    private byte[] genererRapportAdmin(
            String type,
            String format,
            LocalDate dateDebut,
            LocalDate dateFin) {

        return restClient.post()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path("/admin/reports/" + type + "/generate")
                            .queryParam("format", format);

                    if (dateDebut != null) {
                        uriBuilder.queryParam("dateDebut", dateDebut);
                    }

                    if (dateFin != null) {
                        uriBuilder.queryParam("dateFin", dateFin);
                    }

                    return uriBuilder.build();
                })
                .header("X-SendFlex-Admin-Token", adminToken)
                .accept(
                        "PDF".equalsIgnoreCase(format)
                                ? MediaType.APPLICATION_PDF
                                : MediaType.parseMediaType("text/csv")
                )
                .retrieve()
                .body(byte[].class);
    }

    public java.util.Map<String, Object> recupererDonneesCustomReport(
            LocalDate dateDebut,
            LocalDate dateFin) {

        return restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/admin/reports/custom/data");

                    if (dateDebut != null) {
                        uriBuilder.queryParam("dateDebut", dateDebut);
                    }

                    if (dateFin != null) {
                        uriBuilder.queryParam("dateFin", dateFin);
                    }

                    return uriBuilder.build();
                })
                .header("X-SendFlex-Admin-Token", adminToken)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<java.util.Map<String, Object>>() {});
    }
}
