package br.com.forjaflow.shared.adapter.inbound.web.dto;

import br.com.forjaflow.shared.domain.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record CreateUserRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(min = 3, max = 80) String username,
        @NotBlank @Size(min = 12, max = 100) String password,
        UserRole role,
        Set<UUID> companyIds
) {}
