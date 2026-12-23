package br.com.forjaflow.catalog.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "products", uniqueConstraints = @UniqueConstraint(
        name = "uk_products_company_sku", columnNames = {"company_id", "sku"}))
@Getter
public class Product extends AuditedEntity {
    @Column(nullable = false, length = 80)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CatalogSegment segment = CatalogSegment.IMPRESSAO_3D;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProductVariation> variations = new LinkedHashSet<>();

    protected Product() {
    }

    public Product(String sku, String name) {
        this(sku, name, CatalogSegment.IMPRESSAO_3D);
    }

    public Product(String sku, String name, CatalogSegment segment) {
        this.sku = requireText(sku, ValidationFieldLabels.SKU);
        this.name = requireText(name, ValidationFieldLabels.PRODUCT_NAME);
        this.segment = java.util.Objects.requireNonNull(segment);
    }

    public void update(String sku, String name) {
        this.sku = requireText(sku, ValidationFieldLabels.SKU);
        this.name = requireText(name, ValidationFieldLabels.PRODUCT_NAME);
    }

    public void updateName(String name) {
        this.name = requireText(name, ValidationFieldLabels.PRODUCT_NAME);
    }

    public void addVariation(String sku, String name) {
        boolean duplicate = variations.stream().anyMatch(variation -> variation.getSku().equalsIgnoreCase(sku));
        if (duplicate) {
            throw new IllegalArgumentException(ErrorMessages.DUPLICATE_VARIATION_SKU);
        }
        variations.add(new ProductVariation(this, sku, name));
    }

    public void deactivate() {
        active = false;
    }

    public Set<ProductVariation> getVariations() {
        return Set.copyOf(variations);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, field));
        }
        return value.trim();
    }
}
