<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchSettings, saveSettings, type AccountSetting } from '../api/portfolio'
import { datetime, money } from '../utils/format'

const loading = ref(false)
const saving = ref(false)
const settings = ref<AccountSetting | null>(null)
const form = reactive({
  monthlyTradeTotal: 0,
  reminderThreshold: 0,
})

function apply(setting: AccountSetting) {
  settings.value = setting
  form.monthlyTradeTotal = Number(setting.monthlyTradeTotal)
  form.reminderThreshold = Number(setting.reminderThreshold)
}

async function load() {
  loading.value = true
  try {
    apply(await fetchSettings())
  } finally {
    loading.value = false
  }
}

async function save() {
  if (form.monthlyTradeTotal < 0 || form.reminderThreshold < 0) {
    ElMessage.error('金额不能为负数')
    return
  }
  saving.value = true
  try {
    const updated = await saveSettings({
      monthlyTradeTotal: Number(form.monthlyTradeTotal),
      reminderThreshold: Number(form.reminderThreshold),
    })
    apply(updated)
    ElMessage.success(
      updated.warningActive
        ? '已保存。当前额度低于提醒阈值，下次计算会先弹窗确认。'
        : '已保存。当前额度不低于提醒阈值，计算时不会弹窗。',
    )
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h2 class="page-title">设置</h2>
      <p class="page-desc">
        月度交易总额与提醒阈值是系统全局配置，更新一次后长期有效，不需要每月重新填写。
      </p>
    </div>
  </div>

  <el-alert
    v-if="settings?.warningActive"
    type="warning"
    show-icon
    :closable="false"
    class="status-alert"
    title="当前处于提醒状态"
  >
    本月交易总额 {{ money(settings.monthlyTradeTotal) }} 低于提醒阈值
    {{ money(settings.reminderThreshold) }}，计算再平衡前会提醒避免超额扣费。
  </el-alert>
  <el-alert
    v-else-if="settings"
    type="success"
    show-icon
    :closable="false"
    class="status-alert"
    title="当前无需提醒"
  >
    本月交易总额 {{ money(settings.monthlyTradeTotal) }} 不低于提醒阈值
    {{ money(settings.reminderThreshold) }}，计算再平衡时不会弹窗。
  </el-alert>

  <div class="settings-grid">
    <div class="panel form-card" v-loading="loading">
      <h3>额度配置</h3>
      <el-form label-position="top" @submit.prevent>
        <el-form-item label="月度交易总额（元）">
          <el-input-number
            v-model="form.monthlyTradeTotal"
            :min="0"
            :max="99999999999999"
            :precision="2"
            :step="100"
            controls-position="right"
            class="money-input"
          />
          <span class="field-hint">手动填写本月已经产生的交易总额，系统不会自动累加。</span>
        </el-form-item>
        <el-form-item label="提醒阈值（元）">
          <el-input-number
            v-model="form.reminderThreshold"
            :min="0"
            :max="99999999999999"
            :precision="2"
            :step="100"
            controls-position="right"
            class="money-input"
          />
          <span class="field-hint">当本月交易总额低于该值时，计算前弹出额度提醒。</span>
        </el-form-item>
      </el-form>

      <div class="form-footer">
        <span v-if="settings?.updatedAt" class="updated">
          最近更新：{{ datetime(settings.updatedAt) }}
        </span>
        <el-button type="primary" :loading="saving" @click="save">保存设置</el-button>
      </div>
    </div>

    <div class="panel rule-card">
      <h3>提醒规则</h3>
      <ol class="rule-list">
        <li>计算再平衡时，系统读取当前保存的月度交易总额与提醒阈值。</li>
        <li>
          若「月度交易总额 &lt; 提醒阈值」，先弹出
          <em>当前额度已达 xx，需避免超额扣费，是否继续计算？</em>
        </li>
        <li>选择「继续计算」才会执行计算并保存记录；选择取消则不产生任何记录。</li>
        <li>确认继续的计算记录会标记为「提醒后确认」，方便之后回看。</li>
      </ol>
      <div class="rule-note">
        提示：修改设置不会改写历史记录，历史记录保存的是计算当时的额度快照。
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-head {
  margin-bottom: 4px;
}

.status-alert {
  margin-bottom: 16px;
}

.settings-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 16px;
}

.form-card,
.rule-card {
  padding: 20px 24px;
}

.form-card h3,
.rule-card h3 {
  margin: 0 0 16px;
  font-size: 15px;
}

.money-input {
  width: 260px;
}

.field-hint {
  display: block;
  width: 100%;
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.6;
}

.form-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 8px;
}

.updated {
  font-size: 12px;
  color: var(--text-sub);
}

.rule-list {
  margin: 0;
  padding-left: 18px;
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.9;
}

.rule-list em {
  color: #b45309;
  font-style: normal;
}

.rule-note {
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #f5f7fb;
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.7;
}

@media (max-width: 900px) {
  .settings-grid {
    grid-template-columns: 1fr;
  }

  .money-input {
    width: 100%;
  }
}
</style>
