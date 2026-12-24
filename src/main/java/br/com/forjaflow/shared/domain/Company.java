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
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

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

    @Column(name = "logo_asset_id")
    private UUID logoAssetId;

    @Column(name = "logo_data", columnDefinition = "bytea")
    private byte[] logoData;

    @Column(name = "logo_content_type", length = 40)
    private String logoContentType;

    @Column(length = 200)
    private String email;

    @Column(length = 40)
    private String whatsapp;

    @Column(length = 120)
    private String instagram;

    @Column(name = "payment_conditions", length = 2000)
    private String paymentConditions;

    @Column(name = "default_delivery_days", nullable = false)
    private int defaultDeliveryDays = 7;

    @Column(name = "quote_validity_days", nullable = false)
    private int quoteValidityDays = 7;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Company(String name, CompanySegment segment) {
        update(name, segment, true, null, null, null, null, null, 7, 7);
    }

    public void update(String name, CompanySegment segment, boolean active) {
        update(name, segment, active, logoAssetId, email, whatsapp, instagram, paymentConditions,
                defaultDeliveryDays, quoteValidityDays);
    }

    public void update(String name, CompanySegment segment, boolean active, UUID logoAssetId,
                       String email, String whatsapp, String instagram, String paymentConditions,
                       Integer defaultDeliveryDays, Integer quoteValidityDays) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("O nome da empresa é obrigatório.");
        }
        this.name = name.trim();
        this.segment = java.util.Objects.requireNonNull(segment, "O segmento é obrigatório.");
        this.active = active;
        this.logoAssetId = logoAssetId;
        this.email = blankToNull(email);
        this.whatsapp = blankToNull(whatsapp);
        this.instagram = blankToNull(instagram);
        this.paymentConditions = blankToNull(paymentConditions);
        this.defaultDeliveryDays = positiveDays(defaultDeliveryDays, 7, "Prazo de entrega");
        this.quoteValidityDays = positiveDays(quoteValidityDays, 7, "Validade do orçamento");
    }

    public void updateLogo(byte[] data, String contentType) {
        if (data == null || data.length == 0 || data.length > 5_000_000) {
            throw new IllegalArgumentException("A logo deve ter até 5 MB.");
        }
        if (!"image/png".equalsIgnoreCase(contentType) && !"image/jpeg".equalsIgnoreCase(contentType)) {
            throw new IllegalArgumentException("A logo da empresa deve ser uma imagem PNG ou JPG.");
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
            if (image == null) {
                throw new IllegalArgumentException("O arquivo de logo não contém uma imagem PNG ou JPG válida.");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Não foi possível validar a imagem da logo.", exception);
        }
        this.logoData = data.clone();
        this.logoContentType = contentType.toLowerCase(java.util.Locale.ROOT);
        this.logoAssetId = null;
    }

    private static int positiveDays(Integer days, int defaultValue, String label) {
        int value = days == null ? defaultValue : days;
        if (value < 1 || value > 365) throw new IllegalArgumentException(label + " deve ser entre 1 e 365 dias.");
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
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
