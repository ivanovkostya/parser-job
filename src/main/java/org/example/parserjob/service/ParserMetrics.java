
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

    // Количество вакансий, сохранение которых завершилось успешным commit.
    public void savedVacancies(int count) {
        if (count > 0) {
            registry.counter("parser.vacancies.saved").increment(count);
        }
    }

    // Парсер не запустился, потому что другой запуск уже выполняется
    public void busy() {
        registry.counter("parser.runs", "result", "busy").increment();
    }

    // Завершение измерения
    public void finishParse(Timer.Sample timer, boolean success) {
        String result = success ? "success" : "error";

        timer.stop(
                Timer.builder("parser.execution")
                        .description("Полное время запуска парсера")
                        .tag("result", result)
                        .publishPercentiles(0.5, 0.95, 0.99)
                        .publishPercentileHistogram()
                        .register(registry)
        );

        registry.counter("parser.runs", "result", result).increment();
    }

    // время одной страницы
    public Timer.Sample startPageTimer() {
        return Timer.start(registry);
    }

    public void finishPage(Timer.Sample sample, int page, boolean ok) {
        sample.stop(
                Timer.builder("parser.page.duration")
                        .description("Время парсинга одной страницы")
                        .tag("page", String.valueOf(page))
                        .tag("result", ok ? "success" : "error")
                        .publishPercentiles(0.5, 0.95)
                        .publishPercentileHistogram()
                        .register(registry)
        );
    }
}
