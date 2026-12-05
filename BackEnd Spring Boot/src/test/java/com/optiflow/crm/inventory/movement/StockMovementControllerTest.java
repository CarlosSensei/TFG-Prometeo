package com.optiflow.crm.inventory.movement;

import com.optiflow.crm.inventory.movement.dto.StockMovementDto;
import com.optiflow.crm.inventory.movement.dto.CreateStockMovementDto;
import com.optiflow.crm.inventory.movement.model.StockMovementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StockMovementControllerTest {
    private StockMovementService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(StockMovementService.class);
        var validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new StockMovementController(service))
                .setValidator(validator)
                .setMessageConverters(new JacksonJsonHttpMessageConverter(
                        JsonMapper.builder().findAndAddModules().build()))
                .build();
    }

    private StockMovementDto movement() {
        return new StockMovementDto(9L, 5L, 2L, "Laura Martínez",
                StockMovementType.ENTRY, 10, 14, 4, "Recepción",
                LocalDateTime.of(2026, 12, 1, 10, 0), null, null);
    }

    @Test
    void getMovementsReturnsPagedResult() throws Exception {
        when(service.findByItem(5L, 1, 5)).thenReturn(
                new PageImpl<>(List.of(movement()), PageRequest.of(1, 5), 6));
        mvc.perform(get("/inventory/5/movements").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].inventoryItemId").value(5))
                .andExpect(jsonPath("$.content[0].delta").value(4))
                .andExpect(jsonPath("$.totalElements").value(6));
        verify(service).findByItem(5L, 1, 5);
    }

    @Test
    void getMovementsUsesDefaultPaging() throws Exception {

        when(service.findByItem(5L, 0, 10))
                .thenReturn(Page.empty(PageRequest.of(0, 10)));

        mvc.perform(get("/inventory/5/movements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));

        verify(service).findByItem(5L, 0, 10);
    }

    @Test
    void validEntryCreatesMovementAndReturns201() throws Exception {
        when(service.createManual(eq(5L), any(CreateStockMovementDto.class)))
                .thenReturn(movement());
        mvc.perform(post("/inventory/5/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"ENTRY","quantity":4,"reason":"Recepción"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.type").value("ENTRY"));
        verify(service).createManual(eq(5L), argThat(dto ->
                dto.type() == StockMovementType.ENTRY && dto.quantity() == 4
                        && "Recepción".equals(dto.reason())));
    }

    @Test
    void missingReasonReturns400WithoutCallingService() throws Exception {
        mvc.perform(post("/inventory/5/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"ENTRY","quantity":4}
                                """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void negativeQuantityReturns400WithoutCallingService() throws Exception {
        mvc.perform(post("/inventory/5/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"EXIT","quantity":-1,"reason":"Salida"}
                                """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void overlongReasonReturns400WithoutCallingService() throws Exception {
        String json = "{\"type\":\"ENTRY\",\"quantity\":1,\"reason\":\"" + "x".repeat(251) + "\"}";
        mvc.perform(post("/inventory/5/movements")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
