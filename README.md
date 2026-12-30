# 码上作业 CodeHive · 计算机学科在线作业系统

> 江西理工大学工业软件学院《Java Web应用》课程设计大作业 —— 选题 2「计算机学科在线作业系统」

一套面向高校计算机类课程的教学作业全流程平台：覆盖 **专业 / 班级 / 用户 / 课程 / 知识点题库 / 教学班 / 作业组卷与发布 / 在线作答 / 客观题自动判分 / 主观题人工批改 / 成绩复核申诉 / 多维度学情画像 / 错题本 / 消息通知** 等完整业务闭环，内置多角色、多专业、多班级、多课程的全量演示数据。

---

## 一、项目亮点（与常见"作业管理系统"的差异化设计）

| 维度 | 设计亮点 |
| --- | --- |
| 业务闭环 | 不是简单的"交作业 + 打分"，而是 **出题 → 组卷 → 发布 → 草稿/提交 → 自动判分 → 人工批改 → 申诉复核 → 成绩留痕 → 学情反馈** 的完整闭环 |
| 自动判分 | 单选 / 多选 / 判断自动判分；**多选漏选按比例给分、错选不得分**；迟交按比例扣分并保留原始分 |
| 成绩留痕 | 每次自动判分、教师调分、申诉改分都会写入 `grade_log`，学生和教师均可追溯成绩变化历史 |
| 申诉复核 | 学生可对已批改主观题 **逐题申诉**；教师端可查看原评分、调整分数、填写回复；结果实时推送通知并更新成绩 |
| 多维度学情 | 学生：得分率趋势、知识点雷达、薄弱知识点、错题本；教师：教学班提交进度、分数段分布、逐题得分率、班级排名；管理员：全校专业规模 / 课程得分率 / 成绩等级分布 |
| 响应式 UI | 1440px 桌面端三栏驾驶舱，≤768px 自动折叠为抽屉式侧栏，适配平板与手机 |
| 测试数据可复现 | `sql/generate_seed.js` 固定随机种子生成 55 个用户、6 门课程、39 道题、12 次作业、100+ 份提交的全量业务数据，可一键重建 |
| 工程化 | Spring Boot 4 + MyBatis + Vue 3 + Vite + Element Plus + ECharts；前后端分离、Docker Compose 一键部署 |

---

## 二、技术栈

| 层次 | 技术选型 |
| --- | --- |
| 后端框架 | Spring Boot 4.1.4（Spring Framework 7 / Jakarta EE 11） |
| 持久层 | MyBatis 3 + `mybatis-spring-boot-starter` 4.1.0（注解 SQL + 动态 SQL） |
| 数据库 | MySQL 8.0（utf8mb4，16 张业务表） |
| 认证鉴权 | JWT（HS256，24h 过期）+ 拦截器 + 基于角色的接口访问控制（ADMIN / TEACHER / ASSISTANT / STUDENT） |
| 密码安全 | PBKDF2-HMAC-SHA256 加盐哈希（120000 次迭代） |
| 前端框架 | Vue 3.5（`<script setup>`）+ Vue Router 4 + Pinia 3 |
| UI 组件 | Element Plus 2.x + `@element-plus/icons-vue` |
| 数据可视化 | Apache ECharts 6（折线 / 柱状 / 雷达 / 饼图 / 环形图） |
| 构建工具 | Vite 6 + Maven 3.9 |
| 运行环境 | JDK 25（LTS） / Node.js 24 |
| 容器化部署 | Docker 多阶段构建（Maven + Temurin 25 / Node 24 + Nginx 1.27）+ Docker Compose |
| 测试数据 | Node.js 脚本 `sql/generate_seed.js`（固定种子 `20261222`） |

---

## 三、功能模块

### 3.1 角色与权限矩阵

| 角色 | 空间 | 主要功能 |
| --- | --- | --- |
| 管理员 ADMIN | 系统管理员空间 | 数据驾驶舱（专业规模 / 课程得分率 / 成绩等级分布 / 学期分布）、专业管理、班级管理、课程管理、用户管理（增删改查 / 启停用 / 重置密码）、教学班管理（关联课程 / 教师 / 助教 / 行政班 / 学生） |
| 任课教师 TEACHER | 任课教师空间 | 工作台、题库管理（5 种题型 + 知识点管理）、作业管理（组卷 / 保存草稿 / 发布 / 编辑 / 删除 / 复制）、批改中心（暂存 / 完成批改 / 复核调分）、申诉处理、学情分析、通知中心 |
| 助教 ASSISTANT | 助教工作台 | 协助所负责教学班的批改中心、申诉处理、学情分析、作业管理、通知中心（不含题库维护与新建作业） |
| 学生 STUDENT | 学生空间 | 首页（待办 / 成绩速览）、我的作业（分状态筛选）、在线作答（倒计时 / 保存草稿 / 提交 / 迟交提示）、成绩复盘（逐题解析 / 老师评语 / 逐题申诉）、成绩与学情、错题本、成绩复核、通知中心 |
| 游客 | 登录页 / 注册页 | 学生自主注册（选专业 → 选班级，自动编入对应教学班）、登录页演示账号一键填充 |

### 3.2 核心业务流程

1. **建课组班**：管理员维护专业、班级、课程；创建教学班时关联课程、教师、助教与行政班，系统自动把行政班学生编入教学班。
2. **出题组卷**：教师在题库维护五种题型（单选 / 多选 / 判断 / 简答 / 编程），支持按课程、知识点、题型、难度、关键词筛选；新建作业时从该教学班课程题库挑题并设置分值。
3. **发布作答**：作业发布后学生可见，作答页实时倒计时、支持草稿保存、断点续答；超时按是否允许迟交决定锁定或按比例扣分。
4. **自动 + 人工批改**：客观题提交即出分；主观题进入批改中心，教师/助教可暂存评分、完成批改并填写评语；全部主观题评完后计算最终成绩。
5. **申诉复核**：学生在已批改作业复盘中逐题申请复核，并填写理由；教师端同意（可调分）或驳回并回复，成绩日志与通知同步更新。
6. **学情反馈**：批改完成后自动更新学生得分趋势、知识点掌握度、错题本与教师端班级学情。

### 3.3 界面截图

> 截图位于 `docs/screenshots/`，完整列表见报告附录 3。

| 登录页 | 管理员数据驾驶舱 |
| --- | --- |
| ![登录页](docs/screenshots/01-login.png) | ![驾驶舱](docs/screenshots/03-admin-dashboard.png) |

| 教师工作台 | 批改详情 |
| --- | --- |
| ![教师工作台](docs/screenshots/07-teacher-dashboard.png) | ![批改详情](docs/screenshots/15-teacher-grade-detail.png) |

| 学生在线作答 | 学生成绩复盘 |
| --- | --- |
| ![在线作答](docs/screenshots/18-student-exam-answering.png) | ![成绩复盘](docs/screenshots/19-student-exam-graded.png) |

---

## 四、演示账号与测试数据

所有账号初始密码均为 **`123456`**。

| 角色 | 账号 | 姓名 | 说明 |
| --- | --- | --- | --- |
| 管理员 | `admin` | 系统管理员 | 全局管理 |
| 任课教师 | `t_zhang` | 张明 | 数据结构与算法（计科2301-2302） |
| 任课教师 | `t_li` | 李芳 | 程序设计基础等 |
| 任课教师 | `t_wang` | 王强 | 操作系统（计科2301） |
| 任课教师 | `t_chen` | 陈静 | 数据库原理与应用等 |
| 助教 | `a_liu` | 刘洋 | 协助操作系统、数据结构与算法 |
| 助教 | `a_zhao` | 赵敏 | 协助其他课程 |
| 演示学生 | `2023010101` | 林嘉诚 | 计科2301，含已批改、错题、待处理申诉、待完成作业 |
| 其他学生 | `2023010102` ~ `2023015801` | — | 48 名学生，覆盖 3 个专业 6 个班级 |

**数据规模（初始种子）**：3 个专业、6 个班级、6 门课程、25 个知识点、39 道题目、6 个教学班、12 次作业（含 1 个草稿占位）、105 份提交、623 条作答、84 条成绩日志、2 条申诉、134 条通知。

**数据特点**：
- 覆盖 2026-2027-1（当前学期）与 2025-2026-1（历史学期），便于演示学期维度统计；
- 作业状态覆盖 DRAFT / PUBLISHED / CLOSED，学生视角覆盖 待完成 / 草稿中 / 待批改 / 已批改 / 已截止 / 迟交；
- 提交时间、批改时间分布在 08:00–22:59 的真实作息区间，非机械重复；
- 固定随机种子保证每次 `node sql/generate_seed.js` 生成结果一致。

**重建数据**：

```bash
cd online-homework
node sql/generate_seed.js        # 重新生成 sql/data.sql（固定种子）
mysql -h127.0.0.1 -P3306 -uroot -p < sql/schema.sql
mysql -h127.0.0.1 -P3306 -uroot -p < sql/data.sql
```

---

## 五、目录结构

```
online-homework/
├── backend/                         # Spring Boot 4 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/codehive/homework/
│       │   ├── common/              # Result / BizException / JWT 工具 / 密码工具 / 全局异常处理
│       │   ├── config/              # 拦截器注册（WebConfig）、鉴权、静态配置
│       │   ├── controller/          # 接口层：Auth / Admin / Common / Student / Teacher / Submission 等
│       │   ├── dto/                 # 请求体 DTO（含 Jakarta Validation 校验）
│       │   ├── entity/              # 16 张表对应实体
│       │   ├── mapper/              # MyBatis Mapper（注解 + 动态 SQL）
│       │   └── service/             # 核心业务逻辑
│       └── resources/application.yml
├── frontend/                        # Vue 3 + Vite 前端
│   ├── Dockerfile                   # 前端镜像（Node 构建 + Nginx）
│   ├── package.json / vite.config.js / index.html
│   └── src/
│       ├── api/                     # axios 封装与接口定义
│       ├── components/              # ChartPanel 等公共组件
│       ├── layout/                  # MainLayout（侧栏 / 顶栏 / 通知 / 改密 / 响应式抽屉）
│       ├── router/                  # 路由与角色守卫
│       ├── store/                   # Pinia 用户状态
│       ├── styles/global.css        # 设计系统（indigo + mint 主题）
│       ├── utils/format.js          # 时间 / 题型 / 状态 / 答案展示等工具
│       └── views/
│           ├── admin/               # Dashboard / Majors / Classes / Courses / Users / TeachClasses
│           ├── teacher/             # Dashboard / Questions / Assignments / AssignmentEdit / AssignmentDetail / GradingCenter / GradeSubmission / Appeals / Analytics
│           ├── student/             # Dashboard / Assignments / Exam / Analytics / WrongBook / Appeals
│           ├── LoginView.vue / RegisterView.vue / PortalView.vue / NotificationsView.vue
├── sql/
│   ├── schema.sql                   # 建库建表脚本（16 张表）
│   ├── generate_seed.js             # 测试数据生成脚本（固定种子）
│   └── data.sql                     # 生成的测试数据
├── docker/
│   ├── backend/Dockerfile           # 后端多阶段镜像（Maven + Temurin 25）
│   ├── nginx/nginx.conf             # SPA 回退 + /api 反向代理 + Gzip
│   └── mysql/my.cnf                 # MySQL 8.0 配置
├── docs/
│   ├── figures/                     # 图 3-1 架构图、图 3-2 模块图、图 3-3 E-R 图
│   ├── screenshots/                 # 24 张 1440px 运行截图
│   ├── 码上作业CodeHive-设计报告.docx
│   ├── 码上作业CodeHive-设计报告.pdf
│   ├── 码上作业CodeHive-AI使用说明与对话记录.docx
│   └── 码上作业CodeHive-AI使用说明与对话记录.pdf
├── docker-compose.yml               # 一键编排：mysql + backend + frontend
├── .dockerignore
├── .gitignore
└── README.md
```

---

## 六、快速开始

### 6.1 方式一：Docker Compose 一键部署（推荐演示）

> 前置条件：已安装 Docker 24+（含 `docker compose` 插件），可访问 Docker Hub。
>
> **说明**：Docker 部署已在本机实机验证（2026-12-30，Windows 11 + Docker Desktop 4.103.0 / Docker Engine 29.10.2 + WSL2）：执行 `docker compose up -d --build` 后，`codehive-mysql`（healthy）、`codehive-backend`、`codehive-frontend`（healthy）三个容器均正常启动，访问 `http://localhost` 可打开系统登录页，管理员账号 `admin / 123456` 经 Nginx 反向代理登录返回 200；仓库中的运行截图与测试数据来自本地 JDK 25 + MySQL（3307 端口）+ Vite 环境。

```bash
cd online-homework
docker compose up -d --build        # 首次会拉取依赖并构建前后端镜像，耗时约 3~8 分钟
docker compose ps                   # 等待 mysql 为 healthy、backend/frontend 为 Up
```

启动流程：
1. `mysql` 容器首次启动自动执行 `sql/schema.sql` 与 `sql/data.sql`（挂载在 `/docker-entrypoint-initdb.d/`），建表并导入全量演示数据；
2. `backend` 容器等待 `mysql` 健康检查通过后启动，连接 `mysql:3306`，监听 8080；
3. `frontend` 容器由 Nginx 托管构建后的 `dist/`，并把 `/api/` 反向代理到 `backend:8080`。

访问：**http://localhost**（宿主机 80 端口）；MySQL 映射在宿主机 `3307` 端口便于检查。

常用命令：

```bash
docker compose logs -f backend      # 查看后端日志
docker compose down                 # 停止并移除容器（保留数据卷）
docker compose down -v              # 彻底清理（含数据库数据卷，下次启动重新初始化）
```

### 6.2 方式二：本地开发运行

**环境要求**：JDK 25、Maven 3.9+、Node.js 24+（npm 11）、MySQL 8.0。

```bash
# 1) 初始化数据库
mysql -h127.0.0.1 -P3306 -uroot -p < sql/schema.sql
mysql -h127.0.0.1 -P3306 -uroot -p < sql/data.sql

# 2) 启动后端（默认连接 127.0.0.1:3306 / root / 空密码，可用环境变量覆盖）
cd backend
mvn -DskipTests package
DB_HOST=127.0.0.1 DB_PORT=3306 DB_USER=root DB_PASSWORD=你的密码 SERVER_PORT=8080 \
  java -Dfile.encoding=UTF-8 -jar target/homework-server-0.0.1-SNAPSHOT.jar

# 3) 启动前端（Vite 开发服务器，/api 代理到 127.0.0.1:8080）
cd frontend
npm install
npm run dev                          # 默认 http://localhost:5173
```

前端生产构建：`npm run build`，产物在 `frontend/dist/`。

后端可配置环境变量：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_HOST` | `127.0.0.1` | MySQL 地址 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_NAME` | `online_homework` | 数据库名 |
| `DB_USER` | `root` | 数据库用户 |
| `DB_PASSWORD` | 空 | 数据库密码 |
| `SERVER_PORT` | `8080` | 后端监听端口 |
| `JWT_SECRET` | 内置开发密钥 | JWT 签名密钥（生产请替换） |

---

## 七、接口概览

统一约定：所有接口以 `/api` 为前缀，响应体统一为 `{ code, message, data }`；除登录/注册/公共选项外需携带请求头 `Authorization: Bearer <token>`，权限不足返回 403，未登录返回 401。

| 模块 | 方法与路径 | 说明 |
| --- | --- | --- |
| 认证 | `POST /api/auth/login`、`POST /api/auth/register`、`GET /api/auth/me`、`PUT /api/auth/password` | 登录 / 学生注册 / 当前用户 / 修改密码 |
| 公共 | `GET /api/public/register-options`、`GET /api/common/courses`、`GET /api/common/teach-classes` | 注册选项、课程与教学班下拉 |
| 管理员 | `GET /api/analytics/admin/dashboard`；`/api/admin/{majors,classes,courses,users,teach-classes}` CRUD；`PUT /api/admin/users/{id}/status`、`/reset-password`；`POST/DELETE /api/admin/teach-classes/{id}/students/{studentId}`；`GET /api/admin/options` | 数据驾驶舱、基础数据、用户与教学班管理 |
| 教师题库 | `GET/POST/PUT/DELETE /api/questions`、`/api/knowledge-points` | 题目与知识点维护 |
| 教师作业 | `GET/POST /api/assignments`、`GET/PUT/DELETE /api/assignments/{id}`、`POST /api/assignments/{id}/publish`、`POST /api/assignments/{id}/close` | 组卷、草稿、发布、关闭与详情 |
| 批改 | `GET /api/submissions`、`GET /api/submissions/{id}`、`PUT /api/submissions/{id}/grade`、`GET /api/submissions/export` | 批改中心、暂存/完成批改、复核调分、CSV 导出 |
| 申诉 | `GET /api/appeals`、`PUT /api/appeals/{id}/handle`、`GET /api/appeals/mine`、`POST /api/appeals` | 申诉列表、处理（同意调分 / 驳回）、我的申诉与提交 |
| 学情 | `GET /api/analytics/class/{teachClassId}`、`GET /api/analytics/assignment/{assignmentId}/questions`、`GET /api/analytics/teacher/dashboard`、`GET /api/student/analytics`、`GET /api/student/wrong-book`、`GET /api/student/dashboard` | 班级 / 作业 / 教师工作台 / 个人学情与错题本 |
| 学生作业 | `GET /api/student/assignments`、`GET /api/student/assignments/{id}`、`POST /api/student/assignments/{id}/save`、`POST /api/student/assignments/{id}/submit` | 作业列表、详情、保存草稿、提交 |
| 通知 | `GET /api/notifications`、`GET /api/notifications/unread-count`、`PUT /api/notifications/{id}/read`、`PUT /api/notifications/read-all` | 通知列表、未读数与已读标记 |

> 详细接口字段、请求/响应示例见设计报告 3.2.1 节。

---

## 八、数据库设计概览

共 16 张表，均使用 InnoDB + utf8mb4：

`major`（专业）、`clazz`（行政班）、`sys_user`（用户）、`course`（课程）、`knowledge_point`（知识点）、`question`（题目）、`teach_class`（教学班）、`teach_class_clazz`（教学班-行政班）、`teach_class_student`（教学班-学生）、`assignment`（作业）、`assignment_question`（作业题目快照）、`submission`（提交）、`submission_answer`（作答明细）、`grade_log`（成绩日志）、`appeal`（成绩复核申诉）、`notification`（通知）。

设计要点：
- 作业与题目通过 `assignment_question` 建立 **题目快照**（冗余题干、选项、答案、解析、知识点名称），题库后续修改不影响已发布作业；
- 每名学生对同一作业仅允许一份 `submission`（`uk_assignment_student` 唯一约束），支持 DRAFT / SUBMITTED / GRADED 状态流转；
- `submission_answer` 同时保存在线作答内容与批改结果（得分、评语、是否判对）；
- `grade_log` 记录每一次成绩变动（AUTO / MANUAL / APPEAL / REGRADE）的旧值、新值、原因、操作人与时间；
- 全部建表语句见 `sql/schema.sql` 与报告附录 2。

---

## 九、AI 使用说明

本项目在开发过程中使用了 AI 编程助手（豆包 / Doubao，字节跳动）辅助完成需求分析、数据库与接口设计、部分前后端代码编写、测试数据生成脚本与文档整理。详细说明与对话记录见 `docs/码上作业CodeHive-AI使用说明与对话记录.docx`，设计报告附录 4 亦附有摘要。
