
package com.platform.backgroundservice.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class CustomReportPdfService {

    private static final Color DARK_GREEN = new Color(23, 76, 55);
    private static final Color GREEN = new Color(39, 143, 94);
    private static final Color LIGHT_GREEN = new Color(232, 243, 236);
    private static final Color TEXT = new Color(45, 55, 50);
    private static final Color MUTED = new Color(115, 125, 118);
    private static final Color LIGHT_GREY = new Color(242, 245, 243);
    private static final Color WHITE = Color.WHITE;

    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float MARGIN = 48;
    private static final float CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN;

    private PDDocument document;
    private PDType0Font regular;
    private PDType0Font bold;
    private PDPageContentStream content;
    private float y;
    private int pageNumber;

    public byte[] generer(
            String nom,
            String type,
            String chartType,
            Map<String, String> indicateurs,
            Map<String, Object> resume,
            List<Map<String, Object>> details,
            boolean includeTable,
            LocalDate debut,
            LocalDate fin) throws IOException {

        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            this.document = doc;

            try (InputStream regularStream =
                         getClass().getResourceAsStream("/fonts/Arial-Regular.ttf");
                 InputStream boldStream =
                         getClass().getResourceAsStream("/fonts/Arial-Bold.ttf")) {

                if (regularStream == null || boldStream == null) {
                    throw new IOException(
                            "Les polices Arial sont introuvables dans resources/fonts.");
                }

                regular = PDType0Font.load(document, regularStream);
                bold = PDType0Font.load(document, boldStream);
            }

            pageNumber = 0;
            nouvellePage();

            dessinerCouverture(nom, type, debut, fin);
            nouvellePage();

            dessinerTitreSection(
                    "Synthese executive",
                    "Les indicateurs cles de votre rapport");

            dessinerKpis(type, resume);
            dessinerIndicateurs(indicateurs);

            if (!"NONE".equalsIgnoreCase(chartType)) {
                dessinerGraphique(type, chartType, resume, details);
            }

            if (includeTable && details != null && !details.isEmpty()) {
                nouvellePage();
                dessinerTableau(type, details);
            }

            content.close();
            content = null;

            ajouterPiedsDePage();

            document.save(output);
            return output.toByteArray();
        }
    }

    private void nouvellePage() throws IOException {
        if (content != null) {
            content.close();
        }

        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);

        content = new PDPageContentStream(document, page);
        pageNumber++;
        y = PAGE_HEIGHT - MARGIN;
    }

    private void dessinerCouverture(
            String nom, String type, LocalDate debut, LocalDate fin)
            throws IOException {

        content.setNonStrokingColor(DARK_GREEN);
        content.addRect(0, PAGE_HEIGHT - 270, PAGE_WIDTH, 270);
        content.fill();

        texte("SENDFLEX", MARGIN, PAGE_HEIGHT - 75, 15, WHITE, bold);
        texte("BUSINESS INTELLIGENCE", MARGIN, PAGE_HEIGHT - 100,
                9, new Color(190, 220, 200), regular);

        texte("RAPPORT", MARGIN, PAGE_HEIGHT - 175, 29, WHITE, bold);
        texte("PERSONNALISE", MARGIN, PAGE_HEIGHT - 213, 29, WHITE, bold);

        texte(nettoyer(nom), MARGIN, PAGE_HEIGHT - 330,
                19, DARK_GREEN, bold);

        texte("TYPE DE RAPPORT", MARGIN, PAGE_HEIGHT - 390,
                8, MUTED, bold);
        texte(type, MARGIN, PAGE_HEIGHT - 412, 12, TEXT, bold);

        texte("PERIODE ANALYSEE", MARGIN, PAGE_HEIGHT - 465,
                8, MUTED, bold);
        texte(formaterPeriode(debut, fin), MARGIN,
                PAGE_HEIGHT - 487, 11, TEXT, regular);

        texte("DATE DE GENERATION", MARGIN, PAGE_HEIGHT - 540,
                8, MUTED, bold);
        texte(LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                MARGIN, PAGE_HEIGHT - 562, 11, TEXT, regular);

        content.setStrokingColor(LIGHT_GREEN);
        content.moveTo(MARGIN, 105);
        content.lineTo(PAGE_WIDTH - MARGIN, 105);
        content.stroke();

        texte("DOCUMENT CONFIDENTIEL", MARGIN, 82, 8, MUTED, bold);
        texte("SendFlex | Analyse et pilotage", MARGIN, 62,
                8, MUTED, regular);
    }

    private void dessinerTitreSection(String titre, String sousTitre)
            throws IOException {

        rectangle(MARGIN, y - 35, 4, 35);
        texte(titre, MARGIN + 14, y - 22, 19, DARK_GREEN, bold);

        y -= 48;

        texte(sousTitre, MARGIN, y, 9, MUTED, regular);
        y -= 30;
    }

    private void dessinerKpis(
            String type, Map<String, Object> resume) throws IOException {

        List<String[]> kpis = new ArrayList<>();

        switch (type.toUpperCase(Locale.ROOT)) {
            case "PERFORMANCE" -> {
                kpis.add(new String[]{"Requetes",
                        valeur(resume, "totalRequests")});
                kpis.add(new String[]{"Succes",
                        valeur(resume, "successRate") + "%"});
                kpis.add(new String[]{"Echecs",
                        valeur(resume, "failedRequests")});
                kpis.add(new String[]{"Temps moyen",
                        valeur(resume, "averageResponseTimeMs") + " ms"});
            }
            case "SECURITY" -> {
                kpis.add(new String[]{"Cles API",
                        valeur(resume, "totalApiKeys")});
                kpis.add(new String[]{"Cles revoquees",
                        valeur(resume, "revokedApiKeys")});
                kpis.add(new String[]{"Cles expirees",
                        valeur(resume, "expiredApiKeys")});
                kpis.add(new String[]{"Alertes",
                        valeur(resume, "flaggedRequests")});
            }
            case "USAGE" -> {
                kpis.add(new String[]{"Applications",
                        valeur(resume, "totalApplications")});
                kpis.add(new String[]{"Applications actives",
                        valeur(resume, "activeApplications")});
                kpis.add(new String[]{"Requetes",
                        valeur(resume, "totalRequests")});
                kpis.add(new String[]{"Montant total",
                        montant(resume.get("totalAmountMillimes"))});
            }
            case "AI" -> {
                kpis.add(new String[]{"Evaluations",
                        valeur(resume, "totalEvaluations")});
                kpis.add(new String[]{"Signalees",
                        valeur(resume, "signalees")});
                kpis.add(new String[]{"Non signalees",
                        valeur(resume, "nonSignalees")});
                kpis.add(new String[]{"Niveaux",
                        String.valueOf(obtenirMap(
                                resume.get("repartitionNiveaux")).size())});
            }
            default -> {
            }
        }

        float gap = 10;
        float cardWidth = (CONTENT_WIDTH - gap * 3) / 4;
        float cardHeight = 67;

        for (int i = 0; i < kpis.size(); i++) {
            float x = MARGIN + i * (cardWidth + gap);
            float cardY = y - cardHeight;

            content.setNonStrokingColor(LIGHT_GREY);
            content.addRect(x, cardY, cardWidth, cardHeight);
            content.fill();

            texte(kpis.get(i)[0], x + 9, cardY + 46,
                    7, MUTED, regular);
            texte(kpis.get(i)[1], x + 9, cardY + 20,
                    11, DARK_GREEN, bold);
        }

        y -= cardHeight + 25;
    }

    private void dessinerIndicateurs(
            Map<String, String> indicateurs) throws IOException {

        texte("INDICATEURS SELECTIONNES", MARGIN, y,
                10, DARK_GREEN, bold);
        y -= 20;

        if (indicateurs == null || indicateurs.isEmpty()) {
            texte("Aucun indicateur supplementaire selectionne.",
                    MARGIN, y, 8, MUTED, regular);
            y -= 25;
            return;
        }

        int affiches = 0;

        for (Map.Entry<String, String> entry : indicateurs.entrySet()) {

            String cle = nettoyerInformationMetier(entry.getKey());
            String valeur = nettoyerInformationMetier(entry.getValue());

            if (cle == null || valeur == null) {
                continue;
            }

            verifierEspace(45);

            content.setNonStrokingColor(LIGHT_GREEN);
            content.addRect(MARGIN, y - 28, CONTENT_WIDTH, 34);
            content.fill();

            texte(limiter(cle, 100), MARGIN + 10,
                    y - 8, 8, DARK_GREEN, bold);

            texte(limiter(valeur, 100),
                    MARGIN + 10, y - 21, 8, TEXT, regular);

            y -= 43;
            affiches++;
        }

        if (affiches == 0) {
            texte("Aucun indicateur metier supplementaire disponible.",
                    MARGIN, y, 8, MUTED, regular);
            y -= 25;
        }

        y -= 10;
    }

    private void dessinerGraphique(
            String type,
            String chartType,
            Map<String, Object> resume,
            List<Map<String, Object>> details) throws IOException {

        verifierEspace(230);

        texte("ANALYSE VISUELLE", MARGIN, y, 10, DARK_GREEN, bold);
        y -= 28;

        if ("LINE".equalsIgnoreCase(chartType)) {
            dessinerCourbe(type, details);
            return;
        }

        Map<String, Double> donnees =
                donneesGraphique(type, chartType, resume);

        if (donnees.isEmpty()) {
            texte("Donnees insuffisantes pour ce graphique.",
                    MARGIN, y, 9, MUTED, regular);
            y -= 25;
            return;
        }

        if ("DONUT".equalsIgnoreCase(chartType)) {
            dessinerDonut(donnees);
        } else if ("BAR".equalsIgnoreCase(chartType)) {
            dessinerBarres(donnees);
        }

        y -= 20;
    }

    private Map<String, Double> donneesGraphique(
            String type,
            String chartType,
            Map<String, Object> resume) {

        Map<String, Double> data = new LinkedHashMap<>();

        if ("PERFORMANCE".equalsIgnoreCase(type)) {

            ajouterNombre(data, "Requetes reussies",
                    resume.get("successfulRequests"));

            ajouterNombre(data, "Requetes echouees",
                    resume.get("failedRequests"));

        } else if ("SECURITY".equalsIgnoreCase(type)) {

            ajouterNombre(data, "Cles revoquees",
                    resume.get("revokedApiKeys"));

            ajouterNombre(data, "Cles expirees",
                    resume.get("expiredApiKeys"));

            ajouterNombre(data, "Demandes signalees",
                    resume.get("flaggedRequests"));

        } else if ("USAGE".equalsIgnoreCase(type)) {

            if ("DONUT".equalsIgnoreCase(chartType)) {

                ajouterNombre(data, "Applications actives",
                        resume.get("activeApplications"));

                ajouterNombre(data, "Applications inactives",
                        resume.get("inactiveApplications"));

            } else {

                ajouterMapNumerique(data,
                        resume.get("requestsByApplication"));
            }

        } else if ("AI".equalsIgnoreCase(type)) {

            if ("DONUT".equalsIgnoreCase(chartType)) {

                ajouterNombre(data, "Demandes signalees",
                        resume.get("signalees"));

                ajouterNombre(data, "Demandes non signalees",
                        resume.get("nonSignalees"));

            } else {

                ajouterMapNumerique(data,
                        resume.get("repartitionNiveaux"));
            }
        }

        data.entrySet().removeIf(e ->
                e.getValue() == null || e.getValue() <= 0);

        return data;
    }

    private void dessinerBarres(Map<String, Double> donnees)
            throws IOException {

        double max = donnees.values().stream()
                .mapToDouble(Double::doubleValue)
                .max().orElse(1);

        float barX = MARGIN + 155;
        float barWidth = CONTENT_WIDTH - 180;
        int count = 0;

        for (Map.Entry<String, Double> entry : donnees.entrySet()) {
            verifierEspace(30);

            float barY = y - 13;
            float width = (float)
                    (barWidth * entry.getValue() / max);

            texte(limiter(nettoyer(entry.getKey()), 24),
                    MARGIN, y - 9, 8, TEXT, regular);

            content.setNonStrokingColor(LIGHT_GREEN);
            content.addRect(barX, barY, barWidth, 12);
            content.fill();

            content.setNonStrokingColor(GREEN);
            content.addRect(barX, barY, Math.max(2, width), 12);
            content.fill();

            texte(String.valueOf(entry.getValue().longValue()),
                    Math.min(barX + width + 5,
                            PAGE_WIDTH - MARGIN - 25),
                    y - 9, 8, DARK_GREEN, bold);

            y -= 28;

            count++;
            if (count >= 8) {
                break;
            }
        }
    }

    private void dessinerDonut(Map<String, Double> donnees)
            throws IOException {

        double total = donnees.values().stream()
                .mapToDouble(Double::doubleValue)
                .sum();

        if (total <= 0) {
            return;
        }

        float centerX = MARGIN + 105;
        float centerY = y - 85;
        float outerRadius = 65;
        float innerRadius = 34;

        Color[] couleurs = {
                DARK_GREEN,
                GREEN,
                new Color(111, 170, 137),
                new Color(177, 207, 185)
        };

        double angle = 90;
        int index = 0;

        for (Map.Entry<String, Double> entry : donnees.entrySet()) {
            double sweep = entry.getValue() / total * 360.0;

            dessinerSecteur(
                    centerX,
                    centerY,
                    outerRadius,
                    innerRadius,
                    angle,
                    angle + sweep,
                    couleurs[index % couleurs.length]);

            angle += sweep;
            index++;
        }

        content.setNonStrokingColor(WHITE);
        dessinerDisque(centerX, centerY, innerRadius);

        texte(String.valueOf((long) total),
                centerX - 14, centerY - 3,
                11, DARK_GREEN, bold);

        float legendX = MARGIN + 205;
        float legendY = centerY + 35;
        index = 0;

        for (Map.Entry<String, Double> entry : donnees.entrySet()) {
            Color couleur = couleurs[index % couleurs.length];

            content.setNonStrokingColor(couleur);
            content.addRect(legendX, legendY - 3, 9, 9);
            content.fill();

            double percentage = entry.getValue() * 100.0 / total;

            texte(limiter(nettoyer(entry.getKey()), 24),
                    legendX + 16, legendY,
                    8, TEXT, regular);

            texte(String.format(Locale.US, "%.1f%%", percentage),
                    legendX + 130, legendY,
                    8, DARK_GREEN, bold);

            legendY -= 23;
            index++;
        }

        y -= 175;
    }

    private void dessinerSecteur(
            float cx,
            float cy,
            float outerRadius,
            float innerRadius,
            double startAngle,
            double endAngle,
            Color couleur) throws IOException {

        int steps = Math.max(2,
                (int) Math.ceil((endAngle - startAngle) / 5));

        content.setNonStrokingColor(couleur);

        double first = Math.toRadians(startAngle);

        content.moveTo(
                cx + (float) (outerRadius * Math.cos(first)),
                cy + (float) (outerRadius * Math.sin(first)));

        for (int i = 1; i <= steps; i++) {
            double angle = Math.toRadians(
                    startAngle + (endAngle - startAngle) * i / steps);

            content.lineTo(
                    cx + (float) (outerRadius * Math.cos(angle)),
                    cy + (float) (outerRadius * Math.sin(angle)));
        }

        double last = Math.toRadians(endAngle);

        content.lineTo(
                cx + (float) (innerRadius * Math.cos(last)),
                cy + (float) (innerRadius * Math.sin(last)));

        for (int i = steps - 1; i >= 0; i--) {
            double angle = Math.toRadians(
                    startAngle + (endAngle - startAngle) * i / steps);

            content.lineTo(
                    cx + (float) (innerRadius * Math.cos(angle)),
                    cy + (float) (innerRadius * Math.sin(angle)));
        }

        content.closePath();
        content.fill();
    }

    private void dessinerDisque(float cx, float cy, float radius)
            throws IOException {

        float k = radius * 0.55228475f;

        content.moveTo(cx + radius, cy);
        content.curveTo(cx + radius, cy + k,
                cx + k, cy + radius, cx, cy + radius);
        content.curveTo(cx - k, cy + radius,
                cx - radius, cy + k, cx - radius, cy);
        content.curveTo(cx - radius, cy - k,
                cx - k, cy - radius, cx, cy - radius);
        content.curveTo(cx + k, cy - radius,
                cx + radius, cy - k, cx + radius, cy);
        content.closePath();
        content.fill();
    }

    private void dessinerCourbe(
            String type,
            List<Map<String, Object>> details) throws IOException {

        Map<LocalDate, Double> valeurs = new TreeMap<>();
        Map<LocalDate, Integer> nombres = new TreeMap<>();

        if (details != null) {
            for (Map<String, Object> row : details) {

                LocalDate date = extraireDate(row.get("date"));

                if (date == null) {
                    continue;
                }

                if ("PERFORMANCE".equalsIgnoreCase(type)) {

                    Object responseTime = row.get("responseTimeMs");

                    if (responseTime instanceof Number number) {
                        valeurs.merge(date,
                                number.doubleValue(), Double::sum);

                        nombres.merge(date, 1, Integer::sum);
                    }

                } else {

                    valeurs.merge(date, 1.0, Double::sum);
                }
            }
        }

        if ("PERFORMANCE".equalsIgnoreCase(type)) {
            nombres.forEach((date, count) ->
                    valeurs.computeIfPresent(date,
                            (key, value) -> value / count));
        }

        if (valeurs.size() < 2) {
            texte("Donnees datees insuffisantes pour tracer une courbe.",
                    MARGIN, y, 9, MUTED, regular);
            y -= 25;
            return;
        }

        verifierEspace(190);

        float graphX = MARGIN + 35;
        float graphY = y - 130;
        float graphWidth = CONTENT_WIDTH - 65;
        float graphHeight = 105;

        double max = valeurs.values().stream()
                .mapToDouble(Double::doubleValue)
                .max().orElse(1);

        if (max <= 0) {
            max = 1;
        }

        content.setStrokingColor(LIGHT_GREEN);
        content.setLineWidth(0.7f);

        for (int i = 0; i <= 4; i++) {
            float lineY = graphY + i * graphHeight / 4;

            content.moveTo(graphX, lineY);
            content.lineTo(graphX + graphWidth, lineY);
            content.stroke();
        }

        List<Map.Entry<LocalDate, Double>> points =
                new ArrayList<>(valeurs.entrySet());

        content.setStrokingColor(GREEN);
        content.setLineWidth(2);

        for (int i = 0; i < points.size(); i++) {
            float px = graphX
                    + i * graphWidth / (points.size() - 1);

            float py = graphY
                    + (float) (points.get(i).getValue()
                    / max * graphHeight);

            if (i == 0) {
                content.moveTo(px, py);
            } else {
                content.lineTo(px, py);
            }
        }

        content.stroke();

        for (int i = 0; i < points.size(); i++) {
            float px = graphX
                    + i * graphWidth / (points.size() - 1);

            float py = graphY
                    + (float) (points.get(i).getValue()
                    / max * graphHeight);

            content.setNonStrokingColor(GREEN);
            content.addRect(px - 2, py - 2, 4, 4);
            content.fill();
        }

        texte(points.get(0).getKey().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                graphX, graphY - 17, 7, MUTED, regular);

        String lastDate = points.get(points.size() - 1)
                .getKey().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        texte(lastDate,
                graphX + graphWidth - 65,
                graphY - 17, 7, MUTED, regular);

        String label = "PERFORMANCE".equalsIgnoreCase(type)
                ? "Temps moyen de reponse (ms)"
                : "Nombre d'evenements par jour";

        texte(label, MARGIN, graphY + graphHeight + 15,
                8, DARK_GREEN, bold);

        y = graphY - 35;
    }

    private LocalDate extraireDate(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof LocalDate date) {
            return date;
        }

        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toLocalDate();
        }

        String text = value.toString();

        try {
            return LocalDateTime.parse(text).toLocalDate();
        } catch (DateTimeParseException ignored) {
        }

        try {
            return OffsetDateTime.parse(text).toLocalDate();
        } catch (DateTimeParseException ignored) {
        }

        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private void dessinerTableau(
            String type,
            List<Map<String, Object>> details) throws IOException {

        dessinerTitreSection(
                "Detail des donnees",
                "Enregistrements correspondant aux filtres du rapport");

        if (details == null || details.isEmpty()) {
            texte("Aucun enregistrement disponible.",
                    MARGIN, y, 9, MUTED, regular);
            y -= 25;
            return;
        }

        List<String> headers;

        if ("PERFORMANCE".equalsIgnoreCase(type)) {

            headers = List.of(
                    "Date", "Temps de reponse", "Resultat");

        } else if ("SECURITY".equalsIgnoreCase(type)) {

            headers = List.of(
                    "Categorie", "Element", "Statut / detail", "Date");

        } else if ("USAGE".equalsIgnoreCase(type)) {

            headers = List.of(
                    "Application", "Demande", "Statut", "Montant", "Date");

        } else if ("AI".equalsIgnoreCase(type)) {

            headers = List.of(
                    "Demande", "Montant", "Niveau requis",
                    "Signalee", "Date");

        } else {
            return;
        }

        dessinerEnteteTableau(headers);

        int index = 0;

        for (Map<String, Object> row : details) {

            if (y < 85) {
                nouvellePage();

                texte("DETAIL DES DONNEES - SUITE",
                        MARGIN, y, 12, DARK_GREEN, bold);

                y -= 25;
                dessinerEnteteTableau(headers);
            }

            List<String> values = new ArrayList<>();

            if ("PERFORMANCE".equalsIgnoreCase(type)) {

                Object status = row.get("statusCode");

                boolean success = status instanceof Number
                        && ((Number) status).intValue() >= 200
                        && ((Number) status).intValue() < 400;

                values.add(dateTexte(row.get("date")));
                values.add(afficher(row.get("responseTimeMs")) + " ms");

                values.add(status == null
                        ? "Inconnu"
                        : success ? "Succes" : "Echec");

            } else if ("SECURITY".equalsIgnoreCase(type)) {

                if (row.containsKey("prefix")) {

                    values.add("Cle API");
                    values.add(afficherMetier(row.get("prefix")));
                    values.add(afficherMetier(row.get("status"))
                            + " / Expiration : "
                            + dateTexte(row.get("expiresAt")));
                    values.add("");

                } else if (row.containsKey("reasons")) {

                    values.add("Demande signalee");
                    values.add(afficherMetier(row.get("title")));
                    values.add(afficherMetier(row.get("reasons")));
                    values.add(dateTexte(row.get("date")));

                } else {

                    values.add("Activite");
                    values.add(afficherMetier(row.get("action")));
                    values.add(afficherMetier(row.get("status"))
                            + " / " + afficherMetier(row.get("description")));
                    values.add(dateTexte(row.get("date")));
                }

            } else if ("USAGE".equalsIgnoreCase(type)) {

                values.add(afficherMetier(row.get("applicationName")));
                values.add(afficherMetier(row.get("title")));
                values.add(afficherMetier(row.get("status")));
                values.add(montant(row.get("amountMillimes")));
                values.add(dateTexte(row.get("date")));

            } else {

                values.add(afficherMetier(row.get("titre")));
                values.add(montant(row.get("montantMillimes")));
                values.add(afficher(row.get("niveauxRequis")));
                values.add(afficher(row.get("signalee")));
                values.add(dateTexte(row.get("date")));
            }

            float rowHeight = 31;

            content.setNonStrokingColor(
                    index % 2 == 0 ? LIGHT_GREY : WHITE);

            content.addRect(MARGIN, y - rowHeight + 5,
                    CONTENT_WIDTH, rowHeight);
            content.fill();

            float cellWidth = CONTENT_WIDTH / headers.size();

            for (int i = 0; i < values.size(); i++) {

                texte(limiter(nettoyer(values.get(i)), 27),
                        MARGIN + i * cellWidth + 5,
                        y - 13, 6.5f, TEXT, regular);
            }

            y -= rowHeight;
            index++;
        }
    }

    private void dessinerEnteteTableau(List<String> headers)
            throws IOException {

        float height = 27;
        float cellWidth = CONTENT_WIDTH / headers.size();

        content.setNonStrokingColor(DARK_GREEN);
        content.addRect(MARGIN, y - height + 5,
                CONTENT_WIDTH, height);
        content.fill();

        for (int i = 0; i < headers.size(); i++) {

            texte(limiter(nettoyer(headers.get(i)), 23),
                    MARGIN + i * cellWidth + 5,
                    y - 12, 7, WHITE, bold);
        }

        y -= height;
    }

    private void ajouterPiedsDePage() throws IOException {
        int total = document.getNumberOfPages();

        for (int i = 0; i < total; i++) {

            PDPage page = document.getPage(i);

            try (PDPageContentStream footer =
                         new PDPageContentStream(
                                 document,
                                 page,
                                 PDPageContentStream.AppendMode.APPEND,
                                 true,
                                 true)) {

                footer.setStrokingColor(LIGHT_GREEN);
                footer.moveTo(MARGIN, 38);
                footer.lineTo(PAGE_WIDTH - MARGIN, 38);
                footer.stroke();

                footer.beginText();
                footer.setFont(regular, 7);
                footer.setNonStrokingColor(MUTED);
                footer.newLineAtOffset(MARGIN, 24);
                footer.showText("SENDFLEX  |  CONFIDENTIEL");
                footer.endText();

                String pageText = "Page " + (i + 1) + " / " + total;

                float width = regular.getStringWidth(pageText)
                        / 1000 * 7;

                footer.beginText();
                footer.setFont(regular, 7);
                footer.setNonStrokingColor(MUTED);
                footer.newLineAtOffset(
                        PAGE_WIDTH - MARGIN - width, 24);
                footer.showText(pageText);
                footer.endText();
            }
        }
    }

    private void texte(
            String value,
            float x,
            float y,
            float size,
            Color color,
            PDType0Font font) throws IOException {

        content.beginText();
        content.setFont(font, size);
        content.setNonStrokingColor(color);
        content.newLineAtOffset(x, y);
        content.showText(nettoyer(value));
        content.endText();
    }

    private void rectangle(
            float x, float y, float width, float height)
            throws IOException {

        content.setNonStrokingColor(GREEN);
        content.addRect(x, y, width, height);
        content.fill();
    }

    private void verifierEspace(float needed) throws IOException {
        if (y - needed < 65) {
            nouvellePage();
        }
    }

    private String valeur(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? "0" : String.valueOf(value);
    }

    private String afficher(Object value) {
        return value == null ? "-" : String.valueOf(value);
    }

    private String afficherMetier(Object value) {
        if (value == null) {
            return "-";
        }

        String texte = String.valueOf(value);
        String resultat = nettoyerInformationMetier(texte);

        return resultat == null ? "-" : resultat;
    }

    private String nettoyerInformationMetier(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String texte = value.trim();

        boolean technique =
                texte.matches("(?is).*\\b(GET|POST|PUT|PATCH|DELETE|OPTIONS|HEAD)\\b.*")
                        || texte.matches("(?is).*https?://\\S+.*")
                        || texte.matches("(?is).*\\bHTTP/?\\d(?:\\.\\d)?\\b.*")
                        || texte.matches("(?is).*\\bstatusCode\\b.*")
                        || texte.matches("(?is).*\\bendpoint\\b.*")
                        || texte.matches("(?is).*\\b/api/\\S*.*")
                        || texte.matches("(?is).*\\b[1-5][0-9]{2}\\s*(HTTP|status).*");

        return technique ? null : texte;
    }

    private String montant(Object value) {
        if (value == null) {
            return "0 millimes";
        }

        try {
            return String.format(Locale.US, "%,.0f millimes",
                    Double.parseDouble(String.valueOf(value)));
        } catch (NumberFormatException e) {
            return String.valueOf(value) + " millimes";
        }
    }

    private String dateTexte(Object value) {
        if (value == null) {
            return "";
        }

        LocalDate date = extraireDate(value);

        return date == null
                ? String.valueOf(value)
                : date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String formaterPeriode(LocalDate debut, LocalDate fin) {
        if (debut == null && fin == null) {
            return "Toutes les dates";
        }

        if (debut == null) {
            return "Jusqu'au " + fin;
        }

        if (fin == null) {
            return "A partir du " + debut;
        }

        return debut + " au " + fin;
    }

    private String nettoyer(String value) {
        if (value == null) {
            return "";
        }

        return value.replaceAll("[\\r\\n\\t]", " ")
                .replaceAll("[^\\p{Print}\\p{L}\\p{N}\\p{P}\\p{Z}]", " ")
                .trim();
    }

    private String limiter(String value, int max) {
        if (value == null) {
            return "";
        }

        return value.length() <= max
                ? value
                : value.substring(0, max - 3) + "...";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> obtenirMap(Object value) {
        return value instanceof Map<?, ?> map
                ? (Map<String, Object>) map
                : Collections.emptyMap();
    }

    private void ajouterNombre(
            Map<String, Double> data,
            String label,
            Object value) {

        if (value instanceof Number number) {
            data.put(label, number.doubleValue());
        }
    }

    private void ajouterMapNumerique(
            Map<String, Double> data,
            Object value) {

        obtenirMap(value).forEach((key, item) -> {

            if (item instanceof Number number) {
                data.put(key, number.doubleValue());
            }
        });
    }
}
