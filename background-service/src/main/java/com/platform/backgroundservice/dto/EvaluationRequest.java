
package com.platform.backgroundservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EvaluationRequest(

        @NotNull
        @Positive
        Long demandeId,

        @NotNull
        @Positive
        Long entrepriseId,

        @NotNull
        @Positive
        Long montantMillimes,

        @NotNull
        @Positive
        Long fournisseurId,

        @NotNull
        String titre

) {
}
