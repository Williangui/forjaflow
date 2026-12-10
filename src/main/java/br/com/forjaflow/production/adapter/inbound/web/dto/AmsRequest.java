package br.com.forjaflow.production.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AmsRequest(@NotNull List<@Valid AmsSlotRequest> slots) {
}
