package br.com.forjaflow.shared.adapter.inbound.web.dto;

import br.com.forjaflow.shared.domain.UserRole;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(@NotNull UserRole role) {}
