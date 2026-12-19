
package com.platform.backgroundservice.repository;

import com.platform.backgroundservice.entity.RapportPlanifie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RapportPlanifieRepository
        extends JpaRepository<RapportPlanifie, Long> {

    List<RapportPlanifie> findAllByOrderByDateCreationDesc();

    List<RapportPlanifie> findByActifTrueAndProchaineExecutionLessThanEqual(
            LocalDateTime date
    );

    List<RapportPlanifie> findByEntrepriseIdOrderByDateCreationDesc(
            Long entrepriseId
    );
}
