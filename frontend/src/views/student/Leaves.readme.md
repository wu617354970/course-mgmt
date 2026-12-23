# 学员请假页

## 描述

学员按课次或按日期区间提交请假。范围请假必须选择自己所在班级，审批通过后不扣课时，并生成补课凭证。

## 布局

申请表和进度表上下排列，间距走全站页面节奏。

## 功能

- 按课次请假：只能选择未点名课次
- 按日期区间请假：必须选择班级和起止日期
- 展示本人请假进度与审批意见
- 选课次、选班级和进度列表展示所属公司

## API

本页不对外暴露组件 API，路由为 `/student/leaves`。

依赖接口：

- `GET /api/v1/my/lessons`
- `GET /api/v1/students/{id}/classes`
- `GET /api/v1/leave-requests`
- `POST /api/v1/leave-requests`
