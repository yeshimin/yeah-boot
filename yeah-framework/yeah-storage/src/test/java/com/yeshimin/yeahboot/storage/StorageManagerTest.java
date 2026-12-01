package com.yeshimin.yeahboot.storage;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.sun.net.httpserver.HttpServer;
import com.yeshimin.yeahboot.common.common.enums.StorageTypeEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.SysStorageRepo;
import com.yeshimin.yeahboot.storage.common.properties.StorageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StorageManagerTest {

    private static final byte[] CONTENT = "storage-copy-content".getBytes(StandardCharsets.UTF_8);
    private static final String SOURCE_KEY = "source-key";
    private static final String COPY_KEY = "new-key";

    @Mock
    private SysStorageRepo sysStorageRepo;
    @Mock
    private StorageProvider provider;

    private StorageManager manager;
    private SysStorageEntity source;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysStorageEntity.class);
        StorageProperties properties = new StorageProperties();
        properties.setEnabled(true);
        manager = new StorageManager(properties, sysStorageRepo, Collections.singletonList(provider));
        when(provider.getStorageType()).thenReturn(StorageTypeEnum.LOCAL);
        manager.init();

        source = new SysStorageEntity();
        source.setId(1L);
        source.setStorageType(StorageTypeEnum.LOCAL.getValue());
        source.setBasePath("/storage");
        source.setBucket("source-bucket");
        source.setPath("media");
        source.setFileKey(SOURCE_KEY);
        source.setSuffix("bin");
        source.setOriginalName("source.bin");
        source.setIsPublic(Boolean.TRUE);
        source.setIsUsed(Boolean.TRUE);
        when(sysStorageRepo.getOneByFileKey(SOURCE_KEY)).thenReturn(source);
    }

    @Test
    void copyCreatesNewKeyAndRecordWithoutChangingSource() throws Exception {
        TrackingInputStream input = new TrackingInputStream(CONTENT);
        SysStorageEntity copied = this.newCopy();
        when(provider.get(SOURCE_KEY, source)).thenReturn(new StorageGetResult(input, false));
        when(provider.put(eq("source-bucket"), eq("media"), any(InputStream.class), eq("source.bin"), eq(true)))
                .thenReturn(copied);
        doReturn(true).when(copied).insert();

        SysStorageEntity result = manager.copy(SOURCE_KEY);

        assertEquals(COPY_KEY, result.getFileKey());
        assertNotEquals(SOURCE_KEY, result.getFileKey());
        assertFalse(result.getIsUsed());
        assertTrue(result.getIsPublic());
        assertEquals(SOURCE_KEY, source.getFileKey());
        assertEquals(Boolean.TRUE, source.getIsUsed());
        assertTrue(input.closed);

        ArgumentCaptor<InputStream> stream = ArgumentCaptor.forClass(InputStream.class);
        verify(provider).put(eq("source-bucket"), eq("media"), stream.capture(), eq("source.bin"), eq(true));
        assertArrayEquals(CONTENT, readBytes(stream.getValue()));
        verify(copied).insert();
        verify(copied, never()).deleteById();
        verify(provider, never()).delete(anyString(), any(SysStorageEntity.class));
    }

    @Test
    void copyCanOverrideBucketPathAndUsedState() {
        SysStorageEntity copied = this.newCopy();
        when(provider.get(SOURCE_KEY, source)).thenReturn(
                new StorageGetResult(new ByteArrayInputStream(CONTENT), false));
        when(provider.put(eq("target-bucket"), eq("target-path"), any(InputStream.class), eq("source.bin"), eq(true)))
                .thenReturn(copied);
        doReturn(true).when(copied).insert();

        SysStorageEntity result = manager.copy(SOURCE_KEY, "target-bucket", "target-path", true);

        assertTrue(result.getIsUsed());
        verify(provider).put(eq("target-bucket"), eq("target-path"), any(InputStream.class),
                eq("source.bin"), eq(true));
    }

    @Test
    void failedObjectWriteRollsBackNewObjectAndKeepsSource() {
        SysStorageEntity copied = this.newCopy();
        copied.setSuccess(Boolean.FALSE);
        when(provider.get(SOURCE_KEY, source)).thenReturn(
                new StorageGetResult(new ByteArrayInputStream(CONTENT), false));
        when(provider.put(eq("source-bucket"), eq("media"), any(InputStream.class), eq("source.bin"), eq(true)))
                .thenReturn(copied);

        BaseException error = assertThrows(BaseException.class, () -> manager.copy(SOURCE_KEY));

        assertEquals("复制文件写入失败", error.getMessage());
        verify(copied, never()).insert();
        verify(provider).delete(COPY_KEY, copied);
        verify(provider, never()).delete(SOURCE_KEY, source);
    }

    @Test
    void failedRecordInsertRollsBackNewRecordAndObject() {
        SysStorageEntity copied = this.newCopy();
        copied.setId(2L);
        when(provider.get(SOURCE_KEY, source)).thenReturn(
                new StorageGetResult(new ByteArrayInputStream(CONTENT), false));
        when(provider.put(eq("source-bucket"), eq("media"), any(InputStream.class), eq("source.bin"), eq(true)))
                .thenReturn(copied);
        doReturn(false).when(copied).insert();
        doReturn(true).when(copied).deleteById();

        BaseException error = assertThrows(BaseException.class, () -> manager.copy(SOURCE_KEY));

        assertEquals("复制文件记录写入失败", error.getMessage());
        verify(copied).deleteById();
        verify(provider).delete(COPY_KEY, copied);
        verify(provider, never()).delete(SOURCE_KEY, source);
    }

    @Test
    void recordInsertExceptionStillRollsBackNewRecordAndObject() {
        SysStorageEntity copied = this.newCopy();
        copied.setId(2L);
        when(provider.get(SOURCE_KEY, source)).thenReturn(
                new StorageGetResult(new ByteArrayInputStream(CONTENT), false));
        when(provider.put(eq("source-bucket"), eq("media"), any(InputStream.class), eq("source.bin"), eq(true)))
                .thenReturn(copied);
        doThrow(new IllegalStateException("insert failed")).when(copied).insert();
        doReturn(true).when(copied).deleteById();

        BaseException error = assertThrows(BaseException.class, () -> manager.copy(SOURCE_KEY));

        assertEquals("复制存储文件失败", error.getMessage());
        verify(copied).deleteById();
        verify(provider).delete(COPY_KEY, copied);
        verify(provider, never()).delete(SOURCE_KEY, source);
    }

    @Test
    void reusedProviderKeyIsRejectedWithoutDeletingSource() {
        SysStorageEntity copied = this.newCopy();
        copied.setFileKey(SOURCE_KEY);
        when(provider.get(SOURCE_KEY, source)).thenReturn(
                new StorageGetResult(new ByteArrayInputStream(CONTENT), false));
        when(provider.put(eq("source-bucket"), eq("media"), any(InputStream.class), eq("source.bin"), eq(true)))
                .thenReturn(copied);

        BaseException error = assertThrows(BaseException.class, () -> manager.copy(SOURCE_KEY));

        assertEquals("存储提供者未生成新的文件Key", error.getMessage());
        verify(provider, never()).delete(anyString(), any(SysStorageEntity.class));
        verify(copied, never()).deleteById();
    }

    @Test
    void qiniuSignedUrlIsDownloadedThroughControlledRedirect() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/start", exchange -> {
            exchange.getResponseHeaders().add("Location", "/object?download=1");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/object", exchange -> {
            exchange.sendResponseHeaders(200, CONTENT.length);
            exchange.getResponseBody().write(CONTENT);
            exchange.close();
        });
        server.start();
        try {
            this.useQiniuSource();
            String signedUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/start?sig=secret";
            SysStorageEntity copied = this.newCopy();
            copied.setStorageType(StorageTypeEnum.QINIU.getValue());
            when(provider.get(SOURCE_KEY, source)).thenReturn(new StorageGetResult(signedUrl, true));
            when(provider.put(eq("source-bucket"), eq("media"), any(InputStream.class), eq("source.bin"), eq(true)))
                    .thenAnswer(invocation -> {
                        assertArrayEquals(CONTENT, readBytes(invocation.getArgument(2)));
                        return copied;
                    });
            doReturn(true).when(copied).insert();

            SysStorageEntity result = manager.copy(SOURCE_KEY);

            assertEquals(COPY_KEY, result.getFileKey());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void qiniuDownloadAllowsFilesLargerThanFiftyMiB() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/large", exchange -> {
            exchange.sendResponseHeaders(200, 50L * 1024 * 1024 + 1);
            exchange.close();
        });
        server.start();
        try {
            this.useQiniuSource();
            String signedUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/large?sig=secret";
            SysStorageEntity copied = this.newCopy();
            when(provider.get(SOURCE_KEY, source)).thenReturn(new StorageGetResult(signedUrl, true));
            when(provider.put(eq("source-bucket"), eq("media"), any(InputStream.class), eq("source.bin"), eq(true)))
                    .thenReturn(copied);
            doReturn(true).when(copied).insert();

            SysStorageEntity result = manager.copy(SOURCE_KEY);

            assertEquals(COPY_KEY, result.getFileKey());
            verify(provider).put(eq("source-bucket"), eq("media"), any(InputStream.class),
                    eq("source.bin"), eq(true));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void copyCanTargetAnotherProviderAndRollbackUsesDestination() {
        StorageProvider targetProvider = org.mockito.Mockito.mock(StorageProvider.class);
        when(targetProvider.getStorageType()).thenReturn(StorageTypeEnum.MINIO);
        StorageProperties properties = new StorageProperties();
        properties.setEnabled(true);
        manager = new StorageManager(properties, sysStorageRepo, Arrays.asList(provider, targetProvider));
        manager.init();

        SysStorageEntity copied = this.newCopy();
        copied.setStorageType(StorageTypeEnum.MINIO.getValue());
        copied.setSuccess(Boolean.FALSE);
        when(provider.get(SOURCE_KEY, source)).thenReturn(
                new StorageGetResult(new ByteArrayInputStream(CONTENT), false));
        when(targetProvider.put(eq("target-bucket"), eq("target-path"), any(InputStream.class),
                eq("source.bin"), eq(true))).thenReturn(copied);

        BaseException error = assertThrows(BaseException.class,
                () -> manager.copy(SOURCE_KEY, "target-bucket", "target-path", true, StorageTypeEnum.MINIO));

        assertEquals("复制文件写入失败", error.getMessage());
        verify(targetProvider).delete(COPY_KEY, copied);
        verify(provider, never()).delete(anyString(), any(SysStorageEntity.class));
    }

    private static byte[] readBytes(InputStream input) throws IOException {
        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private void useQiniuSource() {
        source.setStorageType(StorageTypeEnum.QINIU.getValue());
        when(provider.getStorageType()).thenReturn(StorageTypeEnum.QINIU);
        manager.init();
    }

    private SysStorageEntity newCopy() {
        SysStorageEntity copied = spy(new SysStorageEntity());
        copied.setStorageType(StorageTypeEnum.LOCAL.getValue());
        copied.setBasePath("/storage");
        copied.setBucket("source-bucket");
        copied.setPath("media");
        copied.setFileKey(COPY_KEY);
        copied.setSuffix("bin");
        copied.setOriginalName("source.bin");
        copied.setIsPublic(Boolean.TRUE);
        copied.setSuccess(Boolean.TRUE);
        return copied;
    }

    private static class TrackingInputStream extends ByteArrayInputStream {

        private boolean closed;

        TrackingInputStream(byte[] content) {
            super(content);
        }

        @Override
        public void close() throws IOException {
            this.closed = true;
            super.close();
        }
    }
}
