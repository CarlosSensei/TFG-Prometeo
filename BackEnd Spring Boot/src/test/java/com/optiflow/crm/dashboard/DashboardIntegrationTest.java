package com.optiflow.crm.dashboard;

import com.optiflow.crm.dashboard.dto.DashboardCalendarDto;
import com.optiflow.crm.dashboard.dto.DashboardDto;
import com.optiflow.crm.followup.FollowUpRepository;
import com.optiflow.crm.followup.model.FollowUp;
import com.optiflow.crm.followup.model.FollowUpStatus;
import com.optiflow.crm.followup.model.FollowUpType;
import com.optiflow.crm.order.OrderRepository;
import com.optiflow.crm.order.QuoteToOrderTestDataFactory;
import com.optiflow.crm.order.model.Order;
import com.optiflow.crm.order.model.OrderStatus;
import com.optiflow.crm.quote.model.Quote;
import com.optiflow.crm.quote.model.QuoteStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("test")
@Import({DashboardService.class, QuoteToOrderTestDataFactory.class})
class DashboardIntegrationTest {
    @Autowired private DashboardService dashboard;
    @Autowired private QuoteToOrderTestDataFactory factory;
    @Autowired private FollowUpRepository followUps;
    @Autowired private OrderRepository orders;

    @Test
    void emptyDatabaseReturnsZeroMetricsAndEmptyCollections() {
        DashboardDto dto = dashboard.getSummary();
        assertEquals(0, dto.activeClients());
        assertEquals(0, dto.openQuotes());
        assertEquals(0, dto.activeOrders());
        assertEquals(0, dto.pendingFollowUps());
        assertEquals(0, dto.overdueFollowUps());
        assertEquals(0, dto.convertedQuotes());
        assertEquals(0, dto.decidedQuotes());
        assertEquals(new BigDecimal("0.0"), dto.conversionRate());
        assertEquals(0, dto.deliveredRevenue().compareTo(BigDecimal.ZERO));
        assertTrue(dto.recentActivity().isEmpty());
        assertTrue(dto.upcomingFollowUps().isEmpty());
    }

    @Test
    void summaryAggregatesRealQuotesOrdersAndFollowUps() {
        Quote draft = factory.createQuote(QuoteStatus.DRAFT);
        Quote converted = factory.createQuote(QuoteStatus.CONVERTED);
        Quote rejected = factory.createQuote(QuoteStatus.REJECTED);
        rejected.setActive(false); // el dashboard debe ignorar el presupuesto inactivo

        Order delivered = new Order();
        delivered.setClient(converted.getClient());
        delivered.setSeller(converted.getSeller());
        delivered.setOrderNumber("DASH-DELIVERED-" + converted.getId());
        delivered.setOrderDate(LocalDate.now());
        delivered.setStatus(OrderStatus.DELIVERED);
        delivered.setTotal(new BigDecimal("242.00"));
        orders.saveAndFlush(delivered);

        Order pending = new Order();
        pending.setClient(draft.getClient());
        pending.setSeller(draft.getSeller());
        pending.setOrderNumber("DASH-PENDING-" + draft.getId());
        pending.setOrderDate(LocalDate.now());
        pending.setStatus(OrderStatus.PENDING);
        orders.saveAndFlush(pending);

        saveFollowUp(draft, LocalDateTime.now().minusDays(1), FollowUpStatus.PENDING, true);
        saveFollowUp(converted, LocalDateTime.now().plusDays(1), FollowUpStatus.PENDING, true);
        saveFollowUp(draft, LocalDateTime.now().minusDays(2), FollowUpStatus.COMPLETED, true);

        DashboardDto dto = dashboard.getSummary();
        assertEquals(3, dto.activeClients());
        assertEquals(1, dto.openQuotes());
        assertEquals(1, dto.activeOrders());
        assertEquals(2, dto.pendingFollowUps());
        assertEquals(1, dto.overdueFollowUps());
        assertEquals(1, dto.convertedQuotes());
        assertEquals(1, dto.decidedQuotes());
        assertEquals(new BigDecimal("100.0"), dto.conversionRate());
        assertEquals(0, new BigDecimal("242.00").compareTo(dto.deliveredRevenue()));
        assertEquals(2, dto.upcomingFollowUps().size());
        assertTrue(dto.upcomingFollowUps().get(0).overdue());
        assertTrue(dto.recentActivity().stream().anyMatch(a -> "ORDER".equals(a.type())));
    }

    @Test
    void calendarIncludesOnlyPendingActiveFollowUpsWithinRequestedMonth() {
        Quote quote = factory.createQuote(QuoteStatus.SENT);
        LocalDateTime january = LocalDateTime.of(2027, 1, 15, 10, 0);
        FollowUp jan = saveFollowUp(quote, january, FollowUpStatus.PENDING, true);
        saveFollowUp(quote, LocalDateTime.of(2027, 2, 2, 10, 0), FollowUpStatus.PENDING, true);
        saveFollowUp(quote, LocalDateTime.of(2027, 1, 16, 10, 0), FollowUpStatus.COMPLETED, true);
        saveFollowUp(quote, LocalDateTime.of(2027, 1, 17, 10, 0), FollowUpStatus.PENDING, false);

        DashboardCalendarDto dto = dashboard.getCalendar(YearMonth.of(2027, 1));
        assertEquals(2027, dto.year());
        assertEquals(1, dto.month());
        assertEquals(1, dto.monthActions().size());
        assertEquals(jan.getId(), dto.monthActions().get(0).id());
        assertEquals(2, dto.nextActions().size());
    }

    private FollowUp saveFollowUp(Quote quote, LocalDateTime date,
                                  FollowUpStatus status, boolean active) {
        FollowUp followUp = new FollowUp();
        followUp.setQuote(quote);
        followUp.setType(FollowUpType.CALL);
        followUp.setScheduledAt(date);
        followUp.setStatus(status);
        followUp.setActive(active);
        followUp.setAutomated(false);
        return followUps.saveAndFlush(followUp);
    }
}
