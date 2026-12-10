package br.com.forjaflow.production.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

public record PrinterRequest(@NotBlank String name, String model, String serialNumber,
                             @DecimalMin("0.00") @Digits(integer = 8, fraction = 2)
                             BigDecimal averagePowerWatts) {
}
