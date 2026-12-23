package br.com.forjaflow.catalog.application.dto;

import br.com.forjaflow.catalog.domain.PersonalizedSupply;

import java.math.BigDecimal;
import java.util.List;

public record PersonalizedPricingInput(
        String name,
        List<SupplyInput> supplies,
        BigDecimal packagingCost,
        BigDecimal otherCost,
        BigDecimal commissionPercent,
        BigDecimal fixedMarketplaceFee,
        BigDecimal targetMarginPercent
) {
    public record SupplyInput(String name, BigDecimal quantity, BigDecimal unitCost) {
        public PersonalizedSupply toDomain() {
            return new PersonalizedSupply(name, quantity, unitCost);
        }
    }
}
