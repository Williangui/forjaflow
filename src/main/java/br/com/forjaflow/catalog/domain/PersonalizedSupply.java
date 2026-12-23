package br.com.forjaflow.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;

import java.math.BigDecimal;

@Embeddable
@Getter
public class PersonalizedSupply {
    @Column(name = "supply_name", nullable = false, length = 120)
    private String name;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 4)
    private BigDecimal unitCost;

    protected PersonalizedSupply() {
    }

    public PersonalizedSupply(String name, BigDecimal quantity, BigDecimal unitCost) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Supply name is required");
        }
        if (name.trim().length() > 120) {
            throw new IllegalArgumentException("Supply name cannot exceed 120 characters");
        }
        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("Supply quantity must be greater than zero");
        }
        if (unitCost == null || unitCost.signum() < 0) {
            throw new IllegalArgumentException("Supply unit cost cannot be negative");
        }
        this.name = name.trim();
        this.quantity = quantity;
        this.unitCost = unitCost;
    }
}
