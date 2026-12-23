package org.example.parserjob.repository;

import org.example.parserjob.model.Vacancy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VacancyRepository extends JpaRepository<Vacancy, Long> {
    boolean existsByExternalId(String externalId);

    Page<Vacancy> findByCityContainingIgnoreCase(String city, Pageable pageable);
}