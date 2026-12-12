package com.yeshimin.yeahboot.generator.domain.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 代码生成-表模型
 */
@Data
public class TableModel {

    /**
     * 表名
     */
    private String tableName;

    /**
     * 表注释
     */
    private String tableComment;

    /**
     * 实体基础名，例如 Order（Mapper/Repo/Service/Controller 使用）
     */
    private String entityName;

    /**
     * 实体类名，例如 OrderEntity
     */
    private String entityClassName;

    /**
     * 实体变量名（首字母小写）
     */
    private String entityVar;

    /**
     * 前端域名称
     */
    private String domainName;

    /**
     * 接口路径段，例如 sysDict
     */
    private String apiPath;

    /**
     * 权限前缀，例如 admin:sysDict
     */
    private String permissionPrefix;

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
     * 参与实体、表单和列表的字段（不含审计与逻辑删除字段）
     */
    private List<ColumnModel> columns = new ArrayList<>();

    /**
     * 列表展示字段
     */
    private List<ColumnModel> listColumns = new ArrayList<>();

    /**
     * 查询条件字段
     */
    private List<ColumnModel> queryColumns = new ArrayList<>();

    /**
     * 表单字段
     */
    private List<ColumnModel> formColumns = new ArrayList<>();

    /**
     * 全部字段，用于 Mapper XML
     */
    private List<ColumnModel> allColumns = new ArrayList<>();

    /**
     * 是否包含敏感字段
     */
    private boolean hasSensitive;

    /**
     * 是否包含 BigDecimal 字段
     */
    private boolean hasBigDecimal;

    /**
     * 是否包含 LocalDate 字段
     */
    private boolean hasLocalDate;

    /**
     * 是否包含 LocalDateTime 字段
     */
    private boolean hasLocalDateTime;

    /**
     * 是否包含 LocalTime 字段
     */
    private boolean hasLocalTime;

    /**
     * 是否包含必填 String 字段
     */
    private boolean hasRequiredString;

    /**
     * 是否包含必填非 String 字段
     */
    private boolean hasRequiredNonString;

    /**
     * 是否包含带长度限制的 String 字段
     */
    private boolean hasStringLength;
}
