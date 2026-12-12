package com.yeshimin.yeahboot.generator.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码生成-生成文件-VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GeneratedFileVo extends BaseDomain {

    /**
     * ZIP 内相对路径
     */
    private String path;

    /**
     * 分组：pom/entity/mapper/repository/service/dto/controller/api/types/view/doc
     */
    private String group;

    /**
     * 文件内容
     */
    private String content;

    /**
     * 内容长度
     */
    private Integer size;
}
