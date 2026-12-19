package com.platform.backgroundservice.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiServiceClientTest {

    private static final String ADMIN_TOKEN = "test-admin-token";

    private HttpServer server;
    private ApiServiceClient client;
    private String lastMethod;
    private String lastPath;
    private String lastQuery;
    private String lastToken;
    private String lastAccept;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(
                new InetSocketAddress("localhost", 0), 0);

        server.createContext("/admin/reports/", exchange -> {
            lastMethod = exchange.getRequestMethod();
            lastPath = exchange.getRequestURI().getPath();
            lastQuery = exchange.getRequestURI().getRawQuery();
            lastToken = exchange.getRequestHeaders()
                    .getFirst("X-SendFlex-Admin-Token");
            lastAccept = exchange.getRequestHeaders()
                    .getFirst("Accept");

            byte[] response;

            if (lastPath.endsWith("/custom/data")) {
                exchange.getResponseHeaders()
                        .set("Content-Type", "application/json");

                response = """
                        {
                          "performance": {
                            "totalRequests": 25,
                            "successRate": 96
                          },
                          "security": {},
                          "usage": {}
                        }
                        """.getBytes(StandardCharsets.UTF_8);
            } else {
                response = "TEST-REPORT".getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type",
                        lastAccept != null && lastAccept.contains("pdf")
                                ? "application/pdf"
                                : "text/csv"
                );
            }

            exchange.sendResponseHeaders(200, response.length);

            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });

        server.start();

        String url = "http://localhost:"
                + server.getAddress().getPort();

        client = new ApiServiceClient(url, ADMIN_TOKEN);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void genererRapportPerformanceAvecDates() {
        LocalDate debut = LocalDate.of(2026, 1, 1);
        LocalDate fin = LocalDate.of(2026, 12, 31);

        byte[] result = client.genererRapportPerformance(
                "PDF", debut, fin);

        assertArrayEquals(
                "TEST-REPORT".getBytes(StandardCharsets.UTF_8),
                result);

        assertEquals("POST", lastMethod);
        assertEquals(
                "/admin/reports/performance/generate", lastPath);
        assertTrue(lastQuery.contains("format=PDF"));
        assertTrue(lastQuery.contains("dateDebut=2026-01-01"));
        assertTrue(lastQuery.contains("dateFin=2026-12-31"));
        assertEquals(ADMIN_TOKEN, lastToken);
        assertTrue(lastAccept.contains("application/pdf"));
    }

    @Test
    void genererRapportSecuritySansDates() {
        byte[] result = client.genererRapportSecurity(
                "CSV", null, null);

        assertNotNull(result);
        assertEquals("POST", lastMethod);
        assertEquals(
                "/admin/reports/security/generate", lastPath);
        assertEquals("format=CSV", lastQuery);
        assertEquals(ADMIN_TOKEN, lastToken);
        assertTrue(lastAccept.contains("text/csv"));
    }

    @Test
    void genererRapportUsageAvecDates() {
        LocalDate debut = LocalDate.of(2026, 2, 1);
        LocalDate fin = LocalDate.of(2026, 3, 1);

        byte[] result = client.genererRapportUsage(
                "PDF", debut, fin);

        assertNotNull(result);
        assertEquals("POST", lastMethod);
        assertEquals(
                "/admin/reports/usage/generate", lastPath);
        assertTrue(lastQuery.contains("format=PDF"));
        assertTrue(lastQuery.contains("dateDebut=2026-02-01"));
        assertTrue(lastQuery.contains("dateFin=2026-03-01"));
        assertEquals(ADMIN_TOKEN, lastToken);
    }

    @Test
    void recupererDonneesCustomReportAvecDates() {
        LocalDate debut = LocalDate.of(2026, 1, 1);
        LocalDate fin = LocalDate.of(2026, 12, 31);

        Map<String, Object> result =
                client.recupererDonneesCustomReport(debut, fin);

        assertNotNull(result);
        assertTrue(result.containsKey("performance"));
        assertEquals("GET", lastMethod);
        assertEquals("/admin/reports/custom/data", lastPath);
        assertTrue(lastQuery.contains("dateDebut=2026-01-01"));
        assertTrue(lastQuery.contains("dateFin=2026-12-31"));
        assertEquals(ADMIN_TOKEN, lastToken);
        assertTrue(lastAccept.contains("application/json"));
    }

    @Test
    void recupererDonneesCustomReportSansDates() {
        Map<String, Object> result =
                client.recupererDonneesCustomReport(null, null);

        assertNotNull(result);
        assertEquals("GET", lastMethod);
        assertEquals("/admin/reports/custom/data", lastPath);
        assertNull(lastQuery);
        assertEquals(ADMIN_TOKEN, lastToken);
    }
}