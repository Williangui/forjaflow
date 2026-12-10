package br.com.forjaflow.marketplace.application.dto;

import br.com.forjaflow.marketplace.domain.FileAsset;
import br.com.forjaflow.marketplace.domain.FileAssetType;

import java.util.UUID;

public record AssetView(UUID id, String storageKey, String originalName, String contentType,
                        long sizeBytes, String checksumSha256, FileAssetType type) {
    public static AssetView from(FileAsset asset) {
        return new AssetView(asset.getId(), asset.getStorageKey(), asset.getOriginalName(),
                asset.getContentType(), asset.getSizeBytes(), asset.getChecksumSha256(), asset.getAssetType());
    }
}
