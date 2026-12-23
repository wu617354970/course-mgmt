# 排课管理页

## 描述

管理员按班级批量生成课次，也可改期、换老师或取消课次。上课类型跟随班级，批量排课可以单独指定授课老师。

## 功能

- 页头展示「排课管理」，主操作「批量排课」放在页头右侧
- 按班级、日期、状态筛选课次
- 列表、批量排课和改期下拉展示老师所属公司
- 列表默认每页 15 条，可改成 20、50、100、200
- 批量排课：选择班级、授课老师、星期、日期区间和时间
- 选择班级后自动带出该班上课类型和默认老师，老师可以改选
- 默认跳过已录入的法定节假日
- 改期时可更换老师
- 取消课次会冲正已扣课时

## API

本页不对外暴露组件 API，路由为 `/admin/lessons`。

依赖接口：

- `GET /api/v1/classes`
- `GET /api/v1/course-types`
- `GET /api/v1/teachers`
- `GET /api/v1/lessons`
- `POST /api/v1/lessons/actions/batch_create`，可传 `teacherId`
- `PATCH /api/v1/lessons/{id}`
