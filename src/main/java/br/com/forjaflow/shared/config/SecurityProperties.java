package br.com.forjaflow.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "forjaflow.security")
public record SecurityProperties(String adminUser, String adminPassword, String jwtSecret) {
}
