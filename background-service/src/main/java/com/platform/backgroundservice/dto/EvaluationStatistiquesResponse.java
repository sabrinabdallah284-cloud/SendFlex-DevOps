package com.platform.backgroundservice.dto;

import java.util.Map;

public record EvaluationStatistiquesResponse(
        long totalEvaluations,
        long demandesSignalees,
        long demandesNonSignalees,
        long evaluationsAvecAvisIa,
        long montantTotalMillimes,
        Map<Integer, Long> repartitionNiveaux,
        Map<Long, Long> evaluationsParEntreprise
) {
}