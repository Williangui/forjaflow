package br.com.forjaflow.production.application.dto;

import br.com.forjaflow.production.domain.Printer;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PrinterView(UUID id, String name, String model, String serialNumber, long accumulatedPrintMinutes,
                          BigDecimal averagePowerWatts, List<AmsSlotView> amsSlots) {
    public static PrinterView from(Printer printer) {
        return new PrinterView(printer.getId(), printer.getName(), printer.getModel(), printer.getSerialNumber(),
                printer.getAccumulatedPrintMinutes(), printer.getAveragePowerWatts(),
                printer.getAmsSlots().stream().map(AmsSlotView::from).toList());
    }
}
