# 学员管理页

## 描述

管理员维护学员档案、按课程充课时、查看流水。缴费时间、充值、调账和消耗流水都可以事后修改或删除，方便纠正登记错误和补录历史数据。

## 布局

页面使用统一的 `page fd-page` 壳层，页头、筛选栏和表格节奏与其他管理列表页一致。姓名/电话搜索使用全站 `fd-toolbar__search`。表头保持单行，不换行。资料列按内容收窄，操作列固定足够宽度，编辑、日历档案、登记上课、充课时、流水、更多保持一行显示。

## 功能

- 列表默认每页 15 条，可改成 20、50、100、200
- 新增、编辑学员，开通登录账号
- 按课程充课时，可指定缴费时间和有效期
- 调账、登记上课、查看课时流水；流水表展示课程和上课日期
- 登记上课选班时展示班级所属公司
- 修改充值、调账、消耗流水，并同步课时余额
- 删除充值、调账、消耗流水，并回滚课时；手工登记的上课记录一并删除
- 修改充值流水时会重算课包到期日

## API

本页不对外暴露组件 API，路由为 `/admin/students`。

依赖接口：

- `GET /api/v1/students/package-rows`
- `POST /api/v1/students/{id}/actions/top_up`，可传 `paidAt`
- `GET /api/v1/hour-ledgers`
- `PATCH /api/v1/hour-ledgers/{id}`
- `DELETE /api/v1/hour-ledgers/{id}`
- `POST /api/v1/students/{id}/actions/manual-consume`
