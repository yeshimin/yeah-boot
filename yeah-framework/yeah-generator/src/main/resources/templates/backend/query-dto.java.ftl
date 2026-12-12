package ${model.businessPackage}.domain.dto;

import com.yeshimin.yeahboot.common.common.config.mybatis.QueryField;
import com.yeshimin.yeahboot.common.domain.base.BaseQueryDto;
import lombok.Data;
import lombok.EqualsAndHashCode;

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
 * ${table.pageTitle}-查询-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ${table.entityName}QueryDto extends BaseQueryDto {
<#list table.queryColumns as column>

    /**
     * ${(column.comment)!column.label}
     */
    @QueryField(QueryField.Type.${column.queryType})
    private ${column.javaType} ${column.propertyName};
</#list>
}
