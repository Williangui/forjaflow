package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.Set;

public record SlicingRequest(String slicingFileKey, @NotNull @Positive BigDecimal filamentGrams,
                             @NotNull @Positive Integer estimatedPrintMinutes,
                             @NotNull @PositiveOrZero BigDecimal packagingCost,
                             @NotNull Set<@Valid SlicingFilamentRequest> filaments) {
}
