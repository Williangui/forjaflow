package br.com.forjaflow.marketplace.application.port.outbound;

import java.io.IOException;
import java.io.InputStream;

public interface FileStoragePort {
    void store(String key, InputStream content, long sizeBytes, String contentType) throws IOException;

    InputStream read(String key) throws IOException;

    void delete(String key) throws IOException;
}
