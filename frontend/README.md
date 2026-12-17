# BugFlow 前端（Vue 3）

毕业设计「BugFlow 智能缺陷跟踪系统」的 Web 前端，对接 `backend` 的 Spring Boot 接口，页面结构与交互参考 `related_documents/BugFlow工单系统原型.html`。

## 技术栈

- Vue 3（`<script setup>`）+ Vite
- Vue Router（history 模式）+ Pinia（`auth` / `scope` 两个 store）
- Axios（统一拦截 `ApiResponse`，业务错误抛出 `code/status/data`）
- Element Plus（弹窗、表单、选择器、消息提示，中文语言包）
- ECharts（数据看板的 4 个图表）

## 本地运行

后端先启动（默认 8080，MySQL 库 `bugflow`）：

```bash
cd ../backend
mvn spring-boot:run
```

前端：

```bash
npm install
npm run dev        # http://127.0.0.1:5173 ，/api 由 Vite 代理到 http://localhost:8080
npm run build      # 产物在 dist/
npm run preview    # 预览构建产物
```

## 演示账号

密码统一为 `bugflow2026`。登录页「演示身份」下拉可一键填入。

| 用户名 | 姓名 | 团队角色 | 可见范围 |
| --- | --- | --- | --- |
| `gaowei` | 高维 | ADMIN | 全部项目、项目/团队/用户管理 |
| `shenshn` | 沈书宁 | PM | 星链订单中心、客户数据平台 |
| `qinyu` | 秦屿 | PM（两个团队） | 星链订单中心、移动交易 App |
| `zhaoqm` | 赵启明 | DEV_MGR | 订单核心组、数据平台组 |
| `chenyr` / `zhoum` | 陈亦然 / 周珉 | DEVELOPER | 同上 |
| `linjh` / `suxiao` | 林嘉禾 / 苏晓 | TESTER | 订单核心组（可新建工单） |
| `yangln` | 杨乐宁 | TESTER（两个团队） | 订单核心组、移动交易 App |
| `hesy` | 何思远 | 已禁用 | 无法登录 |

权限完全来自 `team_member.member_role`：`ADMIN` 为全局管理员，`PM` 管理所属项目与团队，`DEV_MGR` / `DEVELOPER` 处理工单，`TESTER` 新建与复测。

## 页面与路由

- `/login` 登录（记住密码、演示身份填充、4 步生命周期条）
- `/issues` 工单列表（状态/优先级筛选、关键词搜索、全部/指派给我/我创建的/我收藏的、收藏、分页）
- `/issues/:id` 工单详情（信息卡、描述、按 `availableActions` 渲染的操作按钮、二次确认弹窗、操作历史时间线）
- `/dashboard` 数据看板（工单总数/待处理/今日新增/我的待办 + 状态分布、版本对比、优先级、近 7 天趋势）
- `/projects`、`/projects/:id` 项目管理与版本列表（`requires: manage`）
- `/teams`、`/teams/:id` 团队管理与成员角色调整（`requires: manage`）
- `/users` 用户管理，仅 `ADMIN`

## 关键交互

- **查重**：创建工单命中相似度 ≥ 80% 时后端返回 409 / `code=40901`，前端弹出「发现可能重复的工单」，展示候选工单编号、标题、相似度与状态；选择「忽略并提交」后以 `confirmDuplicate=true` 重新提交，结果写入创建日志。
- **异步分类**：创建成功后延时约 1.6s 刷新列表，等待算法服务回写分类（新建时显示「算法标注中」）。
- **状态机**：前端不自行推断可用动作，完全渲染后端 `availableActions`；确认后调用 `POST /api/issues/{id}/transitions` 并刷新详情。
- **范围切换**：顶栏与侧栏的「切换项目与版本」写入 `bugflow.scope`，影响列表、看板和新建工单的上下文。

## 目录结构

```
src/
├─ api/         # http 拦截器与各模块接口
├─ components/  # 状态/优先级标签、头像、分页、范围切换、新建工单（含查重）
├─ layouts/     # AppLayout：深色侧栏 + 顶栏 + 内容区
├─ router/      # 路由与守卫（requires: manage/admin、scope 初始化）
├─ stores/      # auth（JWT 用户）、scope（项目/版本上下文）
├─ utils/       # 常量（状态/优先级/角色/演示账号）、格式化
├─ views/       # 9 个页面
└─ style.css    # 主题（深色侧栏、表格、状态 pill、时间线、看板卡片）
```

## 已验证

- `npm install`、`npm run build` 通过（仅 chunk 体积提示）。
- 与后端 8080 真实联调：登录（TESTER/ADMIN）、工单列表与详情、操作历史、看板图表、项目/团队/用户页、范围切换弹窗、新建工单查重（命中 1 条 100% 相似候选）、状态流转确认弹窗均正常。
