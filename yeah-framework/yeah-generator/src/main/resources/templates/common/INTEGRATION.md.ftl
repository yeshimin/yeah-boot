# ${model.artifactId} 接入说明

本文件由 YeahBoot 代码生成器生成。ZIP 分为两个根目录，与仓库一一对应，直接合并即可：

- `backend/` → yeah-boot 仓库
- `frontend/` → yeah-boot-admin 仓库

## 一、生成内容

<#list model.tables as table>
- 表 `${table.tableName}`：实体 `${table.entityClassName}`，接口前缀 `/admin/${table.apiPath}`，前端页面 `${table.routePath}`
</#list>

数据层（Entity / Mapper / Repo）输出到 `yeah-biz-common/${model.dataArtifactId}`：Entity 使用 `${model.dataPackage}.domain.entity`，Mapper 使用 `${model.dataPackage}.mapper`，Repo 使用 `${model.dataPackage}.repository`，与 `AreaCityEntity`、`app_user`、`sys_user` 的组织方式一致；Service / Controller / DTO 输出到 `yeah-biz-module/yeah-biz-${model.businessModule}`，使用 `${model.businessPackage}.*` 包。

## 二、后端接入

<#if model.dataModule == "data">
1. 将 `backend/yeah-biz-common/${model.dataArtifactId}` 下的内容合并到现有 `yeah-biz-common/${model.dataArtifactId}` 模块。
<#else>
1. 将 `backend/yeah-biz-common/${model.dataArtifactId}` 作为新数据模块放到 `yeah-biz-common/` 下，并在 `yeah-biz-common/pom.xml` 的 `<modules>` 中增加 `<module>${model.dataArtifactId}</module>`。
</#if>
2. 将 `backend/yeah-biz-module/yeah-biz-${model.businessModule}` 合并到 yeah-boot 仓库的 `yeah-biz-module/` 下，与 `yeah-upms`、`yeah-basic` 同级。
3. 在 `yeah-biz-module/pom.xml` 的 `<modules>` 中增加：

```xml
<module>yeah-biz-${model.businessModule}</module>
```

4. 在 `yeah-admin/pom.xml` 中增加依赖：

```xml
<dependency>
    <groupId>com.yeshimin.yeahboot</groupId>
    <artifactId>${model.artifactId}</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

5. 执行构建：

```bash
mvn -pl yeah-biz-module/${model.artifactId} -am clean install
mvn -pl yeah-admin -am spring-boot:run
```

启动类已使用 `scanBasePackages = "com.yeshimin.yeahboot"` 和 `@MapperScan("com.yeshimin.yeahboot.**.mapper")`，无需额外修改扫描配置。

## 三、前端接入

将 `frontend/` 下的内容合并到 yeah-boot-admin 仓库：

<#list model.tables as table>
- `frontend/src/api/${table.domainName}.ts` → `src/api/${table.domainName}.ts`
- `frontend/src/types/${table.domainName}.ts` → `src/types/${table.domainName}.ts`
- `frontend/src/views/${table.domainName}/${table.entityName}View.vue` → `src/views/${table.domainName}/${table.entityName}View.vue`
</#list>

前端菜单由后端资源动态生成，页面组件路径使用 `<前端域>/<实体基础名>View` 形式。

## 四、菜单与权限

ZIP 内已生成 `backend/sql/${model.businessModule}-menu.sql`，按 `sys_res`、`sys_res_group`、`sys_res_mount`、`sys_role_res` 组织，父级菜单为 <#if model.menuParentName?has_content>`${model.menuParentName}`<#else>顶级</#if>、接口分组为 `${model.apiGroupName}`（不存在时在顶级创建）、授权角色为 <#list model.roleCodes as roleCode>`${roleCode}`<#sep>、</#list>；执行前可按实际环境调整。

也可以在管理后台“资源管理”中为每个页面配置：

<#list model.tables as table>
### ${table.pageTitle}

- 页面路径：`${table.routePath}`
- 组件路径：`${table.domainName}/${table.entityName}View`
- 视图权限：`view:${table.permissionPrefix}:create`、`view:${table.permissionPrefix}:update`、`view:${table.permissionPrefix}:delete`
- 接口权限：`api:${table.permissionPrefix}:create`、`api:${table.permissionPrefix}:query`、`api:${table.permissionPrefix}:detail`、`api:${table.permissionPrefix}:update`、`api:${table.permissionPrefix}:delete`

</#list>

SQL 文件使用 `INSERT ... SELECT ... WHERE NOT EXISTS` 编写，可重复执行；执行后到“资源管理”确认页面、按钮与接口挂载是否符合预期。

## 五、注意事项

- 生成代码默认跳过 `id`、`deleteTime`、`deleted`、`createTime`、`createBy`、`updateTime`、`updateBy`，这些字段由 `BaseEntity` 和自动填充机制维护。
- 唯一性校验只对标记为唯一的字段生成；如果数据库使用函数唯一索引，请确认业务校验条件与索引语义一致。
- 生成的 Controller 已关闭通用 `/crud/**` 入口，仅保留显式声明的接口，避免绕过业务校验。
- 新增或调整字段后，建议重新生成并对比差异，不要直接覆盖已经手工修改过的文件。
