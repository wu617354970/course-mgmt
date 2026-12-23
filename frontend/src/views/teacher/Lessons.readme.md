# 老师课表页

## 描述

老师查看自己授课的课次，并进入点名。可按日期、类型、班级过滤。

## 布局

统一页头「我的课表」，筛选放在表格卡片头部，使用 `fd-teacher-lessons__filters`。

## 功能

- 按日期区间筛选课次
- 按上课类型、班级过滤
- 展示课程类型和所属公司
- 未取消课次可进入点名

## API

路由 `/teacher/lessons`。

依赖接口：

- `GET /api/v1/my/lessons`，可传 `from`、`to`、`courseTypeId`、`clazzId`
- `GET /api/v1/classes`，用于生成班级筛选项
