package br.com.forjaflow.shared.application.dto;

import java.util.UUID;
import java.util.Set;

public record UserView(UUID id, String name, String username, String role, boolean active,
                       Set<UUID> companyIds) {}
