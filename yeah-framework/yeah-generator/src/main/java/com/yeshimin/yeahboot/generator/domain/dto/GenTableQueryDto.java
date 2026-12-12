package com.yeshimin.yeahboot.generator.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码生成-表列表查询-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GenTableQueryDto extends BaseDomain {

    /**
     * 表名或表注释关键字
     */
    private String keyword;
}
