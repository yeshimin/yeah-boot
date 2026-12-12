package com.yeshimin.yeahboot.generator.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码生成-列元数据-VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ColumnMetaVo extends BaseDomain {

    /**
     * 列名
     */
    private String columnName;

    /**
     * 数据类型
     */
    private String dataType;

    /**
     * 完整列类型
     */
    private String columnType;

    /**
     * 是否允许为空
     */
    private Boolean nullable;

    /**
     * 默认值
     */
    private String columnDefault;

    /**
     * 索引类型
     */
    private String columnKey;

    /**
     * 额外信息
     */
    private String extra;

    /**
     * 列注释
     */
    private String comment;

    /**
     * 序号
     */
    private Integer ordinalPosition;

    /**
     * 字符长度
     */
    private Integer characterMaximumLength;

    /**
     * 数字精度
     */
    private Integer numericPrecision;

    /**
     * 小数位数
     */
    private Integer numericScale;
}
