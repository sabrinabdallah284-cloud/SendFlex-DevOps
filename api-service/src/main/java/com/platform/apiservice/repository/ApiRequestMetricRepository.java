package com.platform.apiservice.repository;

import com.platform.apiservice.model.ApiRequestMetric;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiRequestMetricRepository
        extends JpaRepository<ApiRequestMetric, Long> {
}
