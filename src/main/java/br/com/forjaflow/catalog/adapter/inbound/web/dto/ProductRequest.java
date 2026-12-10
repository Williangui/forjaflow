package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ProductRequest(@NotBlank String sku, @NotBlank String name) {
}
