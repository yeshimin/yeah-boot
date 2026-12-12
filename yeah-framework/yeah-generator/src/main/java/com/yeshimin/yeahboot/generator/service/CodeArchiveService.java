package com.yeshimin.yeahboot.generator.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.generator.domain.vo.GeneratedFileVo;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 生成文件 ZIP 打包
 */
@Service
public class CodeArchiveService {

    /**
     * 打包为 ZIP 字节数组
     */
    public byte[] zip(List<GeneratedFileVo> files) {
        if (files == null || files.isEmpty()) {
            throw new BaseException("没有可打包的生成文件");
        }
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream, StandardCharsets.UTF_8)) {
            for (GeneratedFileVo file : files) {
                ZipEntry entry = new ZipEntry(this.normalizePath(file.getPath()));
                zipOutputStream.putNextEntry(entry);
                zipOutputStream.write(file.getContent().getBytes(StandardCharsets.UTF_8));
                zipOutputStream.closeEntry();
            }
            zipOutputStream.finish();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new BaseException("代码包打包失败");
        }
    }

    // ================================================================================

    private String normalizePath(String path) {
        if (path == null) {
            throw new BaseException("生成文件路径不能为空");
        }
        String normalized = path.replace('\\', '/').trim();
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isEmpty() || normalized.contains("..")) {
            throw new BaseException("生成文件路径不合法");
        }
        return normalized;
    }
}
