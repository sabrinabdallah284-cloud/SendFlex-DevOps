package com.platform.apiservice.service;

import com.platform.apiservice.dto.EvaluationRequest;
import com.platform.apiservice.dto.EvaluationResponse;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpServerErrorException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class BackgroundServiceClientTest {

    private HttpServer server;
    private BackgroundServiceClient client;
    private final AtomicReference<String> receivedBody =
            new AtomicReference<>();
    private final AtomicReference<String> receivedMethod =
            new AtomicReference<>();
    private final AtomicReference<String> receivedPath =
            new AtomicReference<>();

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(
                new InetSocketAddress("localhost", 0), 0);

        server.createContext("/api/evaluations", exchange -> {
            receivedMethod.set(exchange.getRequestMethod());
            receivedPath.set(exchange.getRequestURI().getPath());

            receivedBody.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            ));

            String response = """
                    {
                        "demandeId": 10,
                        "niveauxRequis": 2,
                        "signalee": true,
                        "raisons": "Montant inhabituel",
                        "avisIa": "Demande à vérifier"
                    }
                    """;

            byte[] responseBytes =
                    response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().add(
                    "Content-Type", "application/json");

            exchange.sendResponseHeaders(200, responseBytes.length);
            exchange.getResponseBody().write(responseBytes);
            exchange.close();
        });

        server.createContext("/api/error", exchange -> {
            byte[] responseBytes =
                    "Erreur serveur".getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(500, responseBytes.length);
            exchange.getResponseBody().write(responseBytes);
            exchange.close();
        });

        server.start();

        client = new BackgroundServiceClient(
                "http://localhost:" +
                        server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void evaluerAvecSucces() {
        EvaluationRequest request = new EvaluationRequest(
                10L, 1L, 500000L, 5L, "Achat matériel");

        EvaluationResponse response = client.evaluer(request);

        assertNotNull(response);
        assertEquals(10L, response.demandeId());
        assertEquals(2, response.niveauxRequis());
        assertTrue(response.signalee());
        assertEquals("Montant inhabituel", response.raisons());
        assertEquals("Demande à vérifier", response.avisIa());
    }

    @Test
    void evaluerEnvoieLesBonnesDonnees() {
        EvaluationRequest request = new EvaluationRequest(
                20L, 3L, 750000L, 8L, "Achat ordinateurs");

        client.evaluer(request);

        assertEquals("POST", receivedMethod.get());
        assertEquals("/api/evaluations", receivedPath.get());

        String body = receivedBody.get();

        assertNotNull(body);
        assertTrue(body.contains("\"demandeId\":20"));
        assertTrue(body.contains("\"entrepriseId\":3"));
        assertTrue(body.contains("\"montantMillimes\":750000"));
        assertTrue(body.contains("\"fournisseurId\":8"));
        assertTrue(body.contains("\"titre\":\"Achat ordinateurs\""));
    }

    @Test
    void serveurRetourneUneErreurHttp500() {
        org.springframework.web.client.RestClient errorClient =
                org.springframework.web.client.RestClient.builder()
                        .baseUrl("http://localhost:" +
                                server.getAddress().getPort())
                        .build();

        assertThrows(
                HttpServerErrorException.class,
                () -> errorClient.post()
                        .uri("/api/error")
                        .retrieve()
                        .body(String.class)
        );
    }
}