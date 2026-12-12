package com.yeshimin.yeahboot.generator.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.enums.SysLogCategoryEnum;
import com.yeshimin.yeahboot.common.common.log.SysLog;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.generator.domain.dto.GenTableQueryDto;
import com.yeshimin.yeahboot.generator.domain.dto.GenerationRequestDto;
import com.yeshimin.yeahboot.generator.domain.dto.TableGenerationDto;
import com.yeshimin.yeahboot.generator.domain.vo.GenerationPreviewVo;
import com.yeshimin.yeahboot.generator.domain.vo.TableMetaVo;
import com.yeshimin.yeahboot.generator.service.CodeArchiveService;
import com.yeshimin.yeahboot.generator.service.CodeGenerationService;
import com.yeshimin.yeahboot.generator.service.TableMetadataService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;

/**
 * 代码生成接口
 */
@RestController
@RequestMapping("/admin/gen")
@RequiredArgsConstructor
public class CodeGenController {

    private final TableMetadataService tableMetadataService;

    private final CodeGenerationService codeGenerationService;

    private final CodeArchiveService codeArchiveService;

    /**
     * 查询表列表
     */
    @PreAuthorize("@pms.hasPermission('api:admin:gen:tables')")
    @GetMapping("/tables")
    public R<IPage<TableMetaVo>> queryTables(Page<TableMetaVo> page, GenTableQueryDto query) {
        return R.ok(tableMetadataService.queryTables(
                query.getKeyword(), page.getCurrent(), page.getSize()));
    }

    /**
     * 查询表默认生成配置
     */
    @PreAuthorize("@pms.hasPermission('api:admin:gen:config')")
    @GetMapping("/tables/config")
    public R<TableGenerationDto> queryTableConfig(@RequestParam String tableName) {
        return R.ok(codeGenerationService.defaultConfig(tableName));
    }

    /**
     * 生成预览
     */
    @PreAuthorize("@pms.hasPermission('api:admin:gen:preview')")
    @PostMapping("/preview")
    public R<GenerationPreviewVo> preview(@Valid @RequestBody GenerationRequestDto request) {
        return R.ok(codeGenerationService.preview(request));
    }

    /**
     * 下载代码包
     */
    @SneakyThrows
    @PreAuthorize("@pms.hasPermission('api:admin:gen:download')")
    @SysLog(value = "下载代码生成包", category = SysLogCategoryEnum.FILE)
    @PostMapping("/download")
    public ResponseEntity<byte[]> download(@Valid @RequestBody GenerationRequestDto request) {
        GenerationPreviewVo preview = codeGenerationService.preview(request);
        byte[] content = codeArchiveService.zip(preview.getFiles());
        String fileName = preview.getArtifactId() + "-codegen.zip";
        String encodedName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedName)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(content);
    }
}
