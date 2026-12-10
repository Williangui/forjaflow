package br.com.forjaflow.production.adapter.inbound.web.dto;

import br.com.forjaflow.production.domain.ProductionStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull ProductionStatus status, String note) {
}
