package br.com.forjaflow.catalog.adapter.inbound.web;

import br.com.forjaflow.catalog.adapter.inbound.web.dto.PersonalizedPricingRequest;
import br.com.forjaflow.catalog.application.PersonalizedPricingUseCase;
import br.com.forjaflow.catalog.application.dto.PersonalizedPriceResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pricing/personalizados")
@RequiredArgsConstructor
public class PersonalizedPricingController {
    private final PersonalizedPricingUseCase pricing;

    @PostMapping("/simulate")
    public PersonalizedPriceResult simulate(@Valid @RequestBody PersonalizedPricingRequest request) {
        return pricing.simulate(request.toInput());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PersonalizedPriceResult save(@Valid @RequestBody PersonalizedPricingRequest request) {
        return pricing.save(request.toInput());
    }

    @GetMapping("/{productId}")
    public PersonalizedPriceResult get(@PathVariable UUID productId) {
        return pricing.get(productId);
    }
}
