package br.com.forjaflow.production.application.dto;

import br.com.forjaflow.catalog.domain.Material;

import java.util.UUID;

public record AmsSlotInput(int slotNumber, Material material, String color, UUID spoolId) {
}
