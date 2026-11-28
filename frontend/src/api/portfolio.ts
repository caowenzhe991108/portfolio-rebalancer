import http from './http'

/** 目标持仓（与后端 TargetPosition 实体字段一致） */
export interface TargetPosition {
  id: number
  stockCode: string
  weight: number
  note: string | null
  sortOrder: number
  createdAt?: string
  updatedAt?: string
}

export interface TargetPositionInput {
  stockCode: string
  weight: number
  note: string
}

export interface AccountSetting {
  monthlyTradeTotal: number
  reminderThreshold: number
  warningActive: boolean
  updatedAt?: string
}

export interface SettingInput {
  monthlyTradeTotal: number
  reminderThreshold: number
}

export interface HoldingInput {
  stockCode: string
  marketValue: number
}

export type TradeAction = 'BUY' | 'SELL' | 'HOLD'

export interface RebalanceItem {
  id: number
  stockCode: string
  targetWeight: number
  beforeMarketValue: number
  beforeWeight: number
  targetMarketValue: number
  adjustAmount: number
  action: TradeAction
  note: string | null
}

export interface RebalanceRecord {
  id: number
  totalMarketValue: number
  totalBuyAmount: number
  totalSellAmount: number
  monthlyTradeTotal: number
  reminderThreshold: number
  confirmed: boolean
  createdAt: string
  items: RebalanceItem[]
}

export interface RebalanceResponse {
  requiresConfirmation: boolean
  confirmMessage: string | null
  monthlyTradeTotal: number
  reminderThreshold: number
  record: RebalanceRecord | null
}

export async function fetchPositions(): Promise<TargetPosition[]> {
  const { data } = await http.get<TargetPosition[]>('/positions')
  return data
}

export async function savePositions(positions: TargetPositionInput[]): Promise<TargetPosition[]> {
  const { data } = await http.put<TargetPosition[]>('/positions', { positions })
  return data
}

export async function fetchSettings(): Promise<AccountSetting> {
  const { data } = await http.get<AccountSetting>('/settings')
  return data
}

export async function saveSettings(payload: SettingInput): Promise<AccountSetting> {
  const { data } = await http.put<AccountSetting>('/settings', payload)
  return data
}

export async function calculateRebalance(
  holdings: HoldingInput[],
  confirm = false,
): Promise<RebalanceResponse> {
  const { data } = await http.post<RebalanceResponse>('/rebalance/calculate', { holdings, confirm })
  return data
}

export async function fetchRecords(): Promise<RebalanceRecord[]> {
  const { data } = await http.get<RebalanceRecord[]>('/rebalance/records')
  return data
}

export async function deleteRecord(id: number): Promise<void> {
  await http.delete(`/rebalance/records/${id}`)
}
