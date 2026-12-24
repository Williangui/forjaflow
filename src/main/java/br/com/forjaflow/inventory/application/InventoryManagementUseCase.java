package br.com.forjaflow.inventory.application;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovement;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovementDirection;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovementType;
import br.com.forjaflow.inventory.domain.FinishedGoodsStock;
import br.com.forjaflow.inventory.domain.SecondarySupply;
import br.com.forjaflow.inventory.domain.SupplyCharacteristicCategory;
import br.com.forjaflow.inventory.domain.SupplyCharacteristicValue;
import br.com.forjaflow.inventory.domain.SecondarySupplyMovement;
import br.com.forjaflow.inventory.domain.SecondarySupplyMovementDirection;
import br.com.forjaflow.inventory.domain.SecondarySupplyMovementType;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsMovementPort;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsStockPort;
import br.com.forjaflow.inventory.application.port.outbound.SecondarySupplyMovementPort;
import br.com.forjaflow.inventory.application.port.outbound.SecondarySupplyPort;
import br.com.forjaflow.inventory.application.port.outbound.SupplyCharacteristicCategoryPort;
import br.com.forjaflow.inventory.application.port.outbound.SupplyCharacteristicValuePort;
import br.com.forjaflow.inventory.application.dto.FinishedGoodsView;
import br.com.forjaflow.inventory.application.dto.SupplyView;
import br.com.forjaflow.inventory.application.dto.SupplyCharacteristicCategoryView;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class InventoryManagementUseCase {
    private final SecondarySupplyPort supplies;
    private final SecondarySupplyMovementPort supplyMovements;
    private final FinishedGoodsStockPort finishedGoods;
    private final FinishedGoodsMovementPort finishedMovements;
    private final ProductVariationPort variations;
    private final SupplyCharacteristicCategoryPort characteristicCategories;
    private final SupplyCharacteristicValuePort characteristicValues;
    private final SupplySkuGenerator supplySkus;

    public SupplyView createSupply(String name, String unit, BigDecimal minimumQuantity,
                                   BigDecimal unitCost, UUID characteristicValueId) {
        SupplyCharacteristicValue characteristicValue = characteristicValueId == null ? null
                : characteristicValues.findById(characteristicValueId).orElseThrow(() -> new EntityNotFoundException(
                        "Valor de característica não encontrado: " + characteristicValueId));
        return SupplyView.from(supplies.save(new SecondarySupply(supplySkus.next(name), name, unit,
                minimumQuantity == null ? BigDecimal.ZERO : minimumQuantity,
                unitCost == null ? BigDecimal.ZERO : unitCost, characteristicValue)));
    }

    public SupplyCharacteristicCategoryView createSupplyCharacteristicCategory(String name) {
        if (name != null && characteristicCategories.findByNameIgnoreCase(name.trim()).isPresent()) {
            throw new IllegalArgumentException("Já existe uma categoria com esse nome.");
        }
        return SupplyCharacteristicCategoryView.from(characteristicCategories.save(
                new SupplyCharacteristicCategory(name)));
    }

    public List<SupplyCharacteristicCategoryView> listSupplyCharacteristicCategories() {
        return characteristicCategories.findAllByOrderByNameAsc().stream()
                .map(SupplyCharacteristicCategoryView::from).toList();
    }

    public SupplyCharacteristicCategoryView addSupplyCharacteristicValue(UUID categoryId, String value) {
        SupplyCharacteristicCategory category = characteristicCategories.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException("Categoria de característica não encontrada: " + categoryId));
        if (value != null && characteristicValues.findByCategory_IdAndValueIgnoreCase(categoryId, value.trim()).isPresent()) {
            throw new IllegalArgumentException("Esse valor já existe nessa categoria.");
        }
        characteristicValues.save(category.addValue(value));
        return SupplyCharacteristicCategoryView.from(category);
    }

    @Transactional(readOnly = true)
    public List<SupplyView> listSupplies() {
        return supplies.findAllByOrderByNameAsc().stream().map(SupplyView::from).toList();
    }

    public SupplyView moveSupply(UUID id, SecondarySupplyMovementType type, BigDecimal amount,
                                 String direction, String note) {
        SecondarySupply supply = supplies.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.SECONDARY_SUPPLY_NOT_FOUND, id)));
        SecondarySupplyMovementDirection movementDirection = switch (type) {
            case PURCHASE, RETURN -> SecondarySupplyMovementDirection.IN;
            case CONSUMPTION, LOSS -> SecondarySupplyMovementDirection.OUT;
            case ADJUSTMENT -> {
                if (!BusinessCodes.INVENTORY_IN.equals(direction) && !BusinessCodes.INVENTORY_OUT.equals(direction)) {
                    throw new IllegalArgumentException(ErrorMessages.ADJUSTMENT_DIRECTION_INVALID);
                }
                yield SecondarySupplyMovementDirection.valueOf(direction);
            }
        };
        if (type != SecondarySupplyMovementType.ADJUSTMENT && direction != null) {
            throw new IllegalArgumentException(ErrorMessages.ADJUSTMENT_DIRECTION_ONLY);
        }
        supply.move(amount, movementDirection == SecondarySupplyMovementDirection.IN);
        supplyMovements.save(new SecondarySupplyMovement(supply, type, movementDirection, amount, null, null, note));
        return SupplyView.from(supply);
    }

    @Transactional(readOnly = true)
    public List<FinishedGoodsView> listFinishedGoods() {
        return finishedGoods.findAll().stream().map(FinishedGoodsView::from).toList();
    }

    public FinishedGoodsView adjustFinishedGoods(UUID variationId, int quantity, boolean inbound, String note) {
        var variation = variations.findById(variationId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.PRODUCT_VARIATION_NOT_FOUND, variationId)));
        FinishedGoodsStock stock = finishedGoods.findByVariationIdForUpdate(variationId)
                .orElseGet(() -> finishedGoods.save(new FinishedGoodsStock(variation, 0)));
        FinishedGoodsMovementDirection direction = inbound
                ? FinishedGoodsMovementDirection.IN : FinishedGoodsMovementDirection.OUT;
        if (inbound) stock.add(quantity); else stock.remove(quantity);
        finishedMovements.save(new FinishedGoodsMovement(variation, FinishedGoodsMovementType.ADJUSTMENT,
                direction, quantity, BusinessCodes.MANUAL_ADJUSTMENT, null, note));
        return FinishedGoodsView.from(stock);
    }

    public FinishedGoodsView setFinishedGoodsMinimum(UUID variationId, int minimumQuantity) {
        if (minimumQuantity < 0) throw new IllegalArgumentException(ErrorMessages.MINIMUM_QUANTITY_CANNOT_BE_NEGATIVE);
        FinishedGoodsStock stock = finishedGoods.findByVariationIdForUpdate(variationId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.FINISHED_GOODS_STOCK_NOT_FOUND));
        stock.setMinimumQuantity(minimumQuantity);
        return FinishedGoodsView.from(stock);
    }

}
