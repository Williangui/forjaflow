package br.com.forjaflow.production.domain;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.inventory.domain.FilamentSpool;

public record PrinterAmsSlotInput(int slotNumber, Material material, String color, FilamentSpool spool) {
}
