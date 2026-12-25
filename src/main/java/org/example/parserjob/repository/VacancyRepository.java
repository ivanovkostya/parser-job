package org.example.parserjob.repository;

import org.example.parserjob.model.Vacancy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VacancyRepository extends JpaRepository<Vacancy, Long> {
    boolean existsByExternalId(String externalId);

    Page<Vacancy> findByCityContainingIgnoreCase(String city, Pageable pageable);

    @Query("select v.externalId from Vacancy v where v.externalId in :ids")
    List<String> findExistingExternalIds(@Param("ids") List<String> ids);
}