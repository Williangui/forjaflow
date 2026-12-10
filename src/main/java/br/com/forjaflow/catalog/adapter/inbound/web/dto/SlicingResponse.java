package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.ProductVariation;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SlicingResponse(UUID variationId, String slicingFileKey, BigDecimal filamentGrams,
                              Integer estimatedPrintMinutes, BigDecimal packagingCost,
                              List<VariationFilamentResponse> filaments) {
    public static SlicingResponse from(ProductVariation variation) {
        return new SlicingResponse(variation.getId(), variation.getSlicingFileKey(),
                variation.getSlicingFilamentGrams(), variation.getEstimatedPrintMinutes(),
                variation.getPackagingCost(),
                variation.getFilaments().stream().map(VariationFilamentResponse::from).toList());
    }
}
