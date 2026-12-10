package br.com.forjaflow.production.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record MaintenanceRequest(@NotBlank String title, String description,
                                 @Positive Long intervalPrintMinutes, Instant dueAt) {
}
