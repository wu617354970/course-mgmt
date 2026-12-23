# 老师管理页

## 描述

管理员维护老师档案并开通登录账号。老师必须登记所属公司，因为学员可能同时在不同机构报班。

## 布局

页面拆成 `Teachers.vue`、`teachers.ts`、`teachers.css`。统一页头、筛选栏和表格卡片。搜索框使用全站 `fd-toolbar__search`。

## 功能

- 按姓名、电话、所属公司查询
- 新增、编辑老师，所属公司必填
- 列表展示所属公司
- 开通老师登录账号

## API

路由 `/admin/teachers`。

依赖接口：

- `GET /api/v1/teachers`
- `POST /api/v1/teachers`，需传 `company`
- `PATCH /api/v1/teachers/{id}`
- `POST /api/v1/teachers/{id}/actions/create-account`
