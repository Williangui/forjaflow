package br.com.forjaflow.catalog.adapter.inbound.web;

import br.com.forjaflow.catalog.application.PricingUseCase;
import br.com.forjaflow.catalog.application.PricingSettingsUseCase;
import br.com.forjaflow.catalog.application.dto.PriceInput;
import br.com.forjaflow.catalog.application.dto.PriceResult;
import br.com.forjaflow.catalog.adapter.inbound.web.dto.PriceRequest;
import br.com.forjaflow.catalog.adapter.inbound.web.dto.PriceResponse;
import br.com.forjaflow.catalog.adapter.inbound.web.dto.PricingSettingsRequest;
import br.com.forjaflow.catalog.application.dto.PricingSettingsView;
import br.com.forjaflow.inventory.application.port.outbound.FilamentSpoolPort;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@RestController
@RequestMapping("/api/v1/pricing")
@RequiredArgsConstructor
public class PricingController {
    private final PricingUseCase pricing;
    private final PricingSettingsUseCase settings;
    private final FilamentSpoolPort spools;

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
        PriceInput input = new PriceInput(
                BigDecimal.ZERO, BigDecimal.ZERO, request.packagingCost(),
                request.otherCost(), request.printerPowerWatts(), request.printMinutes(),
                request.electricityRatePerKwh(), request.machineCostPerHour(),
                request.commissionPercent(), request.fixedMarketplaceFee(),
                request.targetMarginPercent());
        PriceResult result;
        if (request.filaments() != null) {
            if (request.filaments().isEmpty()) {
                throw new IllegalArgumentException("Informe pelo menos um filamento cadastrado.");
            }
            BigDecimal filamentCost = request.filaments().stream().map(filament -> {
                var spool = spools.findById(filament.spoolId())
                        .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                                "Bobina cadastrada não encontrada: " + filament.spoolId()));
                if (spool.getInitialGrams().signum() <= 0) {
                    throw new IllegalArgumentException("A bobina precisa ter peso inicial maior que zero.");
                }
                return filament.grams().multiply(spool.getPurchaseCost())
                        .divide(spool.getInitialGrams(), 8, RoundingMode.HALF_UP);
            }).reduce(BigDecimal.ZERO, BigDecimal::add);
            result = pricing.calculate(input, filamentCost);
        } else {
            if (request.filamentGrams() == null || request.filamentCostPerKg() == null) {
                throw new IllegalArgumentException("Informe os filamentos cadastrados e suas quantidades.");
            }
            input = new PriceInput(
                    request.filamentGrams(), request.filamentCostPerKg(), request.packagingCost(),
                    request.otherCost(), request.printerPowerWatts(), request.printMinutes(),
                    request.electricityRatePerKwh(), request.machineCostPerHour(),
                    request.commissionPercent(), request.fixedMarketplaceFee(),
                    request.targetMarginPercent());
            result = pricing.calculate(input);
        }
        return new PriceResponse(result.filamentCost(), result.energyCost(), result.machineCost(),
                result.baseCost(), result.suggestedPrice(),
                result.marketplaceCommission(), result.estimatedProfit());
    }
}
