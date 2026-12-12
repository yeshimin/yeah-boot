package com.yeshimin.yeahboot.generator.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/**
 * 代码生成-生成请求-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GenerationRequestDto extends BaseDomain {

    /**
     * 数据模块名，默认 data
     */
    @Pattern(regexp = "^[a-z][a-z0-9]*$", message = "数据模块名只能以小写字母开头，且只能包含小写字母和数字")
    private String dataModule;

    /**
     * 业务模块名，例如 member
     */
    @NotBlank(message = "业务模块名不能为空")
    @Pattern(regexp = "^[a-z][a-z0-9]*$", message = "业务模块名只能以小写字母开头，且只能包含小写字母和数字")
    private String businessModule;

    /**
     * 基础包名，默认 com.yeshimin.yeahboot
     */
    private String basePackage;

    /**
     * 代码作者
     */
    private String author;

    /**
     * 是否生成前端代码
     */
    private Boolean generateFrontend;

    /**
     * 菜单父级名称，为空时菜单置顶级
     */
    private String menuParentName;

    /**
     * 菜单父级路径，从资源树选择时传入，用于精确定位父级
     */
    private String menuParentPath;

    /**
     * 菜单排序，默认 100
     */
    private Integer menuSort;

    /**
     * 接口分组名称，默认 <业务模块>接口；不存在时在顶级创建，已存在则复用
     */
    private String apiGroupName;

    /**
     * 授权角色编码列表，默认 admin
     */
    private List<String> roleCodes;

    /**
     * 待生成的表
     */
    @Valid
    @NotEmpty(message = "请选择要生成的表")
    private List<TableGenerationDto> tables;
}
