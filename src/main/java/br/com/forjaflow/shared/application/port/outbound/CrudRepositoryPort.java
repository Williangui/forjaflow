package br.com.forjaflow.shared.application.port.outbound;

import java.util.List;
import java.util.Optional;

public interface CrudRepositoryPort<T, ID> {
    <S extends T> S save(S entity);

    Optional<T> findById(ID id);

    List<T> findAll();
}
