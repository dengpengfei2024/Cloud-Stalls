<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">信用治理</div>
        <div class="page-head-desc">信用规则可配置，人工调分必须留痕；摊位分数由摊位服务做 0–120 上下限约束。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
        <button class="swiss-btn primary" type="button" @click="adjustVisible = true">人工调分</button>
      </div>
    </div>

    <div class="grid-2" style="align-items: start">
      <section class="panel">
        <div class="panel-title">信用规则</div>
        <div class="table-wrap" style="border: 0">
          <table class="data-table">
            <thead><tr><th>规则</th><th>事件</th><th>分值</th><th>状态</th><th class="right">操作</th></tr></thead>
            <tbody>
              <tr v-for="rule in rules" :key="rule.id">
                <td>
                  <div class="row-title">{{ rule.name }}</div>
                  <div class="row-sub mono">{{ rule.code }}</div>
                </td>
                <td class="mono">{{ rule.eventType }}</td>
                <td class="mono" :style="{ color: rule.scoreDelta >= 0 ? '#2f6b4f' : '#a83232' }">
                  {{ rule.scoreDelta > 0 ? '+' : '' }}{{ rule.scoreDelta }}
                </td>
                <td>
                  <span class="order-status" :class="rule.enabled === 1 ? 'status-1' : 'status-6'">
                    {{ rule.enabled === 1 ? '启用' : '停用' }}
                  </span>
                </td>
                <td>
                  <div class="row-actions" style="justify-content: flex-end">
                    <button class="swiss-btn" type="button" @click="editRule(rule)">编辑</button>
                    <button class="swiss-btn" type="button" @click="toggleRule(rule)">{{ rule.enabled === 1 ? '停用' : '启用' }}</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>信用流水</span>
          <span class="tiny muted">最近 100 条</span>
        </div>
        <div class="table-wrap" style="border: 0">
          <table class="data-table">
            <thead><tr><th>摊位</th><th>规则</th><th>变动</th><th>变动后</th><th>时间</th></tr></thead>
            <tbody>
              <tr v-for="record in records" :key="record.id">
                <td class="mono">{{ record.stallId }}</td>
                <td>
                  <div>{{ record.ruleCode }}</div>
                  <div class="row-sub">{{ record.remark }}</div>
                </td>
                <td class="mono" :style="{ color: record.scoreDelta >= 0 ? '#2f6b4f' : '#a83232' }">
                  {{ record.scoreDelta > 0 ? '+' : '' }}{{ record.scoreDelta }}
                </td>
                <td class="mono">{{ record.scoreAfter }}</td>
                <td class="muted">{{ shortTime(record.createTime) }}</td>
              </tr>
              <tr v-if="!records.length"><td colspan="5" class="muted">暂无流水。</td></tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>

    <el-dialog v-model="ruleVisible" title="编辑信用规则" width="420px">
      <el-form label-position="top">
        <el-form-item label="规则名称"><el-input :model-value="ruleForm.name" disabled /></el-form-item>
        <el-form-item label="分值变动">
          <el-input-number v-model="ruleForm.scoreDelta" :min="-100" :max="100" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="ruleForm.remark" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="ruleVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="saveRule">保存</button>
      </template>
    </el-dialog>

    <el-dialog v-model="adjustVisible" title="人工调分" width="420px">
      <el-form label-position="top">
        <el-form-item label="摊位 ID"><el-input-number v-model="adjustForm.stallId" :min="1" style="width: 100%" /></el-form-item>
        <el-form-item label="分值变动"><el-input-number v-model="adjustForm.delta" :min="-120" :max="120" style="width: 100%" /></el-form-item>
        <el-form-item label="原因"><el-input v-model="adjustForm.remark" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="adjustVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="saveAdjust">提交</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api'
import { shortTime } from '../../api/http'

const rules = ref([])
const records = ref([])
const ruleVisible = ref(false)
const adjustVisible = ref(false)
const ruleForm = reactive({ id: null, name: '', scoreDelta: 0, remark: '' })
const adjustForm = reactive({ stallId: 1, delta: 0, remark: '' })

async function load() {
  const [ruleRes, recordRes] = await Promise.allSettled([
    adminApi.creditRules(),
    adminApi.creditRecords({ page: 1, size: 100 })
  ])
  if (ruleRes.status === 'fulfilled') rules.value = ruleRes.value.data || []
  if (recordRes.status === 'fulfilled') records.value = recordRes.value.data?.list || []
}

function editRule(rule) {
  Object.assign(ruleForm, { ...rule })
  ruleVisible.value = true
}

async function saveRule() {
  await adminApi.updateCreditRule(ruleForm.id, {
    scoreDelta: ruleForm.scoreDelta,
    remark: ruleForm.remark
  })
  ElMessage.success('规则已更新')
  ruleVisible.value = false
  await load()
}

async function toggleRule(rule) {
  await adminApi.updateCreditRule(rule.id, { enabled: rule.enabled === 1 ? 0 : 1 })
  ElMessage.success('规则状态已更新')
  await load()
}

async function saveAdjust() {
  if (!adjustForm.remark.trim()) {
    ElMessage.warning('请填写调分原因')
    return
  }
  await adminApi.creditAdjust({ ...adjustForm })
  ElMessage.success('调分成功')
  adjustVisible.value = false
  await load()
}

onMounted(load)
</script>