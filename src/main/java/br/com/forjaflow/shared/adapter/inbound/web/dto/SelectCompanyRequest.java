package br.com.forjaflow.shared.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SelectCompanyRequest(@NotNull UUID companyId) {
}
