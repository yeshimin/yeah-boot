-- 已初始化数据库的累计增量结构补丁。
--
-- 新建数据库请先按 README 的顺序导入 00 至 03 初始化包，再执行本文件。
-- 后续升级时，按时间顺序执行尚未应用的版本段落；每个段落仅执行一次。

-- 2026-10-23：扩展系统日志额外信息字段长度。
ALTER TABLE `sys_log`
    CHANGE COLUMN `extra` `extra` VARCHAR(512) NULL DEFAULT NULL COMMENT '额外信息（json字符串）';

-- 2026-11-02：新增管理后台全局导航模式参数。
INSERT INTO `sys_config`
    (`group_code`, `config_key`, `config_name`, `config_value`, `value_type`,
     `status`, `public_access`, `sort`, `remark`)
SELECT
    'admin.layout', 'admin.layout.navigation-mode', '管理后台导航模式', 'side', 1,
    '1', 1, 10, '管理后台全局导航模式：side-左侧导航 top-顶部导航'
WHERE NOT EXISTS (
    SELECT 1
    FROM `sys_config`
    WHERE `deleted` = 0
      AND `config_key` = 'admin.layout.navigation-mode'
);

-- 2026-11-05：新增站内信消息表和接收记录表。
CREATE TABLE IF NOT EXISTS `notif_message` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `delete_time` datetime NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除：1-是 0-否',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `create_by` varchar(32) NOT NULL DEFAULT '' COMMENT '创建者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `update_by` varchar(32) NOT NULL DEFAULT '' COMMENT '更新者',
    `message_type` tinyint NOT NULL COMMENT '消息类型：1-系统消息 2-业务消息 3-通告',
    `target_type` tinyint NOT NULL COMMENT '发送目标类型：1-指定用户 2-全部用户',
    `title` varchar(128) NOT NULL COMMENT '消息标题',
    `content` text NOT NULL COMMENT '消息内容',
    `biz_type` varchar(32) NOT NULL DEFAULT '' COMMENT '关联业务类型',
    `biz_id` varchar(64) NOT NULL DEFAULT '' COMMENT '关联业务ID',
    `link_url` varchar(255) NOT NULL DEFAULT '' COMMENT '前端跳转地址',
    `sender_subject` varchar(32) NOT NULL DEFAULT '' COMMENT '发送者主体',
    `sender_user_id` bigint NOT NULL DEFAULT '0' COMMENT '发送者用户ID',
    `sender_name` varchar(64) NOT NULL DEFAULT '' COMMENT '发送者名称',
    `receiver_count` int NOT NULL DEFAULT '0' COMMENT '接收人数',
    `send_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`id`),
    KEY `idx_notif_message_biz` (`biz_type`, `biz_id`),
    KEY `idx_notif_message_type` (`message_type`, `id`),
    KEY `idx_notif_message_send_time` (`send_time`)
) ENGINE=InnoDB COMMENT='站内信消息表';

CREATE TABLE IF NOT EXISTS `notif_message_receiver` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `delete_time` datetime NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除：1-是 0-否',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `create_by` varchar(32) NOT NULL DEFAULT '' COMMENT '创建者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `update_by` varchar(32) NOT NULL DEFAULT '' COMMENT '更新者',
    `message_id` bigint NOT NULL COMMENT '消息ID',
    `receiver_subject` varchar(32) NOT NULL COMMENT '接收者主体',
    `receiver_user_id` bigint NOT NULL COMMENT '接收者用户ID',
    `read_status` tinyint NOT NULL DEFAULT '0' COMMENT '阅读状态：0-未读 1-已读',
    `read_time` datetime NULL DEFAULT NULL COMMENT '阅读时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_notif_receiver_message_user`
        (`message_id`, `receiver_subject`, `receiver_user_id`, `delete_time`),
    KEY `idx_notif_receiver_inbox` (`receiver_subject`, `receiver_user_id`, `deleted`, `id`),
    KEY `idx_notif_receiver_unread` (`receiver_subject`, `receiver_user_id`, `deleted`, `read_status`, `id`),
    KEY `idx_notif_receiver_message` (`message_id`, `deleted`)
) ENGINE=InnoDB COMMENT='站内信接收记录表';

ALTER TABLE `sys_res`
CHANGE COLUMN `path` `path` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '前端路径' ,
CHANGE COLUMN `component` `component` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '前端组件' ;

-- 新增消息中心页面资源。
INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT
    2, 0, 0, '消息中心', '', '/notifications', 'notification/NotificationCenterView', 'Bell',
    0, '', '1', 1, 20, '管理后台站内信消息中心'
WHERE NOT EXISTS (
    SELECT 1
    FROM `sys_res`
    WHERE `deleted` = 0
      AND `path` = '/notifications'
);

-- 新增站内信接口分组和发送权限资源。
INSERT INTO `sys_res_group` (`parent_id`, `name`, `sort`, `remark`)
SELECT parent_group.`id`, '站内信接口', 100, '管理后台站内信接口'
FROM `sys_res_group` parent_group
WHERE parent_group.`deleted` = 0
  AND parent_group.`parent_id` = 0
  AND parent_group.`name` = '系统管理接口'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_group` current_group
      WHERE current_group.`deleted` = 0
        AND current_group.`parent_id` = parent_group.`id`
        AND current_group.`name` = '站内信接口'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT
    4, 0, message_group.`id`, '发送站内信接口', 'api:admin:notifMessage:send', '1', 1, 10,
    'GET /admin/notifMessage/receiverOptions; POST /admin/notifMessage/send'
FROM `sys_res_group` message_group
JOIN `sys_res_group` parent_group
  ON parent_group.`id` = message_group.`parent_id`
 AND parent_group.`deleted` = 0
 AND parent_group.`parent_id` = 0
 AND parent_group.`name` = '系统管理接口'
WHERE message_group.`deleted` = 0
  AND message_group.`name` = '站内信接口'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:admin:notifMessage:send'
  );

-- 将发送接口挂载到消息中心页面，供角色按页面分配发送权限。
INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT message_page.`id`, send_api.`id`, 10, '消息中心发送站内信接口'
FROM `sys_res` message_page
JOIN `sys_res` send_api
  ON send_api.`deleted` = 0
 AND send_api.`permission` = 'api:admin:notifMessage:send'
WHERE message_page.`deleted` = 0
  AND message_page.`path` = '/notifications'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = message_page.`id`
        AND current_mount.`api_res_id` = send_api.`id`
  );

-- 2026-12-01：新增App短信测试模式参数。
INSERT INTO `sys_config`
    (`group_code`, `config_key`, `config_name`, `config_value`, `value_type`,
     `status`, `public_access`, `sort`, `remark`)
SELECT
    'app.auth', 'app.auth.sms-test-code.enabled', 'App短信测试模式', 'false', 4,
    '1', 0, 10, '开启后跳过真实短信发送，并允许使用固定测试验证码登录；生产环境必须关闭'
WHERE NOT EXISTS (
    SELECT 1
    FROM `sys_config`
    WHERE `deleted` = 0
      AND `config_key` = 'app.auth.sms-test-code.enabled'
);

INSERT INTO `sys_config`
    (`group_code`, `config_key`, `config_name`, `config_value`, `value_type`,
     `status`, `public_access`, `sort`, `remark`)
SELECT
    'app.auth', 'app.auth.sms-test-code.value', 'App短信测试固定验证码', '999999', 1,
    '1', 0, 20, '仅在App短信测试模式开启时生效'
WHERE NOT EXISTS (
    SELECT 1
    FROM `sys_config`
    WHERE `deleted` = 0
      AND `config_key` = 'app.auth.sms-test-code.value'
);

-- 2026-12-03：扩展框架账号、角色、组织、岗位、字典、资源和文件原始名字段长度。
-- 只放宽文本宽度，不改变索引和生成列的业务含义；重复执行安全。

ALTER TABLE `sys_user`
    MODIFY COLUMN `username` varchar(32) NOT NULL COMMENT '用户名',
    MODIFY COLUMN `nickname` varchar(32) NOT NULL DEFAULT '' COMMENT '昵称',
    MODIFY COLUMN `email` varchar(128) NOT NULL DEFAULT '' COMMENT '邮箱';

SET @ddl = (SELECT IF(COUNT(*) = 1,
    'ALTER TABLE `sys_user` MODIFY COLUMN `__m57_uk_sys_user_username_active_1` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`username`,NULL)) STORED',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_user'
      AND COLUMN_NAME = '__m57_uk_sys_user_username_active_1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `sys_role`
    MODIFY COLUMN `code` varchar(32) NOT NULL DEFAULT '' COMMENT '编码',
    MODIFY COLUMN `name` varchar(32) NOT NULL COMMENT '名称';

SET @ddl = (SELECT IF(COUNT(*) = 2,
    'ALTER TABLE `sys_role` MODIFY COLUMN `__m57_uk_sys_role_code_active_1` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`code`,NULL)) STORED, MODIFY COLUMN `__m57_uk_sys_role_name_active_1` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`name`,NULL)) STORED',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_role'
      AND COLUMN_NAME IN ('__m57_uk_sys_role_code_active_1', '__m57_uk_sys_role_name_active_1'));
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `sys_org`
    MODIFY COLUMN `name` varchar(32) NOT NULL COMMENT '名称';

SET @ddl = (SELECT IF(COUNT(*) = 1,
    'ALTER TABLE `sys_org` MODIFY COLUMN `__m57_uk_sys_org_parent_name_active_2` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`name`,NULL)) STORED',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_org'
      AND COLUMN_NAME = '__m57_uk_sys_org_parent_name_active_2');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `sys_post`
    MODIFY COLUMN `code` varchar(32) NOT NULL DEFAULT '' COMMENT '编码',
    MODIFY COLUMN `name` varchar(32) NOT NULL COMMENT '名称';

SET @ddl = (SELECT IF(COUNT(*) = 2,
    'ALTER TABLE `sys_post` MODIFY COLUMN `__m57_uk_sys_post_code_active_1` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`code`,NULL)) STORED, MODIFY COLUMN `__m57_uk_sys_post_name_active_1` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`name`,NULL)) STORED',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_post'
      AND COLUMN_NAME IN ('__m57_uk_sys_post_code_active_1', '__m57_uk_sys_post_name_active_1'));
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `sys_dict`
    MODIFY COLUMN `name` varchar(32) NOT NULL COMMENT '名称',
    MODIFY COLUMN `value` varchar(64) NOT NULL DEFAULT '' COMMENT '值';

SET @ddl = (SELECT IF(COUNT(*) = 1,
    'ALTER TABLE `sys_dict` MODIFY COLUMN `__m57_uk_sys_dict_parent_name_active_2` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`name`,NULL)) STORED',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_dict'
      AND COLUMN_NAME = '__m57_uk_sys_dict_parent_name_active_2');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `sys_res`
    MODIFY COLUMN `name` varchar(32) NOT NULL COMMENT '名称（父下唯一）';

SET @ddl = (SELECT IF(COUNT(*) = 3,
    'ALTER TABLE `sys_res` MODIFY COLUMN `__m57_uk_sys_res_view_name_active_2` varchar(32) GENERATED ALWAYS AS (if(((`deleted` = 0) and (`type` <> 4)),`name`,NULL)) STORED, MODIFY COLUMN `__m57_uk_sys_res_api_name_active_2` varchar(32) GENERATED ALWAYS AS (if(((`deleted` = 0) and (`type` = 4)),`name`,NULL)) STORED, MODIFY COLUMN `__m57_uk_sys_res_parent_name_active_2` varchar(32) GENERATED ALWAYS AS (if((`deleted` = 0),`name`,NULL)) STORED',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_res'
      AND COLUMN_NAME IN ('__m57_uk_sys_res_view_name_active_2', '__m57_uk_sys_res_api_name_active_2', '__m57_uk_sys_res_parent_name_active_2'));
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `sys_file`
    MODIFY COLUMN `original_name` varchar(255) NOT NULL COMMENT '原始文件名';

ALTER TABLE `sys_storage`
    MODIFY COLUMN `original_name` varchar(255) NOT NULL COMMENT '原始文件名';

-- 2026-12-08：新增代码生成页面与接口资源。
INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT 2, parent.`id`, 0, '代码生成', '', '/system/codegen', 'system/codegen/index', 'MagicStick',
       0, '', '1', 1, 90, '管理后台代码生成'
FROM `sys_res` parent
WHERE parent.`deleted` = 0
  AND parent.`type` = 1
  AND parent.`name` = '系统管理'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`path` = '/system/codegen'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT 3, page.`id`, 0, '代码生成-预览', 'view:admin:gen:preview', '', '', '', 0, '', '1', 1, 10,
       '代码生成预览按钮'
FROM `sys_res` page
WHERE page.`deleted` = 0
  AND page.`type` = 2
  AND page.`path` = '/system/codegen'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'view:admin:gen:preview'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `path`, `component`, `icon`,
     `is_link`, `link_url`, `status`, `visible`, `sort`, `remark`)
SELECT 3, page.`id`, 0, '代码生成-下载', 'view:admin:gen:download', '', '', '', 0, '', '1', 1, 20,
       '代码生成下载按钮'
FROM `sys_res` page
WHERE page.`deleted` = 0
  AND page.`type` = 2
  AND page.`path` = '/system/codegen'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'view:admin:gen:download'
  );

INSERT INTO `sys_res_group` (`parent_id`, `name`, `sort`, `remark`)
SELECT parent.`id`, '代码生成接口', 110, '管理后台代码生成接口'
FROM `sys_res_group` parent
WHERE parent.`deleted` = 0
  AND parent.`parent_id` = 0
  AND parent.`name` = '系统管理接口'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_group` current_group
      WHERE current_group.`deleted` = 0
        AND current_group.`parent_id` = parent.`id`
        AND current_group.`name` = '代码生成接口'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '代码生成-表列表', 'api:admin:gen:tables', '1', 1, 10,
       'GET /admin/gen/tables'
FROM `sys_res_group` gen_group
JOIN `sys_res_group` parent_group
  ON parent_group.`id` = gen_group.`parent_id`
 AND parent_group.`deleted` = 0
 AND parent_group.`parent_id` = 0
 AND parent_group.`name` = '系统管理接口'
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '代码生成接口'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:admin:gen:tables'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '代码生成-表配置', 'api:admin:gen:config', '1', 1, 20,
       'GET /admin/gen/tables/config?tableName=...'
FROM `sys_res_group` gen_group
JOIN `sys_res_group` parent_group
  ON parent_group.`id` = gen_group.`parent_id`
 AND parent_group.`deleted` = 0
 AND parent_group.`parent_id` = 0
 AND parent_group.`name` = '系统管理接口'
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '代码生成接口'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:admin:gen:config'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '代码生成-预览', 'api:admin:gen:preview', '1', 1, 30,
       'POST /admin/gen/preview'
FROM `sys_res_group` gen_group
JOIN `sys_res_group` parent_group
  ON parent_group.`id` = gen_group.`parent_id`
 AND parent_group.`deleted` = 0
 AND parent_group.`parent_id` = 0
 AND parent_group.`name` = '系统管理接口'
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '代码生成接口'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:admin:gen:preview'
  );

INSERT INTO `sys_res`
    (`type`, `parent_id`, `group_id`, `name`, `permission`, `status`, `visible`, `sort`, `remark`)
SELECT 4, 0, gen_group.`id`, '代码生成-下载', 'api:admin:gen:download', '1', 1, 40,
       'POST /admin/gen/download'
FROM `sys_res_group` gen_group
JOIN `sys_res_group` parent_group
  ON parent_group.`id` = gen_group.`parent_id`
 AND parent_group.`deleted` = 0
 AND parent_group.`parent_id` = 0
 AND parent_group.`name` = '系统管理接口'
WHERE gen_group.`deleted` = 0
  AND gen_group.`name` = '代码生成接口'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res` current_res
      WHERE current_res.`deleted` = 0
        AND current_res.`permission` = 'api:admin:gen:download'
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT page.`id`, api.`id`, 10, '代码生成-表列表接口'
FROM `sys_res` page
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:admin:gen:tables'
WHERE page.`deleted` = 0
  AND page.`path` = '/system/codegen'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = page.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT page.`id`, api.`id`, 20, '代码生成-表配置接口'
FROM `sys_res` page
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:admin:gen:config'
WHERE page.`deleted` = 0
  AND page.`path` = '/system/codegen'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = page.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT button.`id`, api.`id`, 10, '代码生成-预览接口'
FROM `sys_res` button
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:admin:gen:preview'
WHERE button.`deleted` = 0
  AND button.`permission` = 'view:admin:gen:preview'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = button.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT button.`id`, api.`id`, 10, '代码生成-下载接口'
FROM `sys_res` button
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:admin:gen:download'
WHERE button.`deleted` = 0
  AND button.`permission` = 'view:admin:gen:download'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = button.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

-- 授予管理员角色代码生成页面与接口权限。
INSERT INTO `sys_role_res` (`role_id`, `res_id`, `mount_id`)
SELECT role.`id`, res.`id`, 0
FROM `sys_role` role
JOIN `sys_res` res
  ON res.`deleted` = 0
 AND (res.`path` = '/system/codegen'
      OR res.`permission` IN ('view:admin:gen:preview', 'view:admin:gen:download'))
WHERE role.`deleted` = 0
  AND role.`code` = 'admin'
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
 AND api.`permission` LIKE 'api:admin:gen:%'
WHERE role.`deleted` = 0
  AND role.`code` = 'admin'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_role_res` current_rel
      WHERE current_rel.`deleted` = 0
        AND current_rel.`role_id` = role.`id`
        AND current_rel.`res_id` = mount.`api_res_id`
        AND current_rel.`mount_id` = mount.`id`
  );

-- 2026-12-11：代码生成页面挂载选项查询接口（菜单父级、接口分组、授权角色选择器数据源）。
INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT page.`id`, api.`id`, 30, '代码生成-菜单资源树接口'
FROM `sys_res` page
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:admin:sysRes:tree'
WHERE page.`deleted` = 0
  AND page.`path` = '/system/codegen'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = page.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT page.`id`, api.`id`, 40, '代码生成-接口分组树接口'
FROM `sys_res` page
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:admin:sysResGroup:tree'
WHERE page.`deleted` = 0
  AND page.`path` = '/system/codegen'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = page.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

INSERT INTO `sys_res_mount` (`view_res_id`, `api_res_id`, `sort`, `remark`)
SELECT page.`id`, api.`id`, 50, '代码生成-角色分页查询接口'
FROM `sys_res` page
JOIN `sys_res` api
  ON api.`deleted` = 0
 AND api.`permission` = 'api:admin:sysRole:crud:query'
WHERE page.`deleted` = 0
  AND page.`path` = '/system/codegen'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_res_mount` current_mount
      WHERE current_mount.`deleted` = 0
        AND current_mount.`view_res_id` = page.`id`
        AND current_mount.`api_res_id` = api.`id`
  );

-- 授予管理员角色代码生成页面的选项查询接口权限。
INSERT INTO `sys_role_res` (`role_id`, `res_id`, `mount_id`)
SELECT role.`id`, mount.`api_res_id`, mount.`id`
FROM `sys_role` role
JOIN `sys_res_mount` mount
  ON mount.`deleted` = 0
JOIN `sys_res` page
  ON page.`id` = mount.`view_res_id`
 AND page.`deleted` = 0
 AND page.`path` = '/system/codegen'
JOIN `sys_res` api
  ON api.`id` = mount.`api_res_id`
 AND api.`deleted` = 0
 AND api.`permission` IN ('api:admin:sysRes:tree', 'api:admin:sysResGroup:tree', 'api:admin:sysRole:crud:query')
WHERE role.`deleted` = 0
  AND role.`code` = 'admin'
  AND NOT EXISTS (
      SELECT 1
      FROM `sys_role_res` current_rel
      WHERE current_rel.`deleted` = 0
        AND current_rel.`role_id` = role.`id`
        AND current_rel.`res_id` = mount.`api_res_id`
        AND current_rel.`mount_id` = mount.`id`
  );
