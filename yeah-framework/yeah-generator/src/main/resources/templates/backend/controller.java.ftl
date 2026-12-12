package ${model.businessPackage}.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.enums.SysLogCategoryEnum;
import com.yeshimin.yeahboot.common.common.log.SysLog;
import com.yeshimin.yeahboot.common.controller.base.CrudController;
import com.yeshimin.yeahboot.common.domain.base.IdsDto;
import com.yeshimin.yeahboot.common.domain.base.R;
import ${model.dataPackage}.domain.entity.${table.entityClassName};
import ${model.dataPackage}.mapper.${table.entityName}Mapper;
import ${model.dataPackage}.repository.${table.entityName}Repo;
import ${model.businessPackage}.domain.dto.${table.entityName}CreateDto;
import ${model.businessPackage}.domain.dto.${table.entityName}QueryDto;
import ${model.businessPackage}.domain.dto.${table.entityName}UpdateDto;
import ${model.businessPackage}.service.${table.entityName}Service;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * ${table.pageTitle}
 */
@RestController
@RequestMapping("/admin/${table.apiPath}")
public class ${table.entityName}Controller extends CrudController<${table.entityName}Mapper, ${table.entityClassName}, ${table.entityName}Repo> {

    private final ${table.entityName}Service ${table.entityVar}Service;

    public ${table.entityName}Controller(${table.entityName}Repo repo, ${table.entityName}Service ${table.entityVar}Service) {
        super(repo);
        this.${table.entityVar}Service = ${table.entityVar}Service;
        setModule("api:${table.permissionPrefix}")
                .disableCreate()
                .disableQuery()
                .disableDetail()
                .disableUpdate()
                .disableDelete();
    }

    // ================================================================================

    /**
     * 创建
     */
    @PreAuthorize("@pms.hasPermission(this.getModule() + ':create')")
    @SysLog(value = "创建${table.tableComment}", category = SysLogCategoryEnum.DATA)
    @PostMapping("/create")
    public R<${table.entityClassName}> create(@Valid @RequestBody ${table.entityName}CreateDto dto) {
        return R.ok(${table.entityVar}Service.create(dto));
    }

    /**
     * 分页查询
     */
    @PreAuthorize("@pms.hasPermission(this.getModule() + ':query')")
    @GetMapping("/query")
    public R<Page<${table.entityClassName}>> query(Page<${table.entityClassName}> page, ${table.entityName}QueryDto query) {
        return R.ok(${table.entityVar}Service.query(page, query));
    }

    /**
     * 详情
     */
    @PreAuthorize("@pms.hasPermission(this.getModule() + ':detail')")
    @GetMapping("/detail")
    public R<${table.entityClassName}> detail(@RequestParam Long id) {
        return R.ok(${table.entityVar}Service.detail(id));
    }

    /**
     * 更新
     */
    @PreAuthorize("@pms.hasPermission(this.getModule() + ':update')")
    @SysLog(value = "更新${table.tableComment}", category = SysLogCategoryEnum.DATA)
    @PostMapping("/update")
    public R<${table.entityClassName}> update(@Valid @RequestBody ${table.entityName}UpdateDto dto) {
        return R.ok(${table.entityVar}Service.update(dto));
    }

    /**
     * 删除
     */
    @PreAuthorize("@pms.hasPermission(this.getModule() + ':delete')")
    @SysLog(value = "删除${table.tableComment}", category = SysLogCategoryEnum.DATA)
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdsDto dto) {
        ${table.entityVar}Service.delete(dto.getIds());
        return R.ok();
    }
}
