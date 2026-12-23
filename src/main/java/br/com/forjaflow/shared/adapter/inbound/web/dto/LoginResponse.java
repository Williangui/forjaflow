package br.com.forjaflow.shared.adapter.inbound.web.dto;

import java.time.Instant;
import java.util.UUID;

public record LoginResponse(String accessToken, String tokenType, Instant expiresAt,
                            String username, String displayName, String role, UUID companyId) {
}
