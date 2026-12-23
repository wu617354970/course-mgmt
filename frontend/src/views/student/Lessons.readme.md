# 学员课表页

## 描述

学员查看自己所在班级的课次，并可按日期、类型、班级、老师缩小范围。

## 布局

统一页头、筛选栏和表格卡片。筛选栏使用 `fd-student-lessons__filters`，日期区间与类型、班级、老师下拉并排。

## 功能

- 按日期区间查询课次
- 按上课类型、班级、老师过滤
- 展示课程类型、老师所属公司

## API

路由 `/student/lessons`。

依赖接口：

- `GET /api/v1/my/lessons`，可传 `from`、`to`、`courseTypeId`、`clazzId`、`teacherId`
- `GET /api/v1/students/{id}/classes`，用于生成筛选项
