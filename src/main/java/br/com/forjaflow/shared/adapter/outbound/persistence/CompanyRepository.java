package br.com.forjaflow.shared.adapter.outbound.persistence;

import br.com.forjaflow.shared.domain.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {
}
