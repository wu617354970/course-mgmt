# 老师请假审批页

## 描述

老师审批排给自己的课次请假。学员同时在其他老师班上时，那些课的请假不会出现在本页。管理员仍可审批全部请假。学员在点名后补交的请假也可以在这里通过；通过后若此前已到课，会把课时加回。

## 布局

统一页头、状态筛选和表格卡片。筛选栏使用 `fd-teacher-leaves__bar`。

## 功能

- 按状态筛选并审批排给自己的请假
- 列表展示班级和所属公司
- 待审批单据可通过或驳回

## API

路由 `/teacher/leaves`。

依赖接口：

- `GET /api/v1/leave-requests`
- `POST /api/v1/leave-requests/{id}/actions/approve`
- `POST /api/v1/leave-requests/{id}/actions/reject`
