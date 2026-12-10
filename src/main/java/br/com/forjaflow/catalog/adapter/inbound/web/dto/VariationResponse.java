package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.ProductVariation;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record VariationResponse(UUID id, String sku, String name, boolean active, String slicingFileKey,
                                BigDecimal slicingFilamentGrams, Integer estimatedPrintMinutes,
                                BigDecimal packagingCost, List<VariationFilamentResponse> filaments) {
    public static VariationResponse from(ProductVariation variation) {
        return new VariationResponse(variation.getId(), variation.getSku(), variation.getName(),
                variation.isActive(), variation.getSlicingFileKey(), variation.getSlicingFilamentGrams(),
                variation.getEstimatedPrintMinutes(), variation.getPackagingCost(),
                variation.getFilaments().stream().map(VariationFilamentResponse::from).toList());
    }
}
