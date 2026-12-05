package com.optiflow.crm.client;

import com.optiflow.crm.client.dto.ClientDto;
import com.optiflow.crm.client.dto.ClientStatsDto;
import com.optiflow.crm.client.dto.ClientTimelineEventDto;
import com.optiflow.crm.client.mapper.ClientMapper;
import com.optiflow.crm.client.model.Client;
import com.optiflow.crm.client.model.ClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClientControllerTest {

    private ClientService service;
    private ClientMapper mapper;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(ClientService.class);
        mapper = new ClientMapper();
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new ClientController(service, mapper))
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setValidator(validator)
                .setMessageConverters(new JacksonJsonHttpMessageConverter(
                        JsonMapper.builder().findAndAddModules().build()))
                .build();
    }

    private Client client(long id) {
        Client c = new Client();
        c.setId(id);
        c.setName("Ana");
        c.setSurname("García");
        c.setLastSurname("Ruiz");
        c.setDni("12345678Z");
        c.setPhoneNumber("600111222");
        c.setEmail("ana@example.com");
        c.setBirthDate(LocalDate.of(1990, 5, 15));
        c.setActive(true);
        return c;
    }

    private String validJson() {
        return """
                {
                  "name": "Ana", "surname": "García", "lastSurname": "Ruiz",
                  "dni": "12345678Z", "phoneNumber": "600111222",
                  "email": "ana@example.com", "birthDate": "1990-05-15",
                  "postalCode": "08001"
                }
                """;
    }

    @Test
    void listReturnsPagedClients() throws Exception {
        Pageable page = PageRequest.of(1, 5);
        when(service.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(client(7L)), page, 6));

        mockMvc.perform(get("/clients").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].surname").value("García"))
                .andExpect(jsonPath("$.totalElements").value(6));
        verify(service).findAll(argThat((Pageable p) -> p.getPageNumber() == 1 && p.getPageSize() == 5));
    }

    @Test
    void getByIdReturnsClient() throws Exception {
        when(service.findById(7L)).thenReturn(client(7L));
        mockMvc.perform(get("/clients/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.surname").value("García"));
    }

    @Test
    void createReturns201AndClientData() throws Exception {
        when(service.create(any(ClientDto.class))).thenReturn(client(9L));
        mockMvc.perform(post("/clients").contentType(MediaType.APPLICATION_JSON)
                        .content(validJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.surname").value("García"));
        verify(service).create(argThat(dto -> "12345678Z".equals(dto.getDni())));
    }

    @Test
    void createRejectsInvalidDniBeforeService() throws Exception {
        mockMvc.perform(post("/clients").contentType(MediaType.APPLICATION_JSON)
                        .content(validJson().replace("12345678Z", "12345678A")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void createRejectsMissingSurnameBeforeService() throws Exception {
        mockMvc.perform(post("/clients").contentType(MediaType.APPLICATION_JSON)
                        .content(validJson().replace("\"surname\": \"García\"", "\"surname\": \"\"")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void updateReturns200AndPreservesTargetId() throws Exception {
        when(service.update(eq(7L), any(Client.class))).thenReturn(client(7L));
        mockMvc.perform(put("/clients/7").contentType(MediaType.APPLICATION_JSON)
                        .content(validJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
        verify(service).update(eq(7L), argThat(c -> "García".equals(c.getSurname())));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/clients/7"))
                .andExpect(status().isNoContent());
        verify(service).delete(7L);
    }

    @Test
    void timelineReturnsCommercialEvents() throws Exception {
        ClientTimelineEventDto event = new ClientTimelineEventDto(
                "QUOTE-12", "QUOTE", 12L, LocalDateTime.of(2026, 11, 2, 10, 0),
                "Presupuesto Q-12", null, "SENT", new BigDecimal("120.00"));
        when(service.getTimeline(7L)).thenReturn(List.of(event));
        mockMvc.perform(get("/clients/7/timeline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("QUOTE"))
                .andExpect(jsonPath("$[0].referenceId").value(12));
    }

    @Test
    void statsReturnsCommercialMetrics() throws Exception {
        ClientStatsDto stats = new ClientStatsDto();
        stats.setQuotesCount(3);
        stats.setTotalSpent(new BigDecimal("240.00"));
        when(service.getStats(7L)).thenReturn(stats);
        mockMvc.perform(get("/clients/7/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quotesCount").value(3))
                .andExpect(jsonPath("$.totalSpent").value(240.00));
    }
}
