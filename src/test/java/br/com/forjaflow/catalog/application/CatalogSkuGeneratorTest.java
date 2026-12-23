package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.port.outbound.ProductPort;
import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.application.port.outbound.SkuSequencePort;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.SkuSequence;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import jakarta.persistence.LockModeType;

class CatalogSkuGeneratorTest {
    private final SkuSequencePort sequences = mock(SkuSequencePort.class);
    private final ProductPort products = mock(ProductPort.class);
    private final ProductVariationPort variations = mock(ProductVariationPort.class);
    private final CatalogSkuGenerator generator = new CatalogSkuGenerator(sequences, products, variations);

    @Test
    void advancesTheSegmentSequenceAndSkipsExistingProductOrVariationSkus() {
        when(sequences.findBySegmentForUpdate(CatalogSegment.PERSONALIZADOS))
                .thenReturn(Optional.of(new SkuSequence(CatalogSegment.PERSONALIZADOS, 0)));
        when(products.existsBySkuIgnoreCase("PLACA-000001")).thenReturn(true);
        when(products.existsBySkuIgnoreCase("PLACA-000002")).thenReturn(false);
        when(variations.existsBySkuIgnoreCase("PLACA-000002")).thenReturn(false);

        assertThat(generator.next(CatalogSegment.PERSONALIZADOS, "Placa personalizada"))
                .isEqualTo("PLACA-000002");
        verify(sequences).findBySegmentForUpdate(CatalogSegment.PERSONALIZADOS);
    }

    @Test
    void buildsSequentialSkuFromFirstWordOfProductName() {
        when(sequences.findBySegmentForUpdate(CatalogSegment.IMPRESSAO_3D))
                .thenReturn(Optional.of(new SkuSequence(CatalogSegment.IMPRESSAO_3D, 0)));
        when(products.existsBySkuIgnoreCase("CANECA-000001")).thenReturn(false);
        when(variations.existsBySkuIgnoreCase("CANECA-000001")).thenReturn(false);

        assertThat(generator.next(CatalogSegment.IMPRESSAO_3D, "Caneca personalizada azul"))
                .isEqualTo("CANECA-000001");
    }

    @Test
    void limitsLongProductNamesAndRemovesAccents() {
        when(sequences.findBySegmentForUpdate(CatalogSegment.PERSONALIZADOS))
                .thenReturn(Optional.of(new SkuSequence(CatalogSegment.PERSONALIZADOS, 0)));
        when(products.existsBySkuIgnoreCase("PERSONALIZAC-000001")).thenReturn(false);
        when(variations.existsBySkuIgnoreCase("PERSONALIZAC-000001")).thenReturn(false);

        assertThat(generator.next(CatalogSegment.PERSONALIZADOS, "Personalização"))
                .isEqualTo("PERSONALIZAC-000001");
    }

    @Test
    void locksTheSequenceRowToSerializeConcurrentSkuAllocation() throws Exception {
        Lock lock = br.com.forjaflow.catalog.adapter.outbound.persistence.SkuSequenceRepository.class
                .getMethod("findBySegmentForUpdate", CatalogSegment.class).getAnnotation(Lock.class);

        assertThat(lock).isNotNull();
        assertThat(lock.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }
}
