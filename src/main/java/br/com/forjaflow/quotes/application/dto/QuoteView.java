package br.com.forjaflow.quotes.application.dto;

import br.com.forjaflow.quotes.domain.Quote;
import br.com.forjaflow.quotes.domain.QuoteStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record QuoteView(UUID id, String quoteNumber, QuoteStatus status, String customerName,
                        String customerPhone, LocalDate createdDate, LocalDate deliveryDeadline,
                        int deliveryDays, LocalDate validUntil, String companyName, UUID logoAssetId, String companyEmail,
                        String companyWhatsapp, String companyInstagram, String paymentConditions,
                        List<QuoteItemView> items, BigDecimal total) {
    public static QuoteView from(Quote quote) {
        return new QuoteView(quote.getId(), quote.getQuoteNumber(), quote.getStatus(),
                quote.getCustomerName(), quote.getCustomerPhone(),
                quote.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
                quote.getDeliveryDeadline(), quote.getDeliveryDays(), quote.getValidUntil(), quote.getCompanyName(), quote.getLogoAssetId(),
                quote.getCompanyEmail(), quote.getCompanyWhatsapp(), quote.getCompanyInstagram(),
                quote.getPaymentConditions(), quote.getItems().stream().map(QuoteItemView::from).toList(),
                quote.getTotal());
    }
}
