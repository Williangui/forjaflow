package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.port.outbound.ProductPort;
import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.domain.Product;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.catalog.domain.VariationFilament;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

class ProductUseCaseTest {
    private final ProductPort products = mock(ProductPort.class);
    private final ProductVariationPort variations = mock(ProductVariationPort.class);
    private final CatalogSkuGenerator skus = mock(CatalogSkuGenerator.class);
    private final ProductUseCase useCase = new ProductUseCase(products, variations, skus);

    @BeforeEach
    void setUp() {
        reset(products, variations, skus);
        when(products.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(variations.save(any(ProductVariation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(skus.next(CatalogSegment.PERSONALIZADOS, "Planter"))
                .thenReturn("PLANTER-000001");
        when(skus.next(CatalogSegment.PERSONALIZADOS, "Large planter"))
                .thenReturn("LARGE-000002");
    }

    @Test
    void createsListsUpdatesAndDeactivatesProducts() {
        Product created = useCase.create("Planter", CatalogSegment.PERSONALIZADOS);
        UUID id = UUID.randomUUID();
        when(products.findAllWithVariations()).thenReturn(List.of(created));
        when(products.findWithVariationsById(id)).thenReturn(Optional.of(created));

        assertThat(useCase.list()).containsExactly(created);
        assertThat(useCase.get(id)).isSameAs(created);
        assertThat(useCase.update(id, "Large planter").getName()).isEqualTo("Large planter");
        assertThat(useCase.addVariation(id, "Red").getVariations()).hasSize(1);
        assertThat(created.getSku()).isEqualTo("PLANTER-000001");
        assertThat(created.getVariations().iterator().next().getSku()).isEqualTo("LARGE-000002");
        assertThat(useCase.deactivate(id).isActive()).isFalse();
    }

    @Test
    void updatesSlicingAndFilamentsAndReportsMissingProducts() {
        Product product = new Product("SKU", "Product");
        product.addVariation("SKU-V1", "Variant");
        ProductVariation variation = product.getVariations().iterator().next();
        UUID variationId = UUID.randomUUID();
        when(variations.findByIdWithFilaments(variationId)).thenReturn(Optional.of(variation));
        Set<VariationFilament> filaments = Set.of(
                new VariationFilament(1, br.com.forjaflow.catalog.domain.Material.PLA, "Black", BigDecimal.TEN));

        ProductVariation updated = useCase.updateSlicing(variationId, "slice.3mf",
                BigDecimal.TEN, 30, BigDecimal.ONE, filaments);
        assertThat(updated.getSlicingFileKey()).isEqualTo("slice.3mf");
        assertThat(updated.getFilaments()).containsExactlyElementsOf(filaments);

        UUID missingId = UUID.randomUUID();
        when(products.findWithVariationsById(missingId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.get(missingId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(missingId.toString());
        when(variations.findByIdWithFilaments(missingId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.updateSlicing(missingId, null, BigDecimal.ONE, 1,
                BigDecimal.ZERO, Set.of()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }

    @Test
    void doesNotAllowSlicingPersonalizedVariations() {
        Product product = new Product("SKU", "Product", CatalogSegment.PERSONALIZADOS);
        product.addVariation("SKU-V1", "Variant");
        ProductVariation variation = product.getVariations().iterator().next();
        UUID variationId = UUID.randomUUID();
        when(variations.findByIdWithFilaments(variationId)).thenReturn(Optional.of(variation));

        assertThatThrownBy(() -> useCase.updateSlicing(variationId, "file.3mf", BigDecimal.ONE, 1,
                BigDecimal.ZERO, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("only available for the IMPRESSAO_3D segment");
    }
}
