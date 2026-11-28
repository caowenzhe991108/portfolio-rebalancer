<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPositions, savePositions } from '../api/portfolio'

interface Row {
  stockCode: string
  weight?: number
  note: string
}

const rows = ref<Row[]>([])
const loading = ref(false)
const saving = ref(false)

const totalWeight = computed(() =>
  Math.round(rows.value.reduce((sum, row) => sum + Number(row.weight || 0), 0) * 100) / 100,
)
const sumOk = computed(() => Math.abs(totalWeight.value - 100) < 0.001)

function addRow() {
  if (rows.value.length >= 100) {
    ElMessage.warning('最多配置 100 只股票')
    return
  }
  rows.value.push({ stockCode: '', weight: undefined, note: '' })
}

function removeRow(index: number) {
  rows.value.splice(index, 1)
}

function fillEqual() {
  const count = rows.value.length
  if (count === 0) {
    ElMessage.warning('请先添加股票')
    return
  }
  if (count > 100) {
    ElMessage.warning('股票数量过多，无法等权分配')
    return
  }
  const base = Math.floor((100 / count) * 100) / 100
  let used = 0
  rows.value.forEach((row, index) => {
    const weight = index === count - 1
      ? Math.round((100 - used) * 100) / 100
      : base
    row.weight = weight
    used = Math.round((used + weight) * 100) / 100
  })
}

function validate(): string | null {
  if (rows.value.length === 0) {
    return '请至少配置一只目标股票'
  }
  const seen = new Set<string>()
  for (const [index, row] of rows.value.entries()) {
    const code = row.stockCode.trim()
    if (!code) {
      return `第 ${index + 1} 行的股票代号不能为空`
    }
    if (!/^[A-Za-z0-9._-]+$/.test(code)) {
      return `股票代号 ${code} 格式不正确，只能包含字母、数字、点、下划线或短横线`
    }
    const key = code.toUpperCase()
    if (seen.has(key)) {
      return `股票代号重复：${key}`
    }
    seen.add(key)
    if (row.weight === undefined || Number.isNaN(Number(row.weight))) {
      return `请填写 ${key} 的目标仓位`
    }
    const weight = Number(row.weight)
    if (weight <= 0 || weight > 100) {
      return `${key} 的目标仓位需在 0 到 100 之间`
    }
  }
  if (!sumOk.value) {
    return `目标仓位合计必须为 100%，当前为 ${totalWeight.value}%`
  }
  return null
}

async function save() {
  const error = validate()
  if (error) {
    ElMessage.error(error)
    return
  }
  saving.value = true
  try {
    const saved = await savePositions(
      rows.value.map((row) => ({
        stockCode: row.stockCode.trim(),
        weight: Number(row.weight ?? 0),
        note: row.note,
      })),
    )
    rows.value = saved.map((position) => ({
      stockCode: position.stockCode,
      weight: position.weight,
      note: position.note ?? '',
    }))
    ElMessage.success('目标持仓已保存')
  } finally {
    saving.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const positions = await fetchPositions()
    rows.value = positions.map((position) => ({
      stockCode: position.stockCode,
      weight: position.weight,
      note: position.note ?? '',
    }))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h2 class="page-title">目标持仓</h2>
      <p class="page-desc">
        设定每只股票的目标仓位占比，合计必须正好 100%。再平衡计算会按这里的比例分配目标市值。
      </p>
    </div>
    <div class="head-actions">
      <el-button text @click="fillEqual">按等权重填充</el-button>
      <el-button @click="addRow">添加股票</el-button>
    </div>
  </div>

  <div class="panel table-card" v-loading="loading">
    <el-table :data="rows" size="default" row-key="stockCode">
      <el-table-column type="index" label="#" width="56" />
      <el-table-column label="股票代号" min-width="170">
        <template #default="{ row }">
          <el-input
            v-model="row.stockCode"
            maxlength="20"
            placeholder="如 600519"
            class="code-input"
          />
        </template>
      </el-table-column>
      <el-table-column label="仓位占比（%）" min-width="170">
        <template #default="{ row }">
          <el-input-number
            v-model="row.weight"
            :min="0.01"
            :max="100"
            :precision="2"
            :step="1"
            controls-position="right"
            class="weight-input"
          />
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="240">
        <template #default="{ row }">
          <el-input v-model="row.note" maxlength="500" placeholder="选填，如行业、策略说明" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center">
        <template #default="{ $index }">
          <el-button text type="danger" @click="removeRow($index)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="还没有目标持仓，先添加一只股票" :image-size="80" />
      </template>
    </el-table>

    <div class="table-footer">
      <div class="sum-line">
        <span>仓位合计</span>
        <strong :class="sumOk ? 'ok' : 'warn'">{{ totalWeight.toFixed(2) }}%</strong>
        <el-tag v-if="sumOk" type="success" size="small" effect="plain">合计正确</el-tag>
        <el-tag v-else type="danger" size="small" effect="plain">需调整为 100%</el-tag>
      </div>
      <div class="footer-actions">
        <el-button :disabled="saving" @click="load">重置</el-button>
        <el-button type="primary" :loading="saving" :disabled="!sumOk" @click="save">
          保存目标持仓
        </el-button>
      </div>
    </div>
  </div>

  <div class="panel tip-card">
    <h4>调整提示</h4>
    <ul>
      <li>股票代号保存时会自动转成大写并去除首尾空格，同一只股票不能重复。</li>
      <li>目标仓位可以随时调整；调整不会影响已经保存的历史计算记录。</li>
      <li>保存后，再平衡页面会立即按新的目标比例计算。</li>
    </ul>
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

.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: 4px;
}

.table-card {
  padding: 10px 14px 16px;
  margin-bottom: 16px;
}

.code-input {
  max-width: 150px;
}

.weight-input {
  width: 150px;
}

.table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 16px 10px 4px;
}

.sum-line {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--text-sub);
}

.sum-line strong {
  font-size: 18px;
}

.sum-line .ok {
  color: #17906b;
}

.sum-line .warn {
  color: #d9483b;
}

.footer-actions {
  display: flex;
  gap: 8px;
}

.tip-card {
  padding: 18px 22px;
}

.tip-card h4 {
  margin: 0 0 8px;
  font-size: 14px;
}

.tip-card ul {
  margin: 0;
  padding-left: 18px;
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.9;
}

@media (max-width: 720px) {
  .page-head {
    flex-direction: column;
  }

  .head-actions {
    padding-top: 0;
  }
}
</style>
