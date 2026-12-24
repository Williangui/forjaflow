package br.com.forjaflow.marketplace.application;

import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingFilament;
import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingMetadata;
import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingMetadataParser;
import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.marketplace.application.port.outbound.FileAssetPort;
import br.com.forjaflow.marketplace.application.port.outbound.FileStoragePort;
import br.com.forjaflow.marketplace.domain.FileAsset;
import br.com.forjaflow.marketplace.domain.FileAssetType;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.InputStreamResource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.security.Provider;
import java.security.Security;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileAssetUseCaseTest {
    private final FileAssetPort assets = mock(FileAssetPort.class);
    private final FileStoragePort storage = mock(FileStoragePort.class);
    private final SlicingMetadataParser parser = mock(SlicingMetadataParser.class);
    private final FileAssetUseCase useCase = new FileAssetUseCase(assets, storage, parser);

    @BeforeEach
    void setUp() throws IOException {
        reset(assets, storage, parser);
        when(assets.save(any(FileAsset.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doAnswer(invocation -> {
            ((java.io.InputStream) invocation.getArgument(1))
                    .transferTo(ByteArrayOutputStream.nullOutputStream());
            return null;
        }).when(storage).store(anyString(), any(), any(Long.class), anyString());
    }

    @Test
    void storesUploadedFilesWithSafeNamesAndChecksum() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../parts/plan.3mf", "model/3mf", "three-mf".getBytes());

        var stored = useCase.store(file, FileAssetType.SLICING_PROJECT);

        assertThat(stored.originalName()).isEqualTo("plan.3mf");
        assertThat(stored.storageKey()).isNotBlank();
        assertThat(stored.checksumSha256()).isEqualTo(
                "594207d1dbcfa5154db706b64923e9df20d862bc3023144bda2a85f49b0fd50f");
        verify(storage).store(anyString(), any(), any(Long.class), org.mockito.ArgumentMatchers.eq("model/3mf"));
    }

    @Test
    void onlyStoresValidPngOrJpegCompanyLogos() throws Exception {
        assertThatThrownBy(() -> useCase.store(new MockMultipartFile(
                "file", "logo.svg", "image/svg+xml", "<svg/>".getBytes()), FileAssetType.COMPANY_LOGO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A logo da empresa deve ser uma imagem PNG ou JPG.");

        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", png);
        var stored = useCase.store(new MockMultipartFile(
                "file", "logo.png", "image/png", png.toByteArray()), FileAssetType.COMPANY_LOGO);

        assertThat(stored.contentType()).isEqualTo("image/png");
    }

    @Test
    void rejectsEmptyUploadsAndCleansUpAfterStorageFailures() throws Exception {
        assertThatThrownBy(() -> useCase.store(null, FileAssetType.OTHER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.NON_EMPTY_FILE_REQUIRED);
        assertThatThrownBy(() -> useCase.store(new MockMultipartFile("file", new byte[0]), FileAssetType.OTHER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.NON_EMPTY_FILE_REQUIRED);

        doThrow(new IOException("storage unavailable"))
                .when(storage).store(anyString(), any(), any(Long.class), anyString());
        doThrow(new IOException("cleanup unavailable")).when(storage).delete(anyString());
        assertThatThrownBy(() -> useCase.store(
                new MockMultipartFile("file", "asset", "application/octet-stream", new byte[]{1}),
                FileAssetType.OTHER))
                .isInstanceOf(java.io.UncheckedIOException.class)
                .hasMessage(ErrorMessages.UPLOADED_FILE_STORE_FAILED);
        verify(storage).delete(anyString());
    }

    @Test
    void sanitizesFallbackAndLongFileNamesAndPreservesStorageErrors() throws Exception {
        var fallback = useCase.store(
                new MockMultipartFile("file", null, null, new byte[]{1}), FileAssetType.OTHER);
        assertThat(fallback.originalName()).isEqualTo("upload");
        assertThat(fallback.contentType()).isEqualTo("application/octet-stream");

        var longName = useCase.store(new MockMultipartFile(
                "file", "../" + "x".repeat(300), "application/octet-stream", new byte[]{1}),
                FileAssetType.OTHER);
        assertThat(longName.originalName()).hasSize(255);
        var dotName = useCase.store(new MockMultipartFile(
                "file", "../..", "application/octet-stream", new byte[]{1}), FileAssetType.OTHER);
        assertThat(dotName.originalName()).isEqualTo("upload");

        doThrow(new IllegalStateException("storage failed"))
                .when(storage).store(anyString(), any(), any(Long.class), anyString());
        doThrow(new IllegalStateException("cleanup failed")).when(storage).delete(anyString());
        assertThatThrownBy(() -> useCase.store(
                new MockMultipartFile("file", "asset", "application/octet-stream", new byte[]{1}),
                FileAssetType.OTHER))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("storage failed")
                .satisfies(exception -> assertThat(exception.getSuppressed()).hasSize(1));
        verify(storage).delete(anyString());
    }

    @Test
    void reportsWhenSha256IsUnavailable() throws Exception {
        UUID.randomUUID();
        Provider[] providers = Security.getProviders();
        for (Provider provider : providers) {
            Security.removeProvider(provider.getName());
        }
        try {
            assertThatThrownBy(() -> useCase.store(
                    new MockMultipartFile("file", "asset", "application/octet-stream", new byte[]{1}),
                    FileAssetType.OTHER))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage(ErrorMessages.SHA_256_UNAVAILABLE);
        } finally {
            for (int index = 0; index < providers.length; index++) {
                Security.insertProviderAt(providers[index], index + 1);
            }
        }
        verify(storage).delete(anyString());
    }

    @Test
    void downloadsStoredFileAndReportsMissingAssetsOrStorageFailures() throws Exception {
        UUID id = UUID.randomUUID();
        FileAsset asset = new FileAsset("key", "asset.bin", "application/octet-stream", 4, null, FileAssetType.OTHER);
        when(assets.findById(id)).thenReturn(Optional.of(asset));
        when(storage.read("key")).thenReturn(new ByteArrayInputStream(new byte[]{1, 2, 3, 4}));

        var downloaded = useCase.download(id);
        assertThat(downloaded.fileName()).isEqualTo("asset.bin");
        assertThat(downloaded.sizeBytes()).isEqualTo(4);
        assertThat(((InputStreamResource) downloaded.resource()).getInputStream().readAllBytes())
                .containsExactly(1, 2, 3, 4);

        UUID missingId = UUID.randomUUID();
        when(assets.findById(missingId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.download(missingId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(missingId.toString());

        doThrow(new NoSuchFileException("key")).when(storage).read("key");
        assertThatThrownBy(() -> useCase.download(id))
                .isInstanceOf(EntityNotFoundException.class);
        doThrow(new IOException("read error")).when(storage).read("key");
        assertThatThrownBy(() -> useCase.download(id))
                .isInstanceOf(java.io.UncheckedIOException.class)
                .hasMessage(ErrorMessages.STORED_FILE_READ_FAILED);
    }

    @Test
    void parsesOnlySlicingAssetsAndMapsStorageErrors() throws Exception {
        UUID id = UUID.randomUUID();
        FileAsset slicing = new FileAsset("slice", "plate.3mf", "model/3mf", 10, null,
                FileAssetType.SLICING_PROJECT);
        when(assets.findById(id)).thenReturn(Optional.of(slicing));
        SlicingMetadata metadata = new SlicingMetadata(
                java.math.BigDecimal.TEN, 20,
                List.of(new SlicingFilament(1, Material.PLA, "black", java.math.BigDecimal.TEN)));
        when(parser.parse(any())).thenReturn(metadata);
        when(storage.read("slice")).thenReturn(new ByteArrayInputStream(new byte[]{1}));

        assertThat(useCase.inspectSlicingProject(id)).isEqualTo(metadata);

        FileAsset other = new FileAsset("other", "other.bin", "application/octet-stream", 1, null,
                FileAssetType.OTHER);
        when(assets.findById(id)).thenReturn(Optional.of(other));
        assertThatThrownBy(() -> useCase.inspectSlicingProject(id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.SLICING_ASSET_REQUIRED);

        when(assets.findById(id)).thenReturn(Optional.of(slicing));
        doThrow(new NoSuchFileException("slice")).when(storage).read("slice");
        assertThatThrownBy(() -> useCase.inspectSlicingProject(id))
                .isInstanceOf(EntityNotFoundException.class);
        doThrow(new IOException("read error")).when(storage).read("slice");
        assertThatThrownBy(() -> useCase.inspectSlicingProject(id))
                .isInstanceOf(java.io.UncheckedIOException.class)
                .hasMessage(ErrorMessages.SLICING_PROJECT_READ_FAILED);
    }
}
