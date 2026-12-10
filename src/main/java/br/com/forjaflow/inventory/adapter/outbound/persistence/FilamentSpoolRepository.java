package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.FilamentSpoolPort;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FilamentSpoolRepository extends JpaRepository<FilamentSpool, UUID>, FilamentSpoolPort {
    @Query(value = "select nextval('filament_spool_code_seq')", nativeQuery = true)
    @Override
    long nextSpoolCodeSequenceValue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select spool from FilamentSpool spool where spool.id = :id")
    Optional<FilamentSpool> findLockedById(@Param("id") UUID id);
}
