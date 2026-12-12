export interface ${table.entityClassName} {
  id: number
<#list table.columns as column>
<#if !column.sensitive>
  ${column.propertyName}<#if !column.required>?</#if>: ${column.tsType}
</#if>
</#list>
  createTime?: string
  updateTime?: string
}

export interface ${table.entityName}CreateRequest {
<#list table.columns as column>
  ${column.propertyName}<#if !column.required>?</#if>: ${column.tsType}
</#list>
}

export interface ${table.entityName}UpdateRequest extends ${table.entityName}CreateRequest {
  id: number
}

export interface ${table.entityName}QueryParams {
  current?: number
  size?: number
<#list table.queryColumns as column>
  ${column.propertyName}?: ${column.tsType}
</#list>
}
