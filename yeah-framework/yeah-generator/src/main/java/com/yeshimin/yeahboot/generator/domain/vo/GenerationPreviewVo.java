package com.yeshimin.yeahboot.generator.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 代码生成-预览结果-VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GenerationPreviewVo extends BaseDomain {

    /**
     * 业务模块名
     */
    private String businessModule;

    /**
     * 后端模块 artifactId
     */
    private String artifactId;

    /**
     * 生成文件
     */
    private List<GeneratedFileVo> files;
}
