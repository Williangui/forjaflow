package br.com.forjaflow.production.adapter.inbound.web;

import br.com.forjaflow.production.domain.ProductionStatus;
import br.com.forjaflow.production.application.ProductionUseCase;
import br.com.forjaflow.production.application.dto.AmsSlotInput;
import br.com.forjaflow.production.application.dto.MaintenanceView;
import br.com.forjaflow.production.application.dto.PrinterView;
import br.com.forjaflow.production.application.dto.ProductionView;
import br.com.forjaflow.production.adapter.inbound.web.dto.AmsRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.AmsSlotRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.MaintenanceRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.PrinterAssignment;
import br.com.forjaflow.production.adapter.inbound.web.dto.PrinterRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.PrintTimeRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.ProductionRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.ScrapRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.StatusRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProductionController {
    private final ProductionUseCase production;

    @PostMapping("/printers")
    @ResponseStatus(HttpStatus.CREATED)
    public PrinterView createPrinter(@Valid @RequestBody PrinterRequest request) {
        return production.createPrinter(request.name(), request.model(), request.serialNumber(),
                request.averagePowerWatts());
    }

    @GetMapping("/printers")
    public List<PrinterView> listPrinters() {
        return production.listPrinters();
    }

    @PutMapping("/printers/{printerId}")
    public PrinterView updatePrinter(@PathVariable UUID printerId, @Valid @RequestBody PrinterRequest request) {
        return production.updatePrinter(printerId, request.name(), request.model(), request.serialNumber(),
                request.averagePowerWatts());
    }

    @PutMapping("/printers/{printerId}/ams")
    public PrinterView configureAms(@PathVariable UUID printerId,
                                                       @Valid @RequestBody AmsRequest request) {
        List<AmsSlotInput> slots = request.slots().stream()
                .map(slot -> new AmsSlotInput(slot.slotNumber(), slot.material(),
                        slot.color(), slot.spoolId()))
                .toList();
        return production.replaceAmsSlots(printerId, slots);
    }

    @PostMapping("/production-orders")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductionView createProduction(@Valid @RequestBody ProductionRequest request) {
        return production.createProductionOrder(request.orderNumber(), request.variationId(), request.orderItemId(),
                request.quantity(), request.dueAt(), request.plannedPrintMinutes(), request.notes());
    }

    @GetMapping("/production-orders")
    public List<ProductionView> listProduction(@RequestParam(required = false) ProductionStatus status) {
        return production.listProductionOrders(status);
    }

    @PutMapping("/production-orders/{id}/printer")
    public ProductionView assignPrinter(@PathVariable UUID id, @Valid @RequestBody PrinterAssignment request) {
        return production.assignPrinter(id, request.printerId());
    }

    @PutMapping("/production-orders/{id}/status")
    public ProductionView changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return production.changeProductionStatus(id, request.status(), request.note());
    }

    @PostMapping("/production-orders/{id}/print-time")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recordPrintTime(@PathVariable UUID id, @Valid @RequestBody PrintTimeRequest request) {
        production.recordPrintTime(id, request.minutes(), request.note());
    }

    @PostMapping("/production-orders/{id}/scrap")
    @ResponseStatus(HttpStatus.CREATED)
    public void recordScrap(@PathVariable UUID id, @Valid @RequestBody ScrapRequest request) {
        production.recordScrap(id, request.spoolId(), request.grams(), request.reason());
    }

    @PostMapping("/printers/{printerId}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceView createMaintenance(@PathVariable UUID printerId,
                                                               @Valid @RequestBody MaintenanceRequest request) {
        return production.createMaintenance(printerId, request.title(), request.description(),
                request.intervalPrintMinutes(), request.dueAt());
    }

    @GetMapping("/printers/{printerId}/maintenance")
    public List<MaintenanceView> listMaintenance(@PathVariable UUID printerId) {
        return production.listMaintenance(printerId);
    }

    @PutMapping("/maintenance/{id}/complete")
    public MaintenanceView completeMaintenance(@PathVariable UUID id) {
        return production.completeMaintenance(id);
    }

}
