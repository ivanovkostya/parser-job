package org.example.parserjob.benchmark;

import org.example.parserjob.model.Vacancy;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Thread)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class ParserBenchmark {

    private List<RawVacancy> raw;
    private List<RawVacancy> big;

    @Setup
    public void setup() {
        raw = new ArrayList<>();
        for (int p = 1; p <= 3; p++) {
            for (int i = 0; i < 25; i++) {
                raw.add(new RawVacancy(
                        p * 1000L + i,
                        "Java Developer " + i,
                        "Company " + i,
                        i % 2 == 0 ? "Москва" : "Питер",
                        "100k",
                        "Spring, Hibernate, SQL",
                        "2026-11-02"
                ));
            }
        }

        big = new ArrayList<>(100_000);
        for (int i = 0; i < 100_000; i++) {
            big.add(new RawVacancy(
                    1000L + i,
                    "Java Developer " + i,
                    "Company " + i,
                    i % 2 == 0 ? "Москва" : "Питер",
                    "100k",
                    "Spring, Hibernate, SQL",
                    "2026-11-02"
            ));
        }
    }

    // --- 75 элементов ---

    @Benchmark
    public List<Vacancy> forLoop() {
        List<Vacancy> result = new ArrayList<>(raw.size());
        for (RawVacancy r : raw) {
            result.add(toVacancy(r));
        }
        return result;
    }

    @Benchmark
    public List<Vacancy> stream() {
        return raw.stream()
                .map(this::toVacancy)
                .collect(Collectors.toList());
    }

    @Benchmark
    public List<Vacancy> parallelStream() {
        return raw.parallelStream()
                .map(this::toVacancy)
                .collect(Collectors.toList());
    }

    // --- 100 000 элементов ---

    @Benchmark
    public List<Vacancy> forLoopBig() {
        List<Vacancy> result = new ArrayList<>(big.size());
        for (RawVacancy r : big) {
            result.add(toVacancy(r));
        }
        return result;
    }

    @Benchmark
    public List<Vacancy> streamBig() {
        return big.stream()
                .map(this::toVacancy)
                .collect(Collectors.toList());
    }

    @Benchmark
    public List<Vacancy> parallelStreamBig() {
        return big.parallelStream()
                .map(this::toVacancy)
                .collect(Collectors.toList());
    }

    private Vacancy toVacancy(RawVacancy r) {
        return new Vacancy(
                String.valueOf(r.id), r.title, r.company, r.city,
                r.salary, r.requirements, r.postedDate);
    }

    static class RawVacancy {
        long id; String title, company, city, salary, requirements, postedDate;
        RawVacancy(long id, String title, String company, String city,
                   String salary, String requirements, String postedDate) {
            this.id = id; this.title = title; this.company = company; this.city = city;
            this.salary = salary; this.requirements = requirements; this.postedDate = postedDate;
        }
    }

    public static void main(String[] args) throws Exception {
        Options opt = new OptionsBuilder()
                .include(ParserBenchmark.class.getSimpleName())
                .forks(0)
                .build();
        new Runner(opt).run();
    }
}