package br.com.forjaflow.catalog.adapter.outbound.slicing;

import br.com.forjaflow.catalog.domain.Material;

import java.math.BigDecimal;

public record SlicingFilament(int slotNumber, Material material, String color, BigDecimal grams) {
}
