
package com.platform.backgroundservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class GroqService {

    private final String apiKey;
    private final RestClient restClient;

    public GroqService(
            RestClient.Builder builder,
            @Value("${groq.api.key}") String apiKey,
            @Value("${groq.api.url:https://api.groq.com/openai/v1}") String apiUrl
    ) {
        this.apiKey = apiKey;
        this.restClient = builder
                .baseUrl(apiUrl)
                .build();
    }

    public String analyserDemande(
            Long entrepriseId,
            Long montantMillimes,
            Long fournisseurId,
            String titre,
            boolean signalee,
            String raisons
    ) {

        String prompt = """
                Tu es un assistant spécialisé dans l'analyse des demandes d'achat.

                Analyse la demande suivante :

                Entreprise : %d
                Montant : %d millimes
                Fournisseur : %d
                Titre : %s
                Demande signalée : %s
                Raisons : %s

                Donne un avis court et professionnel en français.
                Identifie les informations manquantes et les risques éventuels.
                Ne prends aucune décision d'approbation ou de rejet.
                N'invente pas de règles légales ou de seuils financiers.
                """.formatted(
                entrepriseId,
                montantMillimes,
                fournisseurId,
                titre,
                signalee,
                raisons
        );

        Map<String, Object> message = Map.of(
                "role", "user",
                "content", prompt
        );

        Map<String, Object> body = Map.of(
                "model", "openai/gpt-oss-20b",
                "messages", List.of(message),
                "temperature", 0.3
        );

        Map response = restClient.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        List choices = (List) response.get("choices");
        Map firstChoice = (Map) choices.get(0);
        Map responseMessage = (Map) firstChoice.get("message");

        return (String) responseMessage.get("content");
    }
}
