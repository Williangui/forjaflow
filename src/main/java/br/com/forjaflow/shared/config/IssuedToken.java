package br.com.forjaflow.shared.config;

import java.time.Instant;

public record IssuedToken(String value, Instant expiresAt) {
}
