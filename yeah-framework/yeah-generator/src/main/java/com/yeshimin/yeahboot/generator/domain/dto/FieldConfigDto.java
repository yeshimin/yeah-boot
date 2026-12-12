package com.yeshimin.yeahboot.generator.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 代码生成-字段配置-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FieldConfigDto extends BaseDomain {

    /**
     * 数据库列名
     */
    private String columnName;

    /**
     * Java 属性名
     */
    private String propertyName;

    /**
     * 显示名称
     */
    private String label;

    /**
     * 数据库类型
     */
    private String dataType;

    /**
     * 数据库完整类型
     */
    private String columnType;

    /**
     * Java 类型
     */
    private String javaType;

    /**
     * TypeScript 类型
     */
    private String tsType;

    /**
     * 表单控件：input/textarea/input-number/select/switch/date-picker/datetime-picker
     */
    private String component;

    /**
     * 是否必填
     */
    private Boolean required;

    /**
     * 是否在列表显示
     */
    private Boolean listVisible;

    /**
     * 是否作为查询条件
     */
    private Boolean queryVisible;

    /**
     * 查询方式：EQ/LIKE/LIKE_RIGHT
     */
    private String queryType;

    /**
     * 是否唯一字段
     */
    private Boolean unique;

    /**
     * 字符长度
     */
    private Integer length;

    /**
     * 枚举选项
     */
    private List<EnumOptionDto> enumOptions;
}
