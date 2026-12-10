package br.com.forjaflow.shared.application.dto;

import java.time.Instant;

public record AuthenticatedUser(String accessToken, Instant expiresAt) {
}
