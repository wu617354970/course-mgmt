/**
 * @file labels.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-11-10
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 业务枚举中文标签与 Element Plus Tag type 映射，避免页面直出英文码与空 type 警告
 * @updateTime 2026-11-10
 */

/** Element Plus Tag 允许的 type；空字符串会触发校验警告，统一用本工具产出 */
export type ElTagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

const LESSON_STATUS: Record<string, string> = {
  SCHEDULED: '已排课',
  DONE: '已完成',
  CANCELLED: '已取消'
}

const LEAVE_STATUS: Record<string, string> = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已驳回'
}

const LEDGER_TYPE: Record<string, string> = {
  TOP_UP: '充值',
  CONSUME: '消耗',
  REVERSAL: '冲正',
  ADJUST: '调账',
  REFUND: '退费'
}

const ENTITY_STATUS: Record<string, string> = {
  ACTIVE: '启用',
  DISABLED: '停用'
}

const ATTEND_STATUS: Record<string, string> = {
  PRESENT: '到课',
  ABSENT: '缺勤',
  LEAVE: '请假'
}

/**
 * 查表翻译；未知码原样返回，避免空白
 */
function mapLabel(dict: Record<string, string>, code: string | null | undefined): string {
  if (!code) {
    return '-'
  }
  return dict[code] || code
}

export function lessonStatusLabel(code: string | null | undefined): string {
  return mapLabel(LESSON_STATUS, code)
}

export function leaveStatusLabel(code: string | null | undefined): string {
  return mapLabel(LEAVE_STATUS, code)
}

export function ledgerTypeLabel(code: string | null | undefined): string {
  return mapLabel(LEDGER_TYPE, code)
}

export function entityStatusLabel(code: string | null | undefined): string {
  return mapLabel(ENTITY_STATUS, code)
}

export function attendStatusLabel(code: string | null | undefined): string {
  return mapLabel(ATTEND_STATUS, code)
}

/**
 * 课次状态对应 Tag 颜色；SCHEDULED 用 primary，禁止空字符串
 */
export function lessonStatusTagType(code: string | null | undefined): ElTagType {
  if (code === 'DONE') {
    return 'success'
  }
  if (code === 'CANCELLED') {
    return 'info'
  }
  return 'primary'
}

export function leaveStatusTagType(code: string | null | undefined): ElTagType {
  if (code === 'APPROVED') {
    return 'success'
  }
  if (code === 'REJECTED') {
    return 'danger'
  }
  return 'warning'
}

export function ledgerTypeTagType(code: string | null | undefined): ElTagType {
  if (code === 'CONSUME') {
    return 'danger'
  }
  if (code === 'REVERSAL') {
    return 'warning'
  }
  if (code === 'TOP_UP') {
    return 'success'
  }
  if (code === 'REFUND') {
    return 'warning'
  }
  return 'info'
}

/** 筛选项：课次状态 */
export const LESSON_STATUS_OPTIONS = [
  { label: '已排课', value: 'SCHEDULED' },
  { label: '已完成', value: 'DONE' },
  { label: '已取消', value: 'CANCELLED' }
]

/** 筛选项：请假状态 */
export const LEAVE_STATUS_OPTIONS = [
  { label: '待审批', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' }
]

/** 筛选项：启用/停用 */
export const ENTITY_STATUS_OPTIONS = [
  { label: '启用', value: 'ACTIVE' },
  { label: '停用', value: 'DISABLED' }
]
