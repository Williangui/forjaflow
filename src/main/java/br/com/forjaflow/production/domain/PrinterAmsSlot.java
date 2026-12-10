package br.com.forjaflow.production.domain;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(name = "printer_ams_slots", uniqueConstraints = @UniqueConstraint(
        name = "uk_printer_ams_slot", columnNames = {"printer_id", "slot_number"}))
public class PrinterAmsSlot extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printer_id", nullable = false)
    private Printer printer;
    @Column(name = "slot_number", nullable = false)
    private short slotNumber;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Material material;
    @Column(length = 80)
    private String color;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spool_id")
    private FilamentSpool spool;

    protected PrinterAmsSlot() {
    }

    PrinterAmsSlot(Printer printer, int slotNumber, Material material, String color, FilamentSpool spool) {
        this.printer = printer;
        this.slotNumber = (short) slotNumber;
        this.material = material;
        this.color = color;
        this.spool = spool;
    }

    public int getSlotNumber() { return slotNumber; }
    public Material getMaterial() { return material; }
    public String getColor() { return color; }
    public UUID getSpoolId() { return spool == null ? null : spool.getId(); }
}
