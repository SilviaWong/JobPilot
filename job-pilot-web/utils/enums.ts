/**
 * 职位生命周期状态枚举
 */
export enum JobStatus {
  /** 常规状态：正常抓取展示的有效职位 */
  NORMAL = 'normal',
  /** 已失效状态：原招聘平台已标记为关闭、下架或已过期、或被用户手动标记为失效的职位 */
  EXPIRED = 'expired'
}

/**
 * 投递看板流转阶段枚举
 */
export enum KanbanStatus {
  NONE = 'none',
  TO_APPLY = 'to-apply',
  APPLIED = 'applied',
  INTERVIEW_1 = 'interview-1',
  INTERVIEW_2 = 'interview-2',
  OFFER = 'offer',
  REJECTED = 'rejected'
}

/**
 * 招聘平台名称常量
 */
export enum Platform {
  BOSS = 'Boss直聘',
  ZHILIAN = '智联',
  JOB51 = '51job',
  LIEPIN = '猎聘'
}

/**
 * 统一平台标签配色（消除跨页面配色不一致）
 */
export function getPlatformTagType(platform?: string | null): 'primary' | 'success' | 'warning' | 'danger' | 'info' {
  if (!platform) return 'info'
  const p = platform.toLowerCase()
  if (p.includes('boss')) return 'primary'
  if (p.includes('智联')) return 'success'
  if (p.includes('51') || p.includes('前程')) return 'warning'
  if (p.includes('猎聘')) return 'danger'
  return 'info'
}
