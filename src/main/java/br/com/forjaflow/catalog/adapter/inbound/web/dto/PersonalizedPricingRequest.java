package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.application.dto.PersonalizedPricingInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record PersonalizedPricingRequest(
        @NotBlank @Size(max = 200) String name,
        @NotEmpty @Size(max = 100) List<@Valid PersonalizedSupplyRequest> supplies,
        @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal packagingCost,
        @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal otherCost,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") @Digits(integer = 3, fraction = 4)
        BigDecimal commissionPercent,
        @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal fixedMarketplaceFee,
        @NotNull @DecimalMin("0.0") @DecimalMax("99.99") @Digits(integer = 2, fraction = 4)
        BigDecimal targetMarginPercent
) {
    public PersonalizedPricingInput toInput() {
        return new PersonalizedPricingInput(name, supplies.stream().map(PersonalizedSupplyRequest::toInput).toList(),
                packagingCost, otherCost, commissionPercent, fixedMarketplaceFee, targetMarginPercent);
    }
}
