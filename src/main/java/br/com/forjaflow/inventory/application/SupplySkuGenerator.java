package br.com.forjaflow.inventory.application;

import br.com.forjaflow.inventory.adapter.outbound.persistence.SupplySkuSequenceRepository;
import br.com.forjaflow.inventory.application.port.outbound.SecondarySupplyPort;
import br.com.forjaflow.shared.application.SkuNaming;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SupplySkuGenerator {
    private static final int MAX_COLLISION_ATTEMPTS = 100_000;

    private final SupplySkuSequenceRepository sequences;
    private final SecondarySupplyPort supplies;

    @Transactional
    public String next(String name) {
        var sequence = sequences.findForCurrentCompanyUpdate()
                .orElseThrow(() -> new IllegalStateException("Supply SKU sequence is not configured for this company"));
        String prefix = SkuNaming.prefixFromName(name);
        for (int attempt = 0; attempt < MAX_COLLISION_ATTEMPTS; attempt++) {
            String sku = String.format(Locale.ROOT, "%s-%06d", prefix, sequence.next());
            if (!supplies.existsBySkuIgnoreCase(sku)) return sku;
        }
        throw new IllegalStateException("Could not allocate a unique supply SKU");
    }
}
