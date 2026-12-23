# 全局样式

## 描述

课程管理系统的设计令牌、Element Plus 主题覆盖、基础控件观感和页面壳层都放在这里。页面自己的 scoped 样式只处理特有布局。

## 功能

- `tokens.css`：颜色、字号、间距、圆角、阴影和布局尺寸
- `theme.css`：把令牌映射到 Element Plus 变量
- `base.css`：字体、卡片、表格、按钮、焦点和通用工具类；表头保持单行
- `layout.css`：统一页面根节点、筛选栏、分页；内容区左右撑满

## API

页面根节点使用 `page fd-page`。筛选区使用 `bar` 或 `fd-toolbar`。分页使用 `pager`。

内容区左右内边距为 20px，页面根节点撑满剩余宽度，内部不再叠加一层 padding。
