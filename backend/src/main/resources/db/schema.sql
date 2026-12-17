-- BugFlow 工单管理系统 数据库结构（MySQL 8.0 / 5.7 兼容）
-- 脚本可重复执行，建表使用 IF NOT EXISTS。

CREATE TABLE IF NOT EXISTS `user` (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(32)  NOT NULL COMMENT '登录账号',
    name        VARCHAR(32)  NOT NULL COMMENT '真实姓名',
    email       VARCHAR(64)  DEFAULT NULL COMMENT '邮箱',
    phone       VARCHAR(32)  DEFAULT NULL COMMENT '手机号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    active      TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1 启用 0 禁用',
    created_at  DATETIME     NOT NULL COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '系统用户';

CREATE TABLE IF NOT EXISTS project (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(32)  NOT NULL COMMENT '项目名称',
    description VARCHAR(200) DEFAULT NULL COMMENT '项目描述',
    pm_user_id  BIGINT       NOT NULL COMMENT '项目经理 user.id',
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_project_name (name),
    KEY idx_project_pm (pm_user_id),
    CONSTRAINT fk_project_pm FOREIGN KEY (pm_user_id) REFERENCES `user` (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '项目';

CREATE TABLE IF NOT EXISTS team (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(32)  NOT NULL COMMENT '团队名称',
    description VARCHAR(200) DEFAULT NULL COMMENT '团队描述',
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_team_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '全局团队模板';

CREATE TABLE IF NOT EXISTS version (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    project_id  BIGINT       NOT NULL COMMENT '所属项目',
    name        VARCHAR(32)  NOT NULL COMMENT '版本号 v2.5',
    description VARCHAR(200) DEFAULT NULL,
    team_id     BIGINT       DEFAULT NULL COMMENT '导入的团队，可为空',
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_version_project_name (project_id, name),
    KEY idx_version_team (team_id),
    CONSTRAINT fk_version_project FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT fk_version_team FOREIGN KEY (team_id) REFERENCES team (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '项目版本';

CREATE TABLE IF NOT EXISTS team_member (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    team_id     BIGINT      NOT NULL,
    user_id     BIGINT      NOT NULL,
    member_role VARCHAR(20) NOT NULL COMMENT '团队内角色',
    created_at  DATETIME    NOT NULL,
    updated_at  DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_team_member (team_id, user_id),
    KEY idx_team_member_user (user_id),
    CONSTRAINT fk_member_team FOREIGN KEY (team_id) REFERENCES team (id),
    CONSTRAINT fk_member_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '团队成员与角色';

CREATE TABLE IF NOT EXISTS issue (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    issue_no     VARCHAR(64)  NOT NULL COMMENT 'BUG-P1-V2.5-0001',
    project_id   BIGINT       NOT NULL,
    version_id   BIGINT       NOT NULL,
    seq_no       INT          NOT NULL COMMENT '版本内序号',
    title        VARCHAR(80)  NOT NULL,
    description  TEXT         NOT NULL,
    status       VARCHAR(20)  NOT NULL COMMENT 'NEW/PROCESSING/RETEST/CLOSED',
    priority     VARCHAR(20)  NOT NULL COMMENT 'URGENT/HIGH/MEDIUM/LOW',
    category     VARCHAR(32)  DEFAULT NULL COMMENT '算法分类结果',
    creator_id   BIGINT       NOT NULL,
    assignee_id  BIGINT       DEFAULT NULL,
    created_at   DATETIME     NOT NULL,
    updated_at   DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_issue_no (issue_no),
    UNIQUE KEY uk_issue_version_seq (version_id, seq_no),
    KEY idx_issue_scope (project_id, version_id, status),
    KEY idx_issue_created (created_at),
    KEY idx_issue_assignee (assignee_id),
    CONSTRAINT fk_issue_project FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT fk_issue_version FOREIGN KEY (version_id) REFERENCES version (id),
    CONSTRAINT fk_issue_creator FOREIGN KEY (creator_id) REFERENCES `user` (id),
    CONSTRAINT fk_issue_assignee FOREIGN KEY (assignee_id) REFERENCES `user` (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '工单';

CREATE TABLE IF NOT EXISTS issue_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    issue_id    BIGINT       NOT NULL,
    operator_id BIGINT       NOT NULL,
    action      VARCHAR(100) NOT NULL COMMENT '操作描述',
    from_status VARCHAR(20)  DEFAULT NULL,
    to_status   VARCHAR(20)  DEFAULT NULL,
    note        VARCHAR(500) DEFAULT NULL,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_log_issue (issue_id, created_at),
    CONSTRAINT fk_log_issue FOREIGN KEY (issue_id) REFERENCES issue (id),
    CONSTRAINT fk_log_operator FOREIGN KEY (operator_id) REFERENCES `user` (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '工单操作日志';

CREATE TABLE IF NOT EXISTS favorite (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL,
    issue_id   BIGINT   NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_favorite_user_issue (user_id, issue_id),
    KEY idx_favorite_issue (issue_id),
    CONSTRAINT fk_favorite_user FOREIGN KEY (user_id) REFERENCES `user` (id),
    CONSTRAINT fk_favorite_issue FOREIGN KEY (issue_id) REFERENCES issue (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT '用户收藏';
