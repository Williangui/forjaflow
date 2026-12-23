package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.Product;
import br.com.forjaflow.catalog.domain.CatalogSegment;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProductResponse(UUID id, String sku, String name, CatalogSegment segment, boolean active,
                              Instant createdAt, Instant updatedAt, List<VariationResponse> variations) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getSku(), product.getName(), product.getSegment(), product.isActive(),
                product.getCreatedAt(), product.getUpdatedAt(),
                product.getVariations().stream().map(VariationResponse::from).toList());
    }
}
