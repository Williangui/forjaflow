package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

@Entity
@Table(name = "printers")
@Getter
public class Printer extends AuditedEntity {
    @Column(nullable = false, unique = true, length = 120)
    private String name;
    @Column(length = 120)
    private String model;
    @Column(name = "serial_number", length = 160)
    private String serialNumber;
    @Column(name = "average_power_watts", precision = 10, scale = 2)
    private BigDecimal averagePowerWatts;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "accumulated_print_minutes", nullable = false)
    private long accumulatedPrintMinutes;
    @OneToMany(mappedBy = "printer", cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
    private List<PrinterAmsSlot> amsSlots = new ArrayList<>();

    protected Printer() {
    }

    public Printer(String name, String model, String serialNumber) {
        this(name, model, serialNumber, null);
    }

    public Printer(String name, String model, String serialNumber, BigDecimal averagePowerWatts) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException(ErrorMessages.PRINTER_NAME_REQUIRED);
        this.name = name.trim();
        this.model = model;
        this.serialNumber = serialNumber;
        this.averagePowerWatts = requireAveragePower(averagePowerWatts);
    }

    public void updateDetails(String name, String model, String serialNumber, BigDecimal averagePowerWatts) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException(ErrorMessages.PRINTER_NAME_REQUIRED);
        this.name = name.trim();
        this.model = model;
        this.serialNumber = serialNumber;
        this.averagePowerWatts = requireAveragePower(averagePowerWatts);
    }

    public void addPrintMinutes(long minutes) {
        if (minutes <= 0) throw new IllegalArgumentException(ErrorMessages.PRINT_MINUTES_MUST_BE_POSITIVE);
        accumulatedPrintMinutes = Math.addExact(accumulatedPrintMinutes, minutes);
    }

    public void addAmsSlot(int slotNumber, br.com.forjaflow.catalog.domain.Material material, String color,
                           br.com.forjaflow.inventory.domain.FilamentSpool spool) {
        if (slotNumber < 1 || slotNumber > 4) throw new IllegalArgumentException(ErrorMessages.FILAMENT_SLOT_OUT_OF_RANGE);
        if (amsSlots.stream().anyMatch(slot -> slot.getSlotNumber() == slotNumber)) {
            throw new IllegalArgumentException(ErrorMessages.AMS_SLOT_ALREADY_EXISTS);
        }
        amsSlots.add(new PrinterAmsSlot(this, slotNumber, material, color, spool));
    }

    public void replaceAmsSlots(List<PrinterAmsSlotInput> slots) {
        amsSlots.clear();
        for (PrinterAmsSlotInput slot : slots) {
            addAmsSlot(slot.slotNumber(), slot.material(), slot.color(), slot.spool());
        }
    }

    public List<PrinterAmsSlot> getAmsSlots() { return List.copyOf(amsSlots); }

    private static BigDecimal requireAveragePower(BigDecimal averagePowerWatts) {
        if (averagePowerWatts != null && averagePowerWatts.signum() < 0) {
            throw new IllegalArgumentException(ErrorMessages.PRINTER_AVERAGE_POWER_CANNOT_BE_NEGATIVE);
        }
        return averagePowerWatts;
    }

}
