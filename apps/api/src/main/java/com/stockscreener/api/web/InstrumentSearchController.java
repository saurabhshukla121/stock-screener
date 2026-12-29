package com.stockscreener.api.web;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/instruments")
public class InstrumentSearchController {
    private final JdbcClient jdbc;

    public InstrumentSearchController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    SearchResponse search(@RequestParam(defaultValue = "") String q) {
        String query = q.strip();
        if (query.length() > 80) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search text must be 80 characters or less.");
        if (query.isEmpty()) return new SearchResponse(List.of());

        String pattern = "%" + query.toLowerCase().replace("!", "!!").replace("%", "!%")
                .replace("_", "!_") + "%";
        List<InstrumentResult> items = jdbc.sql("""
                        SELECT i.id, l.id AS listing_id, i.name, i.instrument_type, i.status,
                               i.is_synthetic, e.id AS exchange_id, e.name AS exchange_name,
                               l.currency, current_symbol.symbol AS symbol,
                               history.symbol AS matched_symbol
                        FROM reference.listings l
                        JOIN reference.instruments i ON i.id = l.instrument_id
                        JOIN reference.exchanges e ON e.id = l.exchange_id
                        JOIN reference.symbol_history current_symbol ON current_symbol.listing_id = l.id
                            AND current_symbol.valid_to IS NULL
                        JOIN reference.symbol_history history ON history.listing_id = l.id
                        WHERE (LOWER(i.name) LIKE :pattern ESCAPE '!' AND history.valid_to IS NULL)
                           OR LOWER(history.symbol) LIKE :pattern ESCAPE '!'
                        ORDER BY CASE WHEN LOWER(current_symbol.symbol) = :exact THEN 0
                                      WHEN LOWER(history.symbol) = :exact THEN 1 ELSE 2 END,
                                 i.name, history.valid_from DESC
                        LIMIT 20
                        """)
                .param("pattern", pattern)
                .param("exact", query.toLowerCase())
                .query((rs, rowNum) -> new InstrumentResult(
                        UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("listing_id")),
                        rs.getString("name"), rs.getString("instrument_type"), rs.getString("status"),
                        rs.getBoolean("is_synthetic"), rs.getString("exchange_id"),
                        rs.getString("exchange_name"), rs.getString("currency"),
                        rs.getString("symbol"), rs.getString("matched_symbol")))
                .list();
        var unique = new LinkedHashMap<UUID, InstrumentResult>();
        items.forEach(item -> unique.putIfAbsent(item.listingId(), item));
        return new SearchResponse(List.copyOf(unique.values()));
    }

    @GetMapping("/{id}")
    InstrumentDetail detail(@PathVariable UUID id) {
        InstrumentResult instrument = jdbc.sql("""
                        SELECT i.id, l.id AS listing_id, i.name, i.instrument_type, i.status,
                               i.is_synthetic, e.id AS exchange_id, e.name AS exchange_name,
                               l.currency, current_symbol.symbol AS symbol
                        FROM reference.instruments i
                        JOIN reference.listings l ON l.instrument_id = i.id AND l.is_primary = TRUE
                        JOIN reference.exchanges e ON e.id = l.exchange_id
                        JOIN reference.symbol_history current_symbol ON current_symbol.listing_id = l.id
                            AND current_symbol.valid_to IS NULL
                        WHERE i.id = :id
                        """)
                .param("id", id)
                .query((rs, rowNum) -> new InstrumentResult(
                        UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("listing_id")),
                        rs.getString("name"), rs.getString("instrument_type"), rs.getString("status"),
                        rs.getBoolean("is_synthetic"), rs.getString("exchange_id"),
                        rs.getString("exchange_name"), rs.getString("currency"),
                        rs.getString("symbol"), rs.getString("symbol")))
                .optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Instrument not found."));

        List<SymbolPeriod> symbols = jdbc.sql("""
                        SELECT symbol, valid_from, valid_to
                        FROM reference.symbol_history
                        WHERE listing_id = :listingId
                        ORDER BY valid_from DESC
                        """)
                .param("listingId", instrument.listingId())
                .query((rs, rowNum) -> new SymbolPeriod(rs.getString("symbol"),
                        rs.getObject("valid_from", LocalDate.class), rs.getObject("valid_to", LocalDate.class)))
                .list();
        return new InstrumentDetail(instrument, symbols);
    }

    record SearchResponse(List<InstrumentResult> items) {}

    record InstrumentResult(UUID id, UUID listingId, String name, String instrumentType, String status,
                            boolean synthetic, String exchangeId, String exchangeName, String currency,
                            String symbol, String matchedSymbol) {}

    record SymbolPeriod(String symbol, LocalDate validFrom, LocalDate validTo) {}

    record InstrumentDetail(InstrumentResult instrument, List<SymbolPeriod> symbols) {}
}
