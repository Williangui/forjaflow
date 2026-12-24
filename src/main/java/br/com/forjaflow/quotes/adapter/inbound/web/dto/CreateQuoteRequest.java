package br.com.forjaflow.quotes.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateQuoteRequest(@NotBlank @Size(max = 200) String customerName,
                                 @Size(max = 40) String customerPhone,
                                 @Positive @Max(365) Integer deliveryDays,
                                 @NotEmpty @Size(max = 100) List<@Valid QuoteItemRequest> items) {
}
