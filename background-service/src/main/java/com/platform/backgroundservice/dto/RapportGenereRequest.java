
package com.platform.backgroundservice.dto;

import java.time.LocalDate;

public record RapportGenereRequest(
        String type,
        String nom,
        String format,
        LocalDate dateDebut,
        LocalDate dateFin,
        Long entrepriseId
) {
}
