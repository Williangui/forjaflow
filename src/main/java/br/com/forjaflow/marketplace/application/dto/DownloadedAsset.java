package br.com.forjaflow.marketplace.application.dto;

import org.springframework.core.io.InputStreamResource;

public record DownloadedAsset(InputStreamResource resource, String fileName, long sizeBytes) {
}
