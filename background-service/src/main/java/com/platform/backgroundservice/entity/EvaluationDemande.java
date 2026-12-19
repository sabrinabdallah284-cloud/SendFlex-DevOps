
package com.platform.backgroundservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "evaluations_demandes")
@Getter
@Setter
@NoArgsConstructor
public class EvaluationDemande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "demande_id", nullable = false, unique = true)
    private Long demandeId;

    @Column(name = "entreprise_id", nullable = false)
    private Long entrepriseId;

    @Column(name = "fournisseur_id", nullable = false)
    private Long fournisseurId;

    @Column(name = "montant_millimes", nullable = false)
    private Long montantMillimes;

    @Column(nullable = false)
    private String titre;

    @Column(name = "niveaux_requis", nullable = false)
    private Integer niveauxRequis;

    @Column(nullable = false)
    private boolean signalee;

    @Column(columnDefinition = "TEXT")
    private String raisons;

    @Column(name = "avis_ia", columnDefinition = "TEXT")
    private String avisIa;
    @Column(name = "date_creation", updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    protected void onCreate() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
    }
}
