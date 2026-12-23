package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import br.com.forjaflow.catalog.domain.CatalogSegment;

public record ProductRequest(@NotBlank String name, CatalogSegment segment) {
}
