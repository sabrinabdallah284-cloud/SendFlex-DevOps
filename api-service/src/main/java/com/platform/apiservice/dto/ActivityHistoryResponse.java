
package com.platform.apiservice.dto;

import java.time.LocalDateTime;

public record ActivityHistoryResponse(
        Long id,
        String action,
        String description,
        String acteur,
        String statut,
        LocalDateTime createdAt
) {}
