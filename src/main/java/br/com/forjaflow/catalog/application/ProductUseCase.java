package br.com.forjaflow.catalog.application;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.catalog.domain.Product;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.catalog.domain.VariationFilament;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.application.port.outbound.ProductPort;
import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class ProductUseCase {
    private final ProductPort products;
    private final ProductVariationPort variations;
    private final CatalogSkuGenerator skus;

    public Product create(String name, CatalogSegment segment) {
        CatalogSegment selectedSegment = segment == null ? CatalogSegment.IMPRESSAO_3D : segment;
        return products.save(new Product(skus.next(selectedSegment, name), name, selectedSegment));
    }

    @Transactional(readOnly = true)
    public List<Product> list() {
        return products.findAllWithVariations();
    }

    @Transactional(readOnly = true)
    public Product get(UUID id) {
        return products.findWithVariationsById(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(ErrorMessages.PRODUCT_NOT_FOUND, id)));
    }

    public Product update(UUID id, String name) {
        Product product = get(id);
        product.updateName(name);
        return products.save(product);
    }

    public Product addVariation(UUID id, String name) {
        Product product = get(id);
        product.addVariation(skus.next(product.getSegment(), product.getName()), name);
        return products.save(product);
    }

    public Product deactivate(UUID id) {
        Product product = get(id);
        product.deactivate();
        return products.save(product);
    }

    public ProductVariation updateSlicing(UUID variationId, String fileKey, java.math.BigDecimal grams,
                                          Integer printMinutes, java.math.BigDecimal packagingCost,
                                          java.util.Set<VariationFilament> filaments) {
        ProductVariation variation = variations.findByIdWithFilaments(variationId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.PRODUCT_VARIATION_NOT_FOUND, variationId)));
        if (variation.getSegment() == CatalogSegment.PERSONALIZADOS) {
            throw new IllegalArgumentException("3MF slicing is only available for the IMPRESSAO_3D segment");
        }
        variation.updateSlicing(fileKey, grams, printMinutes, packagingCost);
        variation.setFilaments(filaments);
        return variations.save(variation);
    }
}
