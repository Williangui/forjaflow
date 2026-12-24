package br.com.forjaflow.shared.adapter.inbound.web.dto;

import br.com.forjaflow.shared.domain.CompanySegment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import java.util.UUID;

public record CompanyRequest(
        @NotBlank @Size(max = 160) String name,
        @NotNull CompanySegment segment,
        Boolean active,
        UUID logoAssetId,
        @Email @Size(max = 200) String email,
        @Size(max = 40) String whatsapp,
        @Size(max = 120) String instagram,
        @Size(max = 2000) String paymentConditions,
        @Min(1) @Max(365) Integer defaultDeliveryDays,
        @Min(1) @Max(365) Integer quoteValidityDays
) {
}
