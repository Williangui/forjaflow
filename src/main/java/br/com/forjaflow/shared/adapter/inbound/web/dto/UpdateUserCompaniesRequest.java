package br.com.forjaflow.shared.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.Set;
import java.util.UUID;

public record UpdateUserCompaniesRequest(@NotEmpty Set<UUID> companyIds) {
}
