<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">入驻审核</div>
        <div class="page-head-desc">消费者提交入驻申请后，在这里审核。通过会自动创建摊位并把账号升级为摊主。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <div class="filter-bar">
      <button class="swiss-btn" :class="{ primary: statusFilter === 0 }" type="button" @click="setStatus(0)">待审核</button>
      <button class="swiss-btn" :class="{ primary: statusFilter === 1 }" type="button" @click="setStatus(1)">已通过</button>
      <button class="swiss-btn" :class="{ primary: statusFilter === 2 }" type="button" @click="setStatus(2)">已驳回</button>
      <button class="swiss-btn" :class="{ primary: statusFilter === null }" type="button" @click="setStatus(null)">全部</button>
      <div class="spacer"></div>
      <span class="console-note">共 {{ total }} 条</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>申请摊位</th><th>申请人</th><th>联系方式</th><th>分类</th><th>材料</th><th>状态</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="audit in audits" :key="audit.id">
            <td>
              <div class="row-title">{{ audit.stallName }}</div>
              <div class="row-sub">{{ shortTime(audit.createTime) }}</div>
            </td>
            <td class="mono">{{ audit.applyUserId }}</td>
            <td class="mono">{{ audit.contactPhone || '—' }}</td>
            <td>{{ audit.category || '—' }}</td>
            <td style="max-width: 260px"><div class="ellipsis">{{ audit.material || '—' }}</div></td>
            <td>
              <span class="order-status" :class="audit.status === 1 ? 'status-1' : audit.status === 2 ? 'status-8' : 'status-0'">
                {{ ['待审核', '已通过', '已驳回'][audit.status] }}
              </span>
            </td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <template v-if="audit.status === 0">
                  <button class="swiss-btn primary" type="button" @click="approve(audit)">通过</button>
                  <button class="swiss-btn danger" type="button" @click="reject(audit)">驳回</button>
                </template>
                <span v-else class="console-note">{{ audit.remark || '—' }}</span>
              </div>
            </td>
          </tr>
          <tr v-if="!audits.length"><td colspan="7" class="muted">暂无审核单。消费者可以在“入驻申请”里提交。</td></tr>
        </tbody>
      </table>
    </div>

    <el-dialog v-model="approveVisible" title="通过入驻申请" width="440px">
      <el-form label-position="top">
        <el-form-item label="摊位编号（可选，不填自动生成）">
          <el-input v-model="approveForm.code" placeholder="例如 B05" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="approveForm.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="approveVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="confirmApprove">确认通过</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../../api'
import { shortTime } from '../../api/http'

const audits = ref([])
const total = ref(0)
const statusFilter = ref(0)
const approveVisible = ref(false)
const current = ref(null)
const approveForm = reactive({ code: '', remark: '' })

async function load() {
  const res = await adminApi.audits({ page: 1, size: 100, status: statusFilter.value ?? undefined })
  audits.value = res.data?.list || []
  total.value = res.data?.total || 0
}

function setStatus(value) {
  statusFilter.value = value
  load()
}

function approve(audit) {
  current.value = audit
  approveForm.code = ''
  approveForm.remark = '资料齐全，审核通过'
  approveVisible.value = true
}

async function confirmApprove() {
  await adminApi.approveAudit(current.value.id, { ...approveForm })
  ElMessage.success('已通过，摊位已自动创建')
  approveVisible.value = false
  await load()
}

async function reject(audit) {
  const { value } = await ElMessageBox.prompt('驳回原因', '驳回入驻申请', {
    inputPlaceholder: '例如：证照不清晰，请重新提交',
    confirmButtonText: '确认驳回',
    cancelButtonText: '取消'
  })
  if (!value) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  await adminApi.rejectAudit(audit.id, { remark: value })
  ElMessage.success('已驳回')
  await load()
}

onMounted(load)
</script>