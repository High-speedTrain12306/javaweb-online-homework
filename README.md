# 计算机学科在线作业系统

JavaWeb 课程设计 · Spring Boot 4 + Vue 3 · 前后端分离

## 目录结构

```
JavaWeb课程设计/
├── docs/                     设计文档
│   ├── 01-需求规格说明.md     角色、功能清单、业务流程与规则、路由表、测试数据规划
│   ├── 02-数据库设计.md       ER 图、表结构明细、索引约束、DDL 草案
│   └── 03-接口清单.md         REST API 约定与全部接口
├── sql/
│   ├── 01_schema.sql         建表脚本（10 张表，可重复执行）
│   └── 02_data.sql           测试数据脚本（56 用户 / 52 选课 / 25 作业 / 105 提交）
├── backend/                  Spring Boot 4.2.1 后端（Maven；上传附件保存在 backend/uploads）
│   └── src/main/java/com/jxust/homework/
│       ├── common/           Result、PageResult、BusinessException、全局异常处理
│       ├── config/           MyBatis-Plus 分页、BCrypt、跨域、拦截器与 /uploads 静态映射
│       ├── security/         轻量 JWT（HS256）、JwtInterceptor、UserContext
│       ├── entity/ mapper/   10 张表对应实体与 Mapper（含联表分页查询）
│       ├── dto/              登录、改密、用户、作业保存、批改、提交等请求对象
│       ├── service/          认证 + 基础数据 + 教师端（作业/批改/统计）+ 学生端 + 附件存储
│       └── controller/       Auth、Common、Admin*、Teacher、Student、File
├── scripts/                  一键体验脚本（try-login.cmd / try-login.ps1）
├── frontend/                 Vue 3 + Vite 8 前端（Element Plus + ECharts）
│   ├── src/api/              request.js（携带 token、解包 Result）+ auth/common/file/admin/teacher/student
│   ├── src/stores/user.js    登录态（token、用户信息、角色首页）
│   ├── src/router/index.js   全部路由 + 登录/角色守卫
│   ├── src/layout/MainLayout.vue  侧边栏/顶栏布局（手机抽屉菜单、学生端底部导航）
│   ├── src/views/            登录、个人中心 + admin/（8 页）teacher/（7 页）student/（6 页）
│   └── vite.config.js        /api、/uploads 代理到 http://localhost:8080
└── README.md
```

## 进度

- [x] 第 1 步：搭建 Spring Boot 4 + Vue 3 前后端分离骨架并跑通
- [x] 第 2 步：高校教学场景业务分析与设计（需求规格、数据库设计、接口清单）
- [x] 第 3 步：建表脚本落库 + 全量测试数据导入验证
- [x] 第 4 步：后端登录认证 + 管理员端模块（已接口联调通过）
- [x] 第 5 步：后端教师端与学生端模块（作业、提交、批改、统计、文件上传，109 项接口冒烟全部通过）
- [x] 第 6 步：前端页面实现与响应式适配（登录 + 管理员 8 页 + 教师 7 页 + 学生 6 页，支持桌面 / 平板 / 手机）
- [ ] 第 7 步：Docker 部署、GitHub 上传、设计报告与 AI 对话材料

## 技术版本

| 层 | 技术 | 版本 |
|---|---|---|
| 后端 | Spring Boot（webmvc / validation） | 4.2.1 |
| 后端 | JDK | 21（`java.version=21`） |
| 后端 | MyBatis-Plus（boot4 starter + jsqlparser） | 3.5.19 |
| 后端 | MySQL Connector/J、Lombok、spring-security-crypto | 由 Boot BOM 管理 |
| 前端 | Vue / Vue Router / Pinia | 3.5.x / 5.x / 4.x |
| 前端 | Vite / Element Plus / Axios / ECharts | 8.x / 2.14.x / 1.22.x / 6.1.x |

## 启动方式

### 1. 数据库（MySQL 8.0，端口 3306）

- 库名：`online_homework`；应用账号：`homework` / `123456`（仅授权该库，已作为 `application.yml` 默认值）
- 重新初始化：依次执行 `sql/01_schema.sql`、`sql/02_data.sql`（`--default-character-set=utf8mb4`）
- MySQL80 服务为“手动”启动类型；若 3306 未监听，用管理员身份执行 `net start MySQL80`

### 2. 后端（8080）

```powershell
# 本机默认 JAVA_HOME 指向 jdk1.8，需要切换到 JDK 21
$env:JAVA_HOME = 'D:\java_jdk'
cd D:\JavaWeb课程设计\backend

# 开发运行（使用 D:\m2\settings.xml 走阿里云镜像）
.\mvnw.cmd -s D:\m2\settings.xml spring-boot:run

# 或打包后运行
.\mvnw.cmd -s D:\m2\settings.xml -DskipTests package
D:\java_jdk\bin\java.exe -jar target\online-homework-0.0.1-SNAPSHOT.jar
```

验证：`GET http://localhost:8080/api/ping`；登录：`POST /api/auth/login`，之后在请求头携带 `Authorization: Bearer <token>`。

### 3. 前端（5173）

```powershell
cd D:\JavaWeb课程设计\frontend
npm install
npm run dev
```

## 快速体验（前端页面）

确保 MySQL80、后端 8080、前端 5173 都已启动，浏览器打开 `http://localhost:5173`：

- 登录页可点“快速填充体验账号”：管理员 `admin`、教师 `JXUST001`、学生 `11408001`（密码均为 `123456`）
- 管理员端：工作台（统计 + 图表）、学院/专业/行政班/用户/课程/教学班管理、教学班详情（添加学生、按行政班批量导入、移除）
- 教师端：工作台、我的教学班（学生名单、成绩汇总）、作业管理（新建/编辑/发布/删除、附件）、批改中心（筛选、打分、退回）、作业统计（分数段/状态图表、未交与迟交名单）
- 学生端：首页（待办、临近截止、最近成绩）、我的课程、我的作业（提交/重交、上传附件）、我的成绩
- 响应式：≥1200px 完整侧栏；768–1199px 折叠为图标栏；<768px 顶栏抽屉菜单，学生端底部导航

不用浏览器时也可用脚本快速验证登录：`scripts\try-login.cmd [账号] [密码]`（默认 `admin / 123456`）。

## 已实现接口（第 4~5 步）

- 认证：`POST /api/auth/login`、`POST /api/auth/logout`、`GET /api/auth/me`、`PUT /api/auth/password`、`PUT /api/auth/profile`
- 公共下拉：`/api/common/colleges`、`/api/common/majors`、`/api/common/classes`、`/api/common/semesters`
- 文件上传：`POST /api/files/upload`（form-data `file`，扩展名白名单 + 单文件 ≤ 20MB，返回 `{fileName, fileUrl, fileSize, fileType}`）；上传后的文件通过 `/uploads/**` 静态访问
- 管理员：工作台 `GET /api/admin/dashboard/stats`；学院、专业、行政班、用户、课程、教学班完整 CRUD 与教学班学生管理（含按行政班批量导入）
- 教师端（仅本人任教数据，越权 403）：
  - 工作台 `GET /api/teacher/dashboard`
  - 我的教学班 `GET /api/teacher/teaching-classes`、`/{id}`、`/{id}/students`、`/{id}/grades`
  - 作业管理 `GET/POST /api/teacher/homeworks`、`GET/PUT/DELETE /api/teacher/homeworks/{id}`、`PUT /api/teacher/homeworks/{id}/publish`
  - 批改中心 `GET /api/teacher/homeworks/{id}/submissions`（含未交，支持 status/late/keyword）、`GET /api/teacher/submissions/{id}`、`PUT /api/teacher/submissions/{id}/grade`（GRADE 打分 / RETURN 退回）
  - 作业统计 `GET /api/teacher/homeworks/{id}/statistics`
- 学生端（仅本人已选课程与本人提交，越权 403）：
  - 工作台 `GET /api/student/dashboard`
  - 我的课程 `GET /api/student/teaching-classes`、`/{id}`
  - 我的作业 `GET /api/student/homeworks`、`/{id}`，提交/重交 `POST /api/student/homeworks/{id}/submission`
  - 我的成绩 `GET /api/student/scores`
- 鉴权：JWT 有效期 2 小时；`/api/admin/**`、`/api/teacher/**`、`/api/student/**` 按角色拦截；越权返回 403
- 业务规则：作业草稿/发布状态机、发布后仅可改说明/截止/允许迟交/附件、已批改不可重交、截止后按 `allow_late` 拒绝或标记迟交、重交覆盖并清空旧批改与附件、退回必须填原因、得分 0~总分且最多一位小数、统计仅计已批改得分

## 账号约定（测试数据）

- 管理员：`admin`、`jwc01` / `123456`
- 教师：`JXUST001` ~ `JXUST006` / `123456`（张明、李华、王芳、陈刚、刘洋、赵敏）
- 学生：8 位学号 `11408001` ~ `11408048`（48 人）/ `123456`