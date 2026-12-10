package br.com.forjaflow.production.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PrinterAssignment(@NotNull UUID printerId) {
}
