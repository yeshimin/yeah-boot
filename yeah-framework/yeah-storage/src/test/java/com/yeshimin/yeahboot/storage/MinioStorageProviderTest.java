package com.yeshimin.yeahboot.storage;

import com.yeshimin.yeahboot.common.common.enums.StorageTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.storage.common.properties.StorageProperties;
import io.minio.MinioClient;
import io.minio.PutObjectOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.StreamUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinioStorageProviderTest {

    private static final byte[] CONTENT = "minio-copy-content".getBytes(StandardCharsets.UTF_8);

    @Mock
    private MinioClient minioClient;

    private MinioStorageProvider provider;

    @BeforeEach
    void setUp() {
        StorageProperties properties = new StorageProperties();
        StorageProperties.Impl impl = new StorageProperties.Impl();
        StorageProperties.MinioImpl minio = new StorageProperties.MinioImpl();
        minio.setBucket("default-bucket");
        minio.setPublicBucket("public-bucket");
        minio.setPriority(1);
        impl.setMinio(minio);
        properties.setImpl(impl);

        provider = new MinioStorageProvider(properties);
        ReflectionTestUtils.setField(provider, "minio", minio);
        ReflectionTestUtils.setField(provider, "minioClient", minioClient);
    }

    @Test
    void bytePutUsesResolvedBucketAndPathPrefixedKey() throws Exception {
        doAnswer(invocation -> {
            InputStream input = invocation.getArgument(2);
            assertArrayEquals(CONTENT, StreamUtils.copyToByteArray(input));
            return null;
        }).when(minioClient).putObject(eq("target-bucket"), any(String.class), any(InputStream.class),
                any(PutObjectOptions.class));

        SysStorageEntity result = provider.put("target-bucket", "media", CONTENT, "copy.bin", false);

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(minioClient).putObject(eq("target-bucket"), key.capture(), any(InputStream.class),
                any(PutObjectOptions.class));
        assertTrue(key.getValue().startsWith("media/"));
        assertTrue(key.getValue().endsWith(".bin"));
        assertEquals("target-bucket", result.getBucket());
        assertEquals("media", result.getPath());
        assertEquals(StorageTypeEnum.MINIO.getValue(), result.getStorageType());
        assertTrue(result.getSuccess());
    }

    @Test
    void getAndDeleteUseRecordedBucketAndFullObjectPath() throws Exception {
        SysStorageEntity storage = new SysStorageEntity();
        storage.setBucket("recorded-bucket");
        storage.setPath("media");
        storage.setFileKey("file-key");
        storage.setSuffix("bin");
        when(minioClient.getObject("recorded-bucket", "media/file-key.bin"))
                .thenReturn(new ByteArrayInputStream(CONTENT));

        StorageGetResult result = provider.get("file-key", storage);

        try (InputStream input = result.getInputStream()) {
            assertArrayEquals(CONTENT, StreamUtils.copyToByteArray(input));
        }
        provider.delete("file-key", storage);
        verify(minioClient).removeObject("recorded-bucket", "media/file-key.bin");
    }
}
