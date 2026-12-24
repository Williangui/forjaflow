package br.com.forjaflow.shared.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 100) String currentPassword,
        @Size(max = 100) String password
) {}
