
package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.RapportGenere;
import com.platform.backgroundservice.repository.RapportGenereRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class RapportGenereService {

    private final RapportGenereRepository repository;

    public RapportGenereService(RapportGenereRepository repository) {
        this.repository = repository;
    }

    public RapportGenere enregistrerRapport(
            String format,
            LocalDate dateDebut,
            LocalDate dateFin,
            Long entrepriseId) {

        return enregistrerRapport(
                "AI",
                "Rapport des evaluations IA",
                format,
                dateDebut,
                dateFin,
                entrepriseId,
                null
        );
    }

    public RapportGenere enregistrerRapport(
            String type,
            String nom,
            String format,
            LocalDate dateDebut,
            LocalDate dateFin,
            Long entrepriseId) {

        return enregistrerRapport(
                type, nom, format, dateDebut, dateFin,
                entrepriseId, null
        );
    }

    public RapportGenere enregistrerRapport(
            String type,
            String nom,
            String format,
            LocalDate dateDebut,
            LocalDate dateFin,
            Long entrepriseId,
            byte[] contenuFichier) {

        RapportGenere rapport = new RapportGenere();

        rapport.setType(type.toUpperCase());
        rapport.setNom(nom);
        rapport.setFormat(format.toUpperCase());
        rapport.setDateDebut(dateDebut);
        rapport.setDateFin(dateFin);
        rapport.setEntrepriseId(entrepriseId);
        rapport.setContenuFichier(contenuFichier);
        rapport.setNomFichier(
                nom.replaceAll("[^a-zA-Z0-9-_]", "_")
                        + "." + format.toLowerCase()
        );

        return repository.save(rapport);
    }

    public List<RapportGenere> recupererRapports() {
        return repository.findAllByOrderByDateGenerationDesc();
    }

    public RapportGenere recupererRapport(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Rapport introuvable"));
    }

    public void supprimerRapport(Long id) {
        RapportGenere rapport = recupererRapport(id);
        repository.delete(rapport);
    }
}
