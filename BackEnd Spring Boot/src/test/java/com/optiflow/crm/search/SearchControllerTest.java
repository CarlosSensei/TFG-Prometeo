package com.optiflow.crm.search;

import com.optiflow.crm.search.dto.SearchResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SearchControllerTest {

    private SearchService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(SearchService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new SearchController(service))
                .setMessageConverters(new JacksonJsonHttpMessageConverter(
                        JsonMapper.builder().findAndAddModules().build()))
                .build();
    }

    @Test
    void validQuery_returnsResultsAsJson() throws Exception {
        when(service.search("Ana", 5)).thenReturn(List.of(
                new SearchResultDto(7L, "client", "Ana García", "Barcelona", 7L)));

        mockMvc.perform(get("/search").param("q", "Ana").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].type").value("client"))
                .andExpect(jsonPath("$[0].title").value("Ana García"))
                .andExpect(jsonPath("$[0].clientId").value(7));
        verify(service).search("Ana", 5);
    }

    @Test
    void missingParameters_useDocumentedDefaults() throws Exception {
        when(service.search("", 10)).thenReturn(List.of());

        mockMvc.perform(get("/search"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        verify(service).search("", 10);
    }

    @Test
    void noMatches_returnsEmptyJsonArray() throws Exception {
        when(service.search("NoExiste", 10)).thenReturn(List.of());

        mockMvc.perform(get("/search").param("q", "NoExiste"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        verify(service).search("NoExiste", 10);
    }

    @Test
    void nonNumericLimit_returnsBadRequestWithoutCallingService() throws Exception {
        mockMvc.perform(get("/search").param("q", "Ana").param("limit", "abc"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
