package br.com.forjaflow.marketplace.adapter.outbound.storage;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.NoSuchFileException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class S3FileStorageAdapterTest {
    @Test
    void storesReadsAndDeletesS3Objects() throws Exception {
        S3Client client = mock(S3Client.class);
        S3StorageProperties properties = new S3StorageProperties(null, "assets", "us-east-1", "key", "secret");
        S3FileStorageAdapter storage = new S3FileStorageAdapter(client, properties);
        ResponseInputStream<GetObjectResponse> response = new ResponseInputStream<>(
                GetObjectResponse.builder().build(), new ByteArrayInputStream(new byte[]{4, 5}));
        when(client.getObject(any(GetObjectRequest.class))).thenReturn(response);

        storage.store("asset", new ByteArrayInputStream(new byte[]{1, 2}), 2, "application/octet-stream");
        assertThat(storage.read("asset").readAllBytes()).containsExactly(4, 5);
        storage.delete("asset");

        verify(client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        verify(client).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void mapsMissingS3ObjectsToMissingFiles() {
        S3Client client = mock(S3Client.class);
        S3FileStorageAdapter storage = new S3FileStorageAdapter(
                client, new S3StorageProperties(null, "assets", "us-east-1", "key", "secret"));
        when(client.getObject(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("missing").build());

        assertThatThrownBy(() -> storage.read("absent"))
                .isInstanceOf(NoSuchFileException.class)
                .hasMessage("absent");
    }
}
