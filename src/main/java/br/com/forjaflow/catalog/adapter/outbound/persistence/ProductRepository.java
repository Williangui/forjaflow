package br.com.forjaflow.catalog.adapter.outbound.persistence;

import br.com.forjaflow.catalog.application.port.outbound.ProductPort;
import br.com.forjaflow.catalog.domain.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID>, ProductPort {
    boolean existsBySkuIgnoreCase(String sku);

    @EntityGraph(attributePaths = {"variations", "variations.filaments"})
    @Query("select distinct p from Product p order by p.name")
    List<Product> findAllWithVariations();

    @EntityGraph(attributePaths = {"variations", "variations.filaments"})
    @Query("select distinct p from Product p where p.id = :id")
    Optional<Product> findWithVariationsById(UUID id);
}
