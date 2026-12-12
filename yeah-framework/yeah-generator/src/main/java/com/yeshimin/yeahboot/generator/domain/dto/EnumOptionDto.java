package com.yeshimin.yeahboot.generator.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码生成-枚举选项-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class EnumOptionDto extends BaseDomain {

    /**
     * 选项值
     */
    private String value;

    /**
     * 选项名称
     */
    private String label;
}
