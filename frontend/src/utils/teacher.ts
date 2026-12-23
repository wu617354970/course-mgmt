/**
 * @file teacher.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-22
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 老师姓名与所属公司的统一展示文案，避免各页面拼接不一致
 * @updateTime 2026-12-22
 */

/**
 * 把老师姓名和所属公司拼成「姓名（公司）」；没有公司时只显示姓名
 */
export function teacherLabel(name?: string | null, company?: string | null) {
  const n = (name || '').trim()
  const c = (company || '').trim()
  if (!n) {
    return c
  }
  return c ? `${n}（${c}）` : n
}

/**
 * 班级下拉同时带出课程和所属公司，方便跨机构报班时区分
 */
export function clazzCompanyLabel(clazzName?: string | null, company?: string | null, extra?: string | null) {
  const parts = [clazzName || '']
  if (company) {
    parts.push(company)
  }
  if (extra) {
    parts.push(extra)
  }
  return parts.filter(Boolean).join(' · ')
}
