package br.com.forjaflow.production.adapter.inbound.web.dto;

import jakarta.validation.constraints.Positive;

public record PrintTimeRequest(@Positive int minutes, String note) {
}
