# 老师点名页

## 描述

老师对本节课应到学员提交到课或缺勤。已通过请假的学员只展示请假状态，不能在点名页直接改成请假。

## 布局

页面使用统一的 `page fd-page` 壳层，底部提交栏保持吸底。

## 功能

- 展示应到名单、本科剩余课时、请假标记
- 页头展示本节课所属公司
- 点名选项仅保留到课、缺勤
- 全部到课会跳过已请假学员
- 提交后按课次所属课程扣课时，重复提交保持幂等

## API

本页不对外暴露组件 API，路由为 `/teacher/lessons/:id/attend`。

依赖接口：

- `GET /api/v1/lessons/{id}`
- `GET /api/v1/lessons/{id}/roster`
- `POST /api/v1/lessons/{id}/attendance`
