package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import jakarta.validation.constraints.PositiveOrZero;

public record MinimumStockRequest(@PositiveOrZero int minimumQuantity) {
}
