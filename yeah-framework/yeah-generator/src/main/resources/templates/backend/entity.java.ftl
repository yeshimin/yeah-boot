package ${model.dataPackage}.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
<#if table.hasSensitive>
import com.fasterxml.jackson.annotation.JsonIgnore;
</#if>
import ${model.basePackage}.common.domain.base.ConditionBaseEntity;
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
 * ${table.tableComment}
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("${table.tableName}")
public class ${table.entityClassName} extends ConditionBaseEntity<${table.entityClassName}> {
<#list table.columns as column>

    /**
     * ${(column.comment)!column.label}
     */
<#if column.sensitive>
    @JsonIgnore
</#if>
    private ${column.javaType} ${column.propertyName};
</#list>
}
