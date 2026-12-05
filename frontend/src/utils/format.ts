/** 金额格式化：1,234.56（千分位、两位小数，不显示货币符号） */
export function money(value: number | null | undefined): string {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '-'
  }
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
}

/** 带正负号的调仓金额：+1,234.56 / -500.00 */
export function signedMoney(value: number | null | undefined): string {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '-'
  }
  const prefix = Number(value) > 0 ? '+' : ''
  return `${prefix}${money(value)}`
}

/** 百分比：30.00% */
export function percent(value: number | null | undefined, digits = 2): string {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '-'
  }
  return `${Number(value).toFixed(digits)}%`
}

/** 后端 LocalDateTime（无时区）按本地时间展示 */
export function datetime(value: string | null | undefined): string {
  if (!value) {
    return '-'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value.replace('T', ' ').slice(0, 19)
  }
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  })
}

export const actionLabel: Record<string, string> = {
  BUY: '买入',
  SELL: '卖出',
  HOLD: '不动',
}

export const actionTagType: Record<string, 'danger' | 'success' | 'info'> = {
  BUY: 'danger',
  SELL: 'success',
  HOLD: 'info',
}
