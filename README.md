# Personal Sous Chef | 个人厨房助手

A full-stack **Personal Sous Chef** app: Flutter frontend + Spring Boot backend, with inventory, recipes, AI menu generation, and optional YOLO ingredient recognition.

全栈 **个人厨房助手** 项目：Flutter 前端 + Spring Boot 后端，支持库存管理、菜谱、AI 菜单生成，以及可选的 YOLO 食材识别。

---

## 项目结构 | Project Structure

```
PersonalSousChef/
├── .github/workflows/      # GitHub Actions 自动部署
│   └── deploy.yml         # 推送到指定分支 → 构建并部署到 AWS 服务器
├── frontend-app/          # Flutter 应用 (Android / iOS)
├── backend-calotter/      # Spring Boot 后端 (Java 17, JPA, PostgreSQL)
├── yolo-training/         # 可选：YOLO 食材识别训练脚本
├── docker-compose.yml     # 根目录数据库（可选）
└── .env.example           # 环境变量示例（复制为 .env 使用）
```

---

## 环境要求 | Prerequisites

| 用途 | 要求 |
|------|------|
| 后端 | Java 17+、Maven 3.6+、Docker & Docker Compose |
| 前端 | Flutter 3.x、Dart 3.x |
| 可选 AI | GEMINI_API_KEY 或 GROQ_API_KEY |

---

## 快速开始 | Quick Start

### 1. 配置环境变量 | Configure environment

**后端与数据库**（必做）：

```bash
# 项目根目录：用于 docker-compose
cp .env.example .env
# 编辑 .env，至少设置：POSTGRES_PASSWORD=你的数据库密码

# 后端应用：用于 Spring Boot
cp backend-calotter/calotter-start/.env.example backend-calotter/calotter-start/.env
# 编辑 .env，设置：DB_PASSWORD、JWT_SECRET（与上面密码一致或自设）
```

**可选**（AI 菜单 / 营养估算）：在 `backend-calotter/calotter-start/.env` 中设置 `GEMINI_API_KEY` 或 `GROQ_API_KEY`。

### 2. 启动数据库 | Start database

```bash
cd backend-calotter
docker-compose up -d
```

确保 `.env` 中已设置 `POSTGRES_PASSWORD`，否则 docker-compose 会报错。数据库：`localhost:5432`，库名 `calotter`，用户 `postgres`。

### 3. 启动后端 | Start backend

```bash
cd backend-calotter/calotter-start
mvn spring-boot:run
```

首次运行会自动建表并执行 `data.sql` 填充标准库（过敏原、食材、调料、厨具）。  
后端地址：**http://localhost:8080**。

### 4. 启动前端 | Start frontend

```bash
cd frontend-app
flutter pub get
flutter run
```

**真机调试**：修改 `frontend-app/lib/config/api_config.dart` 中的 `serverIp` 为你的电脑局域网 IP（模拟器可用 `10.0.2.2`）。

---

## 常用命令 | Common commands

| 操作 | 命令 |
|------|------|
| 重建数据库（清空数据） | `cd backend-calotter` → `docker-compose down -v` → `docker-compose up -d`，再执行一次 `mvn spring-boot:run` |
| 仅编译后端 | `cd backend-calotter` → `mvn clean install`（可加 `-DskipTests`） |
| 前端依赖 | `cd frontend-app` → `flutter pub get` |

---

## 环境变量说明 | Environment variables

**根目录 / backend-calotter 下 docker-compose 用**（`.env`）：

- `POSTGRES_USER`：数据库用户（默认 `postgres`）
- `POSTGRES_PASSWORD`：**必填**，数据库密码

**backend-calotter/calotter-start 用**（`.env`）：

- `DB_USERNAME` / `DB_PASSWORD`：连接 PostgreSQL 的用户名与密码（需与 docker 一致）
- `JWT_SECRET`：**必填**，JWT 签名密钥（建议 ≥32 字符）
- `GEMINI_API_KEY`、`GEMINI_PROJECT_ID`、`GROQ_API_KEY`：可选，用于 AI 功能

---

## 自动部署 | Automatic deployment (GitHub Actions)

推送代码到指定分支后，GitHub Actions 会自动构建后端并部署到服务器。

**Trigger**: Push to branch **`main`** (可修改 `.github/workflows/deploy.yml` 中的 `branches` 以改用其他分支)。

### 使用前准备 | One-time setup

#### 1. 服务器准备 | Server requirements

- 一台可通过 SSH 访问的 Linux 服务器（如 AWS EC2）。
- 已安装 **Java 17**，且 `java -version` 可用。
- 已安装 **PostgreSQL**，且在本机 `localhost:5432` 提供数据库 `calotter`、用户 `postgres`（或与 workflow 中 `--spring.datasource.*` 一致）。
- 目录 **`/opt/calotter`** 存在且部署用户有写权限（用于存放 jar 与日志）。
- 端口 **8080** 未被占用（或 workflow 中会执行 `fuser -k 8080/tcp` 释放）。

#### 2. 配置 GitHub Secrets | Configure repository secrets

在 GitHub 仓库中：**Settings → Secrets and variables → Actions → New repository secret**，添加以下 Secrets（名称必须一致）：

| Secret 名称 | 必填 | 说明 |
|-------------|------|------|
| `SERVER_HOST` | ✅ | 服务器 IP 或域名 |
| `SERVER_USER` | ✅ | SSH 登录用户名（如 `ubuntu`、`ec2-user`） |
| `SSH_PRIVATE_KEY` | ✅ | SSH 私钥完整内容（用于登录服务器） |
| `DB_PASSWORD` | ✅ | 服务器上 PostgreSQL 的 `postgres` 用户密码 |
| `GEMINI_API_KEY` | 可选 | Google Gemini API Key（不用 AI 可留空或不配） |
| `GEMINI_PROJECT_ID` | 可选 | Gemini 项目 ID |
| `GROQ_API_KEY` | 可选 | Groq API Key |

**SSH 私钥**：本机生成 `ssh-keygen -t ed25519 -C "github-deploy"`，将公钥写入服务器的 `~/.ssh/authorized_keys`，私钥内容复制到 `SSH_PRIVATE_KEY`（含 `-----BEGIN ... KEY-----` 整段）。

#### 3. 部署流程说明 | What the workflow does

1. 触发：向 **`main`** 分支 push 代码。
2. 在 GitHub 上使用 JDK 17 执行 `mvn -B clean install -DskipTests`（在 `backend-calotter` 目录）。
3. SSH 到服务器：清理 `/opt/calotter/*.jar` 与 apt 缓存，释放磁盘。
4. 将构建好的 `calotter-start/target/*.jar` 通过 SCP 传到服务器 `/opt/calotter`。
5. 再次 SSH：注入 `DB_PASSWORD`、`GEMINI_*`、`GROQ_*` 等环境变量，结束占用 8080 的进程，在 `/opt/calotter` 下执行 `nohup java -jar <jar> ... > app.log 2>&1 &` 启动应用。

部署完成后，应用运行在服务器的 **http://<SERVER_HOST>:8080**。前端或 Nginx 反向代理需指向该地址。

### 修改触发分支 | Change trigger branch

编辑 **`.github/workflows/deploy.yml`**，修改：

```yaml
on:
  push:
    branches:
      - main     # 可改成其他分支名，如 master / release
```

保存并推送到默认分支即可生效。

### 若需注入 JWT_SECRET | Adding JWT_SECRET to deployment

若生产环境要求使用独立 JWT 密钥：

1. 在 GitHub **Secrets** 中新增 `JWT_SECRET`。
2. 打开 `.github/workflows/deploy.yml`，在 **Restart Application** 的 `env` 与 `envs` 中加入 `JWT_SECRET`，并在 `script` 的 `export` 列表中加入 `export JWT_SECRET=$JWT_SECRET`。
3. 若应用通过 `java -jar` 的 `--jwt.key=...` 读取，则在 `nohup java -jar` 那一行增加对应参数。

---

## 可选模块 | Optional

- **yolo-training/**：食材图像识别模型训练（Python）。见目录内脚本与数据说明。
- **根目录 docker-compose.yml**：若使用根目录的 PostgreSQL（如 `souschef_db`），同样需在根目录配置 `.env` 中的 `POSTGRES_PASSWORD`。

---

## 技术栈 | Tech stack

- **Frontend**: Flutter, Dart  
- **Backend**: Java 17, Spring Boot 3.2, Spring Data JPA, PostgreSQL 15, JWT, Spring AI / Groq  
- **DevOps**: Docker Compose (PostgreSQL)

---

*Personal Sous Chef – 个人厨房助手*
