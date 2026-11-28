<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteRecord, fetchRecords, type RebalanceRecord } from '../api/portfolio'
import {
  actionLabel,
  actionTagType,
  datetime,
  money,
  percent,
  signedMoney,
} from '../utils/format'

const router = useRouter()

const records = ref<RebalanceRecord[]>([])
const loading = ref(false)
const deletingId = ref<number | null>(null)

const totalAdjust = computed(() => records.value[0]?.totalBuyAmount ?? 0)

async function load() {
  loading.value = true
  try {
    records.value = await fetchRecords()
  } finally {
    loading.value = false
  }
}

async function remove(record: RebalanceRecord) {
  try {
    await ElMessageBox.confirm(
      `确定删除 ${datetime(record.createdAt)} 的这条记录吗？删除后不可恢复。`,
      '删除记录',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }
  deletingId.value = record.id
  try {
    await deleteRecord(record.id)
    ElMessage.success('记录已删除')
    await load()
  } finally {
    deletingId.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h2 class="page-title">历史记录</h2>
      <p class="page-desc">
        每次成功计算都会保存一条记录，包含当时的调前市值、调前仓位与调仓金额。最多展示最近 50 条。
      </p>
    </div>
    <el-button type="primary" @click="router.push('/rebalance')">再算一次</el-button>
  </div>

  <div class="records-meta">
    <span>共 {{ records.length }} 条记录</span>
    <span v-if="records.length">最近一次买入合计 {{ money(totalAdjust) }}</span>
  </div>

  <div class="panel table-card" v-loading="loading">
    <el-table :data="records" row-key="id" size="default">
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="expand-box">
            <el-table :data="row.items" size="small">
              <el-table-column prop="stockCode" label="股票代号" width="100" />
              <el-table-column label="目标仓位" width="96">
                <template #default="{ row: item }">{{ percent(item.targetWeight) }}</template>
              </el-table-column>
              <el-table-column label="调前市值" min-width="110">
                <template #default="{ row: item }">{{ money(item.beforeMarketValue) }}</template>
              </el-table-column>
              <el-table-column label="调前仓位" min-width="96">
                <template #default="{ row: item }">{{ percent(item.beforeWeight) }}</template>
              </el-table-column>
              <el-table-column label="调仓金额" min-width="116">
                <template #default="{ row: item }">
                  <span :class="item.adjustAmount > 0 ? 'buy' : item.adjustAmount < 0 ? 'sell' : ''">
                    {{ signedMoney(item.adjustAmount) }}
                  </span>
                </template>
              </el-table-column>
              <el-table-column label="调后市值" min-width="110">
                <template #default="{ row: item }">{{ money(item.targetMarketValue) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="78">
                <template #default="{ row: item }">
                  <el-tag size="small" :type="actionTagType[item.action]">
                    {{ actionLabel[item.action] }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="备注" min-width="140" show-overflow-tooltip>
                <template #default="{ row: item }">{{ item.note || '—' }}</template>
              </el-table-column>
            </el-table>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="计算时间" min-width="168">
        <template #default="{ row }">{{ datetime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="总账户市值" min-width="126">
        <template #default="{ row }">{{ money(row.totalMarketValue) }}</template>
      </el-table-column>
      <el-table-column label="买入合计" min-width="116">
        <template #default="{ row }"><span class="buy">{{ money(row.totalBuyAmount) }}</span></template>
      </el-table-column>
      <el-table-column label="卖出合计" min-width="116">
        <template #default="{ row }"><span class="sell">{{ money(row.totalSellAmount) }}</span></template>
      </el-table-column>
      <el-table-column label="额度状态" width="130">
        <template #default="{ row }">
          <el-tag v-if="row.confirmed" type="warning" size="small">提醒后确认</el-tag>
          <el-tag v-else type="success" size="small">直接计算</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="明细" width="70" align="center">
        <template #default="{ row }">
          <span class="item-count">{{ row.items.length }} 只</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="80" align="center">
        <template #default="{ row }">
          <el-button
            text
            type="danger"
            :loading="deletingId === row.id"
            @click="remove(row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="还没有计算记录" :image-size="90">
          <el-button type="primary" @click="router.push('/rebalance')">去计算</el-button>
        </el-empty>
      </template>
    </el-table>
  </div>
</template>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 4px;
}

.records-meta {
  display: flex;
  gap: 18px;
  margin: 12px 2px 14px;
  font-size: 12px;
  color: var(--text-sub);
}

.table-card {
  padding: 8px 14px 14px;
}

.expand-box {
  padding: 6px 12px 12px 40px;
  background: #fafbfe;
}

.buy {
  color: #d9483b;
}

.sell {
  color: #17906b;
}

.item-count {
  font-size: 12px;
  color: var(--text-sub);
}

@media (max-width: 720px) {
  .page-head {
    flex-direction: column;
  }
}
</style>
