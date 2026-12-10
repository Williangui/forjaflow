package br.com.forjaflow.marketplace.adapter.outbound.storage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class S3StorageConfigurationTest {
    @Test
    void buildsClientWithCredentialsAndOptionalEndpoint() {
        S3StorageConfiguration configuration = new S3StorageConfiguration();
        S3StorageProperties properties = new S3StorageProperties(
                "http://localhost:9000", "assets", "us-east-1", "access", "secret");

        try (var client = configuration.s3Client(properties)) {
            assertThat(client.serviceName()).isEqualTo("s3");
        }
    }

    @Test
    void buildsClientWithoutEndpointOverride() {
        S3StorageConfiguration configuration = new S3StorageConfiguration();
        S3StorageProperties properties = new S3StorageProperties(
                null, "assets", "us-east-1", "access", "secret");

        try (var client = configuration.s3Client(properties)) {
            assertThat(client.serviceName()).isEqualTo("s3");
        }
    }
}
