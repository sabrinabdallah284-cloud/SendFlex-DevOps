
package com.platform.backgroundservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;


@Entity
@Table(name = "rapports_generes")
@Getter
@Setter
@NoArgsConstructor
public class RapportGenere {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nom", nullable = false)
    private String nom;

    @Column(name = "type", nullable = false)
    private String type = "AI";

    @Column(name = "format", nullable = false)
    private String format;

    @Column(name = "date_debut")
    private LocalDate dateDebut;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    @Column(name = "entreprise_id")
    private Long entrepriseId;
    @Lob
    @Column(name = "contenu_fichier", columnDefinition = "LONGBLOB")
    private byte[] contenuFichier;

    @Column(name = "nom_fichier")
    private String nomFichier;
    @Column(name = "date_generation", nullable = false, updatable = false)
    private LocalDateTime dateGeneration;

    @PrePersist
    protected void onCreate() {
        if (dateGeneration == null) {
            dateGeneration = LocalDateTime.now();
        }
    }
}
