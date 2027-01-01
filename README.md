# 智配医（ZhiPeiYi）—— 医院通用服务智能体

> 第二十届全国大学生软件创新大赛参赛项目 · 智慧医疗导诊与院内三维导航闭环系统  
> 仓库地址：[https://github.com/kristina1Q/intelligent-medical-service](https://github.com/kristina1Q/intelligent-medical-service)

## 核心功能一览

1. **患者注册与安全登录（JWT + BCrypt + MySQL）**
   - 完整实现患者账号注册、密码加密存储、JWT 鉴权登录与会话保持。
   - 内置演示患者账号 `demo / 123456` 方便快速体验。
2. **AI 医疗服务智能体（对接 OpenAI 兼容平台）**
   - 注入本院完整本地模拟数据（3 层医院空间地形拓扑、9 大科室、10 位医师实时状态、挂号缴费流程、常见病症与药品知识库）。
   - 支持自然语言症状分诊、急危重症红线拦截、院内路线咨询、用药功效与禁忌解答。
3. **全院医师实时看板与 AI 自动推荐空闲医师**
   - 实时展示所有医师的 **空闲（IDLE）** / **忙碌（BUSY）** 状态、候诊人数与预计等待时长。
   - AI 智能体自动优先筛选空闲医师并打上 **AI 推荐空闲** 标记；点击任意医师卡片可查看详细医师信息、预览路线或一键挂号。
4. **Three.js 3D 立体路径导航 + 2D 逐层平面图切换**
   - **3D 模式**：支持 360° 自由旋转、缩放、平移、楼层展开/单独过滤，基于真实三维 A* 算法动态高亮发光光轨与移动引导球。
   - **2D 模式**：支持按 **1F / 2F / 3F** 逐层切换清晰建筑平面蓝图，带动画路线指引与电梯换乘提示。
   - 一键支持 **大厅 → 医师诊室**、**医师诊室 → 1F 中心取药房** 以及任意两地标间的自定义跨楼层路径规划。
5. **取药处方功效解析与在线缴费弹窗**
   - 完成面诊/到达取药房后，智能体自动逐项说明每种药品的**主治功效、用法用量与金额小计**及总药费，并自动弹出**在线缴费框**（支持微信支付 / 支付宝 / 医保电子凭证）。

## 技术栈

| 层级 | 技术选型 |
| --- | --- |
| 前端 | Vue 3 + Vite + Pinia + Vue Router + Three.js + Axios |
| 后端 | Java 21/22 + Spring Boot 3.3 + Spring Security + JWT + Spring Data JPA |
| 数据库 | MySQL 8.0 / 9.x（附 `sql/schema.sql` 建表脚本，及可选 H2 MySQL 兼容演示模式） |
| 大模型接口 | OpenAI 兼容 Chat Completions API（`https://server.orevx.ai/v1`） |

## 快速启动指南

### 1. 数据库准备（MySQL）
确保本地 MySQL 服务已启动（端口 `3306`），可执行 `sql/schema.sql` 或直接启动后端自动创建表与种子数据：
```sql
CREATE DATABASE IF NOT EXISTS intelligent_medical DEFAULT CHARACTER SET utf8mb4;
```
复制 `backend/src/main/resources/application-local.yml.example` 为 `backend/src/main/resources/application-local.yml`（已被 `.gitignore` 忽略，避免泄露密钥），配置你的 MySQL 密码与大模型 API Key。

### 2. 启动 Java 后端
```powershell
cd backend
.\run-backend.ps1
```
> 若本机暂未启动 MySQL 服务需快速演示，可使用 H2 MySQL 兼容模式：`.\run-backend.ps1 -Profile h2`

后端默认运行在 `http://localhost:8080`。

### 3. 启动 Vue 3 前端
```powershell
cd frontend
npm install
npm run dev
```
前端默认运行在 `http://localhost:5173`，已配置 `/api` 代理至 `http://127.0.0.1:8080`。
