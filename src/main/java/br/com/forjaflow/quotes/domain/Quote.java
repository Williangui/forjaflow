package br.com.forjaflow.quotes.domain;

import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "quotes")
@Getter
public class Quote extends AuditedEntity {
    @Column(name = "quote_number", nullable = false, length = 20)
    private String quoteNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QuoteStatus status = QuoteStatus.PENDING;

    @Column(name = "customer_name", nullable = false, length = 200)
    private String customerName;

    @Column(name = "customer_phone", length = 40)
    private String customerPhone;

    @Column(name = "delivery_deadline", nullable = false)
    private LocalDate deliveryDeadline;

    @Column(name = "delivery_days", nullable = false)
    private int deliveryDays;

    @Column(name = "valid_until", nullable = false)
    private LocalDate validUntil;

    @Column(name = "company_name", nullable = false, length = 160)
    private String companyName;

    @Column(name = "logo_asset_id")
    private UUID logoAssetId;

    @Column(name = "company_email", length = 200)
    private String companyEmail;

    @Column(name = "company_whatsapp", length = 40)
    private String companyWhatsapp;

    @Column(name = "company_instagram", length = 120)
    private String companyInstagram;

    @Column(name = "payment_conditions", length = 2000)
    private String paymentConditions;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "quote", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<QuoteItem> items = new ArrayList<>();

    protected Quote() {
    }

    public Quote(String quoteNumber, String customerName, String customerPhone, LocalDate deliveryDeadline,
                 LocalDate validUntil, String companyName, UUID logoAssetId, String companyEmail,
                 String companyWhatsapp, String companyInstagram, String paymentConditions) {
        this(quoteNumber, customerName, customerPhone, deliveryDeadline,
                Math.max(1, Math.toIntExact(
                        java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), deliveryDeadline))),
                validUntil, companyName, logoAssetId, companyEmail, companyWhatsapp, companyInstagram,
                paymentConditions);
    }

    public Quote(String quoteNumber, String customerName, String customerPhone, LocalDate deliveryDeadline,
                 int deliveryDays, LocalDate validUntil, String companyName, UUID logoAssetId, String companyEmail,
                 String companyWhatsapp, String companyInstagram, String paymentConditions) {
        this.quoteNumber = quoteNumber;
        this.customerName = required(customerName);
        this.customerPhone = customerPhone;
        this.deliveryDeadline = deliveryDeadline;
        if (deliveryDays < 1 || deliveryDays > 365) {
            throw new IllegalArgumentException("Prazo de entrega deve ser entre 1 e 365 dias.");
        }
        this.deliveryDays = deliveryDays;
        this.validUntil = validUntil;
        this.companyName = companyName;
        this.logoAssetId = logoAssetId;
        this.companyEmail = companyEmail;
        this.companyWhatsapp = companyWhatsapp;
        this.companyInstagram = companyInstagram;
        this.paymentConditions = paymentConditions;
    }

    public void addItem(String description, int quantity, java.math.BigDecimal unitPrice,
                        Integer plannedPrintMinutes, UUID variationId) {
        items.add(new QuoteItem(this, description, quantity, unitPrice, plannedPrintMinutes, variationId));
    }

    public void addItem(String description, int quantity, java.math.BigDecimal unitPrice, UUID variationId) {
        addItem(description, quantity, unitPrice, null, variationId);
    }

    public void markConverted() {
        if (status != QuoteStatus.PENDING) throw new IllegalStateException("Somente orçamentos pendentes podem virar pedido.");
        status = QuoteStatus.CONVERTED;
    }

    public List<QuoteItem> getItems() {
        return List.copyOf(items);
    }

    public java.math.BigDecimal getTotal() {
        return items.stream().map(QuoteItem::getTotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
    }

    private static String required(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Nome do cliente é obrigatório.");
        return value.trim();
    }
}
