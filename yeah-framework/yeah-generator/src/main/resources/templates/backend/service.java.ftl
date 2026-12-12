package ${model.businessPackage}.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.config.mybatis.QueryHelper;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import ${model.dataPackage}.domain.entity.${table.entityClassName};
import ${model.dataPackage}.repository.${table.entityName}Repo;
import ${model.businessPackage}.domain.dto.${table.entityName}CreateDto;
import ${model.businessPackage}.domain.dto.${table.entityName}QueryDto;
import ${model.businessPackage}.domain.dto.${table.entityName}UpdateDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * ${table.pageTitle}
 */
@Service
@RequiredArgsConstructor
public class ${table.entityName}Service {

    private final ${table.entityName}Repo ${table.entityVar}Repo;

    /**
     * 分页查询
     */
    public Page<${table.entityClassName}> query(Page<${table.entityClassName}> page, ${table.entityName}QueryDto query) {
        return ${table.entityVar}Repo.page(page, QueryHelper.getQueryWrapper(query));
    }

    /**
     * 详情
     */
    public ${table.entityClassName} detail(Long id) {
        return ${table.entityVar}Repo.getOneById(id);
    }

    /**
     * 创建
     */
    @Transactional(rollbackFor = Exception.class)
    public ${table.entityClassName} create(${table.entityName}CreateDto dto) {
<#list table.columns as column>
<#if column.unique>
        if (${table.entityVar}Repo.lambdaQuery()
                .eq(${table.entityClassName}::get${column.propertyName?cap_first}, dto.get${column.propertyName?cap_first}())
                .count() > 0) {
            throw new BaseException("${column.label}已存在");
        }
</#if>
</#list>
        ${table.entityClassName} entity = BeanUtil.copyProperties(dto, ${table.entityClassName}.class);
        if (!entity.insert()) {
            throw new BaseException("创建失败");
        }
        return entity;
    }

    /**
     * 更新
     */
    @Transactional(rollbackFor = Exception.class)
    public ${table.entityClassName} update(${table.entityName}UpdateDto dto) {
        ${table.entityClassName} entity = ${table.entityVar}Repo.getOneById(dto.getId());
<#list table.columns as column>
<#if column.unique>
        if (dto.get${column.propertyName?cap_first}() != null
                && ${table.entityVar}Repo.lambdaQuery()
                .eq(${table.entityClassName}::get${column.propertyName?cap_first}, dto.get${column.propertyName?cap_first}())
                .ne(${table.entityClassName}::getId, dto.getId())
                .count() > 0) {
            throw new BaseException("${column.label}已存在");
        }
</#if>
</#list>
        BeanUtil.copyProperties(dto, entity, CopyOptions.create().setIgnoreNullValue(true));
        if (!entity.updateById()) {
            throw new BaseException("更新失败");
        }
        return ${table.entityVar}Repo.getOneById(dto.getId());
    }

    /**
     * 删除
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BaseException("ID集合不能为空");
        }
        ${table.entityVar}Repo.removeBatchByIds(ids);
    }
}
