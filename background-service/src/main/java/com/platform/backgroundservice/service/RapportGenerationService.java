
package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class RapportGenerationService {

    private final EvaluationDemandeRepository repository;

    public RapportGenerationService(EvaluationDemandeRepository repository) {
        this.repository = repository;
    }

    public byte[] genererRapport(String format) throws IOException {
        return genererRapport(format, null, null, null);
    }

    public byte[] genererRapport(
            String format,
            LocalDate dateDebut,
            LocalDate dateFin,
            Long entrepriseId) throws IOException {

        if (format == null || format.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Format obligatoire : PDF ou CSV");
        }

        if (dateDebut != null && dateFin != null && dateDebut.isAfter(dateFin)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de début doit être antérieure à la date de fin.");
        }

        List<EvaluationDemande> evaluations = repository.findAll()
                .stream()
                .filter(e -> entrepriseId == null
                        || entrepriseId.equals(e.getEntrepriseId()))
                .filter(e -> dateDebut == null
                        || (e.getDateCreation() != null
                        && !e.getDateCreation().isBefore(dateDebut.atStartOfDay())))
                .filter(e -> dateFin == null
                        || (e.getDateCreation() != null
                        && e.getDateCreation().isBefore(dateFin.plusDays(1).atStartOfDay())))
                .toList();

        return switch (format.trim().toUpperCase()) {
            case "CSV" -> genererCsv(evaluations);
            case "PDF" -> genererPdf(evaluations);
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Format non supporté. Utilisez PDF ou CSV.");
        };
    }

    private byte[] genererCsv(List<EvaluationDemande> evaluations) {
        StringBuilder csv = new StringBuilder();

        csv.append('\uFEFF');
        csv.append("ID Demande;Entreprise ID;Fournisseur ID;Titre;Montant (TND);")
                .append("Niveaux requis;Signalee;Raisons;Avis IA\n");

        for (EvaluationDemande e : evaluations) {
            csv.append(e.getDemandeId()).append(';')
                    .append(e.getEntrepriseId()).append(';')
                    .append(e.getFournisseurId()).append(';')
                    .append(csvValue(e.getTitre())).append(';')
                    .append(new BigDecimal(e.getMontantMillimes())
                            .divide(BigDecimal.valueOf(1000), 3, RoundingMode.HALF_UP))
                    .append(';')
                    .append(e.getNiveauxRequis()).append(';')
                    .append(e.isSignalee() ? "Oui" : "Non").append(';')
                    .append(csvValue(e.getRaisons())).append(';')
                    .append(csvValue(e.getAvisIa()))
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

    private byte[] genererPdf(List<EvaluationDemande> evaluations) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font boldFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            List<String> lignes = new java.util.ArrayList<>();

            lignes.add("SENDFLEX - RAPPORT DES EVALUATIONS IA");
            lignes.add("Date de generation : " +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            lignes.add("");
            lignes.add("Nombre total d'evaluations : " + evaluations.size());

            long signalees = evaluations.stream()
                    .filter(EvaluationDemande::isSignalee).count();

            long montantTotal = evaluations.stream()
                    .mapToLong(EvaluationDemande::getMontantMillimes).sum();

            lignes.add("Demandes signalees : " + signalees);
            lignes.add("Demandes non signalees : " + (evaluations.size() - signalees));
            lignes.add("Montant total : " +
                    BigDecimal.valueOf(montantTotal)
                            .divide(BigDecimal.valueOf(1000), 3, RoundingMode.HALF_UP)
                    + " TND");
            lignes.add("");
            lignes.add("DETAIL DES EVALUATIONS");
            lignes.add("------------------------------------------------------------");

            for (EvaluationDemande e : evaluations) {
                lignes.add("Demande #" + e.getDemandeId()
                        + " | Entreprise : " + e.getEntrepriseId());

                lignes.add("Titre : " + safeText(e.getTitre()));
                lignes.add("Montant : " +
                        BigDecimal.valueOf(e.getMontantMillimes())
                                .divide(BigDecimal.valueOf(1000), 3, RoundingMode.HALF_UP)
                        + " TND");

                lignes.add("Fournisseur : " + e.getFournisseurId()
                        + " | Niveaux requis : " + e.getNiveauxRequis());

                lignes.add("Signalee : " + (e.isSignalee() ? "Oui" : "Non"));
                lignes.add("Raisons : " + safeText(e.getRaisons()));
                lignes.add("Avis IA : " + safeText(e.getAvisIa()));
                lignes.add("------------------------------------------------------------");
            }

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDPageContentStream content = new PDPageContentStream(document, page);
            float y = 790;

            for (int i = 0; i < lignes.size(); i++) {
                String ligne = lignes.get(i)
                        .replace('\u202F', ' ')
                        .replace('\u00A0', ' ');

                if (y < 50) {
                    content.close();

                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    content = new PDPageContentStream(document, page);
                    y = 790;
                }

                content.beginText();
                content.setFont(i == 0 || ligne.equals("DETAIL DES EVALUATIONS")
                        ? boldFont : font, 10);
                content.newLineAtOffset(50, y);
                content.showText(safeText(ligne));
                content.endText();

                y -= 16;
            }

            content.close();
            document.save(output);
            return output.toByteArray();
        }
    }

    private String safeText(String value) {
        if (value == null || value.isBlank()) {
            return "Non disponible";
        }

        return value.replace("\r", " ")
                .replace("\n", " ")
                .replace("\t", " ")
                .replace('\u2011', '-');
    }
}
