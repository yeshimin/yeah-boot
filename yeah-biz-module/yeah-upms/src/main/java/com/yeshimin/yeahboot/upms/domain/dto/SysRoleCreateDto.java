package com.yeshimin.yeahboot.upms.domain.dto;

import com.yeshimin.yeahboot.common.common.enums.DataStatusEnum;
import com.yeshimin.yeahboot.common.common.validation.EnumValue;
import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@EqualsAndHashCode(callSuper = true)
public class SysRoleCreateDto extends BaseDomain {

    /**
     * 编码
     */
    @NotBlank(message = "编码不能为空")
    @Size(min = 2, max = 32, message = "编码长度必须在2到32个字符之间")
    private String code;

    /**
     * 名称
     */
    @NotBlank(message = "名称不能为空")
    @Size(min = 2, max = 32, message = "名称长度必须在2到32个字符之间")
    private String name;

    /**
     * 状态：1-启用 2-禁用
     */
    @EnumValue(enumClass = DataStatusEnum.class)
    private String status;

    /**
     * 备注
     */
    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;

}
