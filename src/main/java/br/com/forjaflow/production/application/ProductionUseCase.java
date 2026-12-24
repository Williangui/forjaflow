package br.com.forjaflow.production.application;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovement;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovementDirection;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovementType;
import br.com.forjaflow.inventory.domain.FinishedGoodsStock;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsMovementPort;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsStockPort;
import br.com.forjaflow.inventory.application.port.outbound.FilamentSpoolPort;
import br.com.forjaflow.inventory.application.InventoryUseCase;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderItemPort;
import br.com.forjaflow.production.domain.*;
import br.com.forjaflow.production.application.port.outbound.MaintenanceTaskPort;
import br.com.forjaflow.production.application.port.outbound.PrinterHourLogPort;
import br.com.forjaflow.production.application.port.outbound.PrinterPort;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderEventPort;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderPort;
import br.com.forjaflow.production.application.port.outbound.ProductionScrapPort;
import br.com.forjaflow.production.application.dto.AmsSlotInput;
import br.com.forjaflow.production.application.dto.AmsSlotView;
import br.com.forjaflow.production.application.dto.MaintenanceView;
import br.com.forjaflow.production.application.dto.PrinterView;
import br.com.forjaflow.production.application.dto.ProductionView;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class ProductionUseCase {
    private final PrinterPort printers;
    private final ProductionOrderPort productionOrders;
    private final ProductionOrderEventPort events;
    private final ProductVariationPort variations;
    private final MarketplaceOrderItemPort orderItems;
    private final FinishedGoodsStockPort finishedGoods;
    private final FinishedGoodsMovementPort finishedMovements;
    private final FilamentSpoolPort spools;
    private final MaintenanceTaskPort maintenance;
    private final PrinterHourLogPort hourLogs;
    private final ProductionScrapPort scrap;
    private final InventoryUseCase inventory;

    public PrinterView createPrinter(String name, String model, String serialNumber, BigDecimal averagePowerWatts) {
        return PrinterView.from(printers.save(new Printer(name, model, serialNumber, averagePowerWatts)));
    }

    public PrinterView createPrinter(String name, String model, String serialNumber) {
        return createPrinter(name, model, serialNumber, null);
    }

    public PrinterView updatePrinter(UUID printerId, String name, String model, String serialNumber,
                                     BigDecimal averagePowerWatts) {
        Printer printer = printers.findById(printerId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.PRINTER_NOT_FOUND, printerId)));
        printer.updateDetails(name, model, serialNumber, averagePowerWatts);
        return PrinterView.from(printer);
    }

    @Transactional(readOnly = true)
    public List<PrinterView> listPrinters() {
        return printers.findAll().stream().map(PrinterView::from).toList();
    }

    public PrinterView replaceAmsSlots(UUID printerId, List<AmsSlotInput> slots) {
        Printer printer = printers.findById(printerId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(ErrorMessages.PRINTER_NOT_FOUND, printerId)));
        List<PrinterAmsSlotInput> slotInputs = slots.stream().map(slot -> {
            FilamentSpool spool = slot.spoolId() == null ? null : spools.findById(slot.spoolId())
                    .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                            ErrorMessages.FILAMENT_SPOOL_NOT_FOUND, slot.spoolId())));
            return new PrinterAmsSlotInput(slot.slotNumber(), slot.material(), slot.color(), spool);
        }).toList();
        printer.replaceAmsSlots(slotInputs);
        return PrinterView.from(printer);
    }

    public ProductionView createProductionOrder(String orderNumber, UUID variationId, UUID orderItemId,
                                                int quantity, Instant dueAt, Integer plannedMinutes, String notes) {
        var variation = variations.findById(variationId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.PRODUCT_VARIATION_NOT_FOUND, variationId)));
        MarketplaceOrderItem orderItem = orderItemId == null ? null : orderItems.findById(orderItemId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.MARKETPLACE_ORDER_ITEM_NOT_FOUND, orderItemId)));
        return ProductionView.from(productionOrders.save(new ProductionOrder(
                orderNumber, orderItem, variation, quantity, dueAt, plannedMinutes, notes)));
    }

    @Transactional(readOnly = true)
    public List<ProductionView> listProductionOrders(ProductionStatus status) {
        List<ProductionOrder> result = status == null
                ? productionOrders.findAllByOrderByCreatedAtDesc()
                : productionOrders.findByStatusOrderByDueAtAsc(status);
        return result.stream().map(ProductionView::from).toList();
    }

    public ProductionView assignPrinter(UUID id, UUID printerId) {
        ProductionOrder order = findProductionOrder(id);
        if (order.getVariation().getSegment() == br.com.forjaflow.catalog.domain.CatalogSegment.PERSONALIZADOS) {
            throw new IllegalArgumentException("Ordens de personalizados não usam impressoras.");
        }
        Printer printer = printers.findById(printerId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(ErrorMessages.PRINTER_NOT_FOUND, printerId)));
        order.assignPrinter(printer);
        return ProductionView.from(productionOrders.save(order));
    }

    public ProductionView changeProductionStatus(UUID id, ProductionStatus status, String note) {
        ProductionOrder order = findProductionOrder(id);
        ProductionStatus previous = order.transitionTo(status, note);
        events.save(new ProductionOrderEvent(order, previous, status, note));
        if (status == ProductionStatus.READY_FOR_PICKUP) {
            addFinishedGoods(order.getVariation(), order.getQuantity(), order.getId(), BusinessCodes.PRODUCTION);
        }
        if (status == ProductionStatus.SHIPPED) {
            removeFinishedGoods(order.getVariation(), order.getQuantity(), order.getId(), BusinessCodes.PRODUCTION_ORDER);
        }
        if (order.getOrderItem() != null) {
            var marketplaceOrder = order.getOrderItem().getOrder();
            if (status == ProductionStatus.PRINTING && marketplaceOrder.getStatus() == MarketplaceOrderStatus.APPROVED) {
                marketplaceOrder.transitionTo(MarketplaceOrderStatus.IN_PRODUCTION);
            } else if (status == ProductionStatus.READY_FOR_PICKUP
                    && marketplaceOrder.getStatus() == MarketplaceOrderStatus.IN_PRODUCTION
                    && allOrderItemsIn(marketplaceOrder.getId(), marketplaceOrder.getItems().size(),
                    List.of(ProductionStatus.READY_FOR_PICKUP, ProductionStatus.SHIPPED))) {
                marketplaceOrder.transitionTo(MarketplaceOrderStatus.READY_TO_SHIP);
            } else if (status == ProductionStatus.SHIPPED
                    && marketplaceOrder.getStatus() == MarketplaceOrderStatus.READY_TO_SHIP
                    && allOrderItemsIn(marketplaceOrder.getId(), marketplaceOrder.getItems().size(),
                    List.of(ProductionStatus.SHIPPED))) {
                marketplaceOrder.transitionTo(MarketplaceOrderStatus.SHIPPED);
            }
        }
        return ProductionView.from(order);
    }

    public void recordPrintTime(UUID id, int minutes, String note) {
        ProductionOrder order = findProductionOrder(id);
        if (order.getVariation().getSegment() == br.com.forjaflow.catalog.domain.CatalogSegment.PERSONALIZADOS) {
            throw new IllegalArgumentException("Ordens de personalizados não registram tempo de impressão.");
        }
        if (order.getPrinterId() == null) throw new IllegalArgumentException(ErrorMessages.ASSIGN_PRINTER_BEFORE_PRINT_TIME);
        Printer printer = printers.findById(order.getPrinterId()).orElseThrow();
        order.recordActualPrintMinutes(minutes);
        printer.addPrintMinutes(minutes);
        hourLogs.save(new PrinterHourLog(printer, order, minutes, note));
    }

    public void recordScrap(UUID productionOrderId, UUID spoolId, BigDecimal grams, String reason) {
        ProductionOrder order = findProductionOrder(productionOrderId);
        FilamentSpool spool = spools.findById(spoolId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.FILAMENT_SPOOL_NOT_FOUND, spoolId)));
        inventory.registerMovement(spoolId, br.com.forjaflow.inventory.domain.StockMovementType.LOSS,
                grams, null, BusinessCodes.PRODUCTION_SCRAP, order.getId(), reason);
        scrap.save(new ProductionScrap(order, spool, grams, reason));
    }

    public MaintenanceView createMaintenance(UUID printerId, String title, String description, Long intervalMinutes, Instant dueAt) {
        Printer printer = printers.findById(printerId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(ErrorMessages.PRINTER_NOT_FOUND, printerId)));
        return MaintenanceView.from(maintenance.save(new MaintenanceTask(printer, title, description, intervalMinutes, dueAt)));
    }

    @Transactional(readOnly = true)
    public List<MaintenanceView> listMaintenance(UUID printerId) {
        return maintenance.findByPrinterIdOrderByDueAtAsc(printerId).stream().map(MaintenanceView::from).toList();
    }

    public MaintenanceView completeMaintenance(UUID id) {
        MaintenanceTask task = maintenance.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.MAINTENANCE_TASK_NOT_FOUND, id)));
        task.complete();
        return MaintenanceView.from(task);
    }

    private ProductionOrder findProductionOrder(UUID id) {
        return productionOrders.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.PRODUCTION_ORDER_NOT_FOUND, id)));
    }

    private boolean allOrderItemsIn(UUID orderId, int orderItemCount, List<ProductionStatus> statuses) {
        return productionOrders.countOrderItemsInStatuses(orderId, statuses) >= orderItemCount;
    }

    private void addFinishedGoods(br.com.forjaflow.catalog.domain.ProductVariation variation, int quantity,
                                  UUID refId, String refType) {
        FinishedGoodsStock stock = finishedGoods.findByVariationIdForUpdate(variation.getId())
                .orElseGet(() -> finishedGoods.save(new FinishedGoodsStock(variation, 0)));
        stock.add(quantity);
        finishedMovements.save(new FinishedGoodsMovement(variation, FinishedGoodsMovementType.PRODUCTION,
                FinishedGoodsMovementDirection.IN, quantity, refType, refId, null));
    }

    private void removeFinishedGoods(br.com.forjaflow.catalog.domain.ProductVariation variation, int quantity,
                                     UUID refId, String refType) {
        FinishedGoodsStock stock = finishedGoods.findByVariationIdForUpdate(variation.getId())
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.FINISHED_GOODS_STOCK_NOT_FOUND));
        stock.remove(quantity);
        finishedMovements.save(new FinishedGoodsMovement(variation, FinishedGoodsMovementType.SALE,
                FinishedGoodsMovementDirection.OUT, quantity, refType, refId, null));
    }

}
