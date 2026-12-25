package org.example.parserjob.controller;

import org.example.parserjob.model.Vacancy;
import org.example.parserjob.repository.VacancyRepository;
import org.example.parserjob.service.VacancyParserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
public class VacancyController {

    private final VacancyParserService parser;
    private final VacancyRepository repository;

    public VacancyController(VacancyParserService parser, VacancyRepository repository) {
        this.parser = parser;
        this.repository = repository;
    }

    @GetMapping("/parse")
    public Map<String, Object> parse(@RequestParam(defaultValue = "3") int pages) {
        if (pages < 1 || pages > 20) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Количество страниц должно быть от 1 до 20"
            );
        }
        return Map.of("pages", pages, "saved", parser.parsePages(pages));
    }

    @GetMapping("/answer")
    public Map<String, Object> answer(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "postedDate") String sort) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Некорректные параметры пагинации");
        }

        Sort sortSpec = switch (sort) {
            case "name" -> Sort.by(Sort.Direction.ASC, "name");
            case "company" -> Sort.by(Sort.Direction.ASC, "company");
            case "city" -> Sort.by(Sort.Direction.ASC, "city");
            default -> Sort.by(Sort.Direction.DESC, "postedDate");
        };

        Pageable pageable = PageRequest.of(page, size, sortSpec);

        Page<Vacancy> result = (city == null || city.isBlank())
                ? repository.findAll(pageable)
                : repository.findByCityContainingIgnoreCase(city, pageable);

        return Map.of(
                "total", result.getTotalElements(),
                "page", page,
                "size", size,
                "content", result.getContent()
        );
    }
}