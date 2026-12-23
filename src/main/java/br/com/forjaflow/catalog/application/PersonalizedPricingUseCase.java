package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.dto.PersonalizedPriceResult;
import br.com.forjaflow.catalog.application.dto.PersonalizedPricingInput;
import br.com.forjaflow.catalog.application.port.outbound.PersonalizedPricingPort;
import br.com.forjaflow.catalog.application.port.outbound.ProductPort;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.PersonalizedPricing;
import br.com.forjaflow.catalog.domain.PersonalizedSupply;
import br.com.forjaflow.catalog.domain.Product;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class PersonalizedPricingUseCase {
    private final PersonalizedPricingCalculator calculator;
    private final CatalogSkuGenerator skus;
    private final ProductPort products;
    private final PersonalizedPricingPort pricing;

    @Transactional(readOnly = true)
    public PersonalizedPriceResult simulate(PersonalizedPricingInput input) {
        return calculator.calculate(input);
    }

    public PersonalizedPriceResult save(PersonalizedPricingInput input) {
        PersonalizedPriceResult result = calculator.calculate(input);
        Product product = products.save(new Product(
                skus.next(CatalogSegment.PERSONALIZADOS, input.name()),
                input.name(), CatalogSegment.PERSONALIZADOS));
        List<PersonalizedSupply> supplies = input.supplies().stream()
                .map(PersonalizedPricingInput.SupplyInput::toDomain)
                .toList();
        PersonalizedPricing saved = pricing.save(new PersonalizedPricing(product, supplies,
                input.packagingCost(), input.otherCost(), input.commissionPercent(),
                input.fixedMarketplaceFee(), input.targetMarginPercent()));
        return withProduct(result, saved.getProduct().getId(), saved.getProduct().getSku());
    }

    @Transactional(readOnly = true)
    public PersonalizedPriceResult get(UUID productId) {
        PersonalizedPricing saved = pricing.findByProductId(productId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Personalized pricing not found for product " + productId));
        PersonalizedPricingInput input = new PersonalizedPricingInput(saved.getProduct().getName(),
                saved.getSupplies().stream().map(supply -> new PersonalizedPricingInput.SupplyInput(
                        supply.getName(), supply.getQuantity(), supply.getUnitCost())).toList(),
                saved.getPackagingCost(), saved.getOtherCost(), saved.getCommissionPercent(),
                saved.getFixedMarketplaceFee(), saved.getTargetMarginPercent());
        return withProduct(calculator.calculate(input), saved.getProduct().getId(), saved.getProduct().getSku());
    }

    private static PersonalizedPriceResult withProduct(
            PersonalizedPriceResult result, UUID productId, String sku) {
        return new PersonalizedPriceResult(productId, sku, result.name(), result.supplies(),
                result.suppliesCost(), result.packagingCost(), result.otherCost(), result.baseCost(),
                result.commissionPercent(), result.commissionValue(), result.fixedMarketplaceFee(),
                result.targetMarginPercent(), result.suggestedPrice(), result.estimatedProfit());
    }
}
