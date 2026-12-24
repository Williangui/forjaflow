package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.domain.SupplySkuSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface SupplySkuSequenceRepository extends JpaRepository<SupplySkuSequence, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select sequence from SupplySkuSequence sequence")
    Optional<SupplySkuSequence> findForCurrentCompanyUpdate();
}
