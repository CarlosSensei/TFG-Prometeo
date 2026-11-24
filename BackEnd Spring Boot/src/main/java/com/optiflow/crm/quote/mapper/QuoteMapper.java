package com.optiflow.crm.quote.mapper;

import com.optiflow.crm.quote.dto.QuoteDto;
import com.optiflow.crm.quote.model.Quote;

import org.springframework.stereotype.Component;

// Mapper de entidad - dto de presupuestos
@Component
public class QuoteMapper {

    // Inyeccion de quoteItemMapper
    private final QuoteItemMapper quoteItemMapper;

    public QuoteMapper(QuoteItemMapper quoteItemMapper) {

        this.quoteItemMapper = quoteItemMapper;
    }

    // Metodos de mapeo de Quote y QuoteDto
    public QuoteDto toDto(Quote quote) {

        QuoteDto dto = new QuoteDto();

        dto.setId(quote.getId());
        dto.setQuoteNumber(quote.getQuoteNumber());

        if (quote.getClient() != null) {
            dto.setClientId(quote.getClient().getId());
        }
        if (quote.getSeller() != null) {
            dto.setSellerId(quote.getSeller().getId());
        }
        dto.setStatus(quote.getStatus());
        dto.setQuoteDate(quote.getQuoteDate());
        dto.setExpirationDate(quote.getExpirationDate());
        dto.setItems(quote.getItems()
                        .stream()
                        .map(quoteItemMapper::toDto)
                        .toList());
        dto.setSubtotal(quote.getSubtotal());
        dto.setDiscount(quote.getDiscount());
        dto.setTaxRate(quote.getTaxRate());
        dto.setTaxAmount(quote.getTaxAmount());
        dto.setTotal(quote.getTotal());

        dto.setNotes(quote.getNotes());
        dto.setActive(quote.getActive());

        dto.setCreatedAt(quote.getCreatedAt());
        dto.setUpdatedAt(quote.getUpdatedAt());

        return dto;
    }

    public Quote toEntity(QuoteDto dto) {

        Quote quote = new Quote();

        quote.setStatus(dto.getStatus());
        quote.setQuoteDate(dto.getQuoteDate());
        quote.setExpirationDate(dto.getExpirationDate());

        quote.setSubtotal(dto.getSubtotal());
        quote.setDiscount(dto.getDiscount());
        quote.setTaxRate(dto.getTaxRate());

        quote.setNotes(dto.getNotes());

        return quote;
    }


    public void updateEntity(QuoteDto dto, Quote quote) {

        // Campos que el usuario puede modificar
        // mientras el presupuesto está en DRAFT.

        quote.setQuoteDate(dto.getQuoteDate());
        quote.setExpirationDate(dto.getExpirationDate());
        quote.setNotes(dto.getNotes());

        // No modificar:
        // - status
        // - subtotal
        // - discount
        // - taxRate
        // - taxAmount
        // - total
        //
        // El estado lo controla QuoteServiceImpl.
        // Los importes los calcula QuoteDomainService.
    }



    /**
     * Mapea un presupuesto para listados y búsquedas.
     * No carga la colección de líneas (items).
     */
    public QuoteDto toSummaryDto(Quote quote) {

        QuoteDto dto = new QuoteDto();

        dto.setId(quote.getId());
        dto.setQuoteNumber(quote.getQuoteNumber());

        if (quote.getClient() != null) {
            dto.setClientId(quote.getClient().getId());
        }

        if (quote.getSeller() != null) {
            dto.setSellerId(quote.getSeller().getId());
        }

        dto.setStatus(quote.getStatus());
        dto.setQuoteDate(quote.getQuoteDate());
        dto.setExpirationDate(quote.getExpirationDate());

        dto.setSubtotal(quote.getSubtotal());
        dto.setDiscount(quote.getDiscount());
        dto.setTaxRate(quote.getTaxRate());
        dto.setTaxAmount(quote.getTaxAmount());
        dto.setTotal(quote.getTotal());

        dto.setNotes(quote.getNotes());
        dto.setActive(quote.getActive());

        dto.setCreatedAt(quote.getCreatedAt());
        dto.setUpdatedAt(quote.getUpdatedAt());

        // Las líneas se recuperan en el detalle.
        dto.setItems(null);

        return dto;
    }

}