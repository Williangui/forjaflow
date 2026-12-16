package br.com.forjaflow.inventory.adapter.inbound.web;

import br.com.forjaflow.inventory.domain.SecondarySupplyMovement;
import br.com.forjaflow.inventory.application.InventoryManagementUseCase;
import br.com.forjaflow.inventory.application.dto.FinishedGoodsView;
import br.com.forjaflow.inventory.application.dto.SupplyView;
import br.com.forjaflow.inventory.application.dto.SupplyCharacteristicCategoryView;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.FinishedGoodsRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.MinimumStockRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyCharacteristicCategoryRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyCharacteristicValueRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyMovementRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class ErpInventoryController {
    private final InventoryManagementUseCase inventory;

    @PostMapping("/supplies")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public SupplyView createSupply(@Valid @RequestBody SupplyRequest request) {
        return inventory.createSupply(request.sku(), request.name(), request.unit(),
                request.minimumQuantity(), request.unitCost(), request.characteristicValueId());
    }

    @PostMapping("/supply-characteristics/categories")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public SupplyCharacteristicCategoryView createSupplyCharacteristicCategory(
            @Valid @RequestBody SupplyCharacteristicCategoryRequest request) {
        return inventory.createSupplyCharacteristicCategory(request.name());
    }

    @GetMapping("/supply-characteristics/categories")
    public List<SupplyCharacteristicCategoryView> listSupplyCharacteristicCategories() {
        return inventory.listSupplyCharacteristicCategories();
    }

    @PostMapping("/supply-characteristics/categories/{categoryId}/values")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public SupplyCharacteristicCategoryView addSupplyCharacteristicValue(
            @PathVariable UUID categoryId, @Valid @RequestBody SupplyCharacteristicValueRequest request) {
        return inventory.addSupplyCharacteristicValue(categoryId, request.value());
    }

    @GetMapping("/supplies")
    public List<SupplyView> listSupplies() {
        return inventory.listSupplies();
    }

    @PostMapping("/supplies/{id}/movements")
    public SupplyView moveSupply(@PathVariable UUID id, @Valid @RequestBody SupplyMovementRequest request) {
        return inventory.moveSupply(id, request.type(), request.quantity(), request.direction(), request.note());
    }

    @GetMapping("/finished-goods")
    public List<FinishedGoodsView> listFinishedGoods() {
        return inventory.listFinishedGoods();
    }

    @PostMapping("/finished-goods/movements")
    public FinishedGoodsView adjustFinishedGoods(@Valid @RequestBody FinishedGoodsRequest request) {
        return inventory.adjustFinishedGoods(request.variationId(), request.quantity(), request.inbound(), request.note());
    }

    @org.springframework.web.bind.annotation.PutMapping("/finished-goods/{variationId}/minimum")
    public FinishedGoodsView setFinishedGoodsMinimum(
            @PathVariable UUID variationId, @Valid @RequestBody MinimumStockRequest request) {
        return inventory.setFinishedGoodsMinimum(variationId, request.minimumQuantity());
    }

}
