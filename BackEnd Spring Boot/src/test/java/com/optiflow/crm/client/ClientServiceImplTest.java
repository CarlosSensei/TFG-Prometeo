package com.optiflow.crm.client;

import com.optiflow.crm.client.dto.ClientDto;
import com.optiflow.crm.client.dto.ClientSearchDto;
import com.optiflow.crm.client.dto.ClientStatsDto;
import com.optiflow.crm.client.dto.ClientTimelineEventDto;
import com.optiflow.crm.client.mapper.ClientMapper;
import com.optiflow.crm.client.model.Client;
import com.optiflow.crm.followup.FollowUpRepository;
import com.optiflow.crm.followup.model.FollowUp;
import com.optiflow.crm.followup.model.FollowUpStatus;
import com.optiflow.crm.followup.model.FollowUpType;
import com.optiflow.crm.order.OrderRepository;
import com.optiflow.crm.order.model.Order;
import com.optiflow.crm.order.model.OrderStatus;
import com.optiflow.crm.quote.QuoteRepository;
import com.optiflow.crm.quote.model.Quote;
import com.optiflow.crm.quote.model.QuoteStatus;
import com.optiflow.crm.shared.exception.ClientAlreadyExistsException;
import com.optiflow.crm.shared.exception.ClientNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    @Mock ClientRepository clientRepository;
    @Mock ClientMapper clientMapper;
    @Mock QuoteRepository quoteRepository;
    @Mock OrderRepository orderRepository;
    @Mock FollowUpRepository followUpRepository;
    @InjectMocks ClientServiceImpl service;

    private Client client(long id, boolean active) {
        Client c = new Client();
        c.setId(id);
        c.setName("Ana");
        c.setSurname("García");
        c.setDni("12345678Z");
        c.setPhoneNumber("600111222");
        c.setActive(active);
        return c;
    }

    @Test
    void findAllDelegatesToActiveClientsQuery() {
        Pageable pageable = PageRequest.of(1, 5);
        Page<Client> page = new PageImpl<>(List.of(client(1L, true)), pageable, 6);
        when(clientRepository.findByActiveTrue(pageable)).thenReturn(page);
        assertSame(page, service.findAll(pageable));
        verify(clientRepository).findByActiveTrue(pageable);
    }

    @Test
    void findByIdMissingThrows() {
        when(clientRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ClientNotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void newClientIsCreatedActive() {
        ClientDto dto = new ClientDto();
        dto.setDni("12345678Z");
        Client created = client(7L, false);
        when(clientRepository.findByDniIgnoreCase("12345678Z")).thenReturn(Optional.empty());
        when(clientMapper.toEntity(dto)).thenReturn(created);
        when(clientRepository.save(created)).thenAnswer(inv -> inv.getArgument(0));

        Client result = service.create(dto);

        assertTrue(result.getActive());
        verify(clientRepository).save(created);
    }

    @Test
    void inactiveClientWithSameDniIsReactivatedWithoutNewRecord() {
        ClientDto dto = new ClientDto();
        dto.setDni("12345678Z");
        Client inactive = client(3L, false);
        when(clientRepository.findByDniIgnoreCase("12345678Z")).thenReturn(Optional.of(inactive));
        when(clientRepository.save(inactive)).thenReturn(inactive);

        Client result = service.create(dto);

        assertSame(inactive, result);
        assertTrue(result.getActive());
        verify(clientMapper).updateEntity(dto, inactive);
        verify(clientMapper, never()).toEntity(any(ClientDto.class));
        verify(clientRepository).save(inactive);
    }

    @Test
    void activeClientWithSameDniIsRejected() {
        ClientDto dto = new ClientDto();
        dto.setDni("12345678Z");
        when(clientRepository.findByDniIgnoreCase("12345678Z"))
                .thenReturn(Optional.of(client(3L, true)));

        assertThrows(ClientAlreadyExistsException.class, () -> service.create(dto));
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void updatePreservesIdAndActiveWhileChangingCommercialFields() {
        Client existing = client(5L, false);
        Client changes = client(77L, true);
        changes.setName("Lucía");
        changes.setSurname("Martín");
        changes.setCity("Girona");
        when(clientRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(clientRepository.save(existing)).thenReturn(existing);

        Client updated = service.update(5L, changes);

        assertEquals(5L, updated.getId());
        assertFalse(updated.getActive());
        assertEquals("Lucía", updated.getName());
        assertEquals("Martín", updated.getSurname());
        assertEquals("Girona", updated.getCity());
    }

    @Test
    void deleteMakesClientInactiveWithoutPhysicalDeletion() {
        Client c = client(8L, true);
        when(clientRepository.findById(8L)).thenReturn(Optional.of(c));

        service.delete(8L);

        assertFalse(c.getActive());
        verify(clientRepository).save(c);
        verify(clientRepository, never()).delete(any(Client.class));
    }

    @Test
    void deletingInactiveClientIsIdempotent() {
        when(clientRepository.findById(8L)).thenReturn(Optional.of(client(8L, false)));
        service.delete(8L);
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void advancedSearchUsesSafeSortFieldAndDescendingOrder() {
        ClientSearchDto criteria = new ClientSearchDto();
        criteria.setPage(2);
        criteria.setSize(5);
        criteria.setSortBy("unsafeField");
        criteria.setSortDirection("desc");
        when(clientRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty(PageRequest.of(2, 5)));

        service.search(criteria);

        verify(clientRepository).findAll(any(Specification.class),
                argThat((Pageable p) -> p.getPageNumber() == 2
                        && p.getPageSize() == 5
                        && p.getSort().getOrderFor("surname") != null
                        && p.getSort().getOrderFor("surname").getDirection() == Sort.Direction.DESC));
    }

    @Test
    void statsCountOnlyDeliveredOrdersAsRevenue() {
        when(clientRepository.findById(4L)).thenReturn(Optional.of(client(4L, true)));
        Quote converted = quote(1L, QuoteStatus.CONVERTED);
        Quote draft = quote(2L, QuoteStatus.DRAFT);
        Quote rejected = quote(3L, QuoteStatus.REJECTED);
        when(quoteRepository.findByClientIdAndActiveTrue(4L))
                .thenReturn(List.of(converted, draft, rejected));

        Order delivered = order(1L, OrderStatus.DELIVERED, "120.00");
        delivered.setOrderDate(LocalDate.of(2026, 11, 5));
        Order pending = order(2L, OrderStatus.PENDING, "900.00");
        pending.setOrderDate(LocalDate.of(2026, 11, 20));
        when(orderRepository.findByClientIdAndActiveTrue(4L))
                .thenReturn(List.of(delivered, pending));
        FollowUp followUp = followUp(1L, FollowUpStatus.PENDING);
        when(followUpRepository.findByQuoteClientIdAndActiveTrue(4L))
                .thenReturn(List.of(followUp));

        ClientStatsDto stats = service.getStats(4L);

        assertAll(
                () -> assertEquals(3L, stats.getQuotesCount()),
                () -> assertEquals(1L, stats.getConvertedQuotesCount()),
                () -> assertEquals(1L, stats.getOpenQuotesCount()),
                () -> assertEquals(2L, stats.getOrdersCount()),
                () -> assertEquals(1L, stats.getPendingOrdersCount()),
                () -> assertEquals(1L, stats.getPendingFollowUps()),
                () -> assertEquals(new BigDecimal("120.00"), stats.getTotalSpent()),
                () -> assertEquals(new BigDecimal("120.00"), stats.getAverageTicket()),
                () -> assertEquals(new BigDecimal("33.33"), stats.getConversionRate()),
                () -> assertEquals(LocalDate.of(2026, 11, 20), stats.getLastOrderDate())
        );
    }

    @Test
    void statsWithNoCommercialOperationsReturnsZeroValues() {
        when(clientRepository.findById(4L)).thenReturn(Optional.of(client(4L, true)));
        when(quoteRepository.findByClientIdAndActiveTrue(4L)).thenReturn(List.of());
        when(orderRepository.findByClientIdAndActiveTrue(4L)).thenReturn(List.of());
        when(followUpRepository.findByQuoteClientIdAndActiveTrue(4L)).thenReturn(List.of());

        ClientStatsDto stats = service.getStats(4L);

        assertEquals(new BigDecimal("0.00"), stats.getTotalSpent());
        assertEquals(BigDecimal.ZERO, stats.getAverageTicket());
        assertEquals(BigDecimal.ZERO, stats.getConversionRate());
        assertNull(stats.getLastOrderDate());
        assertNull(stats.getLastActivity());
    }

    @Test
    void timelineCombinesQuoteOrderFollowUpAndSortsNewestFirst() {
        when(clientRepository.findById(4L)).thenReturn(Optional.of(client(4L, true)));
        Quote q = quote(11L, QuoteStatus.SENT);
        q.setCreatedAt(LocalDateTime.of(2026, 10, 1, 12, 0));
        Order o = order(12L, OrderStatus.DELIVERED, "200.00");
        o.setCreatedAt(LocalDateTime.of(2026, 10, 3, 12, 0));
        FollowUp f = followUp(13L, FollowUpStatus.PENDING);
        f.setCreatedAt(LocalDateTime.of(2026, 10, 2, 12, 0));
        when(quoteRepository.findByClientIdAndActiveTrue(4L)).thenReturn(List.of(q));
        when(orderRepository.findByClientIdAndActiveTrue(4L)).thenReturn(List.of(o));
        when(followUpRepository.findByQuoteClientIdAndActiveTrue(4L)).thenReturn(List.of(f));

        List<ClientTimelineEventDto> events = service.getTimeline(4L);

        assertEquals(List.of("ORDER", "FOLLOW_UP", "QUOTE"),
                events.stream().map(ClientTimelineEventDto::type).toList());
        assertEquals(List.of(12L, 13L, 11L),
                events.stream().map(ClientTimelineEventDto::referenceId).toList());
    }

    private Quote quote(long id, QuoteStatus status) {
        Quote q = new Quote();
        q.setId(id);
        q.setStatus(status);
        q.setQuoteNumber("Q-" + id);
        return q;
    }

    private Order order(long id, OrderStatus status, String total) {
        Order o = new Order();
        o.setId(id);
        o.setStatus(status);
        o.setOrderNumber("O-" + id);
        o.setTotal(new BigDecimal(total));
        return o;
    }

    private FollowUp followUp(long id, FollowUpStatus status) {
        FollowUp f = new FollowUp();
        f.setId(id);
        f.setType(FollowUpType.CALL);
        f.setStatus(status);
        return f;
    }
}
