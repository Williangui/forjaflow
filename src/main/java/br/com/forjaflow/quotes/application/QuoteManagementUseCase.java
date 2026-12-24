package br.com.forjaflow.quotes.application;

import br.com.forjaflow.marketplace.application.FileAssetUseCase;
import br.com.forjaflow.marketplace.application.MarketplaceUseCase;
import br.com.forjaflow.marketplace.application.dto.OrderLine;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderSource;
import br.com.forjaflow.quotes.adapter.inbound.web.dto.ConvertQuoteRequest;
import br.com.forjaflow.quotes.adapter.inbound.web.dto.CreateQuoteRequest;
import br.com.forjaflow.quotes.adapter.outbound.persistence.QuoteNumberSequenceRepository;
import br.com.forjaflow.quotes.adapter.outbound.persistence.QuoteRepository;
import br.com.forjaflow.quotes.application.dto.QuoteView;
import br.com.forjaflow.quotes.domain.Quote;
import br.com.forjaflow.shared.application.CompanyManagementUseCase;
import br.com.forjaflow.shared.domain.Company;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class QuoteManagementUseCase {
    private final QuoteRepository quotes;
    private final QuoteNumberSequenceRepository sequences;
    private final CompanyManagementUseCase companies;
    private final FileAssetUseCase files;
    private final MarketplaceUseCase marketplace;
    private final QuoteReportGenerator reports;

    public QuoteView create(UUID companyId, CreateQuoteRequest request) {
        Company company = companies.findCompany(companyId);
        var sequence = sequences.findForCurrentCompanyUpdate()
                .orElseThrow(() -> new IllegalStateException("A sequência de orçamentos não está configurada."));
        LocalDate today = LocalDate.now();
        int deliveryDays = request.deliveryDays() == null
                ? company.getDefaultDeliveryDays() : request.deliveryDays();
        Quote quote = new Quote(String.format(java.util.Locale.ROOT, "%04d", sequence.next()),
                request.customerName(), request.customerPhone(),
                today.plusDays(deliveryDays), deliveryDays,
                today.plusDays(company.getQuoteValidityDays()),
                company.getName(), company.getLogoAssetId(), company.getEmail(), company.getWhatsapp(),
                company.getInstagram(), company.getPaymentConditions());
        request.items().forEach(item -> quote.addItem(item.description(), item.quantity(), item.unitPrice(),
                item.plannedPrintMinutes(), item.variationId()));
        return QuoteView.from(quotes.saveAndFlush(quote));
    }

    @Transactional(readOnly = true)
    public List<QuoteView> list() {
        return quotes.findAllByOrderByCreatedAtDesc().stream().map(QuoteView::from).toList();
    }

    @Transactional(readOnly = true)
    public QuoteView get(UUID id) {
        return QuoteView.from(findQuote(id));
    }

    @Transactional(readOnly = true)
    public byte[] report(UUID id) {
        Quote quote = findQuote(id);
        Company company = companies.findCompany(quote.getCompanyId());
        if (company.getLogoData() != null) {
            return renderReport(quote, company.getLogoData());
        }
        UUID snapshotLogoId = quote.getLogoAssetId();
        UUID currentLogoId = company.getLogoAssetId();
        try {
            return generateReportFromAsset(quote, snapshotLogoId);
        } catch (RuntimeException snapshotFailure) {
            if (currentLogoId == null || currentLogoId.equals(snapshotLogoId)) throw snapshotFailure;
            try {
                return generateReportFromAsset(quote, currentLogoId);
            } catch (RuntimeException currentLogoFailure) {
                currentLogoFailure.addSuppressed(snapshotFailure);
                throw currentLogoFailure;
            }
        }
    }

    private byte[] generateReportFromAsset(Quote quote, UUID logoAssetId) {
        byte[] logo = null;
        if (logoAssetId != null) {
            try (var input = files.download(logoAssetId).resource().getInputStream()) {
                logo = input.readAllBytes();
            } catch (IOException exception) {
                throw new UncheckedIOException("Não foi possível carregar a logo da empresa para o orçamento.", exception);
            }
        }
        return renderReport(quote, logo);
    }

    private byte[] renderReport(Quote quote, byte[] logo) {
        try {
            return reports.generate(quote, logo);
        } catch (IOException exception) {
            throw new UncheckedIOException("Não foi possível gerar o relatório do orçamento.", exception);
        }
    }

    public QuoteView convert(UUID id, ConvertQuoteRequest request) {
        Quote quote = findQuote(id);
        if (quote.getStatus() != br.com.forjaflow.quotes.domain.QuoteStatus.PENDING) {
            throw new IllegalStateException("Este orçamento já foi convertido em pedido.");
        }
        Map<UUID, UUID> variationByItem = new HashMap<>();
        for (var mapping : request.items()) {
            if (variationByItem.putIfAbsent(mapping.quoteItemId(), mapping.variationId()) != null) {
                throw new IllegalArgumentException("Há mais de uma variação associada ao mesmo item.");
            }
        }
        if (variationByItem.size() != quote.getItems().size()
                || quote.getItems().stream().anyMatch(item -> !variationByItem.containsKey(item.getId()))) {
            throw new IllegalArgumentException("Associe uma variação cadastrada a cada item do orçamento.");
        }
        List<OrderLine> orderLines = quote.getItems().stream().map(item ->
                new OrderLine(variationByItem.get(item.getId()), item.getQuantity(), item.getUnitPrice(),
                        item.getPlannedPrintMinutes())).toList();
        marketplace.createOrder(null, "ORC-" + quote.getQuoteNumber(), MarketplaceOrderSource.MANUAL,
                quote.getCustomerName(), quote.getCustomerPhone(), null,
                LocalDate.now().plusDays(quote.getDeliveryDays()).atTime(23, 59).toInstant(ZoneOffset.UTC),
                "Criado a partir do orçamento " + quote.getQuoteNumber(), null, null, orderLines);
        quote.markConverted();
        quotes.save(quote);
        return QuoteView.from(quote);
    }

    private Quote findQuote(UUID id) {
        return quotes.findById(id).orElseThrow(() -> new EntityNotFoundException("Orçamento não encontrado."));
    }
}
