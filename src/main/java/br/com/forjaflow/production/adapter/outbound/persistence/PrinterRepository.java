package br.com.forjaflow.production.adapter.outbound.persistence;

import br.com.forjaflow.production.application.port.outbound.PrinterPort;
import br.com.forjaflow.production.domain.Printer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PrinterRepository extends JpaRepository<Printer, UUID>, PrinterPort {
}
