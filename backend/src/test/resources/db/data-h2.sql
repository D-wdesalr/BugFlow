-- H2 集成测试数据
INSERT INTO `user` (id, username, name, email, phone, password, active, created_at, updated_at) VALUES
(1, 'linjh',  '林嘉禾', 'linjh@bugflow.cn',  '13800002043', '$2b$10$uOOzm8YGfOXt8HTpN1.jRes4SkrWDbDMGBTcnMefO9r.kSy6JtfCW', 1, NOW(), NOW()),
(2, 'chenyr', '陈亦然', 'chenyr@bugflow.cn', '13700005518', '$2b$10$uOOzm8YGfOXt8HTpN1.jRes4SkrWDbDMGBTcnMefO9r.kSy6JtfCW', 1, NOW(), NOW()),
(3, 'zhoum',  '周珉',   'zhoum@bugflow.cn',  '13500009021', '$2b$10$uOOzm8YGfOXt8HTpN1.jRes4SkrWDbDMGBTcnMefO9r.kSy6JtfCW', 1, NOW(), NOW()),
(4, 'zhaoqm', '赵启明', 'zhaoqm@bugflow.cn', '13900003374', '$2b$10$uOOzm8YGfOXt8HTpN1.jRes4SkrWDbDMGBTcnMefO9r.kSy6JtfCW', 1, NOW(), NOW()),
(5, 'shenshn','沈书宁', 'shenshn@bugflow.cn','18600007710', '$2b$10$uOOzm8YGfOXt8HTpN1.jRes4SkrWDbDMGBTcnMefO9r.kSy6JtfCW', 1, NOW(), NOW()),
(6, 'gaowei', '高维',   'gaowei@bugflow.cn', '18800001162', '$2b$10$uOOzm8YGfOXt8HTpN1.jRes4SkrWDbDMGBTcnMefO9r.kSy6JtfCW', 1, NOW(), NOW());

INSERT INTO project (id, name, description, pm_user_id, created_at, updated_at) VALUES
(1, '星链订单中心', '测试项目', 5, NOW(), NOW());

INSERT INTO team (id, name, description, created_at, updated_at) VALUES
(1, '订单核心组', '测试团队', NOW(), NOW());

INSERT INTO version (id, project_id, name, description, team_id, created_at, updated_at) VALUES
(1, 1, 'v1.0', '测试版本', 1, NOW(), NOW());

INSERT INTO team_member (id, team_id, user_id, member_role, created_at, updated_at) VALUES
(1, 1, 1, 'TESTER', NOW(), NOW()),
(2, 1, 2, 'DEVELOPER', NOW(), NOW()),
(3, 1, 3, 'DEVELOPER', NOW(), NOW()),
(4, 1, 4, 'DEV_MGR', NOW(), NOW()),
(5, 1, 5, 'PM', NOW(), NOW()),
(6, 1, 6, 'ADMIN', NOW(), NOW());

INSERT INTO issue (id, issue_no, project_id, version_id, seq_no, title, description, status, priority, category, creator_id, assignee_id, created_at, updated_at) VALUES
(1, 'BUG-P1-V1.0-0001', 1, 1, 1, '订单列表导出偶发失败', '数据量超过 5000 条返回 502，重复操作 3 次约复现 1 次。', 'NEW', 'HIGH', '其他', 1, NULL, NOW(), NOW()),
(2, 'BUG-P1-V1.0-0002', 1, 1, 2, '支付回调重复触发导致重复发货', '支付网关重复回调，订单服务缺少幂等校验。', 'PROCESSING', 'URGENT', '逻辑错误', 1, 2, NOW(), NOW()),
(3, 'BUG-P1-V1.0-0003', 1, 1, 3, '优惠券叠加后金额精度丢失', '满减券与折扣券叠加时出现 0.01 元偏差。', 'RETEST', 'HIGH', '逻辑错误', 1, 2, NOW(), NOW()),
(4, 'BUG-P1-V1.0-0004', 1, 1, 4, '移动端首页骨架屏闪烁', '冷启动时骨架屏与真实内容交替闪现两次。', 'CLOSED', 'MEDIUM', 'UI Bug', 1, 2, NOW(), NOW()),
(5, 'BUG-P1-V1.0-0005', 1, 1, 5, '后台菜单在 1366 宽度下折行错位', '侧边菜单文字折行，图标与文字错位。', 'CLOSED', 'LOW', 'UI Bug', 1, 2, NOW(), NOW());

INSERT INTO issue_log (id, issue_id, operator_id, action, from_status, to_status, note, created_at, updated_at) VALUES
(1, 1, 1, '创建了工单', NULL, 'NEW', NULL, NOW(), NOW()),
(2, 2, 1, '创建了工单', NULL, 'NEW', NULL, NOW(), NOW()),
(3, 2, 2, '接受工单', 'NEW', 'PROCESSING', NULL, NOW(), NOW()),
(4, 3, 1, '创建了工单', NULL, 'NEW', NULL, NOW(), NOW()),
(5, 3, 2, '接受工单', 'NEW', 'PROCESSING', NULL, NOW(), NOW()),
(6, 3, 2, '修复完成', 'PROCESSING', 'RETEST', '已改为 BigDecimal', NOW(), NOW()),
(7, 4, 1, '创建了工单', NULL, 'NEW', NULL, NOW(), NOW()),
(8, 5, 1, '创建了工单', NULL, 'NEW', NULL, NOW(), NOW());

INSERT INTO favorite (id, user_id, issue_id, created_at, updated_at) VALUES
(1, 1, 1, NOW(), NOW());

ALTER TABLE `user` ALTER COLUMN id RESTART WITH 100;
ALTER TABLE issue ALTER COLUMN id RESTART WITH 100;
ALTER TABLE issue_log ALTER COLUMN id RESTART WITH 100;
ALTER TABLE favorite ALTER COLUMN id RESTART WITH 100;
ALTER TABLE project ALTER COLUMN id RESTART WITH 100;
ALTER TABLE team ALTER COLUMN id RESTART WITH 100;
ALTER TABLE version ALTER COLUMN id RESTART WITH 100;
ALTER TABLE team_member ALTER COLUMN id RESTART WITH 100;
