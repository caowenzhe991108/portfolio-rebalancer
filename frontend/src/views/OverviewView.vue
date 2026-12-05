<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  fetchPositions,
  fetchRecords,
  fetchSettings,
  type AccountSetting,
  type RebalanceRecord,
  type TargetPosition,
} from '../api/portfolio'
import { fetchHealth, type HealthInfo } from '../api/health'
import { actionLabel, actionTagType, datetime, money, percent, signedMoney } from '../utils/format'

const router = useRouter()

const loading = ref(false)
const positions = ref<TargetPosition[]>([])
const settings = ref<AccountSetting | null>(null)
const records = ref<RebalanceRecord[]>([])
const health = ref<HealthInfo | null>(null)

const latest = computed<RebalanceRecord | null>(() => records.value[0] ?? null)
const totalWeight = computed(() =>
  positions.value.reduce((sum, item) => sum + Number(item.weight || 0), 0),
)
const healthy = computed(() => health.value?.status === 'UP' && health.value?.database === 'UP')

const stats = computed(() => [
  {
    label: '最近一次计算总市值',
    value: latest.value ? money(latest.value.totalMarketValue) : '-',
    hint: latest.value ? datetime(latest.value.createdAt) : '还没有计算记录',
  },
  {
    label: '目标持仓',
    value: `${positions.value.length} 只`,
    hint: `目标占比合计 ${percent(totalWeight.value)}`,
  },
  {
    label: '本月交易总额',
    value: settings.value ? money(settings.value.monthlyTradeTotal) : '-',
    hint: '系统全局设置，可随时手动更新',
  },
  {
    label: '提醒阈值',
    value: settings.value ? money(settings.value.reminderThreshold) : '-',
    hint: settings.value?.warningActive ? '高于阈值，计算前会弹窗提醒' : '未超阈值，不会触发提醒',
  },
])

async function load() {
  loading.value = true
  try {
    const [p, s, r] = await Promise.allSettled([
      fetchPositions(),
      fetchSettings(),
      fetchRecords(),
      fetchHealth().then((value) => {
        health.value = value
      }),
    ])
    if (p.status === 'fulfilled') positions.value = p.value
    if (s.status === 'fulfilled') settings.value = s.value
    if (r.status === 'fulfilled') records.value = r.value
  } catch {
    ElMessage.error('加载数据失败，请确认后端容器已启动')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="hero panel">
    <div class="hero-text">
      <el-tag size="small" effect="plain" round>再平衡 · 目标仓位驱动</el-tag>
      <h2>让每一笔持仓回到目标比例</h2>
      <p>
        先维护各股票的目标仓位，再输入当前市值。系统会按总账户市值算出每只股票该买多少、卖多少，
        并把每次计算的目标、调前市值、调仓金额完整留痕。
      </p>
      <div class="hero-actions">
        <el-button type="primary" @click="router.push('/rebalance')">开始计算再平衡</el-button>
        <el-button @click="router.push('/targets')">维护目标持仓</el-button>
      </div>
    </div>
    <div class="hero-badge">
      <span class="hero-badge-num">{{ percent(totalWeight, 0) }}</span>
      <span class="hero-badge-label">目标仓位合计</span>
    </div>
  </section>

  <el-row :gutter="16" class="stat-grid">
    <el-col v-for="item in stats" :key="item.label" :xs="24" :sm="12" :lg="6">
      <div class="panel stat-card">
        <span class="stat-label">{{ item.label }}</span>
        <strong class="stat-value">{{ item.value }}</strong>
        <span class="stat-hint">{{ item.hint }}</span>
      </div>
    </el-col>
  </el-row>

  <div class="dashboard-grid">
    <div class="panel target-card">
      <div class="card-head">
        <h3>目标仓位</h3>
        <el-button text type="primary" @click="router.push('/targets')">编辑</el-button>
      </div>

      <el-empty v-if="!loading && positions.length === 0" description="还没有配置目标持仓" :image-size="72">
        <el-button type="primary" @click="router.push('/targets')">去配置</el-button>
      </el-empty>

      <ul v-else class="allocation-list">
        <li v-for="item in positions" :key="item.stockCode">
          <div class="allocation-head">
            <div class="allocation-name">
              <strong>{{ item.stockCode }}</strong>
              <span>{{ item.note || '—' }}</span>
            </div>
            <b>{{ percent(item.weight) }}</b>
          </div>
          <el-progress :percentage="Number(item.weight)" :show-text="false" :stroke-width="8" />
        </li>
      </ul>
    </div>

    <div class="panel latest-card">
      <div class="card-head">
        <h3>最近一次计算</h3>
        <el-button text type="primary" :disabled="!latest" @click="router.push('/records')">
          全部记录
        </el-button>
      </div>

      <el-empty v-if="!latest" description="暂无计算记录" :image-size="72">
        <el-button type="primary" @click="router.push('/rebalance')">去计算</el-button>
      </el-empty>

      <template v-else>
        <div class="latest-meta">
          <span>{{ datetime(latest.createdAt) }}</span>
          <el-tag v-if="latest.confirmed" type="warning" size="small">额度提醒后确认</el-tag>
          <el-tag v-else type="success" size="small">直接计算</el-tag>
        </div>
        <el-table :data="latest.items" size="small" class="latest-table">
          <el-table-column prop="stockCode" label="股票" width="88" />
          <el-table-column label="调前市值" min-width="112">
            <template #default="{ row }">{{ money(row.beforeMarketValue) }}</template>
          </el-table-column>
          <el-table-column label="调仓金额" min-width="112">
            <template #default="{ row }">
              <span :class="row.adjustAmount > 0 ? 'buy' : row.adjustAmount < 0 ? 'sell' : ''">
                {{ signedMoney(row.adjustAmount) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="76">
            <template #default="{ row }">
              <el-tag size="small" :type="actionTagType[row.action]">
                {{ actionLabel[row.action] }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div class="latest-summary">
          买入合计 <b class="buy">{{ money(latest.totalBuyAmount) }}</b>
          <span class="dot">·</span>
          卖出合计 <b class="sell">{{ money(latest.totalSellAmount) }}</b>
        </div>
      </template>
    </div>
  </div>

  <div class="panel health-bar">
    <span class="health-dot" :class="healthy ? 'up' : 'down'" />
    <span>{{ healthy ? '服务运行正常，数据库已连接' : '服务状态未知，请检查 Docker 容器' }}</span>
    <span class="health-app">{{ health?.app || 'portfolio-rebalancer' }}</span>
  </div>
</template>

<style scoped>
.hero {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 32px;
  padding: 32px 36px;
  margin-bottom: 18px;
  background:
    linear-gradient(135deg, rgba(47, 111, 237, 0.08), rgba(47, 111, 237, 0.01)),
    #fff;
}

.hero-text h2 {
  margin: 14px 0 10px;
  font-size: 26px;
  letter-spacing: 0.4px;
}

.hero-text p {
  margin: 0 0 20px;
  max-width: 640px;
  color: var(--text-sub);
  font-size: 14px;
  line-height: 1.75;
}

.hero-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.hero-badge {
  flex: none;
  width: 128px;
  height: 128px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #fff;
  text-align: center;
  background: linear-gradient(140deg, #4f8bff, var(--brand-dark));
  box-shadow: 0 14px 34px rgba(47, 111, 237, 0.28);
}

.hero-badge-num {
  font-size: 30px;
  font-weight: 700;
  line-height: 1.1;
}

.hero-badge-label {
  margin-top: 6px;
  font-size: 12px;
  letter-spacing: 1px;
}

.stat-grid {
  margin-bottom: 2px;
}

.stat-card {
  padding: 18px 20px;
  margin-bottom: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  height: calc(100% - 16px);
}

.stat-label {
  font-size: 12px;
  color: var(--text-sub);
}

.stat-value {
  font-size: 22px;
  letter-spacing: 0.3px;
}

.stat-hint {
  font-size: 12px;
  color: var(--text-sub);
}

.dashboard-grid {
  display: grid;
  grid-template-columns: 1fr 1.35fr;
  gap: 16px;
  margin-bottom: 18px;
}

.target-card,
.latest-card {
  padding: 20px 22px;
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

.allocation-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.allocation-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 6px;
}

.allocation-name {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}

.allocation-name strong {
  font-size: 14px;
}

.allocation-name span {
  font-size: 12px;
  color: var(--text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.allocation-head b {
  font-size: 13px;
  color: var(--brand);
}

.latest-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 10px;
}

.latest-table {
  margin-bottom: 10px;
}

.latest-summary {
  font-size: 13px;
  color: var(--text-sub);
}

.latest-summary b {
  color: var(--text-main);
}

.dot {
  margin: 0 8px;
  color: var(--border);
}

.buy {
  color: #d9483b;
}

.sell {
  color: #17906b;
}

.health-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 18px;
  font-size: 12px;
  color: var(--text-sub);
}

.health-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #d1d5db;
}

.health-dot.up {
  background: #22c55e;
  box-shadow: 0 0 0 4px rgba(34, 197, 94, 0.15);
}

.health-dot.down {
  background: #ef4444;
  box-shadow: 0 0 0 4px rgba(239, 68, 68, 0.15);
}

.health-app {
  margin-left: auto;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
}

@media (max-width: 960px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 860px) {
  .hero {
    flex-direction: column;
    align-items: flex-start;
    padding: 24px 22px;
  }

  .hero-badge {
    display: none;
  }
}
</style>
