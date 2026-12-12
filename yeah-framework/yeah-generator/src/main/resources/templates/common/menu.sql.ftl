-- ${model.businessModule} 菜单与权限资源
-- 由 YeahBoot 代码生成器生成；执行前请确认父级菜单、接口分组和角色编码与当前环境一致。

<#function fitName value limit>
    <#if value?length gt limit>
        <#return value?substring(0, limit)>
    <#else>
        <#return value>
    </#if>
</#function>

<#assign safeGroupName = model.apiGroupName?replace("'", "''")>
<#assign safeMenuParentName = model.menuParentName?replace("'", "''")>
<#assign roleIn = "">
<#list model.roleCodes as roleCode>
    <#if roleIn?has_content>
        <#assign roleIn = roleIn + ", ">
    </#if>
    <#assign roleIn = roleIn + "'" + roleCode?replace("'", "''") + "'">
</#list>

-- 接口分组（不存在时自动创建为顶级分组）
INSERT INTO `sys_res_group` (`parent_id`, `name`, `sort`, `remark`)
SELECT 0, '${safeGroupName}', 100, '${safeGroupName}'
WHERE NOT EXISTS (
    SELECT 1
    FROM `sys_res_group` current_group
    WHERE current_group.`deleted` = 0
      AND current_group.`name` = '${safeGroupName}'
);

<#list model.tables as table>
<#assign menuName = fitName(table.pageTitle, 28)>
<#assign safeTitle = menuName?replace("'", "''")>
-- ================================================================================
-- ${table.pageTitle}（${table.tableName}）
-- ================================================================================

-- 页面资源
INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT 2, <#if model.menuParentName?has_content>parent.`id`<#else>0</#if>, 0, '${safeTitle}', '', '${table.routePath}',
       '${table.domainName}/${table.entityName}View', '${table.icon}', 0, '', '1', 1, ${model.menuSort},
       '${safeTitle}'
<#if model.menuParentName?has_content>
FROM `sys_res` parent
WHERE parent.`deleted` = 0
  AND parent.`name` = '${safeMenuParentName}'
<#if model.menuParentPath?has_content>
  AND parent.`path` = '${model.menuParentPath?replace("'", "''")}'
</#if>
  AND NOT EXISTS (
<#else>
WHERE NOT EXISTS (
</#if>
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`path` = '${table.routePath}'
  );

-- 页面按钮
INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT 3, page.`id`, 0, '新增${safeTitle}', 'view:${table.permissionPrefix}:create', '', '', '', 0, '', '1', 1, 10,
       '新增按钮'
FROM `sys_res` page
WHERE page.`deleted` = 0
  AND page.`type` = 2
  AND page.`path` = '${table.routePath}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'view:${table.permissionPrefix}:create'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT 3, page.`id`, 0, '编辑${safeTitle}', 'view:${table.permissionPrefix}:update', '', '', '', 0, '', '1', 1, 20,
       '编辑按钮'
FROM `sys_res` page
WHERE page.`deleted` = 0
  AND page.`type` = 2
  AND page.`path` = '${table.routePath}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'view:${table.permissionPrefix}:update'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT 3, page.`id`, 0, '删除${safeTitle}', 'view:${table.permissionPrefix}:delete', '', '', '', 0, '', '1', 1, 30,
       '删除按钮'
FROM `sys_res` page
WHERE page.`deleted` = 0
  AND page.`type` = 2
  AND page.`path` = '${table.routePath}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'view:${table.permissionPrefix}:delete'
  );

-- 接口资源
INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '新增${safeTitle}接口', 'api:${table.permissionPrefix}:create', '1', 1, 10,
       'POST /admin/${table.apiPath}/create'
FROM `sys_res_group` gen_group
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '${safeGroupName}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:${table.permissionPrefix}:create'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '${safeTitle}列表', 'api:${table.permissionPrefix}:query', '1', 1, 20,
       'GET /admin/${table.apiPath}/query'
FROM `sys_res_group` gen_group
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '${safeGroupName}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:${table.permissionPrefix}:query'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '${safeTitle}详情', 'api:${table.permissionPrefix}:detail', '1', 1, 30,
       'GET /admin/${table.apiPath}/detail?id='
FROM `sys_res_group` gen_group
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '${safeGroupName}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:${table.permissionPrefix}:detail'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '编辑${safeTitle}接口', 'api:${table.permissionPrefix}:update', '1', 1, 40,
       'POST /admin/${table.apiPath}/update'
FROM `sys_res_group` gen_group
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '${safeGroupName}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:${table.permissionPrefix}:update'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '删除${safeTitle}接口', 'api:${table.permissionPrefix}:delete', '1', 1, 50,
       'POST /admin/${table.apiPath}/delete'
FROM `sys_res_group` gen_group
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '${safeGroupName}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:${table.permissionPrefix}:delete'
  );

-- 接口挂载：查询、详情挂页面
INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT page.`id`, api.`id`, 10, '${safeTitle}-查询接口'
FROM `sys_res` page
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:${table.permissionPrefix}:query'
WHERE page.`deleted` = 0
  AND page.`path` = '${table.routePath}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = page.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT page.`id`, api.`id`, 20, '${safeTitle}-详情接口'
FROM `sys_res` page
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:${table.permissionPrefix}:detail'
WHERE page.`deleted` = 0
  AND page.`path` = '${table.routePath}'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = page.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

-- 接口挂载：新增、编辑、删除挂按钮
INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT button.`id`, api.`id`, 10, '${safeTitle}-新增接口'
FROM `sys_res` button
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:${table.permissionPrefix}:create'
WHERE button.`deleted` = 0
  AND button.`permission` = 'view:${table.permissionPrefix}:create'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = button.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT button.`id`, api.`id`, 20, '${safeTitle}-编辑接口'
FROM `sys_res` button
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:${table.permissionPrefix}:update'
WHERE button.`deleted` = 0
  AND button.`permission` = 'view:${table.permissionPrefix}:update'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = button.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT button.`id`, api.`id`, 30, '${safeTitle}-删除接口'
FROM `sys_res` button
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:${table.permissionPrefix}:delete'
WHERE button.`deleted` = 0
  AND button.`permission` = 'view:${table.permissionPrefix}:delete'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = button.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

-- 授权角色
INSERT INTO `sys_role_res` (`role_id`, `res_id`, `mount_id`)
SELECT role.`id`, res.`id`, 0
FROM `sys_role` role
JOIN `sys_res` res
  ON res.`deleted` = 0
 AND (res.`path` = '${table.routePath}'
      OR res.`permission` IN ('view:${table.permissionPrefix}:create',
                              'view:${table.permissionPrefix}:update',
                              'view:${table.permissionPrefix}:delete'))
WHERE role.`deleted` = 0
  AND role.`code` IN (${roleIn})
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_role_res` current_rel
      WHERE current_rel.`deleted` = 0
        AND current_rel.`role_id` = role.`id`
        AND current_rel.`res_id` = res.`id`
        AND current_rel.`mount_id` = 0
  );

INSERT INTO `sys_role_res` (`role_id`, `res_id`, `mount_id`)
SELECT role.`id`, mount.`api_res_id`, mount.`id`
FROM `sys_role` role
JOIN `sys_res_mount` mount
  ON mount.`deleted` = 0
JOIN `sys_res` api
  ON api.`id` = mount.`api_res_id`
 AND api.`deleted` = 0
 AND api.`permission` LIKE 'api:${table.permissionPrefix}:%'
WHERE role.`deleted` = 0
  AND role.`code` IN (${roleIn})
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_role_res` current_rel
      WHERE current_rel.`deleted` = 0
        AND current_rel.`role_id` = role.`id`
        AND current_rel.`res_id` = mount.`api_res_id`
        AND current_rel.`mount_id` = mount.`id`
  );

</#list>
