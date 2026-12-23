# 班级管理页

## 描述

管理员维护班级，并把学员加入或移出班级名单。入班时间可以指定或事后修改，方便把历史入班记录补回来。

## 布局

页面使用统一的 `page fd-page` 壳层，页头与表格间距和其他管理页一致。

## 功能

- 新增、编辑班级，绑定上课类型与授课老师
- 列表和老师下拉展示所属公司
- 打开学员名单，选择学员并指定入班时间后入班
- 修改已有学员的入班时间
- 将在班学员退班

## API

本页不对外暴露组件 API，路由为 `/admin/classes`。

依赖接口：

- `GET /api/v1/classes`
- `GET /api/v1/classes/{id}/students`
- `POST /api/v1/classes/{id}/students`，可传 `joinedAt`
- `PATCH /api/v1/classes/{id}/students/{studentId}/joined-at`
- `DELETE /api/v1/classes/{id}/students/{studentId}`
