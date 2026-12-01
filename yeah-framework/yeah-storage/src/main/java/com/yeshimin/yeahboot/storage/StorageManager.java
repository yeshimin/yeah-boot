package com.yeshimin.yeahboot.storage;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.enums.ErrorCodeEnum;
import com.yeshimin.yeahboot.common.common.enums.StorageTypeEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.common.utils.YsmUtils;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.SysStorageRepo;
import com.yeshimin.yeahboot.storage.common.properties.StorageProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.Nullable;
import jakarta.annotation.PostConstruct;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 存储管理器
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageManager {

    private static final int MAX_REDIRECTS = 5;
    private static final int CONNECT_TIMEOUT_MILLIS = 5000;
    private static final int READ_TIMEOUT_MILLIS = 10000;

    private final StorageProperties storageProperties;

    private final SysStorageRepo sysStorageRepo;

    private final List<StorageProvider> storageProviders;

    private Map<StorageTypeEnum, StorageProvider> mapStorageProvider;

    @PostConstruct
    public void init() {
        log.info("storageProviders.size: {}", storageProviders.size());

        if (!this.isEnabled()) {
            log.info("[yeah-boot.storage] is disabled.");
            return;
        }

        if (storageProviders.isEmpty()) {
            throw new IllegalArgumentException("No storage providers found");
        }

        // sort by priority
        storageProviders.sort(Comparator.comparing(StorageProvider::getPriority));

        // list to map
        mapStorageProvider = storageProviders.stream()
                .collect(Collectors.toMap(StorageProvider::getStorageType, provider -> provider));
    }

    public SysStorageEntity put(@Nullable String bucketName, @Nullable String path, Object file,
                                @Nullable StorageTypeEnum storageType) {
        return this.put(bucketName, path, file, storageType, false, false);
    }

    /**
     * 获取最终使用的存储类型
     */
    public StorageTypeEnum getStorageType(@Nullable StorageTypeEnum storageType) {
        this.checkEnabled();
        return this.getProvider(storageType).getStorageType();
    }

    /**
     * 全参方法
     */
    public SysStorageEntity put(@Nullable String bucketName, @Nullable String path, Object file,
                                @Nullable StorageTypeEnum storageType, boolean isPublic, boolean isUsed) {
        this.checkEnabled();
        SysStorageEntity entity = this.getProvider(storageType).put(bucketName, path, file, isPublic);
        return this.saveEntity(entity, isPublic, isUsed);
    }

    /**
     * 字节数组上传（用于服务端生成文件，如缩略图）
     */
    public SysStorageEntity put(@Nullable String bucketName, @Nullable String path, byte[] fileBytes,
                                String fileOriginName, @Nullable StorageTypeEnum storageType,
                                boolean isPublic, boolean isUsed) {
        this.checkEnabled();
        SysStorageEntity entity = this.getProvider(storageType)
                .put(bucketName, path, fileBytes, fileOriginName, isPublic);
        return this.saveEntity(entity, isPublic, isUsed);
    }

    private SysStorageEntity saveEntity(SysStorageEntity entity, boolean isPublic, boolean isUsed) {
        entity.setIsPublic(isPublic);
        entity.setIsUsed(isUsed);
        // 暂定如果一天后还没被使用到则可以清理掉
        entity.setCleanableTime(LocalDateTime.now().plusDays(1));
        boolean r = entity.insert();
        log.info("StorageManager.put.result: {}", r);
        return entity;
    }

    public StorageGetResult get(String fileKey) {
        this.checkEnabled();
        SysStorageEntity sysStorage = sysStorageRepo.getOneByFileKey(fileKey);
        return this.get(fileKey, sysStorage);
    }

    public StorageGetResult get(String fileKey, SysStorageEntity sysStorage) {
        this.checkEnabled();
        StorageTypeEnum storageType = StorageTypeEnum.of(sysStorage.getStorageType());
        StorageGetResult result = this.getProvider(storageType).get(fileKey, sysStorage);
        if (result == null) {
            throw new BaseException(ErrorCodeEnum.FAIL, "获取文件失败");
        }
        return result;
    }

    /**
     * 复制为新业务独占的文件与存储记录，源文件和源记录保持不变。
     */
    public SysStorageEntity copy(String sourceFileKey) {
        return this.copy(sourceFileKey, null, null, false);
    }

    /**
     * 复制到同一 Provider；bucket/path 为空时沿用源记录。
     */
    public SysStorageEntity copy(String sourceFileKey, @Nullable String bucketName,
                                 @Nullable String path, boolean isUsed) {
        return this.copy(sourceFileKey, bucketName, path, isUsed, null);
    }

    /**
     * 流式复制到指定 Provider；目标类型为空时沿用源 Provider。
     */
    public SysStorageEntity copy(String sourceFileKey, @Nullable String bucketName,
                                 @Nullable String path, boolean isUsed,
                                 @Nullable StorageTypeEnum targetStorageType) {
        this.checkEnabled();
        if (StrUtil.isBlank(sourceFileKey)) {
            throw new BaseException(ErrorCodeEnum.FAIL, "源文件Key不能为空");
        }

        SysStorageEntity source = sysStorageRepo.getOneByFileKey(sourceFileKey);
        StorageTypeEnum sourceType = StorageTypeEnum.of(source.getStorageType());
        if (sourceType == null) {
            throw new BaseException(ErrorCodeEnum.FAIL, "不支持的存储类型");
        }
        StorageProvider sourceProvider = this.getProvider(sourceType);
        StorageProvider targetProvider = this.getProvider(targetStorageType == null ? sourceType : targetStorageType);

        SysStorageEntity copied = null;
        boolean insertAttempted = false;
        try (InputStream input = this.openFile(sourceProvider, source)) {
            String targetBucket = StrUtil.isBlank(bucketName) ? source.getBucket() : bucketName;
            String targetPath = StrUtil.isBlank(path) ? source.getPath() : path;
            copied = targetProvider.put(targetBucket, targetPath, input, source.getOriginalName(),
                    Boolean.TRUE.equals(source.getIsPublic()));
            if (copied == null || !Boolean.TRUE.equals(copied.getSuccess())) {
                throw new BaseException(ErrorCodeEnum.FAIL, "复制文件写入失败");
            }
            if (source.getFileKey().equals(copied.getFileKey())) {
                throw new BaseException(ErrorCodeEnum.FAIL, "存储提供者未生成新的文件Key");
            }

            copied.setIsPublic(Boolean.TRUE.equals(source.getIsPublic()));
            copied.setIsUsed(isUsed);
            copied.setCleanableTime(LocalDateTime.now().plusDays(1));
            insertAttempted = true;
            boolean inserted = copied.insert();
            log.info("StorageManager.copy.result: {}", inserted);
            if (!inserted) {
                throw new BaseException(ErrorCodeEnum.FAIL, "复制文件记录写入失败");
            }
            return copied;
        } catch (BaseException e) {
            this.rollbackCopy(targetProvider, source, copied, insertAttempted);
            throw e;
        } catch (Exception e) {
            this.rollbackCopy(targetProvider, source, copied, insertAttempted);
            throw new BaseException(ErrorCodeEnum.FAIL, "复制存储文件失败");
        }
    }

    public void deleteCopiedFileQuietly(SysStorageEntity copied) {
        try {
            StorageTypeEnum storageType = StorageTypeEnum.of(copied.getStorageType());
            this.getProvider(storageType).delete(copied.getFileKey(), copied);
        } catch (Exception e) {
            log.error("StorageManager.copy.rollback.object.failed");
        }
    }

    /**
     * 删除
     */
    public void delete(String fileKey) {
        this.checkEnabled();
        SysStorageEntity sysStorage = sysStorageRepo.findOneByFileKey(fileKey);
        if (sysStorage == null) {
            return;
        }
        sysStorage.deleteById();

        StorageTypeEnum storageType = StorageTypeEnum.of(sysStorage.getStorageType());
        this.getProvider(storageType).delete(fileKey, sysStorage);
    }

    /**
     * 获取下载信息
     */
    public String getDownloadInfo(String fileKey, String fileName) {
        this.checkEnabled();
        SysStorageEntity sysStorage = sysStorageRepo.getOneByFileKey(fileKey);
        return this.getProvider().getDownloadInfo(fileKey, fileName, sysStorage);
    }

    /**
     * 获取完整路径
     */
    public String getFullPath(SysStorageEntity sysStorage) {
        // name + suffix
        String fileName = this.getKeyWithSuffix(sysStorage.getFileKey(), sysStorage.getSuffix());
        // path + name + suffix
        String finalName = YsmUtils.path(sysStorage.getPath(), fileName);
        String path = YsmUtils.path(sysStorage.getBasePath(), sysStorage.getBucket(), finalName);
        log.info("path: {}", path);
        return path;
    }

    /**
     * 标记使用
     */
    public void markUse(String... fileKey) {
        this.markUse(true, fileKey);
    }

    /**
     * 取消使用标记
     */
    public void unmarkUse(String... fileKey) {
        this.markUse(false, fileKey);
    }

    // ================================================================================

    private InputStream openFile(StorageProvider provider, SysStorageEntity source) {
        StorageGetResult result = provider.get(source.getFileKey(), source);
        if (result == null) {
            throw new BaseException(ErrorCodeEnum.FAIL, "获取待复制文件失败");
        }
        if (result.isRedirect()) {
            return this.download(result.getRedirectUrl());
        }
        InputStream input = result.getInputStream();
        if (input == null) {
            throw new BaseException(ErrorCodeEnum.FAIL, "获取待复制文件失败");
        }
        return input;
    }

    /**
     * 七牛返回签名下载地址；手动跟随重定向，避免自动重定向绕过次数与协议限制。
     */
    private InputStream download(String signedUrl) {
        try {
            if (StrUtil.isBlank(signedUrl)) {
                throw new BaseException(ErrorCodeEnum.FAIL, "获取待复制文件下载地址失败");
            }
            URI uri = URI.create(signedUrl);
            for (int redirects = 0; ; redirects++) {
                String protocol = uri.getScheme();
                if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
                    throw new BaseException(ErrorCodeEnum.FAIL, "待复制文件下载协议不受支持");
                }

                HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
                connection.setReadTimeout(READ_TIMEOUT_MILLIS);
                connection.setUseCaches(false);
                connection.setRequestMethod("GET");
                boolean streamReturned = false;
                try {
                    int status = connection.getResponseCode();
                    if (this.isRedirectStatus(status)) {
                        if (redirects >= MAX_REDIRECTS) {
                            throw new BaseException(ErrorCodeEnum.FAIL, "待复制文件重定向次数超限");
                        }
                        String location = connection.getHeaderField("Location");
                        if (StrUtil.isBlank(location)) {
                            throw new BaseException(ErrorCodeEnum.FAIL, "待复制文件重定向地址缺失");
                        }
                        uri = uri.resolve(location).normalize();
                        continue;
                    }
                    if (status != HttpURLConnection.HTTP_OK) {
                        throw new BaseException(ErrorCodeEnum.FAIL, "待复制文件下载失败");
                    }
                    InputStream input = connection.getInputStream();
                    streamReturned = true;
                    return new FilterInputStream(input) {
                        @Override
                        public void close() throws IOException {
                            try {
                                super.close();
                            } finally {
                                connection.disconnect();
                            }
                        }
                    };
                } finally {
                    if (!streamReturned) {
                        connection.disconnect();
                    }
                }
            }
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            // 异常可能携带签名 URL，不记录、也不向上传递原始消息。
            throw new BaseException(ErrorCodeEnum.FAIL, "下载待复制文件失败");
        }
    }

    private boolean isRedirectStatus(int status) {
        return status == HttpURLConnection.HTTP_MOVED_PERM
                || status == HttpURLConnection.HTTP_MOVED_TEMP
                || status == HttpURLConnection.HTTP_SEE_OTHER
                || status == 307
                || status == 308;
    }

    private void rollbackCopy(StorageProvider provider, SysStorageEntity source,
                              @Nullable SysStorageEntity copied, boolean insertAttempted) {
        if (copied == null || source.getFileKey().equals(copied.getFileKey())) {
            return;
        }
        if (insertAttempted && copied.getId() != null) {
            try {
                if (!copied.deleteById()) {
                    log.error("StorageManager.copy.rollback.record.failed");
                }
            } catch (Exception e) {
                log.error("StorageManager.copy.rollback.record.failed");
            }
        }
        try {
            provider.delete(copied.getFileKey(), copied);
        } catch (Exception e) {
            log.error("StorageManager.copy.rollback.object.failed");
        }
    }

    private StorageProvider getProvider() {
        return this.getProvider(null);
    }

    private StorageProvider getProvider(StorageTypeEnum storageType) {
        if (storageType != null) {
            StorageProvider provider = mapStorageProvider.get(storageType);
            if (provider == null) {
                throw new BaseException(ErrorCodeEnum.FAIL, "不支持的存储类型");
            }
            return provider;
        }
        // storageProviders是根据配置的priority排序的
        return storageProviders.get(0);
    }

    private boolean isEnabled() {
        return storageProperties.getEnabled();
    }

    private void checkEnabled() {
        if (!this.isEnabled()) {
            throw new BaseException(ErrorCodeEnum.FAIL, "存储功能未启用");
        }
    }

    /**
     * getKeyWithSuffix
     */
    private String getKeyWithSuffix(String key, String suffix) {
        return StrUtil.isBlank(suffix) ? key : key + "." + suffix;
    }

    /**
     * 标记使用
     */
    private void markUse(boolean isUsed, String... fileKey) {
        sysStorageRepo.markUse(isUsed, fileKey);
    }
}
