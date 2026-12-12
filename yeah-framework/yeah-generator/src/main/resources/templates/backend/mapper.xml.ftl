<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="${model.dataPackage}.mapper.${table.entityName}Mapper">

    <resultMap id="BaseResultMap" type="${model.dataPackage}.domain.entity.${table.entityClassName}">
        <id column="id" property="id"/>
<#list table.allColumns as column>
<#if column.columnName != "id">
        <result column="${column.columnName}" property="${column.propertyName}"/>
</#if>
</#list>
    </resultMap>

    <sql id="Base_Column_List">
<#list table.allColumns as column>
        ${column.columnName}<#if column_has_next>,</#if>
</#list>
    </sql>
</mapper>
