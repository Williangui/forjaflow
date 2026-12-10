package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.catalog.domain.VariationFilament;

import java.math.BigDecimal;

public record VariationFilamentResponse(int slotNumber, Material material, String color, BigDecimal grams) {
    public static VariationFilamentResponse from(VariationFilament filament) {
        return new VariationFilamentResponse(filament.getSlotNumber(), filament.getMaterial(),
                filament.getColor(), filament.getGrams());
    }
}
