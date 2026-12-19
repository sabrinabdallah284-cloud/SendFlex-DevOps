package com.platform.apiservice.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record CustomReportDataResponse(
        LocalDateTime dateDebut,
        LocalDateTime dateFin,
        Map<String, Object> performance,
        Map<String, Object> security,
        Map<String, Object> usage,
        List<Map<String, Object>> performanceDetails,
        List<Map<String, Object>> securityDetails,
        List<Map<String, Object>> usageDetails
) {
}
