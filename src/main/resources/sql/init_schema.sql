-- ============================================================
-- 多源数据同步与融合平台数据库初始化脚本
-- 数据库: MySQL 8.0+
-- 创建日期: 2024
-- 说明: 包含所有表结构和初始化数据
-- ============================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS data_sync_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE data_sync_platform;

-- ============================================================
-- 一、权限管理模块表
-- ============================================================

-- ----------------------------
-- 系统用户表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '用户名（登录账号）',
  `password` varchar(255) NOT NULL COMMENT '密码（加密存储）',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `status` tinyint(1) DEFAULT 1 COMMENT '用户状态：0-禁用，1-启用',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `last_login_ip` varchar(50) DEFAULT NULL COMMENT '最后登录IP',
  `deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标志：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人ID',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ----------------------------
-- 系统角色表
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码（用于权限判断）',
  `sort_order` int(11) DEFAULT 0 COMMENT '角色排序',
  `status` tinyint(1) DEFAULT 1 COMMENT '角色状态：0-禁用，1-启用',
  `deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标志：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

-- ----------------------------
-- 系统权限表
-- ----------------------------
DROP TABLE IF EXISTS `sys_permission`;
CREATE TABLE `sys_permission` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  `parent_id` bigint(20) DEFAULT 0 COMMENT '父级权限ID',
  `permission_name` varchar(100) NOT NULL COMMENT '权限名称',
  `permission_code` varchar(100) NOT NULL COMMENT '权限编码（用于权限判断）',
  `permission_type` tinyint(1) DEFAULT 1 COMMENT '权限类型：1-菜单，2-按钮，3-API',
  `path` varchar(255) DEFAULT NULL COMMENT '路由/API路径',
  `method` varchar(20) DEFAULT NULL COMMENT '请求方法（GET/POST/PUT/DELETE）',
  `sort_order` int(11) DEFAULT 0 COMMENT '权限排序',
  `icon` varchar(50) DEFAULT NULL COMMENT '图标',
  `status` tinyint(1) DEFAULT 1 COMMENT '权限状态：0-禁用，1-启用',
  `deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标志：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统权限表';

-- ----------------------------
-- 用户角色关联表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- ----------------------------
-- 角色权限关联表
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_permission`;
CREATE TABLE `sys_role_permission` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `permission_id` bigint(20) NOT NULL COMMENT '权限ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_permission` (`role_id`,`permission_id`),
  KEY `idx_permission_id` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- ============================================================
-- 二、数据同步模块表
-- ============================================================

-- ----------------------------
-- 数据源配置表
-- ----------------------------
DROP TABLE IF EXISTS `data_source_config`;
CREATE TABLE `data_source_config` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '数据源ID',
  `source_name` varchar(100) NOT NULL COMMENT '数据源名称',
  `source_type` tinyint(2) NOT NULL COMMENT '数据源类型：1-MySQL，2-Excel，3-CSV，4-JSON',
  `description` varchar(500) DEFAULT NULL COMMENT '数据源描述',
  
  -- 数据库连接配置
  `host` varchar(100) DEFAULT NULL COMMENT '数据库主机地址',
  `port` int(11) DEFAULT NULL COMMENT '数据库端口',
  `database` varchar(100) DEFAULT NULL COMMENT '数据库名称',
  `username` varchar(100) DEFAULT NULL COMMENT '数据库用户名',
  `password` varchar(255) DEFAULT NULL COMMENT '数据库密码',
  `jdbc_url` varchar(500) DEFAULT NULL COMMENT '数据库连接URL',
  `driver_class` varchar(200) DEFAULT NULL COMMENT '数据库驱动类名',
  
  -- 文件数据源配置
  `file_path` varchar(500) DEFAULT NULL COMMENT '文件路径',
  `file_encoding` varchar(20) DEFAULT NULL COMMENT '文件编码',
  `sheet_name` varchar(100) DEFAULT NULL COMMENT 'Excel工作表名称',
  `has_header` tinyint(1) DEFAULT 1 COMMENT '是否有表头行',
  `header_row` int(11) DEFAULT 0 COMMENT '表头行号',
  `data_start_row` int(11) DEFAULT 1 COMMENT '数据起始行号',
  `delimiter` varchar(5) DEFAULT ',' COMMENT 'CSV分隔符',
  
  -- 通用配置
  `max_connections` int(11) DEFAULT 10 COMMENT '最大连接数',
  `connection_timeout` int(11) DEFAULT 30 COMMENT '连接超时时间（秒）',
  `read_timeout` int(11) DEFAULT 60 COMMENT '读取超时时间（秒）',
  `extra_config` text COMMENT '额外配置（JSON格式）',
  
  -- 测试信息
  `last_test_time` datetime DEFAULT NULL COMMENT '最后测试时间',
  `last_test_result` tinyint(1) DEFAULT NULL COMMENT '最后测试结果：0-失败，1-成功',
  
  `status` tinyint(1) DEFAULT 1 COMMENT '数据源状态：0-禁用，1-启用',
  `deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标志：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人ID',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据源配置表';

-- ----------------------------
-- 同步任务表
-- ----------------------------
DROP TABLE IF EXISTS `sync_task`;
CREATE TABLE `sync_task` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `task_name` varchar(100) NOT NULL COMMENT '任务名称',
  `task_code` varchar(100) NOT NULL COMMENT '任务编码（唯一标识）',
  `description` varchar(500) DEFAULT NULL COMMENT '任务描述',
  
  -- 数据源配置
  `source_data_source_id` bigint(20) NOT NULL COMMENT '源数据源ID',
  `source_table_name` varchar(100) NOT NULL COMMENT '源数据表名/文件名',
  `target_data_source_id` bigint(20) NOT NULL COMMENT '目标数据源ID',
  `target_table_name` varchar(100) NOT NULL COMMENT '目标表名/文件名',
  
  -- 同步类型配置
  `sync_type` tinyint(1) DEFAULT 1 COMMENT '同步类型：1-全量同步，2-增量同步',
  `incremental_field` varchar(100) DEFAULT NULL COMMENT '增量字段名',
  `incremental_field_type` tinyint(1) DEFAULT 1 COMMENT '增量字段类型：1-时间戳，2-自增ID，3-字符串',
  `last_sync_position` varchar(200) DEFAULT NULL COMMENT '上次同步位置值',
  
  -- 字段映射配置
  `field_mapping` text COMMENT '字段映射配置（JSON格式）',
  `ignore_unmapped_fields` tinyint(1) DEFAULT 0 COMMENT '是否忽略未映射的字段',
  
  -- 数据清洗配置
  `enable_clean` tinyint(1) DEFAULT 0 COMMENT '是否启用数据清洗',
  `clean_rule_ids` varchar(500) DEFAULT NULL COMMENT '数据清洗规则ID（多个用逗号分隔）',
  
  -- 数据去重配置
  `enable_deduplication` tinyint(1) DEFAULT 0 COMMENT '是否启用数据去重',
  `deduplication_fields` varchar(500) DEFAULT NULL COMMENT '去重字段（多个用逗号分隔）',
  `deduplication_strategy` tinyint(1) DEFAULT 1 COMMENT '去重策略：1-保留第一条，2-保留最后一条，3-自定义',
  
  -- 调度配置
  `schedule_type` tinyint(1) DEFAULT 0 COMMENT '调度类型：0-手动触发，1-CRON表达式，2-固定频率，3-固定延迟',
  `cron_expression` varchar(100) DEFAULT NULL COMMENT 'CRON表达式',
  `fixed_rate` int(11) DEFAULT NULL COMMENT '固定频率（秒）',
  `fixed_delay` int(11) DEFAULT NULL COMMENT '固定延迟（秒）',
  
  -- 失败重试配置
  `enable_retry` tinyint(1) DEFAULT 1 COMMENT '是否启用失败重试',
  `max_retry_count` int(11) DEFAULT 3 COMMENT '最大重试次数',
  `retry_interval` int(11) DEFAULT 5 COMMENT '重试间隔（秒）',
  
  -- 批量处理配置
  `batch_size` int(11) DEFAULT 1000 COMMENT '批量处理大小',
  `commit_size` int(11) DEFAULT 1000 COMMENT '事务提交大小',
  
  -- 运行状态
  `task_status` tinyint(1) DEFAULT 0 COMMENT '任务状态：0-等待执行，1-执行中，2-执行成功，3-执行失败，4-已暂停，5-已取消',
  `last_execute_time` datetime DEFAULT NULL COMMENT '上次执行时间',
  `last_execute_result` tinyint(1) DEFAULT NULL COMMENT '上次执行结果：0-失败，1-成功',
  `last_execute_log_id` bigint(20) DEFAULT NULL COMMENT '上次执行记录ID',
  `next_execute_time` datetime DEFAULT NULL COMMENT '下次执行时间',
  
  -- 统计信息
  `total_execute_count` int(11) DEFAULT 0 COMMENT '总执行次数',
  `success_count` int(11) DEFAULT 0 COMMENT '成功执行次数',
  `fail_count` int(11) DEFAULT 0 COMMENT '失败执行次数',
  
  `status` tinyint(1) DEFAULT 1 COMMENT '任务状态：0-禁用，1-启用',
  `deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标志：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人ID',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_code` (`task_code`),
  KEY `idx_source_ds` (`source_data_source_id`),
  KEY `idx_target_ds` (`target_data_source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='同步任务表';

-- ----------------------------
-- 同步任务执行日志表
-- ----------------------------
DROP TABLE IF EXISTS `sync_task_log`;
CREATE TABLE `sync_task_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `task_id` bigint(20) NOT NULL COMMENT '任务ID',
  `task_name` varchar(100) DEFAULT NULL COMMENT '任务名称（冗余存储）',
  `batch_no` varchar(50) NOT NULL COMMENT '执行批次号',
  `trigger_type` tinyint(1) DEFAULT 0 COMMENT '触发类型：0-手动触发，1-定时触发，2-API触发',
  `sync_type` tinyint(1) DEFAULT 1 COMMENT '同步类型：1-全量同步，2-增量同步',
  `sync_start_position` varchar(200) DEFAULT NULL COMMENT '本次同步起始位置',
  `sync_end_position` varchar(200) DEFAULT NULL COMMENT '本次同步结束位置',
  
  `execute_status` tinyint(1) DEFAULT 0 COMMENT '执行状态：0-等待执行，1-执行中，2-执行成功，3-执行失败，4-已暂停，5-已取消',
  `start_time` datetime DEFAULT NULL COMMENT '执行开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '执行结束时间',
  `duration` bigint(20) DEFAULT NULL COMMENT '执行耗时（毫秒）',
  
  -- 数据统计
  `total_read_count` bigint(20) DEFAULT 0 COMMENT '读取的总记录数',
  `success_write_count` bigint(20) DEFAULT 0 COMMENT '成功写入的记录数',
  `fail_count` bigint(20) DEFAULT 0 COMMENT '失败的记录数',
  `ignore_count` bigint(20) DEFAULT 0 COMMENT '被忽略的记录数',
  `update_count` bigint(20) DEFAULT 0 COMMENT '更新的记录数',
  `insert_count` bigint(20) DEFAULT 0 COMMENT '新增的记录数',
  `delete_count` bigint(20) DEFAULT 0 COMMENT '删除的记录数',
  
  -- 重试信息
  `is_retry` tinyint(1) DEFAULT 0 COMMENT '是否是重试执行',
  `original_log_id` bigint(20) DEFAULT NULL COMMENT '原日志ID',
  `retry_count` int(11) DEFAULT 0 COMMENT '重试次数',
  
  -- 错误信息
  `error_code` varchar(50) DEFAULT NULL COMMENT '错误编码',
  `error_message` varchar(1000) DEFAULT NULL COMMENT '错误消息',
  `error_stack` text COMMENT '错误堆栈',
  `error_row_index` bigint(20) DEFAULT NULL COMMENT '错误发生的记录位置',
  `error_row_data` text COMMENT '错误发生的记录内容（JSON格式）',
  
  -- 其他信息
  `execute_host` varchar(100) DEFAULT NULL COMMENT '执行机器IP',
  `execute_user_id` bigint(20) DEFAULT NULL COMMENT '执行用户ID',
  `extra_info` text COMMENT '扩展信息（JSON格式）',
  
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_task_id` (`task_id`),
  KEY `idx_batch_no` (`batch_no`),
  KEY `idx_execute_status` (`execute_status`),
  KEY `idx_start_time` (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='同步任务执行日志表';

-- ----------------------------
-- 数据清洗规则表
-- ----------------------------
DROP TABLE IF EXISTS `clean_rule`;
CREATE TABLE `clean_rule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  `rule_name` varchar(100) NOT NULL COMMENT '规则名称',
  `rule_code` varchar(100) NOT NULL COMMENT '规则编码',
  `description` varchar(500) DEFAULT NULL COMMENT '规则描述',
  
  `rule_type` tinyint(1) NOT NULL COMMENT '规则类型：1-字段过滤，2-数据转换，3-数据过滤，4-数据填充，5-数据标准化，6-自定义脚本',
  `target_fields` varchar(500) DEFAULT NULL COMMENT '目标字段名（多个用逗号分隔）',
  `source_field` varchar(100) DEFAULT NULL COMMENT '源字段名',
  
  -- 规则配置
  `filter_condition` text COMMENT '过滤条件（JSON格式）',
  `transform_rule` text COMMENT '转换规则（JSON格式）',
  `default_value` varchar(500) DEFAULT NULL COMMENT '默认值',
  `default_value_type` tinyint(1) DEFAULT 1 COMMENT '默认值类型：1-字符串，2-数字，3-布尔，4-日期，5-空值',
  `regex_pattern` varchar(500) DEFAULT NULL COMMENT '正则表达式',
  `replacement` varchar(500) DEFAULT NULL COMMENT '替换值',
  `custom_script` text COMMENT '自定义脚本',
  `script_language` tinyint(1) DEFAULT 1 COMMENT '脚本语言：1-Groovy，2-JavaScript',
  
  -- 执行配置
  `execute_order` int(11) DEFAULT 0 COMMENT '执行顺序',
  `enabled` tinyint(1) DEFAULT 1 COMMENT '是否启用',
  `error_strategy` tinyint(1) DEFAULT 1 COMMENT '错误处理策略：1-忽略继续，2-终止执行，3-使用默认值',
  
  `deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标志：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人ID',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据清洗规则表';

-- ----------------------------
-- 数据差异对比报告表
-- ----------------------------
DROP TABLE IF EXISTS `diff_report`;
CREATE TABLE `diff_report` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '报告ID',
  `report_no` varchar(50) NOT NULL COMMENT '报告编号',
  `task_name` varchar(100) DEFAULT NULL COMMENT '对比任务名称',
  
  -- 左侧数据源
  `left_data_source_id` bigint(20) DEFAULT NULL COMMENT '左侧数据源ID',
  `left_data_source_name` varchar(100) DEFAULT NULL COMMENT '左侧数据源名称',
  `left_table_name` varchar(100) DEFAULT NULL COMMENT '左侧表名',
  
  -- 右侧数据源
  `right_data_source_id` bigint(20) DEFAULT NULL COMMENT '右侧数据源ID',
  `right_data_source_name` varchar(100) DEFAULT NULL COMMENT '右侧数据源名称',
  `right_table_name` varchar(100) DEFAULT NULL COMMENT '右侧表名',
  
  -- 对比配置
  `primary_key_field` varchar(100) NOT NULL COMMENT '主键字段',
  `compare_fields` varchar(1000) DEFAULT NULL COMMENT '对比字段（多个用逗号分隔）',
  `ignore_fields` varchar(500) DEFAULT NULL COMMENT '忽略字段（多个用逗号分隔）',
  `filter_condition` varchar(500) DEFAULT NULL COMMENT '过滤条件',
  
  -- 对比结果统计
  `left_total_count` bigint(20) DEFAULT 0 COMMENT '左侧数据源总记录数',
  `right_total_count` bigint(20) DEFAULT 0 COMMENT '右侧数据源总记录数',
  `source_only_count` bigint(20) DEFAULT 0 COMMENT '源有目标无的记录数',
  `target_only_count` bigint(20) DEFAULT 0 COMMENT '目标有源无的记录数',
  `diff_count` bigint(20) DEFAULT 0 COMMENT '数据不一致的记录数',
  `same_count` bigint(20) DEFAULT 0 COMMENT '完全一致的记录数',
  `total_diff_count` bigint(20) DEFAULT 0 COMMENT '差异记录总数',
  
  -- 执行信息
  `status` tinyint(1) DEFAULT 0 COMMENT '对比状态：0-进行中，1-已完成，2-失败',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `duration` bigint(20) DEFAULT NULL COMMENT '耗时（毫秒）',
  `error_message` varchar(1000) DEFAULT NULL COMMENT '错误消息',
  
  -- 导出信息
  `exported` tinyint(1) DEFAULT 0 COMMENT '是否已导出',
  `export_file_path` varchar(500) DEFAULT NULL COMMENT '导出文件路径',
  `export_format` tinyint(1) DEFAULT 1 COMMENT '导出文件格式：1-Excel，2-CSV，3-JSON',
  `export_time` datetime DEFAULT NULL COMMENT '导出时间',
  
  `deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标志：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建人ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_report_no` (`report_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据差异对比报告表';

-- ============================================================
-- 三、Quartz定时任务表（如果使用JDBC存储）
-- ============================================================
-- 注意：Quartz表结构由Quartz框架自动创建或使用官方提供的SQL脚本
-- 此处省略，可参考Quartz官方文档

-- ============================================================
-- 初始化数据
-- ============================================================

-- 插入角色
-- 注意：角色编码不带 ROLE_ 前缀，UserDetailsServiceImpl 会自动添加 ROLE_ 前缀
-- 这样 Spring Security 的 hasRole("SUPER_ADMIN") 会正确匹配 ROLE_SUPER_ADMIN
INSERT INTO `sys_role` (`role_name`, `role_code`, `sort_order`, `status`, `remark`) VALUES
('超级管理员', 'SUPER_ADMIN', 1, 1, '系统最高权限，拥有所有权限'),
('管理员', 'ADMIN', 2, 1, '管理权限，可以管理数据源和任务'),
('普通用户', 'USER', 3, 1, '普通用户，只能查看和执行分配的任务');

-- 插入用户（密码：123456，使用BCrypt加密）
-- 注意：这里的密码是"123456"加密后的结果
INSERT INTO `sys_user` (`username`, `password`, `real_name`, `email`, `phone`, `status`, `remark`) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '超级管理员', 'admin@example.com', '13800138001', 1, '系统超级管理员'),
('manager', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '数据管理员', 'manager@example.com', '13800138002', 1, '数据同步管理员'),
('user', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '普通用户', 'user@example.com', '13800138003', 1, '普通用户');

-- 插入用户角色关联
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES
(1, 1),  -- admin -> 超级管理员
(2, 2),  -- manager -> 管理员
(3, 3);  -- user -> 普通用户

-- 插入示例数据清洗规则
INSERT INTO `clean_rule` (`rule_name`, `rule_code`, `rule_type`, `target_fields`, `execute_order`, `enabled`, `error_strategy`, `remark`) VALUES
('去除首尾空格', 'TRIM', 5, 'name,email,address', 1, 1, 1, '去除字符串首尾空格'),
('手机号脱敏', 'MASK_PHONE', 2, 'phone', 2, 1, 1, '手机号中间4位替换为****'),
('邮箱脱敏', 'MASK_EMAIL', 2, 'email', 3, 1, 1, '邮箱@前部分脱敏'),
('空值填充为0', 'FILL_ZERO', 4, 'age,score', 4, 1, 3, '数字类型空值填充为0'),
('日期格式标准化', 'DATE_NORMALIZE', 2, 'create_time,update_time', 5, 1, 1, '统一日期格式为yyyy-MM-dd');

-- ============================================================
-- 初始化完成
-- ============================================================
SELECT '数据库初始化完成！' AS message;
SELECT '默认用户：admin / 123456 (超级管理员)' AS info;
SELECT '默认用户：manager / 123456 (管理员)' AS info;
SELECT '默认用户：user / 123456 (普通用户)' AS info;
