package br.com.forjaflow.production.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.Material;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record AmsSlotRequest(@Positive int slotNumber, Material material, String color, UUID spoolId) {
}
