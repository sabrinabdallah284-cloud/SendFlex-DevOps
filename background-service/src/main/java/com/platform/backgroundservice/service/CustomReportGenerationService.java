
package com.platform.backgroundservice.service;

import com.platform.backgroundservice.dto.CustomReportRequest;
import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.entity.RapportGenere;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CustomReportGenerationService {

    private final ApiServiceClient apiServiceClient;
    private final EvaluationDemandeRepository evaluationRepository;
    private final RapportGenereService rapportGenereService;
    private final CustomReportPdfService customReportPdfService;

    public CustomReportGenerationService(
            ApiServiceClient apiServiceClient,
            EvaluationDemandeRepository evaluationRepository,
            RapportGenereService rapportGenereService,
            CustomReportPdfService customReportPdfService) {

        this.apiServiceClient = apiServiceClient;
        this.evaluationRepository = evaluationRepository;
        this.rapportGenereService = rapportGenereService;
        this.customReportPdfService = customReportPdfService;
    }

    public RapportGenere generer(CustomReportRequest request) throws IOException {

        if (request == null) {
            throw badRequest("Les informations du rapport sont obligatoires.");
        }

        String nom = request.name() == null ? "" : request.name().trim();
        String type = normaliser(request.type());
        String format = normaliser(request.format());
        String chartType = normaliser(request.chartType());

        if (nom.isBlank()) {
            throw badRequest("Le nom du rapport est obligatoire.");
        }

        if (!List.of("PERFORMANCE", "SECURITY", "USAGE", "AI").contains(type)) {
            throw badRequest("Type de rapport non supporte.");
        }

        if (!List.of("PDF", "CSV").contains(format)) {
            throw badRequest("Format non supporte. Utilisez PDF ou CSV.");
        }

        if (!List.of("LINE", "BAR", "DONUT", "NONE").contains(chartType)) {
            throw badRequest("Type de graphique non supporte.");
        }

        if (request.dateDebut() != null && request.dateFin() != null
                && request.dateDebut().isAfter(request.dateFin())) {
            throw badRequest("La date de debut doit preceder la date de fin.");
        }

        if (request.metrics() == null || request.metrics().isEmpty()) {
            throw badRequest("Selectionnez au moins un indicateur.");
        }

        Map<String, Object> source = type.equals("AI")
                ? construireDonneesAi(request)
                : apiServiceClient.recupererDonneesCustomReport(
                request.dateDebut(), request.dateFin());

        Map<String, Object> resume = obtenirMap(
                source.get(type.equals("AI") ? "ai" : type.toLowerCase()));

        Map<String, String> indicateurs = construireIndicateurs(
                type, request.metrics(), resume);

        List<Map<String, Object>> details = obtenirListeMap(
                source.get(type.equals("AI") ? "aiDetails"
                        : type.equals("PERFORMANCE") ? "performanceDetails"
                        : type.equals("SECURITY") ? "securityDetails"
                        : "usageDetails"));

        byte[] contenu;

        if (format.equals("PDF")) {
            contenu = customReportPdfService.generer(
                    nom,
                    type,
                    chartType,
                    indicateurs,
                    resume,
                    details,
                    request.includeTable(),
                    request.dateDebut(),
                    request.dateFin()
            );
        } else {
            contenu = genererCsv(
                    nom,
                    type,
                    chartType,
                    indicateurs,
                    details,
                    request.includeTable(),
                    request.dateDebut(),
                    request.dateFin()
            );
        }

        return rapportGenereService.enregistrerRapport(
                type,
                nom,
                format,
                request.dateDebut(),
                request.dateFin(),
                request.entrepriseId(),
                contenu
        );
    }

    private Map<String, Object> construireDonneesAi(CustomReportRequest request) {

        LocalDateTime debut = request.dateDebut() == null
                ? null : request.dateDebut().atStartOfDay();

        LocalDateTime fin = request.dateFin() == null
                ? null : request.dateFin().plusDays(1).atStartOfDay();

        List<EvaluationDemande> evaluations = evaluationRepository.findAll().stream()
                .filter(e -> request.entrepriseId() == null
                        || request.entrepriseId().equals(e.getEntrepriseId()))
                .filter(e -> debut == null || (e.getDateCreation() != null
                        && !e.getDateCreation().isBefore(debut)))
                .filter(e -> fin == null || (e.getDateCreation() != null
                        && e.getDateCreation().isBefore(fin)))
                .toList();

        long signalees = evaluations.stream()
                .filter(EvaluationDemande::isSignalee)
                .count();

        long nonSignalees = evaluations.size() - signalees;

        Map<String, Long> niveaux = new TreeMap<>();

        evaluations.forEach(e -> niveaux.merge(
                "Niveau " + e.getNiveauxRequis(),
                1L,
                Long::sum
        ));

        Map<String, Object> resume = new LinkedHashMap<>();
        resume.put("totalEvaluations", evaluations.size());
        resume.put("signalees", signalees);
        resume.put("nonSignalees", nonSignalees);
        resume.put("repartitionNiveaux", niveaux);

        List<Map<String, Object>> details = new ArrayList<>();

        for (EvaluationDemande e : evaluations) {

            Map<String, Object> ligne = new LinkedHashMap<>();

            ligne.put("demandeId", e.getDemandeId());
            ligne.put("entrepriseId", e.getEntrepriseId());
            ligne.put("fournisseurId", e.getFournisseurId());
            ligne.put("titre", e.getTitre());
            ligne.put("montantMillimes", e.getMontantMillimes());
            ligne.put("niveauxRequis", e.getNiveauxRequis());
            ligne.put("signalee", e.isSignalee() ? "Oui" : "Non");
            ligne.put("raisons", e.getRaisons());
            ligne.put("avisIa", e.getAvisIa());
            ligne.put("date", e.getDateCreation());

            details.add(ligne);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ai", resume);
        result.put("aiDetails", details);

        return result;
    }

    private Map<String, String> construireIndicateurs(
            String type,
            List<String> selection,
            Map<String, Object> resume) {

        Map<String, String> result = new LinkedHashMap<>();

        for (String metric : selection) {

            if (metric == null || metric.isBlank()) {
                continue;
            }

            String valeur = switch (type) {

                case "PERFORMANCE" -> switch (metric) {

                    case "Total requests" ->
                            valeur(resume, "totalRequests");

                    case "Success & failure rate" ->
                            "Succes : " + valeur(resume, "successRate") + "%"
                                    + " | Echecs : " + valeur(resume, "failureRate") + "%";

                    case "Response time" ->
                            valeur(resume, "averageResponseTimeMs") + " ms";

                    case "Performance trends" ->
                            valeur(resume, "requestsByMethod");

                    default -> "Indicateur non disponible";
                };

                case "SECURITY" -> switch (metric) {

                    case "Detected anomalies", "Suspicious requests" ->
                            valeur(resume, "flaggedRequests");

                    case "Security events" ->
                            valeur(resume, "totalActivities");

                    case "Risk distribution" ->
                            "Cles revoquees : " + valeur(resume, "revokedApiKeys")
                                    + " | Cles expirees : " + valeur(resume, "expiredApiKeys")
                                    + " | Demandes signalees : " + valeur(resume, "flaggedRequests");

                    default -> "Indicateur non disponible";
                };

                case "USAGE" -> switch (metric) {

                    case "Usage per application",
                         "Requests per application",
                         "Most active apps" ->

                            "Requetes par application : "
                                    + valeur(resume, "requestsByApplication")
                                    + " | Montants par application : "
                                    + valeur(resume, "amountByApplication");

                    case "Usage trends" ->
                            "Total demandes : " + valeur(resume, "totalRequests")
                                    + " | Activites : " + valeur(resume, "totalActivities");

                    default -> "Indicateur non disponible";
                };

                case "AI" -> switch (metric) {

                    case "Total evaluations" ->
                            valeur(resume, "totalEvaluations");

                    case "Evaluation outcomes", "Results distribution" ->
                            "Signalees : " + valeur(resume, "signalees")
                                    + " | Non signalees : " + valeur(resume, "nonSignalees");

                    case "Risk classification" ->
                            valeur(resume, "repartitionNiveaux");

                    default -> "Indicateur non disponible";
                };

                default -> "Indicateur non disponible";
            };

            result.put(metric, valeur);
        }

        if (result.isEmpty()) {
            throw badRequest("Aucun indicateur valide n'a ete selectionne.");
        }

        return result;
    }

    private String valeur(Map<String, Object> map, String cle) {

        Object value = map.get(cle);

        return value == null
                ? "Non disponible"
                : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> obtenirMap(Object value) {

        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }

        return Collections.emptyMap();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> obtenirListeMap(Object value) {

        if (value instanceof List<?> list) {
            return (List<Map<String, Object>>) list;
        }

        return Collections.emptyList();
    }

    private byte[] genererCsv(
            String nom,
            String type,
            String chartType,
            Map<String, String> indicateurs,
            List<Map<String, Object>> details,
            boolean includeTable,
            LocalDate debut,
            LocalDate fin) {

        StringBuilder csv = new StringBuilder("\uFEFF");

        csv.append("Rapport;").append(csvValue(nom)).append('\n');
        csv.append("Type;").append(type).append('\n');
        csv.append("Graphique;").append(chartType).append('\n');
        csv.append("Date debut;").append(debut == null ? "" : debut).append('\n');
        csv.append("Date fin;").append(fin == null ? "" : fin).append('\n');
        csv.append('\n').append("Indicateur;Valeur\n");

        indicateurs.forEach((key, value) ->
                csv.append(csvValue(key)).append(';')
                        .append(csvValue(value)).append('\n'));

        if (includeTable && !details.isEmpty()) {

            csv.append('\n').append("DETAIL DES DONNEES\n");

            LinkedHashSet<String> colonnes = new LinkedHashSet<>();

            details.forEach(row -> colonnes.addAll(row.keySet()));

            csv.append(String.join(";", colonnes.stream()
                    .map(this::csvValue).toList())).append('\n');

            for (Map<String, Object> row : details) {

                csv.append(String.join(";", colonnes.stream()
                        .map(key -> csvValue(row.get(key) == null
                                ? "" : String.valueOf(row.get(key))))
                        .toList())).append('\n');
            }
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

    private String normaliser(String value) {

        return value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);
    }

    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
