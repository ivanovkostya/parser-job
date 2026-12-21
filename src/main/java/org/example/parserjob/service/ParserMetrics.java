
package org.example.parserjob.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class ParserMetrics {

    private final MeterRegistry registry;

    public ParserMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    // Начало измерения полного запуска парсера
    public Timer.Sample startTimer() {
        return Timer.start(registry);
    }

    // Количество обработанных вакансий
    public void parsedVacancies(int count) {
        registry.counter("parser.vacancies.parsed").increment(count);
    }

    // Количество успешно сохранённых вакансий
    public void savedVacancy() {
        registry.counter("parser.vacancies.saved").increment();
    }

    // Парсер не запустился, потому что другой запуск уже выполняется
    public void busy() {
        registry.counter("parser.runs", "result", "busy").increment();
    }

    // Завершение измерения
    public void finishParse(Timer.Sample timer, boolean success) {
        String result = success ? "success" : "error";

        timer.stop(
                registry.timer("parser.execution", "result", result)
        );

        registry.counter("parser.runs", "result", result).increment();
    }
}
