package com.yeshimin.yeahboot.generator.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.generator.domain.dto.GenerationRequestDto;
import com.yeshimin.yeahboot.generator.domain.dto.TableGenerationDto;
import com.yeshimin.yeahboot.generator.domain.vo.GeneratedFileVo;
import com.yeshimin.yeahboot.generator.domain.vo.GenerationPreviewVo;
import com.yeshimin.yeahboot.generator.domain.model.GenerationModel;
import com.yeshimin.yeahboot.generator.domain.model.TableModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 代码生成编排
 */
@Service
@RequiredArgsConstructor
public class CodeGenerationService {

    private final GenerationModelBuilder modelBuilder;

    private final TemplateRenderService templateRenderService;

    /**
     * 查询表选择后的默认配置
     */
    public TableGenerationDto defaultConfig(String tableName) {
        return modelBuilder.defaultConfig(tableName);
    }

    /**
     * 生成预览
     */
    public GenerationPreviewVo preview(GenerationRequestDto request) {
        GenerationModel model = modelBuilder.build(request);
        List<GeneratedFileVo> files = new ArrayList<>();
        Set<String> entityNames = new HashSet<>();
        Set<String> domainNames = new HashSet<>();

        for (TableModel table : model.getTables()) {
            if (!entityNames.add(table.getEntityName())) {
                throw new BaseException("实体名重复：" + table.getEntityName());
            }
            if (!domainNames.add(table.getDomainName())) {
                throw new BaseException("前端域名称重复：" + table.getDomainName());
            }
            this.addBackendFiles(files, model, table);
            if (model.isGenerateFrontend()) {
                this.addFrontendFiles(files, model, table);
            }
        }

        files.add(this.file("backend/sql/" + model.getBusinessModule() + "-menu.sql", "sql",
                this.render("common/menu.sql.ftl", model, null)));
        files.add(this.file("INTEGRATION.md", "doc",
                this.render("common/INTEGRATION.md.ftl", model, null)));

        GenerationPreviewVo preview = new GenerationPreviewVo();
        preview.setBusinessModule(model.getBusinessModule());
        preview.setArtifactId(model.getArtifactId());
        preview.setFiles(files);
        return preview;
    }

    // ================================================================================

    private void addBackendFiles(List<GeneratedFileVo> files, GenerationModel model, TableModel table) {
        // 数据层进数据模块，默认 data；业务层进独立业务模块
        String dataRoot = "backend/yeah-biz-common/" + model.getDataArtifactId();
        String dataJavaRoot = dataRoot + "/src/main/java/"
                + model.getDataPackage().replace('.', '/');
        String businessRoot = "backend/yeah-biz-module/" + model.getArtifactId();
        String businessJavaRoot = businessRoot + "/src/main/java/"
                + model.getBusinessPackage().replace('.', '/');
        String entityName = table.getEntityName();
        String entityClassName = table.getEntityClassName();

        if (!"data".equals(model.getDataModule())) {
            files.add(this.file(dataRoot + "/pom.xml", "pom",
                    this.render("backend/data-pom.xml.ftl", model, table)));
        }
        files.add(this.file(businessRoot + "/pom.xml", "pom",
                this.render("backend/pom.xml.ftl", model, table)));
        files.add(this.file(dataJavaRoot + "/domain/entity/" + entityClassName + ".java", "entity",
                this.render("backend/entity.java.ftl", model, table)));
        files.add(this.file(dataJavaRoot + "/mapper/" + entityName + "Mapper.java", "mapper",
                this.render("backend/mapper.java.ftl", model, table)));
        files.add(this.file(dataRoot + "/src/main/resources/mapper/"
                        + entityName + "Mapper.xml", "mapper",
                this.render("backend/mapper.xml.ftl", model, table)));
        files.add(this.file(dataJavaRoot + "/repository/" + entityName + "Repo.java", "repository",
                this.render("backend/repository.java.ftl", model, table)));
        files.add(this.file(businessJavaRoot + "/service/" + entityName + "Service.java", "service",
                this.render("backend/service.java.ftl", model, table)));
        files.add(this.file(businessJavaRoot + "/domain/dto/" + entityName + "CreateDto.java", "dto",
                this.render("backend/create-dto.java.ftl", model, table)));
        files.add(this.file(businessJavaRoot + "/domain/dto/" + entityName + "QueryDto.java", "dto",
                this.render("backend/query-dto.java.ftl", model, table)));
        files.add(this.file(businessJavaRoot + "/domain/dto/" + entityName + "UpdateDto.java", "dto",
                this.render("backend/update-dto.java.ftl", model, table)));
        files.add(this.file(businessJavaRoot + "/controller/" + entityName + "Controller.java", "controller",
                this.render("backend/controller.java.ftl", model, table)));
    }

    private void addFrontendFiles(List<GeneratedFileVo> files, GenerationModel model, TableModel table) {
        // frontend/ 对应 yeah-boot-admin 仓库根目录
        String root = "frontend/src";
        String domain = table.getDomainName();

        files.add(this.file(root + "/api/" + domain + ".ts", "api",
                this.render("frontend/api.ts.ftl", model, table)));
        files.add(this.file(root + "/types/" + domain + ".ts", "types",
                this.render("frontend/types.ts.ftl", model, table)));
        files.add(this.file(root + "/views/" + domain + "/" + table.getEntityName() + "View.vue", "view",
                this.render("frontend/index.vue.ftl", model, table)));
    }

    private String render(String template, GenerationModel model, TableModel table) {
        Map<String, Object> context = new HashMap<>();
        context.put("model", model);
        context.put("table", table);
        return templateRenderService.render(template, context);
    }

    private GeneratedFileVo file(String path, String group, String content) {
        GeneratedFileVo file = new GeneratedFileVo();
        file.setPath(path);
        file.setGroup(group);
        file.setContent(content);
        file.setSize(content == null ? 0 : content.length());
        return file;
    }
}
