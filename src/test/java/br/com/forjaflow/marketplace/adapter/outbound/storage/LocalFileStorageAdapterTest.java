package br.com.forjaflow.marketplace.adapter.outbound.storage;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageAdapterTest {
    @TempDir
    Path directory;

    @Test
    void storesReadsAndDeletesFiles() throws Exception {
        LocalFileStorageAdapter storage = new LocalFileStorageAdapter(directory.toString());

        storage.store("asset.bin", new ByteArrayInputStream(new byte[]{1, 2, 3}), 3, "application/octet-stream");

        assertThat(Files.readAllBytes(directory.resolve("asset.bin"))).containsExactly(1, 2, 3);
        assertThat(storage.read("asset.bin").readAllBytes()).containsExactly(1, 2, 3);
        storage.delete("asset.bin");
        storage.delete("asset.bin");
        assertThatThrownBy(() -> storage.read("asset.bin")).isInstanceOf(NoSuchFileException.class);
    }

    @Test
    void rejectsKeysThatEscapeTheStorageDirectory() {
        LocalFileStorageAdapter storage = new LocalFileStorageAdapter(directory.toString());

        assertThatThrownBy(() -> storage.read("../outside"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.STORAGE_KEY_INVALID);
        assertThatThrownBy(() -> storage.delete("../outside"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.STORAGE_KEY_INVALID);
    }
}
