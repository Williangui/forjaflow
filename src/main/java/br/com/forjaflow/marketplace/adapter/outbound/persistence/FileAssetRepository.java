package br.com.forjaflow.marketplace.adapter.outbound.persistence;

import br.com.forjaflow.marketplace.application.port.outbound.FileAssetPort;
import br.com.forjaflow.marketplace.domain.FileAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FileAssetRepository extends JpaRepository<FileAsset, UUID>, FileAssetPort {
}
