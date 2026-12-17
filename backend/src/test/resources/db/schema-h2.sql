-- H2（MySQL 兼容模式）测试库结构，仅用于集成测试
CREATE TABLE IF NOT EXISTS `user` (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(32)  NOT NULL,
    name        VARCHAR(32)  NOT NULL,
    email       VARCHAR(64),
    phone       VARCHAR(32),
    password    VARCHAR(100) NOT NULL,
    active      TINYINT      NOT NULL DEFAULT 1,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
);

CREATE TABLE IF NOT EXISTS project (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(32)  NOT NULL,
    description VARCHAR(200),
    pm_user_id  BIGINT       NOT NULL,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_project_name UNIQUE (name),
    CONSTRAINT fk_project_pm FOREIGN KEY (pm_user_id) REFERENCES `user` (id)
);

CREATE TABLE IF NOT EXISTS team (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(32)  NOT NULL,
    description VARCHAR(200),
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_team_name UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS version (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    project_id  BIGINT       NOT NULL,
    name        VARCHAR(32)  NOT NULL,
    description VARCHAR(200),
    team_id     BIGINT,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_version_project_name UNIQUE (project_id, name),
    CONSTRAINT fk_version_project FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT fk_version_team FOREIGN KEY (team_id) REFERENCES team (id)
);

CREATE TABLE IF NOT EXISTS team_member (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    team_id     BIGINT      NOT NULL,
    user_id     BIGINT      NOT NULL,
    member_role VARCHAR(20) NOT NULL,
    created_at  DATETIME    NOT NULL,
    updated_at  DATETIME    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_team_member UNIQUE (team_id, user_id),
    CONSTRAINT fk_member_team FOREIGN KEY (team_id) REFERENCES team (id),
    CONSTRAINT fk_member_user FOREIGN KEY (user_id) REFERENCES `user` (id)
);

CREATE TABLE IF NOT EXISTS issue (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    issue_no    VARCHAR(64)  NOT NULL,
    project_id  BIGINT       NOT NULL,
    version_id  BIGINT       NOT NULL,
    seq_no      INT          NOT NULL,
    title       VARCHAR(80)  NOT NULL,
    description TEXT         NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    priority    VARCHAR(20)  NOT NULL,
    category    VARCHAR(32),
    creator_id  BIGINT       NOT NULL,
    assignee_id BIGINT,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_issue_no UNIQUE (issue_no),
    CONSTRAINT uk_issue_version_seq UNIQUE (version_id, seq_no),
    CONSTRAINT fk_issue_project FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT fk_issue_version FOREIGN KEY (version_id) REFERENCES version (id)
);

CREATE TABLE IF NOT EXISTS issue_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    issue_id    BIGINT       NOT NULL,
    operator_id BIGINT       NOT NULL,
    action      VARCHAR(100) NOT NULL,
    from_status VARCHAR(20),
    to_status   VARCHAR(20),
    note        VARCHAR(500),
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_log_issue FOREIGN KEY (issue_id) REFERENCES issue (id)
);

CREATE TABLE IF NOT EXISTS favorite (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL,
    issue_id   BIGINT   NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_favorite_user_issue UNIQUE (user_id, issue_id)
);
