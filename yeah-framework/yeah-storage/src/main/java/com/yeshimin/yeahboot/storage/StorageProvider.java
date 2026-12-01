package com.yeshimin.yeahboot.storage;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.enums.StorageTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;

import java.io.InputStream;

/**
 * 存储提供者接口
 */
public interface StorageProvider {

    /**
     * put
     */
    SysStorageEntity put(String bucket, String path, Object file, boolean isPublic);

    /**
     * put
     */
    SysStorageEntity put(String bucket, String path, byte[] fileBytes, String fileOriginName, boolean isPublic);

    /**
     * 流式写入；实现方消费流但不应关闭调用方传入的流。
     */
    SysStorageEntity put(String bucket, String path, InputStream file, String fileOriginName, boolean isPublic);

    /**
     * get
     */
    StorageGetResult get(String fileKey, SysStorageEntity sysStorage);

    /**
     * delete
     */
    void delete(String fileKey, SysStorageEntity sysStorage);

    /**
     * getDownloadInfo
     */
    String getDownloadInfo(String fileKey, String fileName, SysStorageEntity sysStorage);

    /**
     * getPriority
     */
    int getPriority();

    /**
     * getStorageType
     */
    StorageTypeEnum getStorageType();

    /**
     * getKeyWithSuffix
     */
    default String getKeyWithSuffix(String key, String suffix) {
        return StrUtil.isBlank(suffix) ? key : key + "." + suffix;
    }
}
