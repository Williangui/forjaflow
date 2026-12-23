package br.com.forjaflow.shared.application.dto;

import java.time.Instant;
import java.util.UUID;

public record AuthenticatedUser(String accessToken, Instant expiresAt, String username, String displayName, String role,
                                UUID companyId) {
}
