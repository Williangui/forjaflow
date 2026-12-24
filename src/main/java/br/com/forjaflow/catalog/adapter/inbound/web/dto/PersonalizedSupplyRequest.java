package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.application.dto.PersonalizedPricingInput;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record PersonalizedSupplyRequest(
        UUID inventorySupplyId,
        @Size(max = 120) String name,
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
        @PositiveOrZero @Digits(integer = 10, fraction = 4) BigDecimal unitCost
) {
    public PersonalizedPricingInput.SupplyInput toInput() {
        return new PersonalizedPricingInput.SupplyInput(inventorySupplyId, name, quantity, unitCost);
    }
}
