package com.optiflow.crm.search;

import com.optiflow.crm.client.ClientRepository;
import com.optiflow.crm.client.model.Client;
import com.optiflow.crm.order.OrderRepository;
import com.optiflow.crm.order.model.Order;
import com.optiflow.crm.order.model.OrderStatus;
import com.optiflow.crm.quote.QuoteRepository;
import com.optiflow.crm.quote.model.Quote;
import com.optiflow.crm.quote.model.QuoteStatus;
import com.optiflow.crm.search.dto.SearchResultDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock ClientRepository clientRepository;
    @Mock QuoteRepository quoteRepository;
    @Mock OrderRepository orderRepository;
    @InjectMocks SearchService service;

    private Client client(long id) {
        Client c = new Client();
        c.setId(id);
        c.setName("Ana");
        c.setSurname("García");
        c.setLastSurname("López");
        c.setDni("12345678Z");
        c.setCity("Barcelona");
        return c;
    }

    private Quote quote(long id, Client customer) {
        Quote q = new Quote();
        q.setId(id);
        q.setClient(customer);
        q.setQuoteNumber("Q-" + id);
        q.setStatus(QuoteStatus.SENT);
        return q;
    }

    private Order order(long id, Client customer) {
        Order o = new Order();
        o.setId(id);
        o.setClient(customer);
        o.setOrderNumber("O-" + id);
        o.setStatus(OrderStatus.CONFIRMED);
        return o;
    }

    @SuppressWarnings("unchecked")
    private void stubResults(List<Client> clients, List<Quote> quotes, List<Order> orders) {
        when(clientRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(clients));
        when(quoteRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(quotes));
        when(orderRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(orders));
    }

    @Test
    void blankOrOneCharacterQuery_returnsEmptyWithoutAccessingDatabase() {
        assertTrue(service.search(null, 10).isEmpty());
        assertTrue(service.search("  ", 10).isEmpty());
        assertTrue(service.search(" x ", 10).isEmpty());
        verifyNoInteractions(clientRepository, quoteRepository, orderRepository);
    }

    @Test
    void threeCategories_areMappedAndReturnedInPriorityOrder() {
        Client customer = client(7L);
        stubResults(List.of(customer), List.of(quote(11L, customer)), List.of(order(21L, customer)));

        List<SearchResultDto> results = service.search("  Ana  ", 10);

        assertEquals(List.of("client", "quote", "order"), results.stream().map(SearchResultDto::type).toList());
        assertEquals("Ana García López", results.get(0).title());
        assertEquals(7L, results.get(0).clientId());
        assertTrue(results.get(0).subtitle().contains("Barcelona"));
        assertEquals("Q-11", results.get(1).title());
        assertTrue(results.get(1).subtitle().contains("SENT"));
        assertEquals(7L, results.get(1).clientId());
        assertEquals("O-21", results.get(2).title());
        assertTrue(results.get(2).subtitle().contains("CONFIRMED"));
        assertEquals(7L, results.get(2).clientId());
        // Se comprueba que la petición de cada repositorio usa el límite configurado.
        verify(clientRepository).findAll(any(Specification.class), argThat((Pageable p) ->
                p.getPageNumber() == 0 && p.getPageSize() == 10));
    }

    @Test
    void whenOneCategoryHasNoResults_remainingSlotsAreFilled() {
        Client customer = client(1L);
        stubResults(List.of(customer, client(2L)), List.of(), List.of(order(5L, customer)));

        List<SearchResultDto> results = service.search("Ana", 3);

        assertEquals(3, results.size());
        assertEquals(List.of("client", "order", "client"),
                results.stream().map(SearchResultDto::type).toList());
    }

    @Test
    void limitSmallerThanThree_prioritizesClients() {
        Client customer = client(1L);
        stubResults(List.of(customer), List.of(quote(2L, customer)), List.of(order(3L, customer)));

        List<SearchResultDto> results = service.search("Ana", 2);

        assertEquals(2, results.size());
        assertEquals(List.of("client", "quote"), results.stream().map(SearchResultDto::type).toList());
    }

    @Test
    void limitAboveTwenty_isClampedToTwenty() {
        List<Client> clients = IntStream.rangeClosed(1, 25).mapToObj(i -> client(i)).toList();
        stubResults(clients, List.of(), List.of());

        List<SearchResultDto> results = service.search("Ana", 99);

        assertEquals(20, results.size());
        verify(clientRepository).findAll(any(Specification.class), argThat((Pageable p) -> p.getPageSize() == 20));
        verify(quoteRepository).findAll(any(Specification.class), argThat((Pageable p) -> p.getPageSize() == 20));
        verify(orderRepository).findAll(any(Specification.class), argThat((Pageable p) -> p.getPageSize() == 20));
    }

    @Test
    void nonPositiveLimit_isClampedToOne() {
        stubResults(List.of(client(1L)), List.of(), List.of());

        List<SearchResultDto> results = service.search("Ana", 0);

        assertEquals(1, results.size());
        verify(clientRepository).findAll(any(Specification.class), argThat((Pageable p) -> p.getPageSize() == 1));
    }

    @Test
    void noMatches_returnsEmptyList() {
        stubResults(List.of(), List.of(), List.of());
        assertTrue(service.search("Inexistente", 10).isEmpty());
    }
}
