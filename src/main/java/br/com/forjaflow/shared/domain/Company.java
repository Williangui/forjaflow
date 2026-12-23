package br.com.forjaflow.shared.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "companies")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Company {
    @Id
    @UuidGenerator
    private UUID id;

    @Column(nullable = false, length = 160)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private CompanySegment segment;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Company(String name, CompanySegment segment) {
        update(name, segment, true);
    }

    public void update(String name, CompanySegment segment, boolean active) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("O nome da empresa é obrigatório.");
        }
        this.name = name.trim();
        this.segment = java.util.Objects.requireNonNull(segment, "O segmento é obrigatório.");
        this.active = active;
    }

    @PrePersist
    void initializeDates() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void updateDate() {
        updatedAt = Instant.now();
    }
}
