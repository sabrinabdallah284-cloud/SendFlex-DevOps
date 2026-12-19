
package com.platform.backgroundservice.repository;

import com.platform.backgroundservice.entity.RegleValidation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegleValidationRepository extends JpaRepository<RegleValidation, Long> {

    List<RegleValidation> findByEntrepriseIdAndActiveTrueOrderByMontantMinimumMillimesAsc(
            Long entrepriseId
    );
}
