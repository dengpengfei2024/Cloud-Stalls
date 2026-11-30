<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">时段产能</div>
        <div class="page-head-desc">按日期放量，每个时段有独立产能与库存。产能调整会同步 Redis 余量。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
        <button class="swiss-btn primary" type="button" @click="openCreate">＋ 新增时段</button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="console-note">只展示今天及未来时段</span>
      <div class="spacer"></div>
      <span class="console-note">{{ slots.length }} 个时段</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>日期</th><th>时段</th><th>产能</th><th>已售</th><th>余量</th><th>状态</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="slot in slots" :key="slot.id">
            <td class="mono">{{ slot.slotDate }}</td>
            <td class="mono">{{ String(slot.startTime).slice(0, 5) }} – {{ String(slot.endTime).slice(0, 5) }}</td>
            <td class="mono">{{ slot.capacity }}</td>
            <td class="mono">{{ slot.sold }}</td>
            <td class="mono" :style="{ color: slot.remain <= 3 ? '#a83232' : '#2f6b4f' }">{{ slot.remain }}</td>
            <td>
              <span class="order-status" :class="slot.status === 1 ? 'status-1' : 'status-6'">
                {{ slot.status === 1 ? '开放' : '关闭' }}
              </span>
            </td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <button class="swiss-btn" type="button" @click="openEdit(slot)">调整产能</button>
                <button class="swiss-btn" type="button" @click="toggle(slot)">{{ slot.status === 1 ? '关闭' : '开放' }}</button>
              </div>
            </td>
          </tr>
          <tr v-if="!slots.length"><td colspan="7" class="muted">还没有时段，新增一个今晚的取餐时段。</td></tr>
        </tbody>
      </table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '调整时段' : '新增时段'" width="480px">
      <el-form label-position="top">
        <template v-if="!editing">
          <div class="grid-2">
            <el-form-item label="日期">
              <el-date-picker v-model="form.slotDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
            <el-form-item label="产能（单）">
              <el-input-number v-model="form.capacity" :min="1" :step="5" style="width: 100%" />
            </el-form-item>
            <el-form-item label="开始时间">
              <el-time-picker v-model="form.startTime" format="HH:mm:ss" value-format="HH:mm:ss" style="width: 100%" />
            </el-form-item>
            <el-form-item label="结束时间">
              <el-time-picker v-model="form.endTime" format="HH:mm:ss" value-format="HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </div>
        </template>
        <template v-else>
          <div class="console-note" style="margin-bottom: 12px">{{ form.slotDate }} · {{ form.startTime }} – {{ form.endTime }} · 已售 {{ form.sold }}</div>
          <el-form-item label="产能（单）">
            <el-input-number v-model="form.capacity" :min="Math.max(1, form.sold || 0)" :step="5" style="width: 100%" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="dialogVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" :disabled="saving" @click="save">保存</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { merchantApi } from '../../api'

const slots = ref([])
const dialogVisible = ref(false)
const editing = ref(false)
const saving = ref(false)
const form = reactive({
  id: null,
  slotDate: '',
  startTime: '17:00:00',
  endTime: '19:00:00',
  capacity: 30,
  sold: 0
})

function tomorrow() {
  const d = new Date()
  d.setDate(d.getDate() + 1)
  return d.toISOString().slice(0, 10)
}

async function load() {
  const res = await merchantApi.slots()
  slots.value = res.data || []
}

function openCreate() {
  editing.value = false
  Object.assign(form, {
    id: null,
    slotDate: tomorrow(),
    startTime: '17:00:00',
    endTime: '19:00:00',
    capacity: 30,
    sold: 0
  })
  dialogVisible.value = true
}

function openEdit(slot) {
  editing.value = true
  Object.assign(form, {
    id: slot.id,
    slotDate: slot.slotDate,
    startTime: slot.startTime,
    endTime: slot.endTime,
    capacity: slot.capacity,
    sold: slot.sold
  })
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  try {
    if (editing.value) {
      await merchantApi.updateSlot(form.id, { capacity: form.capacity })
    } else {
      await merchantApi.createSlot({
        slotDate: form.slotDate,
        startTime: form.startTime,
        endTime: form.endTime,
        capacity: form.capacity
      })
    }
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(slot) {
  await merchantApi.updateSlot(slot.id, { status: slot.status === 1 ? 0 : 1 })
  ElMessage.success('已更新')
  await load()
}

onMounted(load)
</script>