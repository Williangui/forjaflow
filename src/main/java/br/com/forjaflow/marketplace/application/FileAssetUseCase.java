package br.com.forjaflow.marketplace.application;

import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingMetadataParser;
import br.com.forjaflow.marketplace.domain.FileAsset;
import br.com.forjaflow.marketplace.domain.FileAssetType;
import br.com.forjaflow.marketplace.application.port.outbound.FileAssetPort;
import br.com.forjaflow.marketplace.application.port.outbound.FileStoragePort;
import br.com.forjaflow.marketplace.application.dto.AssetView;
import br.com.forjaflow.marketplace.application.dto.DownloadedAsset;
import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingMetadata;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class FileAssetUseCase {
    private final FileAssetPort assets;
    private final FileStoragePort storage;
    private final SlicingMetadataParser slicingMetadataParser;

    public AssetView store(MultipartFile file, FileAssetType type) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(ErrorMessages.NON_EMPTY_FILE_REQUIRED);
        }
        String originalName = sanitizeFileName(file.getOriginalFilename());
        String key = UUID.randomUUID().toString();
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        if (type == FileAssetType.COMPANY_LOGO) {
            validateCompanyLogo(file, contentType);
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = new DigestInputStream(file.getInputStream(), digest)) {
                storage.store(key, input, file.getSize(), contentType);
            }
            FileAsset asset = assets.save(new FileAsset(key, originalName, contentType, file.getSize(),
                    HexFormat.of().formatHex(digest.digest()), type));
            return AssetView.from(asset);
        } catch (IOException exception) {
            deleteQuietly(key, exception);
            throw new UncheckedIOException(ErrorMessages.UPLOADED_FILE_STORE_FAILED, exception);
        } catch (NoSuchAlgorithmException exception) {
            deleteQuietly(key, exception);
            throw new IllegalStateException(ErrorMessages.SHA_256_UNAVAILABLE, exception);
        } catch (RuntimeException exception) {
            deleteQuietly(key, exception);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public DownloadedAsset download(UUID id) {
        FileAsset asset = findAsset(id);
        try {
            return new DownloadedAsset(new InputStreamResource(storage.read(asset.getStorageKey())),
                    asset.getOriginalName(), asset.getSizeBytes());
        } catch (java.nio.file.NoSuchFileException exception) {
            throw new EntityNotFoundException(ErrorMessages.format(ErrorMessages.STORED_FILE_MISSING, id));
        } catch (IOException exception) {
            throw new UncheckedIOException(ErrorMessages.STORED_FILE_READ_FAILED, exception);
        }
    }

    @Transactional(readOnly = true)
    public SlicingMetadata inspectSlicingProject(UUID id) {
        FileAsset asset = findAsset(id);
        if (asset.getAssetType() != FileAssetType.SLICING_PROJECT) {
            throw new IllegalArgumentException(ErrorMessages.SLICING_ASSET_REQUIRED);
        }
        try (InputStream input = storage.read(asset.getStorageKey())) {
            return slicingMetadataParser.parse(input);
        } catch (java.nio.file.NoSuchFileException exception) {
            throw new EntityNotFoundException(ErrorMessages.format(ErrorMessages.STORED_FILE_MISSING, id));
        } catch (IOException exception) {
            throw new UncheckedIOException(ErrorMessages.SLICING_PROJECT_READ_FAILED, exception);
        }
    }

    private FileAsset findAsset(UUID id) {
        return assets.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(ErrorMessages.FILE_ASSET_NOT_FOUND, id)));
    }

    private static String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "upload";
        }
        String safe = fileName.replace('\\', '/');
        safe = safe.substring(safe.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "_").trim();
        if (safe.isBlank() || safe.equals(".") || safe.equals("..")) {
            return "upload";
        }
        return safe.length() > 255 ? safe.substring(safe.length() - 255) : safe;
    }

    private static void validateCompanyLogo(MultipartFile file, String contentType) {
        if (!"image/png".equalsIgnoreCase(contentType) && !"image/jpeg".equalsIgnoreCase(contentType)) {
            throw new IllegalArgumentException("A logo da empresa deve ser uma imagem PNG ou JPG.");
        }
        try (InputStream input = file.getInputStream()) {
            BufferedImage image = ImageIO.read(input);
            if (image == null) {
                throw new IllegalArgumentException("O arquivo de logo não contém uma imagem PNG ou JPG válida.");
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Não foi possível validar a imagem da logo.", exception);
        }
    }

    private void deleteQuietly(String key, Exception rootCause) {
        try {
            storage.delete(key);
        } catch (IOException | RuntimeException cleanupException) {
            rootCause.addSuppressed(cleanupException);
        }
    }

}
