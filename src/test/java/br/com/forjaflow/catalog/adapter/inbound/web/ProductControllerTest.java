package br.com.forjaflow.catalog.adapter.inbound.web;

import br.com.forjaflow.catalog.adapter.inbound.web.dto.ProductRequest;
import br.com.forjaflow.catalog.application.ProductUseCase;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.Product;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductControllerTest {
    private final ProductUseCase products = mock(ProductUseCase.class);
    private final ProductController controller = new ProductController(products);

    @Test
    void delegatesProductReadUpdateAndDeactivateOperations() {
        UUID id = UUID.randomUUID();
        Product product = new Product("SKU", "Product");
        when(products.get(id)).thenReturn(product);
        when(products.update(id, "Updated")).thenReturn(product);
        when(products.deactivate(id)).thenReturn(product);

        assertThat(controller.get(id).sku()).isEqualTo("SKU");
        assertThat(controller.update(id, new ProductRequest("Updated", CatalogSegment.PERSONALIZADOS))
                .sku()).isEqualTo("SKU");
        assertThat(controller.deactivate(id).sku()).isEqualTo("SKU");

        verify(products).get(id);
        verify(products).update(id, "Updated");
        verify(products).deactivate(id);
    }
}
