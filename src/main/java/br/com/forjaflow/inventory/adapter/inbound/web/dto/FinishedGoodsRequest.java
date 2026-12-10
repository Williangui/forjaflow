package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record FinishedGoodsRequest(@NotNull UUID variationId, @Positive int quantity,
                                   boolean inbound, String note) {
}
