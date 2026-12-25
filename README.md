# parser-job — многопоточный парсер вакансий

Итоговый проект по дисциплине «Управление производительностью приложений». Приложение загружает вакансии из Habr Career API, преобразует их, сохраняет в H2 и предоставляет REST API для просмотра.

## Требования

- JDK 25 (проект использует Spring Boot 4.1.1)
- Docker Compose — для Prometheus, Grafana и Jaeger

## Запуск приложения

```bash
./mvnw spring-boot:run
```

Приложение доступно на `http://localhost:8080`.

## REST API

### Запустить парсинг

```http
GET http://localhost:8080/parse?pages=3
```

Параметр `pages` — количество страниц Habr Career API, допустимый диапазон: от 1 до 20. Если парсер уже выполняется, новый запуск не начинается и возвращается `saved: 0`; событие учитывается метрикой `parser.runs{result="busy"}`.

Пример успешного ответа:

```json
{"pages":3,"saved":75}
```

Повторный запуск обычно возвращает `saved: 0`, если вакансии уже присутствуют в БД.

### Получить вакансии

```http
GET http://localhost:8080/answer?page=0&size=10
```

Параметры:
- `page` — номер страницы, начиная с 0 (по умолчанию 0);
- `size` — размер страницы от 1 до 100 (по умолчанию 10);
- `city` — необязательный поиск по городу без учёта регистра;
- `sort` — поле сортировки: `postedDate` (по умолчанию, по убыванию), `name`, `company` или `city` (по возрастанию).

Примеры:

```http
GET http://localhost:8080/answer?city=Москва&sort=name
GET http://localhost:8080/answer?page=1&size=20&sort=company
```

Фильтрация, сортировка и пагинация выполняются через Spring Data JPA на стороне БД. Для фильтра `Containing` формируется поиск по шаблону с подстрокой; обычный B-tree индекс не обязательно будет применён.

### H2 Console

- URL: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:parserjob`
- User: `sa`
- Password: пустой

Пример:

```sql
SELECT COUNT(*) FROM VACANCIES;
SELECT * FROM INFORMATION_SCHEMA.INDEXES WHERE TABLE_NAME = 'VACANCIES';
```

## Мониторинг и трассировка

Запустить инфраструктуру:

```bash
docker compose up -d
```

Открыть:
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (логин/пароль по умолчанию: `admin` / `admin`)
- Jaeger: `http://localhost:16686`

Datasource Prometheus в Grafana настраивается автоматически. Prometheus опрашивает `host.docker.internal:8080/actuator/prometheus` каждые 5 секунд. На Linux Compose добавляет `host.docker.internal` через `host-gateway`.

Actuator endpoints:
- `/actuator/health`
- `/actuator/info`
- `/actuator/metrics`
- `/actuator/prometheus`
- `/actuator/threaddump`

Ключевые пользовательские метрики Micrometer:
- `parser.execution` — длительность запуска парсера с тегом результата;
- `parser.runs` — количество запусков с результатом `success`, `error` или `busy`;
- `parser.vacancies.parsed` — количество обработанных вакансий;
- `parser.vacancies.saved` — количество вакансий после успешного commit транзакции;
- `parser.page.duration` — длительность обработки страницы;
- `executor.async.queue.size`, `executor.async.active`, `executor.async.pool.size` — состояние пула.

OpenTelemetry экспортирует трейсы в Jaeger через OTLP HTTP (`localhost:4318`). В трассировке используются этапы `parser.page`, `parser.fetch`, `parser.parseJson` и `parser.saveBatch`.

## Параллельная обработка

- `ThreadPoolExecutor` (`AsyncExecutorConfig`): core pool 8, max pool 16, очередь 200;
- `CompletableFuture` — параллельная загрузка страниц;
- `ContextSnapshot` — перенос контекста наблюдений в рабочие потоки;
- `@Scheduled` — периодический запуск парсинга с начальной задержкой 5 секунд и интервалом 60 секунд;
- `VacancyStorageService.saveBatch()` — отдельный Spring bean с `@Transactional`.

## JMH

Бенчмарк `src/test/java/org/example/parserjob/benchmark/ParserBenchmark.java` сравнивает преобразование заранее подготовленных объектов `RawVacancy` в `Vacancy` с помощью `for`, `stream` и `parallelStream`. Он не измеряет HTTP-загрузку или JSON-десериализацию.

Запуск через JMH `main()` выполняется с двумя fork-процессами:

```bash
./mvnw -DskipTests test-compile
```

Затем запустить `ParserBenchmark` из IDE с test classpath. Для полноценного воспроизводимого запуска можно использовать JMH runner из IDE или настроить отдельный профиль/плагин Maven.

## Тесты

```bash
./mvnw test
```

Тесты проверяют REST-пагинацию и фильтрацию `/answer`, валидацию параметров, а также операции репозитория в H2.

## Источник данных

Habr Career API: `https://career.habr.com/api/frontend/vacancies`.
