package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplyCharacteristicValueRequest(@NotBlank @Size(max = 80) String value) {
}

