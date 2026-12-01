package com.yeshimin.yeahboot.storage;

import com.qiniu.storage.BucketManager;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.storage.common.properties.StorageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class QiniuStorageProviderTest {

    @Mock
    private BucketManager bucketManager;

    private QiniuStorageProvider provider;

    @BeforeEach
    void setUp() {
        provider = new QiniuStorageProvider(new StorageProperties());
        ReflectionTestUtils.setField(provider, "bucketManager", bucketManager);
    }

    @Test
    void deleteUsesRecordedBucketAndFullObjectPath() throws Exception {
        SysStorageEntity storage = new SysStorageEntity();
        storage.setBucket("recorded-bucket");
        storage.setPath("media");
        storage.setFileKey("file-key");
        storage.setSuffix("bin");

        provider.delete("file-key", storage);

        verify(bucketManager).delete("recorded-bucket", "media/file-key.bin");
    }
}
