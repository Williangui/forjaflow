package br.com.forjaflow.shared.adapter.inbound.web.dto;

import br.com.forjaflow.shared.domain.CompanySegment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CompanyRequest(
        @NotBlank @Size(max = 160) String name,
        @NotNull CompanySegment segment,
        Boolean active
) {
}
