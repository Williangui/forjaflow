package br.com.forjaflow.marketplace.adapter.inbound.web;

import br.com.forjaflow.marketplace.domain.FileAssetType;
import br.com.forjaflow.marketplace.application.FileAssetUseCase;
import br.com.forjaflow.marketplace.application.dto.AssetView;
import br.com.forjaflow.marketplace.application.dto.DownloadedAsset;
import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingMetadata;
import br.com.forjaflow.catalog.adapter.outbound.slicing.SlicingMetadataParser;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileAssetController {
    private final FileAssetUseCase files;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AssetView upload(@RequestParam("file") MultipartFile file,
                                             @RequestParam("type") @NotNull FileAssetType type) {
        return files.store(file, type);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) {
        DownloadedAsset asset = files.download(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(asset.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(asset.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(asset.resource());
    }

    @GetMapping("/{id}/slicing-metadata")
    public SlicingMetadata inspectSlicingProject(@PathVariable UUID id) {
        return files.inspectSlicingProject(id);
    }
}
