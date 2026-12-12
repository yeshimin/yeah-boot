package com.yeshimin.yeahboot.generator.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 代码生成-单表配置-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TableGenerationDto extends BaseDomain {

    /**
     * 表名
     */
    private String tableName;

    /**
     * 表注释
     */
    private String tableComment;

    /**
     * 业务模块名，例如 member
     */
    private String businessModule;

    /**
     * 实体类名，默认按表名转换并追加 Entity
     */
    private String entityName;

    /**
     * 前端域名称，默认按实体名转换为短横线格式
     */
    private String domainName;

    /**
     * 页面标题
     */
    private String pageTitle;

    /**
     * 前端路由路径
     */
    private String routePath;

    /**
     * 菜单图标
     */
    private String icon;

    /**
     * 字段配置
     */
    private List<FieldConfigDto> fields;
}
