package br.com.forjaflow.catalog.adapter.inbound.web;

import br.com.forjaflow.catalog.application.PricingUseCase;
import br.com.forjaflow.catalog.application.PricingSettingsUseCase;
import br.com.forjaflow.catalog.application.dto.PriceInput;
import br.com.forjaflow.catalog.application.dto.PriceResult;
import br.com.forjaflow.catalog.adapter.inbound.web.dto.PriceRequest;
import br.com.forjaflow.catalog.adapter.inbound.web.dto.PriceResponse;
import br.com.forjaflow.catalog.adapter.inbound.web.dto.PricingSettingsRequest;
import br.com.forjaflow.catalog.application.dto.PricingSettingsView;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/pricing")
@RequiredArgsConstructor
public class PricingController {
    private final PricingUseCase pricing;
    private final PricingSettingsUseCase settings;

    @GetMapping("/settings")
    public PricingSettingsView getSettings() {
        return settings.get();
    }

    @PutMapping("/settings")
    public PricingSettingsView updateSettings(@Valid @RequestBody PricingSettingsRequest request) {
        return settings.update(
                request.packagingCost(),
                request.otherCost(),
                request.electricityRatePerKwh(),
                request.machineCostPerHour(),
                request.commissionPercent(),
                request.fixedMarketplaceFee(),
                request.targetMarginPercent()
        );
    }

    @PostMapping("/calculate")
    public PriceResponse calculate(@Valid @RequestBody PriceRequest request) {
        PriceResult result = pricing.calculate(new PriceInput(
                request.filamentGrams(), request.filamentCostPerKg(), request.packagingCost(),
                request.otherCost(), request.printerPowerWatts(), request.printMinutes(),
                request.electricityRatePerKwh(), request.machineCostPerHour(),
                request.commissionPercent(), request.fixedMarketplaceFee(),
                request.targetMarginPercent()));
        return new PriceResponse(result.filamentCost(), result.energyCost(), result.machineCost(),
                result.baseCost(), result.suggestedPrice(),
                result.marketplaceCommission(), result.estimatedProfit());
    }
}
