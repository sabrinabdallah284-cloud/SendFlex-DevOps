
package com.platform.apiservice.service;

import com.platform.apiservice.model.*;
import com.platform.apiservice.repository.*;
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
import java.util.ArrayList;
import java.util.List;

@Service
public class AdminReportsGenerationService {

    private final ApplicationRepository applicationRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final ActivityHistoryRepository activityHistoryRepository;

    public AdminReportsGenerationService(
            ApplicationRepository applicationRepository,
            ApiKeyRepository apiKeyRepository,
            ServiceRequestRepository serviceRequestRepository,
            ActivityHistoryRepository activityHistoryRepository) {

        this.applicationRepository = applicationRepository;
        this.apiKeyRepository = apiKeyRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.activityHistoryRepository = activityHistoryRepository;
    }

    public byte[] genererRapport(
            String type,
            String format,
            LocalDate dateDebut,
            LocalDate dateFin) throws IOException {

        if (type == null || format == null
                || (!type.equalsIgnoreCase("SECURITY")
                && !type.equalsIgnoreCase("USAGE"))
                || (!format.equalsIgnoreCase("PDF")
                && !format.equalsIgnoreCase("CSV"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Type SECURITY ou USAGE et format PDF ou CSV obligatoires.");
        }

        if (dateDebut != null && dateFin != null
                && dateDebut.isAfter(dateFin)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de debut doit etre anterieure a la date de fin.");
        }

        List<String[]> lignes = type.equalsIgnoreCase("SECURITY")
                ? genererDonneesSecurity(dateDebut, dateFin)
                : genererDonneesUsage(dateDebut, dateFin);

        String titre = "SECURITY".equalsIgnoreCase(type)
                ? "SENDFLEX - SECURITY REPORT"
                : "SENDFLEX - USAGE REPORT";

        return format.equalsIgnoreCase("CSV")
                ? genererCsv(titre, lignes)
                : genererPdf(titre, lignes);
    }

    private List<String[]> genererDonneesSecurity(
            LocalDate debut, LocalDate fin) {

        LocalDateTime maintenant = LocalDateTime.now();

        List<ApiKey> cles = apiKeyRepository.findAll().stream()
                .filter(k -> dansPeriode(k.getCreatedAt(), debut, fin))
                .toList();

        List<ServiceRequest> demandes = serviceRequestRepository.findAll()
                .stream()
                .filter(r -> dansPeriode(r.getCreatedAt(), debut, fin))
                .toList();

        List<ActivityHistory> activites =
                activityHistoryRepository.findAll().stream()
                        .filter(a -> dansPeriode(a.getCreatedAt(), debut, fin))
                        .toList();

        long clesRevoquees = cles.stream()
                .filter(k -> "REVOQUEE".equalsIgnoreCase(k.getStatut()))
                .count();

        long clesExpirees = cles.stream()
                .filter(k -> k.getExpiresAt() != null
                        && k.getExpiresAt().isBefore(maintenant))
                .count();

        long demandesSignalees = demandes.stream()
                .filter(ServiceRequest::isSignalee)
                .count();

        List<String[]> lignes = new ArrayList<>();

        lignes.add(new String[]{"Indicateur", "Valeur"});
        lignes.add(new String[]{"Total des cles API", String.valueOf(cles.size())});
        lignes.add(new String[]{"Cles revoquees", String.valueOf(clesRevoquees)});
        lignes.add(new String[]{"Cles expirees", String.valueOf(clesExpirees)});
        lignes.add(new String[]{"Demandes signalees", String.valueOf(demandesSignalees)});
        lignes.add(new String[]{"Total des activites", String.valueOf(activites.size())});
        lignes.add(new String[]{"", ""});
        lignes.add(new String[]{"DETAIL DES ACTIVITES", ""});

        for (ActivityHistory a : activites) {
            lignes.add(new String[]{
                    "Activite #" + a.getId(),
                    a.getAction() + " | " + a.getStatut()
                            + " | " + a.getDescription()
                            + " | " + a.getCreatedAt()
            });
        }

        lignes.add(new String[]{"", ""});
        lignes.add(new String[]{"DEMANDES SIGNALEES", ""});

        for (ServiceRequest r : demandes) {
            if (r.isSignalee()) {
                lignes.add(new String[]{
                        "Demande #" + r.getId(),
                        r.getTitre() + " | Montant : "
                                + r.getMontantMillimes()
                                + " millimes | " + r.getCreatedAt()
                                + " | Raisons : " + valeur(r.getRaisons())
                });
            }
        }

        lignes.add(new String[]{"", ""});
        lignes.add(new String[]{"CLES API REVOQUEES OU EXPIREES", ""});

        for (ApiKey k : cles) {
            boolean revoquee = "REVOQUEE".equalsIgnoreCase(k.getStatut());
            boolean expiree = k.getExpiresAt() != null
                    && k.getExpiresAt().isBefore(maintenant);

            if (revoquee || expiree) {
                lignes.add(new String[]{
                        "Cle #" + k.getId(),
                        "Prefixe : " + k.getPrefix()
                                + " | Statut : " + k.getStatut()
                                + " | Expiration : " + k.getExpiresAt()
                });
            }
        }

        return lignes;
    }

    private List<String[]> genererDonneesUsage(
            LocalDate debut, LocalDate fin) {

        List<Application> applications = applicationRepository.findAll();

        List<ApiKey> cles = apiKeyRepository.findAll().stream()
                .filter(k -> dansPeriode(k.getCreatedAt(), debut, fin))
                .toList();

        List<ServiceRequest> demandes = serviceRequestRepository.findAll()
                .stream()
                .filter(r -> dansPeriode(r.getCreatedAt(), debut, fin))
                .toList();

        List<ActivityHistory> activites =
                activityHistoryRepository.findAll().stream()
                        .filter(a -> dansPeriode(a.getCreatedAt(), debut, fin))
                        .toList();

        long montantTotal = demandes.stream()
                .mapToLong(ServiceRequest::getMontantMillimes)
                .sum();

        List<String[]> lignes = new ArrayList<>();

        lignes.add(new String[]{"Indicateur", "Valeur"});
        lignes.add(new String[]{"Total des applications", String.valueOf(applications.size())});
        lignes.add(new String[]{"Applications actives",
                String.valueOf(applications.stream()
                        .filter(a -> "ACTIVE".equalsIgnoreCase(a.getStatut()))
                        .count())});
        lignes.add(new String[]{"Applications inactives",
                String.valueOf(applications.stream()
                        .filter(a -> "INACTIVE".equalsIgnoreCase(a.getStatut()))
                        .count())});
        lignes.add(new String[]{"Cles API creees dans la periode", String.valueOf(cles.size())});
        lignes.add(new String[]{"Demandes dans la periode", String.valueOf(demandes.size())});
        lignes.add(new String[]{"Activites dans la periode", String.valueOf(activites.size())});
        lignes.add(new String[]{"Montant total (millimes)", String.valueOf(montantTotal)});
        lignes.add(new String[]{"", ""});
        lignes.add(new String[]{"DEMANDES PAR STATUT", ""});

        for (StatutDemande statut : StatutDemande.values()) {
            long nombre = demandes.stream()
                    .filter(r -> r.getStatut() == statut)
                    .count();

            lignes.add(new String[]{statut.name(), String.valueOf(nombre)});
        }

        lignes.add(new String[]{"", ""});
        lignes.add(new String[]{"DETAIL DES DEMANDES", ""});

        for (ServiceRequest r : demandes) {
            lignes.add(new String[]{
                    "Demande #" + r.getId(),
                    r.getTitre() + " | " + r.getStatut()
                            + " | " + r.getMontantMillimes()
                            + " millimes | " + r.getCreatedAt()
            });
        }

        return lignes;
    }

    private boolean dansPeriode(
            LocalDateTime date, LocalDate debut, LocalDate fin) {

        if (date == null) {
            return false;
        }

        return (debut == null || !date.isBefore(debut.atStartOfDay()))
                && (fin == null || date.isBefore(fin.plusDays(1).atStartOfDay()));
    }

    private String valeur(String texte) {
        return texte == null || texte.isBlank()
                ? "Non disponible" : texte;
    }

    private byte[] genererCsv(String titre, List<String[]> lignes) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append(csvValue(titre)).append("\n");
        csv.append("Element;Details\n");

        for (String[] ligne : lignes) {
            csv.append(csvValue(ligne[0])).append(';')
                    .append(csvValue(ligne[1])).append('\n');
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvValue(String valeur) {
        if (valeur == null) {
            return "\"\"";
        }

        return "\"" + valeur.replace("\"", "\"\"")
                .replace("\r", " ")
                .replace("\n", " ") + "\"";
    }

    private byte[] genererPdf(
            String titre, List<String[]> lignes) throws IOException {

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

            List<String> textes = new ArrayList<>();
            textes.add(titre);
            textes.add("Date de generation : " + LocalDateTime.now());
            textes.add("");

            for (String[] ligne : lignes) {
                textes.add(ligne[1] == null || ligne[1].isBlank()
                        ? ligne[0]
                        : ligne[0] + " : " + ligne[1]);
            }

            for (String texte : textes) {
                if (y < 50) {
                    content.close();
                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    content = new PDPageContentStream(document, page);
                    y = 790;
                }

                content.beginText();
                content.setFont(
                        texte.equals(titre)
                                || texte.startsWith("DETAIL")
                                || texte.startsWith("DEMANDES")
                                || texte.startsWith("CLES")
                                ? boldFont : font,
                        9
                );
                content.newLineAtOffset(45, y);
                content.showText(texte.replaceAll("[^\\x20-\\x7E]", "?"));
                content.endText();
                y -= 15;
            }

            content.close();
            document.save(output);
            return output.toByteArray();
        }
    }
}
