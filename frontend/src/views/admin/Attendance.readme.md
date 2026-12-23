# 管理员代点名页

## 描述

管理员可对任意未取消课次代点名。点名只能选到课或缺勤；已请假学员默认锁定为请假，管理员可改为到课并扣课时。课次列表支持筛选和分页。

## 布局

页面使用统一的 `page fd-page` 壳层和页头。筛选放在表格卡片头部，使用全站 `fd-toolbar`：日期区间保持紧凑宽度，班级、老师、公司、状态下拉按内容收紧，下方是课次表和分页。

## 功能

- 按时间区间、班级、老师、所属公司、状态查询课次
- 默认每页 15 条，可改成 20、50、100
- 课次列表展示老师所属公司
- 点名选项仅保留到课、缺勤
- 已请假学员显示「改为到课」，提交后作废未使用补课凭证
- 提交成功后刷新当前页课次进度

## API

本页不对外暴露组件 API，路由为 `/admin/attendance`。

依赖接口：

- `GET /api/v1/lessons`，可传 `from`、`to`、`clazzId`、`teacherId`、`company`、`status`、`offset`、`limit`
- `GET /api/v1/classes`
- `GET /api/v1/teachers`
- `GET /api/v1/lessons/{id}/roster`
- `POST /api/v1/lessons/{id}/attendance`
