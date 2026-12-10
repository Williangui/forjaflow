package br.com.forjaflow.inventory.adapter.inbound.web;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.inventory.domain.StockMovement;
import br.com.forjaflow.inventory.domain.StockMovementType;
import br.com.forjaflow.inventory.application.InventoryUseCase;
import br.com.forjaflow.inventory.application.SpoolPurchaseUseCase;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.CreateSpoolRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.MovementRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.MovementResponse;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SpoolResponse;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.UpdateSpoolRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryUseCase inventory;
    private final SpoolPurchaseUseCase spoolPurchases;

    @PostMapping("/spools")
    @ResponseStatus(HttpStatus.CREATED)
    public SpoolResponse createSpool(@Valid @RequestBody CreateSpoolRequest request) {
        return SpoolResponse.from(spoolPurchases.registerPurchase(
                request.code(),
                request.brand(),
                request.material(),
                request.color(),
                request.initialGrams(),
                request.minimumAlertGrams(),
                request.purchaseCost()
        ));
    }

    @GetMapping("/spools")
    public List<SpoolResponse> listSpools() {
        return inventory.listSpools().stream().map(SpoolResponse::from).toList();
    }

    @GetMapping("/spools/{spoolId}")
    public SpoolResponse getSpool(@PathVariable UUID spoolId) {
        return SpoolResponse.from(inventory.getSpool(spoolId));
    }

    @PutMapping("/spools/{spoolId}")
    public SpoolResponse updateSpool(
            @PathVariable UUID spoolId,
            @Valid @RequestBody UpdateSpoolRequest request
    ) {
        return SpoolResponse.from(inventory.updateSpool(
                spoolId,
                request.code(),
                request.brand(),
                request.material(),
                request.color(),
                request.initialGrams(),
                request.minimumAlertGrams(),
                request.purchaseCost()
        ));
    }

    @GetMapping("/spools/{spoolId}/movements")
    public List<MovementResponse> listMovements(@PathVariable UUID spoolId) {
        return inventory.listMovements(spoolId).stream().map(MovementResponse::from).toList();
    }

    @PostMapping("/spools/{spoolId}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public MovementResponse registerMovement(
            @PathVariable UUID spoolId,
            @Valid @RequestBody MovementRequest request
    ) {
        return MovementResponse.from(inventory.registerMovement(
                spoolId,
                request.type(),
                request.grams(),
                request.direction(),
                request.referenceType(),
                request.referenceId(),
                request.note()
        ));
    }

}
