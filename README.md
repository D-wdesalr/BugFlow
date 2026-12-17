# BugFlow 智能缺陷跟踪系统 — 后端

毕业设计「智能缺陷跟踪系统」后端工程，配套交互原型 `related_documents/BugFlow工单系统原型.html`。
本次交付覆盖后端 API、数据库脚本、查重/分类 Python 算法服务，以及与原型对齐所需的接口约定。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 语言/框架 | Java 21、Spring Boot 3.3.5 |
| 持久层 | MyBatis-Plus 3.5.7 |
| 数据库 | MySQL 8.0 / 5.7（已用本地 5.7.35 实测），测试使用 H2 内存库 |
| 认证 | JWT（jjwt 0.12.6）+ Spring Security + BCrypt |
| 算法服务 | Python 3.13 + FastAPI（独立部署，可降级） |
| 构建 | Maven 3.9 |

## 目录结构

```
graduation_project/
├─ backend/                                  # Spring Boot 后端
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/com/bugflow/
│     │  ├─ BugFlowApplication.java
│     │  ├─ common/                          # 统一响应、异常、分页、BaseEntity、枚举
│     │  ├─ config/                          # MyBatis-Plus、Jackson、Spring Security
│     │  ├─ security/                        # JWT、过滤器、401/403、团队角色鉴权（TeamRoleService）
│     │  └─ module/
│     │     ├─ auth/                          # 登录、当前用户
│     │     ├─ user/                          # 用户管理
│     │     ├─ project/                       # 项目、版本
│     │     ├─ team/                          # 团队、团队成员
│     │     ├─ issue/                         # 工单、流转、日志、收藏
│     │     ├─ dashboard/                     # 看板汇总与图表
│     │     └─ algorithm/                     # 查重/分类（Python 调用 + 本地降级）
│     ├─ main/resources/
│     │  ├─ application.yml
│     │  └─ db/                               # schema.sql、data.sql（MySQL 8）
│     └─ test/
│        ├─ java/com/bugflow/BugFlowApiIntegrationTest.java
│        └─ resources/                        # application-test.yml、H2 脚本
├─ algorithm-service/                         # Python 查重/分类服务
│  ├─ requirements.txt
│  └─ app/{main.py,duplicate.py,classifier.py}
└─ related_documents/BugFlow工单系统原型.html
```

## 快速开始

### 1. 启动 MySQL 并初始化

MySQL 8.0 创建库（也可由连接串自动创建）：

```sql
CREATE DATABASE bugflow DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

后端默认连接 `localhost:3306/bugflow`，账号 `root/root`（本地 MySQL 5.7 已实测通过），并通过
`spring.sql.init.mode=always` 自动执行 `db/schema.sql` 与 `db/data.sql`（脚本幂等，可重复执行）。
建表使用 `CREATE TABLE IF NOT EXISTS`，不会修改已存在的旧表；如果你之前建过带 `user.role_code` 的旧库，请先
`DROP DATABASE bugflow;` 再启动，让新结构生效。
如账号不同，用环境变量覆盖：

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/bugflow?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&createDatabaseIfNotExist=true"
$env:DB_USERNAME="你的账号"
$env:DB_PASSWORD="你的密码"
```

### 2. 启动后端

```powershell
cd D:\graduation_project\backend
mvn spring-boot:run
```

服务地址 `http://localhost:8080`。

### 3. 启动算法服务（可选）

```powershell
cd D:\graduation_project\algorithm-service
python -m pip install -r requirements.txt
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

未启动算法服务、或设置 `ALGORITHM_ENABLED=false` 时，后端自动降级为 Java 本地
`TextSimilarity` / `LocalClassifier`，查重与分类不会中断。

### 4. 演示账号

密码统一为 `bugflow2026`。**用户本身没有固定角色**，下表是种子数据中该用户加入团队后获得的团队角色：

| 用户名 | 姓名 | 所在团队 / 团队角色 |
| --- | --- | --- |
| gaowei | 高维 | 订单核心组 ADMIN（任一团队 ADMIN 即视为全局管理员） |
| shenshn | 沈书宁 | 订单核心组 PM |
| qinyu | 秦屿 | 数据平台组 PM、移动端小组 PM |
| zhaoqm | 赵启明 | 订单核心组 DEV_MGR、数据平台组 DEV_MGR |
| chenyr | 陈亦然 | 订单核心组 DEVELOPER、移动端小组 DEVELOPER |
| zhoum | 周珉 | 订单核心组 DEVELOPER、数据平台组 DEVELOPER |
| linjh | 林嘉禾 | 订单核心组 TESTER |
| suxiao | 苏晓 | 订单核心组 TESTER |
| yangln | 杨乐宁 | 数据平台组 TESTER、移动端小组 TESTER |
| hesy | 何思远 | 数据平台组 DEVELOPER（已禁用，用于验证登录拦截） |

种子数据包含 3 个项目、3 个团队、6 个版本、22 条工单（覆盖 4 个状态）、59 条操作日志与收藏。
新建用户时不指定角色，必须在「团队管理 → 添加成员」时选择团队角色。

## 接口清单

统一响应：`{ "code": 0, "message": "ok", "data": ... }`，`code != 0` 表示业务失败。
除 `/api/login` 外均需请求头 `Authorization: Bearer <token>`。

### 认证

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| POST | `/api/login` | 登录，返回 token、过期秒数与用户信息 | 公开 |
| GET | `/api/me` | 当前登录用户 | 登录用户 |

### 用户

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/api/users` | 用户分页（`page`、`size`、`keyword`） | 任一团队中的 ADMIN |
| GET | `/api/users/options` | 可选用户列表（团队选人） | 任一团队中的 ADMIN 或 PM |
| POST | `/api/users` | 新建用户（不指定角色） | 任一团队中的 ADMIN |
| PUT | `/api/users/{id}` | 编辑用户 | 任一团队中的 ADMIN |
| PUT | `/api/users/{id}/reset-password` | 重置密码 | 任一团队中的 ADMIN |
| PUT | `/api/users/{id}/status` | 启用/禁用 | 任一团队中的 ADMIN |

### 项目与版本

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/api/projects` | 项目分页 | 任一团队中的 ADMIN 或 PM |
| GET | `/api/projects/my` | 我参与的项目（任一团队 ADMIN 返回全部） | 登录用户 |
| GET | `/api/projects/{id}` | 项目详情（含版本） | 该项目版本团队中的 PM，或任一团队 ADMIN |
| POST | `/api/projects` | 新建项目 | 任一团队中的 ADMIN 或 PM |
| GET | `/api/projects/{projectId}/versions` | 版本列表 | 该项目团队成员，或任一团队 ADMIN |
| POST | `/api/projects/{projectId}/versions` | 新建版本（可导入团队） | 该项目版本团队中的 PM，或任一团队 ADMIN |

### 团队

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/api/teams` | 团队分页 | 任一团队中的 ADMIN 或 PM |
| POST | `/api/teams` | 新建团队 | 任一团队中的 ADMIN 或 PM |
| GET | `/api/teams/{id}` | 团队详情（成员、引用版本） | 该团队 PM，或任一团队 ADMIN |
| POST | `/api/teams/{teamId}/members` | 批量添加成员 | 该团队 PM，或任一团队 ADMIN |
| PUT | `/api/teams/{teamId}/members/{userId}` | 修改成员团队角色 | 该团队 PM，或任一团队 ADMIN |
| DELETE | `/api/teams/{teamId}/members/{userId}` | 移除成员 | 该团队 PM，或任一团队 ADMIN |

### 工单

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| GET | `/api/issues` | 列表，必填 `projectId`、`versionId`；可选 `status`、`priority`、`quick=all|mine|created|fav`、`keyword`、分页 | 该版本所属团队成员，或任一团队 ADMIN |
| GET | `/api/issues/{id}` | 详情（含可用动作与操作日志倒序） | 该版本所属团队成员，或任一团队 ADMIN |
| POST | `/api/issues` | 创建工单（提交前查重） | 该版本所属团队中的 TESTER |
| PUT | `/api/issues/{id}/transition` | 状态流转 | 该版本所属团队中与动作对应的角色 |
| PUT | `/api/issues/{id}/favorite` | 收藏/取消收藏 | 该版本所属团队成员，或任一团队 ADMIN |

创建工单请求体：

```json
{
  "projectId": 1,
  "versionId": 1,
  "title": "订单列表导出偶发失败",
  "description": "数据量超过 5000 条返回 502",
  "priority": "HIGH",
  "confirmDuplicate": false
}
```

查重命中且 `confirmDuplicate=false` 时返回 **HTTP 409 + code 40901**，`data.created=false`，
`data.duplicateCheck.candidates` 为相似工单列表（含 `similarity`）。前端展示后由用户确认，
再以 `confirmDuplicate=true` 重新提交。

### 算法

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/algorithm/detect-duplicate` | 按 `projectId`、`versionId`、`title`、`description` 查重 |
| POST | `/api/algorithm/classify` | 按标题/描述分类，返回 `UI Bug`、`逻辑错误`、`性能问题`、`安全漏洞`、`其他` |

### 看板

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/dashboard/summary` | `projectId`、`versionId` 必填；总数、待处理、今日新增、我的待办 |
| GET | `/api/dashboard/charts` | 状态分布、各版本工单数、近 7 天趋势、个人完成率 |

## 状态机

已按最新要求调整为**修复完成直接复测，不再经过审核**：

| 当前状态 | 动作（团队角色） | 目标状态 |
| --- | --- | --- |
| 新建 NEW | 接受工单 ACCEPT（DEVELOPER） | 处理中 PROCESSING |
| 处理中 PROCESSING | 修复完成 FIXED（DEVELOPER） | 复测 RETEST |
| 处理中 PROCESSING | 标记为非 Bug NOT_BUG（DEVELOPER） | 已关闭 CLOSED |
| 复测 RETEST | 复测通过 RETEST_PASS（TESTER） | 已关闭 CLOSED |
| 复测 RETEST | 复测不通过 RETEST_FAIL（TESTER） | 处理中 PROCESSING |
| 已关闭 CLOSED | 重新开启 REOPEN（PM / ADMIN） | 处理中 PROCESSING |

状态集合只保留 `NEW / PROCESSING / RETEST / CLOSED` 四个值；`REVIEW`、`APPROVE`、`REJECT` 已移除。
`GET /api/issues/{id}` 返回的 `availableActions` 会按当前用户在该版本团队中的角色实时计算，前端可直接驱动按钮。

> 与原型差异：原型为「修复完成 → 待审核 → 复测」且保留开发经理审核；当前后端按你的最新要求取消了审核，
> 开发人员标记「非 Bug」时直接关闭工单。前端联调请以此表为准。

## 关键实现说明

- **JWT**：有效期 24 小时（`JWT_EXPIRATION_SECONDS` 可覆盖），subject 为 userId，claims 只含 username、name；
  token 中不携带角色，角色在每次请求按团队关系实时解析，团队成员角色变更后立即生效。
- **密码**：BCrypt 存储，登录失败统一提示「用户名或密码错误」，不泄露账号是否存在。
- **工单编号**：`BUG-P{projectId}-{版本名大写}-{4 位序号}`，按版本内 `seq_no` 自增，唯一键冲突时重试。
- **查重**：相似度阈值 0.8（`algorithm.duplicate-threshold`），Python 服务超时 1.5s/2.5s，失败自动本地降级；
  送检范围为当前版本最近 2000 条工单，结果限前 10 条。
- **分类**：创建成功后通过 `@Async` 异步触发，仅当分类仍为「算法标注中」时回写，避免覆盖人工修改。
- **团队角色鉴权**：`user` 表不再保存角色，`role_code` 字段已删除；唯一角色来源是 `team_member.member_role`。
  `TeamRoleService` 统一解析：
  - 工单/看板/查重按「版本 → 团队 → 当前用户在该团队的角色」校验；
  - 项目、团队管理按「该项目/团队中的 PM」校验；
  - 任一团队中具有 ADMIN 的用户视为全局管理员，可管理用户并可只读访问全部项目；
  - 登录返回与用户列表中的 `roles` 是 `[{teamId, teamName, role, roleLabel}]`，可能一人多团队多角色。
- **列表性能**：工单列表按 `project_id`、`version_id`、`status`、`priority` 建索引，配合分页与关键字模糊匹配，
  满足百万级数据下 1s 内响应；`keyword` 采用 `LIKE`，数据量继续增长时可替换为全文索引或搜索引擎。

## 测试

测试使用 H2 内存库（MySQL 兼容模式），无需本地 MySQL 凭据：

```powershell
cd D:\graduation_project\backend
mvn test
```

覆盖用例（`BugFlowApiIntegrationTest`，4 个用例全部通过）：

1. 错误密码登录返回 40000；
2. 完整工单生命周期：列表 → 查重命中 409/40901 → 确认创建 → 开发接受 → 修复完成直接到复测 →
   测试复测通过 → 项目经理重新开启 → 收藏筛选 → 看板汇总/图表（4 个状态） → 分类降级 →
   测试人员访问用户管理 403 → 未登录 401；
3. 项目经理可读项目列表、开发人员被 403 拦截；
4. 团队角色鉴权：团队 ADMIN 可读用户列表且返回 `roles`；DEVELOPER、DEV_MGR 均不能越权提交工单。

另已在本地 MySQL 5.7.35（root/root）真实启动验证：自动建库建表、10 个用户、22 条工单、15 条团队成员；
登录、工单列表、管理员用户列表、跨团队访问 403、创建工单 → 接受 → 修复完成（状态直达 RETEST，无 REVIEW）均通过。

## 与原型/需求文档的差异与约定

1. **状态机**按最新要求取消审核：`修复完成 → 复测`，`标记为非 Bug → 已关闭`，不再存在 `REVIEW`。
2. **鉴权**只认团队角色：用户表无固定角色，所有权限来自 `team_member.member_role`；JWT 不再携带角色。
3. **创建工单查重**采用 HTTP 409 + 业务码 `40901` 表达「需确认」，而不是 200 包裹错误码，便于前端拦截器统一处理。
4. **算法服务**为可选依赖：关闭或不可达时后端本地降级，保证演示环境单机可跑通。
5. 前端（Vue 3 + Element Plus + ECharts）不在本次交付范围，接口字段已按原型页面所需数据设计。
