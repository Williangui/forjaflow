package br.com.forjaflow.inventory.application.port.outbound;

import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface FilamentSpoolPort extends CrudRepositoryPort<FilamentSpool, UUID> {
    Optional<FilamentSpool> findLockedById(UUID id);

    List<FilamentSpool> findAllByOrderByCodeAsc();

    boolean existsByCode(String code);

    long nextSpoolCodeSequenceValue();
}
