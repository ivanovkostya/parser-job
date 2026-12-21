package org.example.parserjob.config;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ThreadPoolExecutor;

@Configuration
public class ExecutorMetricsConfig {

    @Bean
    public MeterBinder asyncExecutorMetrics(
            @Qualifier("asyncExecutor") ThreadPoolExecutor executor) {
        return registry -> {
            Gauge.builder("executor.async.queue.size", executor,
                            e -> e.getQueue().size())
                    .description("Размер очереди asyncExecutor")
                    .register(registry);
            Gauge.builder("executor.async.active", executor,
                            e -> e.getActiveCount())
                    .description("Активные потоки asyncExecutor")
                    .register(registry);
            Gauge.builder("executor.async.pool.size", executor,
                            e -> e.getPoolSize())
                    .description("Текущий размер пула asyncExecutor")
                    .register(registry);
        };
    }
}