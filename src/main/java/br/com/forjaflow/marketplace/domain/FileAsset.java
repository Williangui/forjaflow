package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;

import java.util.UUID;

@Entity
@Table(name = "file_assets", uniqueConstraints = @UniqueConstraint(name = "uk_file_assets_storage_key", columnNames = "storage_key"))
@Getter
public class FileAsset extends CreatedEntity {
    @Column(name = "storage_key", nullable = false, unique = true, length = 500) private String storageKey;
    @Column(name = "original_name", nullable = false, length = 255) private String originalName;
    @Column(name = "content_type", nullable = false, length = 160) private String contentType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes;
    @Column(name = "checksum_sha256", length = 64) private String checksumSha256;
    @Enumerated(EnumType.STRING) @Column(name = "asset_type", nullable = false, length = 24) private FileAssetType assetType;

    protected FileAsset() {
    }

    public FileAsset(String storageKey, String originalName, String contentType, long sizeBytes, String checksumSha256, FileAssetType assetType) {
        if (storageKey == null || storageKey.isBlank() || originalName == null || originalName.isBlank()
                || contentType == null || contentType.isBlank()) throw new IllegalArgumentException(ErrorMessages.ASSET_METADATA_REQUIRED);
        if (sizeBytes < 0) throw new IllegalArgumentException(ErrorMessages.ASSET_SIZE_CANNOT_BE_NEGATIVE);
        this.storageKey = storageKey;
        this.originalName = originalName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.checksumSha256 = checksumSha256;
        this.assetType = assetType;
    }

}
