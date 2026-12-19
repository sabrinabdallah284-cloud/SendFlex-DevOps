package com.platform.backgroundservice.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GroqServiceTest {

    @Test
    void analyserDemandeAvecSucces() throws IOException {

        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();

        HttpServer server = HttpServer.create(
                new InetSocketAddress("localhost", 0), 0
        );

        server.createContext("/chat/completions", exchange -> {

            authorization.set(
                    exchange.getRequestHeaders().getFirst("Authorization")
            );

            requestBody.set(
                    new String(
                            exchange.getRequestBody().readAllBytes(),
                            StandardCharsets.UTF_8
                    )
            );

            String response = """
                    {
                      "choices": [
                        {
                          "message": {
                            "content": "Analyse de test"
                          }
                        }
                      ]
                    }
                    """;

            byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, responseBytes.length);
            exchange.getResponseBody().write(responseBytes);
            exchange.close();
        });

        server.start();

        try {
            String apiUrl = "http://localhost:" +
                    server.getAddress().getPort();

            GroqService groqService = new GroqService(
                    RestClient.builder(),
                    "test-key",
                    apiUrl
            );

            String resultat = groqService.analyserDemande(
                    1L,
                    500000L,
                    10L,
                    "Achat de mobilier",
                    true,
                    "Montant inhabituel"
            );

            assertEquals("Analyse de test", resultat);
            assertEquals("Bearer test-key", authorization.get());

            assertTrue(requestBody.get().contains("openai/gpt-oss-20b"));
            assertTrue(requestBody.get().contains("500000"));
            assertTrue(requestBody.get().contains("Achat de mobilier"));
            assertTrue(requestBody.get().contains("Montant inhabituel"));
            assertTrue(requestBody.get().contains("true"));

        } finally {
            server.stop(0);
        }
    }
}