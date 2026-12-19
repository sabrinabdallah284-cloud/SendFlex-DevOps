
package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.RapportPlanifie;
import com.platform.backgroundservice.repository.RapportPlanifieRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class RapportPlanifieScheduler {

    private final RapportPlanifieRepository repository;
    private final RapportGenerationService generationService;
    private final RapportGenereService rapportGenereService;
    private final ApiServiceClient apiServiceClient;

    public RapportPlanifieScheduler(
            RapportPlanifieRepository repository,
            RapportGenerationService generationService,
            RapportGenereService rapportGenereService,
            ApiServiceClient apiServiceClient) {

        this.repository = repository;
        this.generationService = generationService;
        this.rapportGenereService = rapportGenereService;
        this.apiServiceClient = apiServiceClient;
    }

    @Scheduled(fixedDelay = 60000)
    public void executerRapportsPlanifies() {

        List<RapportPlanifie> rapports =
                repository.findByActifTrueAndProchaineExecutionLessThanEqual(
                        LocalDateTime.now());

        for (RapportPlanifie rapport : rapports) {

            try {
                LocalDate dateDebut = rapport.getDateDebut() == null
                        ? null : rapport.getDateDebut().toLocalDate();

                LocalDate dateFin = rapport.getDateFin() == null
                        ? null : rapport.getDateFin().toLocalDate();

                byte[] fichier;

                String type = rapport.getType().toUpperCase();

                switch (type) {
                    case "AI" -> fichier = generationService.genererRapport(
                            rapport.getFormat(),
                            dateDebut,
                            dateFin,
                            rapport.getEntrepriseId()
                    );

                    case "PERFORMANCE" ->
                            fichier = apiServiceClient.genererRapportPerformance(
                                    rapport.getFormat(),
                                    dateDebut,
                                    dateFin
                            );

                    case "SECURITY" ->
                            fichier = apiServiceClient.genererRapportSecurity(
                                    rapport.getFormat(),
                                    dateDebut,
                                    dateFin
                            );

                    case "USAGE" ->
                            fichier = apiServiceClient.genererRapportUsage(
                                    rapport.getFormat(),
                                    dateDebut,
                                    dateFin
                            );

                    default -> throw new IllegalArgumentException(
                            "Type de rapport non supporte : " + type);
                }

                if (fichier == null || fichier.length == 0) {
                    throw new IllegalStateException(
                            "Le fichier genere est vide");
                }

                rapportGenereService.enregistrerRapport(
                        rapport.getType(),
                        rapport.getNom(),
                        rapport.getFormat(),
                        dateDebut,
                        dateFin,
                        rapport.getEntrepriseId(),
                        fichier
                );

                calculerProchaineExecution(rapport);
                repository.save(rapport);

                System.out.println(
                        "Rapport planifie genere avec succes : "
                                + rapport.getId() + " (" + type + ")");

            } catch (IOException | RuntimeException e) {
                System.err.println(
                        "Erreur generation rapport planifie "
                                + rapport.getId() + " : "
                                + e.getMessage());
            }
        }
    }

    private void calculerProchaineExecution(
            RapportPlanifie rapport) {

        LocalDateTime prochaine = rapport.getProchaineExecution();

        switch (rapport.getFrequence().toUpperCase()) {
            case "DAILY" -> prochaine = prochaine.plusDays(1);
            case "WEEKLY" -> prochaine = prochaine.plusWeeks(1);
            case "MONTHLY" -> prochaine = prochaine.plusMonths(1);
            default -> throw new IllegalArgumentException(
                    "Frequence invalide : " + rapport.getFrequence());
        }

        rapport.setProchaineExecution(prochaine);
    }
}
