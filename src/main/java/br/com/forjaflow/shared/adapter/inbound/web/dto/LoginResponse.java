package br.com.forjaflow.shared.adapter.inbound.web.dto;

import java.time.Instant;

public record LoginResponse(String accessToken, String tokenType, Instant expiresAt) {
}
