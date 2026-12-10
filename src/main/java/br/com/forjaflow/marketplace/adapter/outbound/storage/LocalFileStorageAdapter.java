package br.com.forjaflow.marketplace.adapter.outbound.storage;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.marketplace.application.port.outbound.FileStoragePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@ConditionalOnProperty(name = "forjaflow.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageAdapter implements FileStoragePort {
    private final Path storageDirectory;

    public LocalFileStorageAdapter(@Value("${forjaflow.files.path:data/files}") String storagePath) {
        this.storageDirectory = Path.of(storagePath).toAbsolutePath().normalize();
    }

    @Override
    public void store(String key, InputStream content, long sizeBytes, String contentType) throws IOException {
        Path destination = resolve(key);
        Files.createDirectories(storageDirectory);
        Files.copy(content, destination);
    }

    @Override
    public InputStream read(String key) throws IOException {
        Path file = resolve(key);
        if (!Files.isRegularFile(file)) {
            throw new java.nio.file.NoSuchFileException(file.toString());
        }
        return Files.newInputStream(file);
    }

    @Override
    public void delete(String key) throws IOException {
        Files.deleteIfExists(resolve(key));
    }

    private Path resolve(String key) {
        Path path = storageDirectory.resolve(key).normalize();
        if (!path.startsWith(storageDirectory)) {
            throw new IllegalArgumentException(ErrorMessages.STORAGE_KEY_INVALID);
        }
        return path;
    }
}
