package com.platform.apiservice.config;

import com.platform.apiservice.model.ApiRequestMetric;
import com.platform.apiservice.repository.ApiRequestMetricRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class ApiPerformanceFilter extends OncePerRequestFilter {

    private final ApiRequestMetricRepository metricRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getRequestURI();

        if (!path.startsWith("/v1/")) {
            filterChain.doFilter(request, response);
            return;
        }

        long startTime = System.nanoTime();

        try {
            filterChain.doFilter(request, response);
        } finally {
            long responseTimeMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            try {
                ApiRequestMetric metric = new ApiRequestMetric();
                metric.setMethod(request.getMethod());
                metric.setEndpoint(path);
                metric.setStatusCode(response.getStatus());
                metric.setResponseTimeMs(responseTimeMs);

                metricRepository.save(metric);
            } catch (Exception exception) {
                logger.error("Unable to save API performance metric", exception);
            }
        }
    }
}
