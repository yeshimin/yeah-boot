package com.yeshimin.yeahboot.generator.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码生成-表元数据-VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TableMetaVo extends BaseDomain {

    /**
     * 表名
     */
    private String tableName;

    /**
     * 表注释
     */
    private String tableComment;

    /**
     * 存储引擎
     */
    private String engine;

    /**
     * 排序规则
     */
    private String collation;

    /**
     * 创建时间
     */
    private String createTime;
}
