package br.com.forjaflow.catalog.adapter.outbound.persistence;

import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.domain.ProductVariation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ProductVariationRepository extends JpaRepository<ProductVariation, UUID>, ProductVariationPort {
    boolean existsBySkuIgnoreCase(String sku);

    @EntityGraph(attributePaths = "filaments")
    @Query("select v from ProductVariation v where v.id = :id")
    Optional<ProductVariation> findByIdWithFilaments(UUID id);
}
