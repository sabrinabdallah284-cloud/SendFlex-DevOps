
package com.platform.backgroundservice.repository;

import com.platform.backgroundservice.entity.RapportGenere;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RapportGenereRepository extends JpaRepository<RapportGenere, Long> {

    List<RapportGenere> findAllByOrderByDateGenerationDesc();
}
