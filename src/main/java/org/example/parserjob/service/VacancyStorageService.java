package org.example.parserjob.service;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.example.parserjob.model.Vacancy;
import org.example.parserjob.repository.VacancyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VacancyStorageService {

    private final VacancyRepository repository;
    private final ParserMetrics metrics;
    private final ObservationRegistry observationRegistry;

    public VacancyStorageService(VacancyRepository repository,
                                 ParserMetrics metrics,
                                 ObservationRegistry observationRegistry) {
        this.repository = repository;
        this.metrics = metrics;
        this.observationRegistry = observationRegistry;
    }

    @Transactional
    public int saveBatch(List<Vacancy> toSave) {
        return Observation.createNotStarted("parser.saveBatch", observationRegistry)
                .lowCardinalityKeyValue("candidates", String.valueOf(toSave.size()))
                .observe(() -> {
                    List<Vacancy> newOnes = toSave.stream()
                            .filter(v -> !repository.existsByExternalId(v.getExternalId()))
                            .toList();
                    repository.saveAll(newOnes);
                    newOnes.forEach(v -> metrics.savedVacancy());
                    return newOnes.size();
                });
    }
}