package com.optiflow.crm.dashboard;

import com.optiflow.crm.dashboard.dto.DashboardCalendarDto;
import com.optiflow.crm.dashboard.dto.DashboardDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DashboardControllerTest {
    private DashboardService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(DashboardService.class);
        mvc = MockMvcBuilders.standaloneSetup(new DashboardController(service))
                .setMessageConverters(new JacksonJsonHttpMessageConverter(
                        JsonMapper.builder().findAndAddModules().build()))
                .build();
    }

    @Test
    void summaryReturns200AndBusinessMetrics() throws Exception {
        when(service.getSummary()).thenReturn(new DashboardDto(
                12, 3, 5, 2, 1, 4, 8,
                new BigDecimal("50.0"), new BigDecimal("325.50"),
                List.of(), List.of()));

        mvc.perform(get("/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeClients").value(12))
                .andExpect(jsonPath("$.openQuotes").value(3))
                .andExpect(jsonPath("$.conversionRate").value(50.0))
                .andExpect(jsonPath("$.deliveredRevenue").value(325.50));
        verify(service).getSummary();
    }

    @Test
    void calendarReturns200ForValidMonth() throws Exception {
        YearMonth requestedMonth = YearMonth.of(2026, 12);
        when(service.getCalendar(requestedMonth))
                .thenReturn(new DashboardCalendarDto(2026, 12, List.of(), List.of()));

        mvc.perform(get("/dashboard/calendar").param("year", "2026").param("month", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2026))
                .andExpect(jsonPath("$.month").value(12))
                .andExpect(jsonPath("$.monthActions").isArray());
        verify(service).getCalendar(requestedMonth);
    }

    @Test
    void calendarRejectsInvalidMonth() throws Exception {
        mvc.perform(get("/dashboard/calendar").param("year", "2026").param("month", "13"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void calendarRejectsOutOfRangeYear() throws Exception {
        mvc.perform(get("/dashboard/calendar").param("year", "1999").param("month", "12"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void calendarRequiresYearAndMonth() throws Exception {
        mvc.perform(get("/dashboard/calendar").param("year", "2026"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
