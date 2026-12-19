
package com.platform.backgroundservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "regles_validation")
@Getter
@Setter
@NoArgsConstructor
public class RegleValidation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entreprise_id", nullable = false)
    private Long entrepriseId;

    @Min(value = 0, message = "Le montant minimum doit être positif ou nul.")
    @Column(name = "montant_minimum_millimes", nullable = false)
    private Long montantMinimumMillimes;

    @Min(value = 0, message = "Le nombre de validations doit être positif ou nul.")
    @Column(name = "nombre_validations", nullable = false)
    private Integer nombreValidations;

    @Column(nullable = false)
    private boolean active = true;
}
