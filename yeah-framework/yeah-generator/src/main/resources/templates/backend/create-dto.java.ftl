package ${model.businessPackage}.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

<#if table.hasRequiredNonString>
import jakarta.validation.constraints.NotNull;
</#if>
<#if table.hasRequiredString>
import jakarta.validation.constraints.NotBlank;
</#if>
<#if table.hasStringLength>
import jakarta.validation.constraints.Size;
</#if>
<#if table.hasBigDecimal>
import java.math.BigDecimal;
</#if>
<#if table.hasLocalDate>
import java.time.LocalDate;
</#if>
<#if table.hasLocalDateTime>
import java.time.LocalDateTime;
</#if>
<#if table.hasLocalTime>
import java.time.LocalTime;
</#if>

/**
 * ${table.pageTitle}-创建-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ${table.entityName}CreateDto extends BaseDomain {
<#list table.columns as column>

    /**
     * ${(column.comment)!column.label}
     */
<#if column.required>
<#if column.javaType == "String">
    @NotBlank(message = "${column.label}不能为空")
<#else>
    @NotNull(message = "${column.label}不能为空")
</#if>
</#if>
<#if column.javaType == "String" && column.length?? && column.length gt 0>
    @Size(max = ${column.length}, message = "${column.label}不能超过${column.length}个字符")
</#if>
    private ${column.javaType} ${column.propertyName};
</#list>
}
