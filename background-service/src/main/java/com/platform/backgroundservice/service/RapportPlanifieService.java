
package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.RapportPlanifie;
import com.platform.backgroundservice.repository.RapportPlanifieRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RapportPlanifieService {

    private final RapportPlanifieRepository repository;

    public RapportPlanifieService(RapportPlanifieRepository repository) {
        this.repository = repository;
    }

    public RapportPlanifie creerPlanification(RapportPlanifie rapport) {

        validerPlanification(rapport);

        rapport.setType(rapport.getType().trim().toUpperCase());
        rapport.setFormat(rapport.getFormat().trim().toUpperCase());
        rapport.setFrequence(rapport.getFrequence().trim().toUpperCase());
        rapport.setActif(true);

        return repository.save(rapport);
    }

    public List<RapportPlanifie> recupererPlanifications() {
        return repository.findAllByOrderByDateCreationDesc();
    }

    public RapportPlanifie recupererPlanification(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Planification introuvable"));
    }

    public RapportPlanifie modifierPlanification(
            Long id,
            RapportPlanifie modification) {

        RapportPlanifie rapport = recupererPlanification(id);

        validerPlanification(modification);

        rapport.setNom(modification.getNom());
        rapport.setType(modification.getType().trim().toUpperCase());
        rapport.setFormat(modification.getFormat().trim().toUpperCase());
        rapport.setFrequence(modification.getFrequence().trim().toUpperCase());
        rapport.setEntrepriseId(modification.getEntrepriseId());
        rapport.setDateDebut(modification.getDateDebut());
        rapport.setDateFin(modification.getDateFin());
        rapport.setProchaineExecution(modification.getProchaineExecution());

        return repository.save(rapport);
    }

    public RapportPlanifie changerEtat(Long id, boolean actif) {
        RapportPlanifie rapport = recupererPlanification(id);
        rapport.setActif(actif);
        return repository.save(rapport);
    }

    public void supprimerPlanification(Long id) {
        RapportPlanifie rapport = recupererPlanification(id);
        repository.delete(rapport);
    }

    private void validerPlanification(RapportPlanifie rapport) {

        if (rapport.getNom() == null || rapport.getNom().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le nom du rapport est obligatoire");
        }

        if (rapport.getType() == null ||
                !List.of("AI", "PERFORMANCE", "SECURITY", "USAGE")
                        .contains(rapport.getType().trim().toUpperCase())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Type de rapport invalide");
        }

        if (rapport.getFormat() == null ||
                !List.of("PDF", "CSV")
                        .contains(rapport.getFormat().trim().toUpperCase())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Format invalide : PDF ou CSV");
        }

        if (rapport.getFrequence() == null ||
                !List.of("DAILY", "WEEKLY", "MONTHLY")
                        .contains(rapport.getFrequence().trim().toUpperCase())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Fréquence invalide");
        }

        if (rapport.getProchaineExecution() == null ||
                rapport.getProchaineExecution().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La prochaine date d'exécution doit être dans le futur");
        }

        if (rapport.getDateDebut() != null &&
                rapport.getDateFin() != null &&
                rapport.getDateDebut().isAfter(rapport.getDateFin())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de début doit être antérieure à la date de fin");
        }
    }
}
