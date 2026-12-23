package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.application.dto.PersonalizedPricingInput;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PersonalizedSupplyRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 4) BigDecimal unitCost
) {
    public PersonalizedPricingInput.SupplyInput toInput() {
        return new PersonalizedPricingInput.SupplyInput(name, quantity, unitCost);
    }
}
