package org.example.parserjob.controller;

import org.example.parserjob.model.Vacancy;
import org.example.parserjob.repository.VacancyRepository;
import org.example.parserjob.service.VacancyParserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VacancyController.class)
class VacancyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VacancyRepository repository;

    @MockitoBean
    private VacancyParserService parserService;

    @Test
    void shouldReturnVacanciesPage() throws Exception {
        Vacancy vacancy = new Vacancy(
                "1", "Java Developer", "Company", "Москва", "100k", "Spring", "2026-11-02"
        );
        when(repository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(vacancy), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/answer?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.content[0].name").value("Java Developer"))
                .andExpect(jsonPath("$.content[0].company").value("Company"));

        verify(repository).findAll(any(Pageable.class));
    }

    @Test
    void shouldFilterByCityInDatabase() throws Exception {
        Vacancy vacancy = new Vacancy("1", "Java", "A", "Москва", "", "", "");
        when(repository.findByCityContainingIgnoreCase(eq("Москва"), any()))
                .thenReturn(new PageImpl<>(List.of(vacancy), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/answer?city=Москва"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Java"));

        verify(repository).findByCityContainingIgnoreCase(eq("Москва"), any());
    }

    @Test
    void shouldRejectInvalidPagination() throws Exception {
        mockMvc.perform(get("/answer?page=-1&size=10"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/answer?page=0&size=101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectInvalidParsePageCount() throws Exception {
        mockMvc.perform(get("/parse?pages=0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/parse?pages=21"))
                .andExpect(status().isBadRequest());
    }
}
