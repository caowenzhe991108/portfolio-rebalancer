<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  calculateRebalance,
  fetchPositions,
  fetchRecords,
  fetchSettings,
  saveSettings,
  type AccountSetting,
  type HoldingInput,
  type RebalanceRecord,
  type TargetPosition,
} from '../api/portfolio'
import {
  actionLabel,
  actionTagType,
  datetime,
  money,
  percent,
  signedMoney,
} from '../utils/format'

const router = useRouter()

const positions = ref<TargetPosition[]>([])
const settings = ref<AccountSetting | null>(null)
const quota = reactive({
  monthlyTradeTotal: 0,
  reminderThreshold: 0,
})
const previous = ref<RebalanceRecord | null>(null)
const result = ref<RebalanceRecord | null>(null)
const values = reactive<Record<string, number>>({})
const loading = ref(false)
const calculating = ref(false)
const savingQuota = ref(false)

const holdings = computed<HoldingInput[]>(() =>
  positions.value.map((position) => ({
    stockCode: position.stockCode,
    marketValue: Number(values[position.stockCode] ?? 0),
  })),
)

const totalMarketValue = computed(() =>
  holdings.value.reduce((sum, holding) => sum + holding.marketValue, 0),
)

const warningActive = computed(() => quota.monthlyTradeTotal < quota.reminderThreshold)
const quotaDirty = computed(
  () =>
    settings.value !== null &&
    (Number(settings.value.monthlyTradeTotal) !== Number(quota.monthlyTradeTotal) ||
      Number(settings.value.reminderThreshold) !== Number(quota.reminderThreshold)),
)

function applyQuota(setting: AccountSetting) {
  settings.value = setting
  quota.monthlyTradeTotal = Number(setting.monthlyTradeTotal)
  quota.reminderThreshold = Number(setting.reminderThreshold)
}

async function ensureQuotaSaved(): Promise<boolean> {
  if (quota.monthlyTradeTotal < 0 || quota.reminderThreshold < 0) {
    ElMessage.error('月度交易总额与提醒阈值不能为负数')
    return false
  }
  if (!quotaDirty.value) {
    return true
  }
  savingQuota.value = true
  try {
    applyQuota(
      await saveSettings({
        monthlyTradeTotal: Number(quota.monthlyTradeTotal),
        reminderThreshold: Number(quota.reminderThreshold),
      }),
    )
    ElMessage.success('额度设置已保存')
    return true
  } catch {
    return false
  } finally {
    savingQuota.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const [p, s, records] = await Promise.all([
      fetchPositions(),
      fetchSettings(),
      fetchRecords(),
    ])
    positions.value = p
    settings.value = s
    applyQuota(s)
    previous.value = records[0] ?? null

    const lastValues = new Map<string, number>(
      (previous.value?.items ?? []).map((item) => [item.stockCode, item.beforeMarketValue]),
    )
    for (const key of Object.keys(values)) {
      delete values[key]
    }
    for (const position of p) {
      values[position.stockCode] = lastValues.get(position.stockCode) ?? 0
    }
  } finally {
    loading.value = false
  }
}

function fillPrevious() {
  if (!previous.value) {
    ElMessage.info('还没有历史记录，无法填入上次市值')
    return
  }
  const map = new Map(previous.value.items.map((item) => [item.stockCode, item.beforeMarketValue]))
  for (const position of positions.value) {
    values[position.stockCode] = map.get(position.stockCode) ?? 0
  }
}

function clearAll() {
  for (const position of positions.value) {
    values[position.stockCode] = 0
  }
}

async function calculate(confirmed = false) {
  if (positions.value.length === 0) {
    ElMessage.warning('请先配置目标持仓')
    return
  }
  if (totalMarketValue.value <= 0) {
    ElMessage.warning('请至少填写一只股票的当前市值，且总市值需大于 0')
    return
  }

  calculating.value = true
  try {
    if (!confirmed && !(await ensureQuotaSaved())) {
      return
    }
    const response = await calculateRebalance(holdings.value, confirmed)
    if (response.requiresConfirmation) {
      if (confirmed) {
        ElMessage.error('额度提醒状态异常，请刷新页面后重试')
        return
      }
      try {
        await ElMessageBox.confirm(
          response.confirmMessage || '当前额度较低，需避免超额扣费，是否继续计算？',
          '额度提醒',
          {
            confirmButtonText: '继续计算',
            cancelButtonText: '取消',
            type: 'warning',
            distinguishCancelAndClose: true,
          },
        )
      } catch {
        return
      }
      await calculate(true)
      return
    }

    result.value = response.record
    previous.value = response.record
    if (settings.value) {
      settings.value.monthlyTradeTotal = response.monthlyTradeTotal
      settings.value.reminderThreshold = response.reminderThreshold
      settings.value.warningActive =
        response.monthlyTradeTotal < response.reminderThreshold
    }
    ElMessage.success('再平衡计算完成，本次记录已保存')
  } finally {
    calculating.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h2 class="page-title">计算再平衡</h2>
      <p class="page-desc">
        先核对月度交易总额与提醒阈值，再填写每只股票当前的持有市值；点击「计算再平衡」后系统按目标仓位算出每只股票应买入或卖出的金额。
      </p>
    </div>
    <el-button text type="primary" @click="router.push('/targets')">调整目标仓位</el-button>
  </div>

  <div class="panel quota-card" v-loading="loading">
    <div class="card-head">
      <h3>额度设置</h3>
      <span class="card-hint">计算时自动保存，全局生效，不用每月重填</span>
    </div>

    <div class="quota-row">
      <label class="quota-field">
        <span class="quota-label">月度交易总额（元）</span>
        <el-input-number
          v-model="quota.monthlyTradeTotal"
          :min="0"
          :max="99999999999999"
          :precision="2"
          :step="100"
          :disabled="calculating || savingQuota"
          controls-position="right"
          class="quota-input"
        />
      </label>
      <label class="quota-field">
        <span class="quota-label">提醒阈值（元）</span>
        <el-input-number
          v-model="quota.reminderThreshold"
          :min="0"
          :max="99999999999999"
          :precision="2"
          :step="100"
          :disabled="calculating || savingQuota"
          controls-position="right"
          class="quota-input"
        />
      </label>
      <el-tag :type="warningActive ? 'warning' : 'success'" effect="light" class="quota-tag">
        {{ warningActive ? '低于阈值，计算前弹窗确认' : '额度充足，直接计算' }}
      </el-tag>
    </div>

    <el-alert
      v-if="warningActive"
      type="warning"
      show-icon
      :closable="false"
      class="quota-alert"
      title="本月交易总额低于提醒阈值"
    >
      <template #default>
        当前额度已达 {{ money(quota.monthlyTradeTotal) }}，提醒阈值
        {{ money(quota.reminderThreshold) }}，计算前会提醒避免超额扣费；也可先把月度交易总额调到阈值以上。
      </template>
    </el-alert>
  </div>

  <div class="panel input-card" v-loading="loading">
    <div class="card-head">
      <h3>当前市值</h3>
      <div class="head-actions">
        <el-button text :disabled="!previous" @click="fillPrevious">填入上次市值</el-button>
        <el-button text @click="clearAll">全部清零</el-button>
      </div>
    </div>

    <el-empty
      v-if="!loading && positions.length === 0"
      description="还没有目标持仓，无法计算"
      :image-size="80"
    >
      <el-button type="primary" @click="router.push('/targets')">去配置目标持仓</el-button>
    </el-empty>

    <el-table v-else :data="positions" size="default">
      <el-table-column label="股票代号" min-width="120">
        <template #default="{ row }">
          <strong>{{ row.stockCode }}</strong>
        </template>
      </el-table-column>
      <el-table-column label="目标仓位" width="110">
        <template #default="{ row }">{{ percent(row.weight) }}</template>
      </el-table-column>
      <el-table-column label="当前市值（元）" min-width="210">
        <template #default="{ row }">
          <el-input-number
            v-model="values[row.stockCode]"
            :min="0"
            :precision="2"
            :step="1000"
            :max="99999999999999"
            controls-position="right"
            class="value-input"
          />
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">{{ row.note || '—' }}</template>
      </el-table-column>
    </el-table>

    <div v-if="positions.length > 0" class="input-footer">
      <div class="total-line">
        <span>当前总账户市值</span>
        <strong>{{ money(totalMarketValue) }}</strong>
      </div>
      <el-button
        type="primary"
        size="large"
        :loading="calculating"
        @click="calculate(false)"
      >
        计算再平衡
      </el-button>
    </div>
  </div>

  <template v-if="result">
    <div class="panel result-card">
      <div class="card-head">
        <h3>本次计算结果</h3>
        <span class="card-hint">{{ datetime(result.createdAt) }} 已保存</span>
      </div>

      <el-descriptions :column="4" border class="result-summary">
        <el-descriptions-item label="总账户市值">
          {{ money(result.totalMarketValue) }}
        </el-descriptions-item>
        <el-descriptions-item label="买入合计">
          <b class="buy">{{ money(result.totalBuyAmount) }}</b>
        </el-descriptions-item>
        <el-descriptions-item label="卖出合计">
          <b class="sell">{{ money(result.totalSellAmount) }}</b>
        </el-descriptions-item>
        <el-descriptions-item label="额度快照">
          {{ money(result.monthlyTradeTotal) }} / 阈值 {{ money(result.reminderThreshold) }}
        </el-descriptions-item>
      </el-descriptions>

      <el-table :data="result.items" size="default" class="result-table">
        <el-table-column prop="stockCode" label="股票代号" width="100" fixed />
        <el-table-column label="目标仓位" width="96">
          <template #default="{ row }">{{ percent(row.targetWeight) }}</template>
        </el-table-column>
        <el-table-column label="调前市值" min-width="118">
          <template #default="{ row }">{{ money(row.beforeMarketValue) }}</template>
        </el-table-column>
        <el-table-column label="调前仓位" min-width="96">
          <template #default="{ row }">{{ percent(row.beforeWeight) }}</template>
        </el-table-column>
        <el-table-column label="调仓金额" min-width="122">
          <template #default="{ row }">
            <span :class="row.adjustAmount > 0 ? 'buy' : row.adjustAmount < 0 ? 'sell' : ''">
              {{ signedMoney(row.adjustAmount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="调后市值" min-width="118">
          <template #default="{ row }">{{ money(row.targetMarketValue) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="82">
          <template #default="{ row }">
            <el-tag size="small" :type="actionTagType[row.action]">
              {{ actionLabel[row.action] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.note || '—' }}</template>
        </el-table-column>
      </el-table>

      <p class="result-tip">
        调仓金额为正数表示需要买入，负数表示需要卖出；卖出合计与买入合计已对齐，可直接按表执行。
      </p>
    </div>
  </template>

  <div v-else class="panel placeholder-card">
    <el-empty description="填写市值并计算后，这里会展示每只股票的调仓明细" :image-size="90" />
  </div>
</template>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.quota-card {
  padding: 18px 22px 14px;
  margin-bottom: 18px;
}

.quota-row {
  display: flex;
  align-items: flex-end;
  gap: 22px;
  flex-wrap: wrap;
}

.quota-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.quota-label {
  font-size: 12px;
  color: var(--text-sub);
}

.quota-input {
  width: 200px;
}

.quota-tag {
  margin-bottom: 4px;
}

.quota-alert {
  margin-top: 14px;
}

.input-card,
.result-card {
  padding: 18px 22px 20px;
  margin-bottom: 18px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.card-head h3 {
  margin: 0;
  font-size: 15px;
}

.head-actions {
  display: flex;
  gap: 4px;
}

.value-input {
  width: 200px;
}

.input-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  padding-top: 18px;
}

.total-line {
  display: flex;
  align-items: baseline;
  gap: 12px;
  color: var(--text-sub);
  font-size: 13px;
}

.total-line strong {
  font-size: 22px;
  color: var(--text-main);
}

.result-summary {
  margin-bottom: 16px;
}

.result-table {
  margin-bottom: 10px;
}

.result-tip {
  margin: 0;
  font-size: 12px;
  color: var(--text-sub);
}

.placeholder-card {
  padding: 28px;
}

.buy {
  color: #d9483b;
}

.sell {
  color: #17906b;
}

.card-hint {
  font-size: 12px;
  color: var(--text-sub);
}

@media (max-width: 860px) {
  .page-head {
    flex-direction: column;
  }

  .value-input {
    width: 160px;
  }
}
</style>
