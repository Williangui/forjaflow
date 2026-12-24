package br.com.forjaflow.catalog.application.dto;

import br.com.forjaflow.catalog.domain.PersonalizedSupply;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PersonalizedPricingInput(
        String name,
        List<SupplyInput> supplies,
        BigDecimal packagingCost,
        BigDecimal otherCost,
        BigDecimal commissionPercent,
        BigDecimal fixedMarketplaceFee,
        BigDecimal targetMarginPercent
) {
    public record SupplyInput(UUID inventorySupplyId, String name, BigDecimal quantity, BigDecimal unitCost) {
        public SupplyInput(String name, BigDecimal quantity, BigDecimal unitCost) {
            this(null, name, quantity, unitCost);
        }

        public PersonalizedSupply toDomain() {
            return new PersonalizedSupply(name, quantity, unitCost);
        }
    }
}
