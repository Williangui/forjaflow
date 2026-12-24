package br.com.forjaflow.quotes.adapter.inbound.web;

import br.com.forjaflow.quotes.adapter.inbound.web.dto.ConvertQuoteRequest;
import br.com.forjaflow.quotes.adapter.inbound.web.dto.CreateQuoteRequest;
import br.com.forjaflow.quotes.application.QuoteManagementUseCase;
import br.com.forjaflow.quotes.application.dto.QuoteView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/quotes")
@RequiredArgsConstructor
public class QuoteController {
    private final QuoteManagementUseCase quotes;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuoteView create(@Valid @RequestBody CreateQuoteRequest request, JwtAuthenticationToken authentication) {
        return quotes.create(companyId(authentication), request);
    }

    @GetMapping
    public List<QuoteView> list() {
        return quotes.list();
    }

    @GetMapping("/{id}")
    public QuoteView get(@PathVariable UUID id) {
        return quotes.get(id);
    }

    @GetMapping("/{id}/report")
    public ResponseEntity<byte[]> report(@PathVariable UUID id) {
        QuoteView quote = quotes.get(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("Orcamento-" + quote.quoteNumber() + ".pdf", StandardCharsets.UTF_8)
                                .build().toString())
                .body(quotes.report(id));
    }

    @PostMapping("/{id}/convert")
    public QuoteView convert(@PathVariable UUID id, @Valid @RequestBody ConvertQuoteRequest request) {
        return quotes.convert(id, request);
    }

    private static UUID companyId(JwtAuthenticationToken authentication) {
        String claim = authentication.getToken().getClaimAsString("companyId");
        if (claim == null) throw new IllegalStateException("O token não possui uma empresa ativa.");
        return UUID.fromString(claim);
    }
}
