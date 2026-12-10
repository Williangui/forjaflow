package br.com.forjaflow.shared.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@MappedSuperclass
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AuditedEntity extends CreatedEntity {
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void setUpdatedAtOnCreate() {
        updatedAt = getCreatedAt();
    }

    @PreUpdate
    protected void setUpdatedAt() {
        updatedAt = Instant.now();
    }
}
