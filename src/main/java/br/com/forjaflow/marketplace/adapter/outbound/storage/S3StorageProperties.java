package br.com.forjaflow.marketplace.adapter.outbound.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "forjaflow.storage.s3")
public record S3StorageProperties(String endpoint, String bucket, String region,
                                 String accessKey, String secretKey) {
}
