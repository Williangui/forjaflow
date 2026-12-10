package br.com.forjaflow.production.application.dto;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.production.domain.PrinterAmsSlot;

import java.util.UUID;

public record AmsSlotView(int slotNumber, Material material, String color, UUID spoolId) {
    public static AmsSlotView from(PrinterAmsSlot slot) {
        return new AmsSlotView(slot.getSlotNumber(), slot.getMaterial(), slot.getColor(), slot.getSpoolId());
    }
}
