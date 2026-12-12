package com.yeshimin.yeahboot.generator.domain.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 代码生成-整体模型
 */
@Data
public class GenerationModel {

    /**
     * 基础包名
     */
    private String basePackage;

    /**
     * 数据模块名，默认 data
     */
    private String dataModule;

    /**
     * 数据模块 artifactId，例如 yeah-biz-data
     */
    private String dataArtifactId;

    /**
     * 业务模块名
     */
    private String businessModule;

    /**
     * 业务模块包名，例如 com.yeshimin.yeahboot.member
     */
    private String businessPackage;

    /**
     * 数据层公共包，例如 com.yeshimin.yeahboot.data（entity/mapper/repository 对齐 app_user、sys_user）
     */
    private String dataPackage;

    /**
     * 后端模块 artifactId
     */
    private String artifactId;

    /**
     * 代码作者
     */
    private String author;

    /**
     * 是否生成前端代码
     */
    private boolean generateFrontend;

    /**
     * 菜单父级名称，为空时菜单置顶级
     */
    private String menuParentName;

    /**
     * 菜单父级路径，为空时只按名称匹配
     */
    private String menuParentPath;

    /**
     * 菜单排序
     */
    private Integer menuSort;

    /**
     * 接口分组名称，不存在时在顶级创建
     */
    private String apiGroupName;

    /**
     * 授权角色编码列表
     */
    private List<String> roleCodes = new ArrayList<>();

    /**
     * 待生成的表
     */
    private List<TableModel> tables = new ArrayList<>();
}
