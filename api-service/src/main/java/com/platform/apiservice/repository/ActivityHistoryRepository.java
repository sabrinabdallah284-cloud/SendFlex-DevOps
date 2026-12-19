
package com.platform.apiservice.repository;

import com.platform.apiservice.model.ActivityHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityHistoryRepository
        extends JpaRepository<ActivityHistory, Long> {

    List<ActivityHistory> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);

    List<ActivityHistory> findAllByOrderByCreatedAtDesc();

    List<ActivityHistory> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            LocalDateTime start,
            LocalDateTime endExclusive
    );
}
