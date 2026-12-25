package org.example.parserjob.service;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.example.parserjob.model.Vacancy;
import org.example.parserjob.repository.VacancyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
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
                    List<String> ids = toSave.stream()
                            .map(Vacancy::getExternalId)
                            .toList();
                    Set<String> existing = ids.isEmpty()
                            ? Set.of()
                            : new HashSet<>(repository.findExistingExternalIds(ids));
                    List<Vacancy> newOnes = toSave.stream()
                            .filter(v -> !existing.contains(v.getExternalId()))
                            .toList();
                    repository.saveAll(newOnes);
                    int savedCount = newOnes.size();

                    // Счётчик обновляется только после успешного commit транзакции.
                    if (savedCount > 0 && TransactionSynchronizationManager.isSynchronizationActive()) {
                        TransactionSynchronizationManager.registerSynchronization(
                                new TransactionSynchronization() {
                                    @Override
                                    public void afterCommit() {
                                        metrics.savedVacancies(savedCount);
                                    }
                                }
                        );
                    } else if (savedCount > 0) {
                        metrics.savedVacancies(savedCount);
                    }
                    return savedCount;
                });
    }
}