package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.Material;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record SlicingFilamentRequest(@Positive int slotNumber, @NotNull Material material,
                                     String color, @NotNull @Positive BigDecimal grams) {
}
