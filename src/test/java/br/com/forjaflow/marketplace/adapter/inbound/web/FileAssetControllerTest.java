package br.com.forjaflow.marketplace.adapter.inbound.web;

import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingMetadata;
import br.com.forjaflow.marketplace.application.FileAssetUseCase;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileAssetControllerTest {
    private final FileAssetUseCase files = mock(FileAssetUseCase.class);
    private final FileAssetController controller = new FileAssetController(files);

    @Test
    void inspectsSlicingMetadataForAsset() {
        UUID id = UUID.randomUUID();
        SlicingMetadata metadata = new SlicingMetadata(BigDecimal.TEN, 30, List.of());
        when(files.inspectSlicingProject(id)).thenReturn(metadata);

        assertThat(controller.inspectSlicingProject(id)).isEqualTo(metadata);

        verify(files).inspectSlicingProject(id);
    }
}
