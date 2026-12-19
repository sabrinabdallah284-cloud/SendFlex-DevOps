
package com.platform.backgroundservice.repository;

import com.platform.backgroundservice.entity.EvaluationDemande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EvaluationDemandeRepository extends JpaRepository<EvaluationDemande, Long> {

    Optional<EvaluationDemande> findByDemandeId(Long demandeId);

    List<EvaluationDemande> findByDateCreationBetween(
            LocalDateTime dateDebut,
            LocalDateTime dateFin
    );

    List<EvaluationDemande> findByEntrepriseIdAndDateCreationBetween(
            Long entrepriseId,
            LocalDateTime dateDebut,
            LocalDateTime dateFin
    );

    boolean existsByEntrepriseIdAndFournisseurIdAndMontantMillimesAndTitreIgnoreCaseAndDemandeIdNot(
            Long entrepriseId,
            Long fournisseurId,
            Long montantMillimes,
            String titre,
            Long demandeId
    );

    boolean existsByEntrepriseIdAndFournisseurIdAndDemandeIdNot(
            Long entrepriseId,
            Long fournisseurId,
            Long demandeId
    );
}
