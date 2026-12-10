package br.com.forjaflow.production.domain;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrinterTest {
    @Test
    void accumulatesPrintTimeAndManagesAmsSlots() {
        Printer printer = new Printer("  Printer  ", "Model", "Serial");
        printer.addPrintMinutes(30);
        printer.addAmsSlot(1, Material.PLA, "Black", null);

        assertThat(printer.getName()).isEqualTo("Printer");
        assertThat(printer.getAccumulatedPrintMinutes()).isEqualTo(30);
        assertThat(printer.getAmsSlots()).hasSize(1);
        assertThatThrownBy(() -> printer.addAmsSlot(1, Material.PLA, "White", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.AMS_SLOT_ALREADY_EXISTS);

        printer.replaceAmsSlots(java.util.List.of());
        assertThat(printer.getAmsSlots()).isEmpty();
    }

    @Test
    void rejectsInvalidPrinterAndPrintTime() {
        assertThatThrownBy(() -> new Printer(" ", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.PRINTER_NAME_REQUIRED);
        Printer printer = new Printer("Printer", null, null);
        assertThatThrownBy(() -> printer.addPrintMinutes(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.PRINT_MINUTES_MUST_BE_POSITIVE);
        assertThatThrownBy(() -> printer.addAmsSlot(5, Material.PLA, "Black", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.FILAMENT_SLOT_OUT_OF_RANGE);
    }
}
