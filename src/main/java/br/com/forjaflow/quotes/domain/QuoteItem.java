package br.com.forjaflow.quotes.domain;

import br.com.forjaflow.shared.persistence.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "quote_items")
@Getter
public class QuoteItem extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quote_id", nullable = false)
    private Quote quote;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "planned_print_minutes")
    private Integer plannedPrintMinutes;

    @Column(name = "variation_id")
    private UUID variationId;

    protected QuoteItem() {
    }

    QuoteItem(Quote quote, String description, int quantity, BigDecimal unitPrice,
              Integer plannedPrintMinutes, UUID variationId) {
        if (description == null || description.isBlank()) throw new IllegalArgumentException("Descrição do item é obrigatória.");
        if (quantity < 1) throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
        if (unitPrice == null || unitPrice.signum() < 0) throw new IllegalArgumentException("Preço não pode ser negativo.");
        if (plannedPrintMinutes != null && plannedPrintMinutes <= 0) {
            throw new IllegalArgumentException("Tempo planejado deve ser maior que zero.");
        }
        this.quote = quote;
        this.description = description.trim();
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.plannedPrintMinutes = plannedPrintMinutes;
        this.variationId = variationId;
    }

    QuoteItem(Quote quote, String description, int quantity, BigDecimal unitPrice, UUID variationId) {
        this(quote, description, quantity, unitPrice, null, variationId);
    }

    public BigDecimal getTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
