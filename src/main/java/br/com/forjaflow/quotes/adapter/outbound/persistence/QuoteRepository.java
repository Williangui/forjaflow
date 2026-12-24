package br.com.forjaflow.quotes.adapter.outbound.persistence;

import br.com.forjaflow.quotes.domain.Quote;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuoteRepository extends JpaRepository<Quote, UUID> {
    @EntityGraph(attributePaths = "items")
    List<Quote> findAllByOrderByCreatedAtDesc();

    @Override
    @EntityGraph(attributePaths = "items")
    Optional<Quote> findById(UUID id);
}
