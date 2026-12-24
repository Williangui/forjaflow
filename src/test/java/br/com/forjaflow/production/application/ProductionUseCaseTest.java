package br.com.forjaflow.production.application;

import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.Product;
import br.com.forjaflow.inventory.application.InventoryUseCase;
import br.com.forjaflow.inventory.application.port.outbound.FilamentSpoolPort;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsMovementPort;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsStockPort;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.inventory.domain.FinishedGoodsStock;
import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderItemPort;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import br.com.forjaflow.production.application.dto.AmsSlotInput;
import br.com.forjaflow.production.application.port.outbound.MaintenanceTaskPort;
import br.com.forjaflow.production.application.port.outbound.PrinterHourLogPort;
import br.com.forjaflow.production.application.port.outbound.PrinterPort;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderEventPort;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderPort;
import br.com.forjaflow.production.application.port.outbound.ProductionScrapPort;
import br.com.forjaflow.production.domain.MaintenanceTask;
import br.com.forjaflow.production.domain.Printer;
import br.com.forjaflow.production.domain.ProductionOrder;
import br.com.forjaflow.production.domain.ProductionStatus;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductionUseCaseTest {
    private final PrinterPort printers = mock(PrinterPort.class);
    private final ProductionOrderPort productionOrders = mock(ProductionOrderPort.class);
    private final ProductionOrderEventPort events = mock(ProductionOrderEventPort.class);
    private final ProductVariationPort variations = mock(ProductVariationPort.class);
    private final MarketplaceOrderItemPort orderItems = mock(MarketplaceOrderItemPort.class);
    private final FinishedGoodsStockPort finishedGoods = mock(FinishedGoodsStockPort.class);
    private final FinishedGoodsMovementPort finishedMovements = mock(FinishedGoodsMovementPort.class);
    private final FilamentSpoolPort spools = mock(FilamentSpoolPort.class);
    private final MaintenanceTaskPort maintenance = mock(MaintenanceTaskPort.class);
    private final PrinterHourLogPort hourLogs = mock(PrinterHourLogPort.class);
    private final ProductionScrapPort scrap = mock(ProductionScrapPort.class);
    private final InventoryUseCase inventory = mock(InventoryUseCase.class);
    private final ProductionUseCase useCase = new ProductionUseCase(printers, productionOrders, events, variations,
            orderItems, finishedGoods, finishedMovements, spools, maintenance, hourLogs, scrap, inventory);

    @BeforeEach
    void setUp() {
        reset(printers, productionOrders, events, variations, orderItems, finishedGoods, finishedMovements,
                spools, maintenance, hourLogs, scrap, inventory);
        when(printers.save(any(Printer.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productionOrders.save(any(ProductionOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(events.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(finishedGoods.save(any(FinishedGoodsStock.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(finishedMovements.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(maintenance.save(any(MaintenanceTask.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(hourLogs.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(scrap.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsListsAndConfiguresPrinters() {
        Printer printer = new Printer("Bambu A1", "A1", "SERIAL-1");
        UUID printerId = UUID.randomUUID();
        when(printers.findAll()).thenReturn(List.of(printer));
        when(printers.findById(printerId)).thenReturn(Optional.of(printer));

        assertThat(useCase.createPrinter("Bambu A1", "A1", "SERIAL-1").name()).isEqualTo("Bambu A1");
        assertThat(useCase.listPrinters()).hasSize(1);
        assertThat(useCase.replaceAmsSlots(printerId, List.of(
                new AmsSlotInput(1, Material.PLA, "Black", null))).amsSlots()).hasSize(1);
    }

    @Test
    void rejectsUnknownPrintersAndSpoolsDuringAmsConfiguration() {
        UUID printerId = UUID.randomUUID();
        when(printers.findById(printerId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.replaceAmsSlots(printerId, List.of()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(printerId.toString());

        Printer printer = new Printer("Printer", null, null);
        when(printers.findById(printerId)).thenReturn(Optional.of(printer));
        UUID spoolId = UUID.randomUUID();
        when(spools.findById(spoolId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.replaceAmsSlots(printerId, List.of(
                new AmsSlotInput(1, Material.PLA, null, spoolId))))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(spoolId.toString());
    }

    @Test
    void createsAndListsProductionOrdersAndAssignsPrinters() {
        UUID variationId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        ProductVariation variation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(variationId);
        when(variations.findById(variationId)).thenReturn(Optional.of(variation));
        when(productionOrders.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(productionOrders.findByStatusOrderByDueAtAsc(ProductionStatus.QUEUED)).thenReturn(List.of());
        ProductionOrder order = new ProductionOrder("PO-1", null, variation, 1, null, 20, null);
        when(productionOrders.findById(orderId)).thenReturn(Optional.of(order));
        Printer printer = new Printer("Printer", null, null);
        UUID printerId = UUID.randomUUID();
        when(printers.findById(printerId)).thenReturn(Optional.of(printer));

        assertThat(useCase.createProductionOrder("PO-1", variationId, null, 1, null, 20, null).status())
                .isEqualTo(ProductionStatus.QUEUED);
        assertThat(useCase.listProductionOrders(null)).isEmpty();
        assertThat(useCase.listProductionOrders(ProductionStatus.QUEUED)).isEmpty();
        assertThat(useCase.assignPrinter(orderId, printerId).printerId()).isNull();
    }

    @Test
    void rejectsMissingVariationsOrdersAndPrinters() {
        UUID variationId = UUID.randomUUID();
        when(variations.findById(variationId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.createProductionOrder("PO", variationId, null, 1, null, 1, null))
                .isInstanceOf(EntityNotFoundException.class);

        UUID orderId = UUID.randomUUID();
        when(productionOrders.findById(orderId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.assignPrinter(orderId, UUID.randomUUID()))
                .isInstanceOf(EntityNotFoundException.class);

        ProductVariation variation = mock(ProductVariation.class);
        ProductionOrder order = new ProductionOrder("PO-2", null, variation, 1, null, 1, null);
        when(productionOrders.findById(orderId)).thenReturn(Optional.of(order));
        UUID printerId = UUID.randomUUID();
        when(printers.findById(printerId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.assignPrinter(orderId, printerId))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void assignsPrinterToAnOrderAlreadyPrintingAndRejectsPrintersForPersonalizedOrders() {
        UUID orderId = UUID.randomUUID();
        UUID printerId = UUID.randomUUID();
        ProductVariation threeDVariation = mock(ProductVariation.class);
        when(threeDVariation.getId()).thenReturn(UUID.randomUUID());
        ProductionOrder printing = new ProductionOrder("PO-PRINTING", null, threeDVariation,
                1, null, 40, null);
        printing.transitionTo(ProductionStatus.PRINTING, null);
        Printer printer = mock(Printer.class);
        when(printer.getId()).thenReturn(printerId);
        when(productionOrders.findById(orderId)).thenReturn(Optional.of(printing));
        when(printers.findById(printerId)).thenReturn(Optional.of(printer));

        assertThat(useCase.assignPrinter(orderId, printerId).printerId()).isEqualTo(printerId);
        verify(productionOrders).save(printing);

        Product personalized = new Product("CUSTOM", "Personalizado", CatalogSegment.PERSONALIZADOS);
        personalized.addVariation("CUSTOM-V1", "Peça");
        ProductVariation personalizedVariation = personalized.getVariations().iterator().next();
        ProductionOrder customOrder = new ProductionOrder("PO-CUSTOM", null,
                personalizedVariation, 1, null, null, null);
        UUID customOrderId = UUID.randomUUID();
        when(productionOrders.findById(customOrderId)).thenReturn(Optional.of(customOrder));

        assertThat(customOrder.getStatus()).isEqualTo(ProductionStatus.QUEUED);
        assertThatThrownBy(() -> useCase.assignPrinter(customOrderId, printerId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ordens de personalizados não usam impressoras.");
        assertThatThrownBy(() -> useCase.recordPrintTime(customOrderId, 20, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ordens de personalizados não registram tempo de impressão.");
    }

    @Test
    void recordsPrintTimeScrapAndMaintenance() {
        UUID variationId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID printerId = UUID.randomUUID();
        UUID spoolId = UUID.randomUUID();
        ProductVariation variation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(variationId);
        ProductionOrder order = new ProductionOrder("PO-3", null, variation, 1, null, 20, null);
        Printer printer = mock(Printer.class);
        when(printer.getId()).thenReturn(printerId);
        order.assignPrinter(printer);
        when(productionOrders.findById(orderId)).thenReturn(Optional.of(order));
        when(printers.findById(printerId)).thenReturn(Optional.of(printer));
        when(spools.findById(spoolId)).thenReturn(Optional.of(
                new FilamentSpool("SPOOL", null, Material.PLA, null, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO)));

        useCase.recordPrintTime(orderId, 20, "Run");
        useCase.recordScrap(orderId, spoolId, BigDecimal.ONE, "Support");
        verify(inventory).registerMovement(spoolId,
                br.com.forjaflow.inventory.domain.StockMovementType.LOSS, BigDecimal.ONE,
                null, br.com.forjaflow.shared.BusinessCodes.PRODUCTION_SCRAP, order.getId(), "Support");

        useCase.createMaintenance(printerId, "Clean", null, 100L, Instant.now());
        when(maintenance.findByPrinterIdOrderByDueAtAsc(printerId)).thenReturn(List.of());
        assertThat(useCase.listMaintenance(printerId)).isEmpty();
    }

    @Test
    void rejectsPrintTimeScrapAndMaintenanceWhenRequiredRecordsAreMissing() {
        UUID orderId = UUID.randomUUID();
        when(productionOrders.findById(orderId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.recordPrintTime(orderId, 10, null))
                .isInstanceOf(EntityNotFoundException.class);

        ProductVariation variation = mock(ProductVariation.class);
        ProductionOrder order = new ProductionOrder("PO-4", null, variation, 1, null, 20, null);
        when(productionOrders.findById(orderId)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> useCase.recordPrintTime(orderId, 10, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.ASSIGN_PRINTER_BEFORE_PRINT_TIME);

        UUID spoolId = UUID.randomUUID();
        when(spools.findById(spoolId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.recordScrap(orderId, spoolId, BigDecimal.ONE, "Support"))
                .isInstanceOf(EntityNotFoundException.class);

        UUID printerId = UUID.randomUUID();
        when(printers.findById(printerId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.createMaintenance(printerId, "Clean", null, null, null))
                .isInstanceOf(EntityNotFoundException.class);

        UUID maintenanceId = UUID.randomUUID();
        when(maintenance.findById(maintenanceId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.completeMaintenance(maintenanceId))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void completesMaintenanceAndRejectsShippingWithoutFinishedStock() {
        UUID printerId = UUID.randomUUID();
        UUID maintenanceId = UUID.randomUUID();
        Printer printer = new Printer("Printer", null, null);
        MaintenanceTask task = new MaintenanceTask(printer, "Clean", null, 100L, Instant.now());
        when(maintenance.findById(maintenanceId)).thenReturn(Optional.of(task));

        assertThat(useCase.completeMaintenance(maintenanceId).status())
                .isEqualTo(br.com.forjaflow.production.domain.MaintenanceTaskStatus.COMPLETED);

        UUID variationId = UUID.randomUUID();
        ProductVariation variation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(variationId);
        when(variations.findById(variationId)).thenReturn(Optional.of(variation));
        ProductionOrder order = new ProductionOrder("PO-SHIP", null, variation, 1, null, 20, null);
        UUID orderId = UUID.randomUUID();
        when(productionOrders.findById(orderId)).thenReturn(Optional.of(order));

        useCase.changeProductionStatus(orderId, ProductionStatus.PRINTING, null);
        useCase.changeProductionStatus(orderId, ProductionStatus.POST_PROCESSING, null);
        useCase.changeProductionStatus(orderId, ProductionStatus.PACKING, null);
        useCase.changeProductionStatus(orderId, ProductionStatus.READY_FOR_PICKUP, null);
        assertThatThrownBy(() -> useCase.changeProductionStatus(orderId, ProductionStatus.SHIPPED, null))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage(ErrorMessages.FINISHED_GOODS_STOCK_NOT_FOUND);
    }

    @Test
    void createsProductionOrdersLinkedToMarketplaceItems() {
        UUID variationId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        ProductVariation variation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(variationId);
        MarketplaceOrderItem item = mock(MarketplaceOrderItem.class);
        when(item.getVariation()).thenReturn(variation);
        when(item.getQuantity()).thenReturn(2);
        when(variations.findById(variationId)).thenReturn(Optional.of(variation));
        when(orderItems.findById(itemId)).thenReturn(Optional.of(item));

        assertThat(useCase.createProductionOrder("PO-LINKED", variationId, itemId, 2,
                null, 20, null).orderNumber()).isEqualTo("PO-LINKED");

        UUID missingItemId = UUID.randomUUID();
        when(orderItems.findById(missingItemId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.createProductionOrder("PO-MISSING", variationId, missingItemId,
                2, null, 20, null)).isInstanceOf(EntityNotFoundException.class);
    }
}
