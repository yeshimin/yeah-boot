package com.yeshimin.yeahboot.generator.domain.model;

import com.yeshimin.yeahboot.generator.domain.dto.EnumOptionDto;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 代码生成-列模型
 */
@Data
public class ColumnModel {

    /**
     * 数据库列名
     */
    private String columnName;

    /**
     * Java 属性名
     */
    private String propertyName;

    /**
     * Java 类型
     */
    private String javaType;

    /**
     * TypeScript 类型
     */
    private String tsType;

    /**
     * 原始注释（含枚举说明）
     */
    private String comment;

    /**
     * 显示名称
     */
    private String label;

    /**
     * 表单控件
     */
    private String component;

    /**
     * 是否必填
     */
    private boolean required;

    /**
     * 是否在列表显示
     */
    private boolean listVisible;

    /**
     * 是否作为查询条件
     */
    private boolean queryVisible;

    /**
     * 查询方式：EQ/LIKE/LIKE_RIGHT
     */
    private String queryType;

    /**
     * 是否唯一字段
     */
    private boolean unique;

    /**
     * 是否敏感字段，默认不在列表和查询中展示
     */
    private boolean sensitive;

    /**
     * 字符长度
     */
    private Integer length;

    /**
     * 数据库类型
     */
    private String dataType;

    /**
     * 数据库完整类型
     */
    private String columnType;

    /**
     * 数据库默认值
     */
    private String columnDefault;

    /**
     * 是否允许为空
     */
    private boolean nullable;

    /**
     * 是否主键
     */
    private boolean primaryKey;

    /**
     * 枚举值是否为数字类型
     */
    private boolean enumValueNumeric;

    /**
     * 枚举选项
     */
    private List<EnumOptionDto> enumOptions = new ArrayList<>();
}
