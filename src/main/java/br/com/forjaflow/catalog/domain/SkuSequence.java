package br.com.forjaflow.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import br.com.forjaflow.shared.persistence.BaseEntity;

@Entity
@Table(name = "catalog_sku_sequences", uniqueConstraints = @UniqueConstraint(
        name = "uk_catalog_sku_sequence_company_segment", columnNames = {"company_id", "segment"}))
public class SkuSequence extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "segment", nullable = false, length = 24)
    private CatalogSegment segment;

    @Column(name = "next_value", nullable = false)
    private long nextValue;

    protected SkuSequence() {
    }

    public SkuSequence(CatalogSegment segment, long nextValue) {
        this.segment = java.util.Objects.requireNonNull(segment);
        if (nextValue < 0) {
            throw new IllegalArgumentException("SKU sequence cannot be negative");
        }
        this.nextValue = nextValue;
    }

    public CatalogSegment getSegment() {
        return segment;
    }

    public long next() {
        return ++nextValue;
    }
}
