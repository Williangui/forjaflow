package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.dto.PricingSettingsView;
import br.com.forjaflow.catalog.application.port.outbound.PricingSettingsPort;
import br.com.forjaflow.catalog.domain.PricingSettings;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
@RequiredArgsConstructor
public class PricingSettingsUseCase {
    private static final long SETTINGS_ID = 1L;
    private final PricingSettingsPort settings;

    @Transactional(readOnly = true)
    public PricingSettingsView get() {
        return settings.findById(SETTINGS_ID).map(PricingSettingsView::from)
                .orElseThrow(() -> new IllegalStateException(ErrorMessages.PRICING_SETTINGS_NOT_FOUND));
    }

    public PricingSettingsView update(
            BigDecimal packagingCost,
            BigDecimal otherCost,
            BigDecimal electricityRatePerKwh,
            BigDecimal machineCostPerHour,
            BigDecimal commissionPercent,
            BigDecimal fixedMarketplaceFee,
            BigDecimal targetMarginPercent
    ) {
        PricingSettings current = settings.findById(SETTINGS_ID)
                .orElseThrow(() -> new IllegalStateException(ErrorMessages.PRICING_SETTINGS_NOT_FOUND));
        current.update(packagingCost, otherCost, electricityRatePerKwh, machineCostPerHour,
                commissionPercent, fixedMarketplaceFee, targetMarginPercent);
        return PricingSettingsView.from(current);
    }
}
