package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.SecondarySupplyPort;
import br.com.forjaflow.inventory.domain.SecondarySupply;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SecondarySupplyRepository extends JpaRepository<SecondarySupply, UUID>, SecondarySupplyPort {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SecondarySupply s where s.id = :id")
    Optional<SecondarySupply> findByIdForUpdate(@Param("id") UUID id);
}
