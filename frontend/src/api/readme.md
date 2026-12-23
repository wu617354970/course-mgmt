# api

前端 HTTP 封装。页面通过这里访问后端 REST 接口。

## 描述

`http.ts` 基于 Axios 创建统一客户端：自动带 JWT、统一错误提示、401 时清登录态并跳转登录页。

## 功能

- 请求头自动附加 `Authorization: Bearer <token>`
- 成功响应直接返回业务 JSON
- 失败时弹出后端 `message`
- 401 时清理本地登录信息

## API

| 项 | 说明 |
| --- | --- |
| 本地 `baseURL` | `/api/v1` |
| 生产 `baseURL` | `/course-mgmt/api/v1` |
| 切换方式 | 环境变量 `VITE_API_BASE` |
| 超时 | 15000 ms |

本地 `yarn dev` 不设置 `VITE_API_BASE`，继续走 Vite 代理。生产构建读取 `frontend/.env.production`。

课次删除走 `DELETE /lessons/{id}`，仅管理员可调用。
