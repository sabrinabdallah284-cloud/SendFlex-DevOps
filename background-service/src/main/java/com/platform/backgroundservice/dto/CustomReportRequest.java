package com.platform.backgroundservice.dto;

import java.time.LocalDate;
import java.util.List;

public record CustomReportRequest(
        String name,
        String type,
        List<String> metrics,
        String chartType,
        boolean includeTable,
        String format,
        LocalDate dateDebut,
        LocalDate dateFin,
        Long entrepriseId
) {
}