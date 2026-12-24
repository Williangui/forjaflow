package br.com.forjaflow.marketplace.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderLine(UUID variationId, int quantity, BigDecimal unitPrice, Integer plannedPrintMinutes) {
    public OrderLine(UUID variationId, int quantity, BigDecimal unitPrice) {
        this(variationId, quantity, unitPrice, null);
    }
}
