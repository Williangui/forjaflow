package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.port.outbound.ProductPort;
import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.application.port.outbound.SkuSequencePort;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.SkuSequence;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.application.SkuNaming;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CatalogSkuGenerator {
    private static final int MAX_COLLISION_ATTEMPTS = 100_000;

    private final SkuSequencePort sequences;
    private final ProductPort products;
    private final ProductVariationPort variations;

    @Transactional
    public String next(CatalogSegment segment, String productName) {
        SkuSequence sequence = sequences.findBySegmentForUpdate(segment)
                .orElseThrow(() -> new IllegalStateException("SKU sequence is not configured for " + segment));
        String prefix = SkuNaming.prefixFromName(productName);
        for (int attempt = 0; attempt < MAX_COLLISION_ATTEMPTS; attempt++) {
            String sku = String.format(Locale.ROOT, "%s-%06d", prefix, sequence.next());
            if (!products.existsBySkuIgnoreCase(sku) && !variations.existsBySkuIgnoreCase(sku)) {
                return sku;
            }
        }
        throw new IllegalStateException(ErrorMessages.REQUEST_CONFLICTS_WITH_EXISTING_DATA);
    }

}
