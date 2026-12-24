package br.com.forjaflow.quotes.domain;

import br.com.forjaflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "quote_number_sequences")
public class QuoteNumberSequence extends BaseEntity {
    @Column(name = "next_value", nullable = false)
    private long nextValue;

    protected QuoteNumberSequence() {
    }

    public long next() {
        return ++nextValue;
    }
}
