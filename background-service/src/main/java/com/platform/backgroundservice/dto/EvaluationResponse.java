
package com.platform.backgroundservice.dto;

public record EvaluationResponse(

        Long demandeId,

        Integer niveauxRequis,

        boolean signalee,

        String raisons,

        String avisIa

) {
}
