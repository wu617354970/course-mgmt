# 全局样式

## 描述

课程管理系统的设计令牌、Element Plus 主题覆盖、基础控件观感和页面壳层都放在这里。页面自己的 scoped 样式只处理特有布局。

## 功能

- `tokens.css`：颜色、字号、间距、圆角、阴影和布局尺寸
- `theme.css`：把令牌映射到 Element Plus 变量
- `base.css`：字体、卡片、表格、按钮、焦点和通用工具类；表头保持单行
- `layout.css`：统一页面根节点、筛选栏、分页；内容区左右撑满。日期区间固定为紧凑宽度，下拉和搜索框走统一尺寸

## API

页面根节点使用 `page fd-page`。筛选区使用 `bar` 或 `fd-toolbar`。分页使用 `pager`。

筛选控件宽度：

- 日期区间：`fd-toolbar__date`，默认 268px
- 普通下拉：`fd-toolbar__select`，默认 140px
- 班级下拉：`fd-toolbar__select--wide`，默认 180px
- 老师下拉：`fd-toolbar__select--teacher`，默认 200px
- 公司下拉：`fd-toolbar__select--company`，默认 160px
- 搜索框：`fd-toolbar__search`，默认 220px

窄于 560px 时，筛选控件改为整行宽度；平板宽度下仍保持紧凑尺寸并自动折行。内容区左右内边距为 20px，页面根节点撑满剩余宽度，内部不再叠加一层 padding。
