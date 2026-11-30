<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">市集与区域</div>
        <div class="page-head-desc">维护市集基础信息与区域划分。管理端按租户隔离，星港夜市属于当前运营方。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
        <button class="swiss-btn primary" type="button" @click="openCreate">＋ 新建市集</button>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>市集</th><th>营业时间</th><th>摊位</th><th>今日出摊</th><th>状态</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="market in markets" :key="market.id">
            <td>
              <div class="row-title">{{ market.name }}</div>
              <div class="row-sub">{{ market.address || '未填写地址' }}</div>
            </td>
            <td class="mono">{{ market.openTime?.slice(0, 5) || '—' }} – {{ market.closeTime?.slice(0, 5) || '—' }}</td>
            <td class="mono">{{ market.stallCount }}</td>
            <td class="mono">{{ market.openStallCount }}</td>
            <td>
              <span class="order-status" :class="market.status === 1 ? 'status-1' : 'status-6'">
                {{ market.status === 1 ? '营业中' : '已关闭' }}
              </span>
            </td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <button class="swiss-btn" type="button" @click="openZones(market)">区域</button>
                <button class="swiss-btn" type="button" @click="openEdit(market)">编辑</button>
              </div>
            </td>
          </tr>
          <tr v-if="!markets.length"><td colspan="6" class="muted">还没有市集，先创建一个。</td></tr>
        </tbody>
      </table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑市集' : '新建市集'" width="520px">
      <el-form label-position="top">
        <el-form-item label="市集名称"><el-input v-model="form.name" maxlength="64" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" maxlength="255" /></el-form-item>
        <div class="grid-2">
          <el-form-item label="开市时间">
            <el-time-picker v-model="form.openTime" format="HH:mm:ss" value-format="HH:mm:ss" style="width: 100%" />
          </el-form-item>
          <el-form-item label="闭市时间">
            <el-time-picker v-model="form.closeTime" format="HH:mm:ss" value-format="HH:mm:ss" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="封面 URL"><el-input v-model="form.cover" /></el-form-item>
        <el-form-item label="市集介绍"><el-input v-model="form.intro" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">营业</el-radio>
            <el-radio :value="0">关闭</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="dialogVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="save">保存</button>
      </template>
    </el-dialog>

    <el-drawer v-model="zoneVisible" :title="`${currentMarket?.name || ''} · 区域`" size="420px">
      <div class="row gap-8" style="margin-bottom: 14px">
        <input v-model="zoneName" class="swiss-input grow" placeholder="新区域名称" />
        <button class="swiss-btn primary" type="button" @click="createZone">添加</button>
      </div>
      <div v-for="zone in zones" :key="zone.id" class="row-between" style="padding: 12px 0; border-bottom: 1px solid #e7e1d6">
        <span>{{ zone.name }}</span>
        <span class="mono tiny muted">sort {{ zone.sort }}</span>
      </div>
      <div v-if="!zones.length" class="console-note">还没有区域。</div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api'

const markets = ref([])
const dialogVisible = ref(false)
const zoneVisible = ref(false)
const zones = ref([])
const currentMarket = ref(null)
const zoneName = ref('')
const form = reactive({
  id: null,
  name: '',
  address: '',
  openTime: '17:00:00',
  closeTime: '23:00:00',
  cover: '',
  intro: '',
  status: 1
})

async function load() {
  const res = await adminApi.markets({ page: 1, size: 100 })
  markets.value = res.data?.list || []
}

function reset() {
  Object.assign(form, {
    id: null,
    name: '',
    address: '',
    openTime: '17:00:00',
    closeTime: '23:00:00',
    cover: '',
    intro: '',
    status: 1
  })
}

function openCreate() {
  reset()
  dialogVisible.value = true
}

function openEdit(market) {
  reset()
  Object.assign(form, {
    ...market,
    openTime: market.openTime || '17:00:00',
    closeTime: market.closeTime || '23:00:00'
  })
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请填写市集名称')
    return
  }
  const payload = {
    name: form.name,
    address: form.address,
    openTime: form.openTime,
    closeTime: form.closeTime,
    cover: form.cover,
    intro: form.intro,
    status: form.status
  }
  if (form.id) await adminApi.updateMarket(form.id, payload)
  else await adminApi.createMarket(payload)
  ElMessage.success('已保存')
  dialogVisible.value = false
  await load()
}

async function openZones(market) {
  currentMarket.value = market
  zoneVisible.value = true
  const res = await adminApi.zones(market.id)
  zones.value = res.data || []
}

async function createZone() {
  if (!zoneName.value.trim()) {
    ElMessage.warning('请填写区域名称')
    return
  }
  await adminApi.createZone(currentMarket.value.id, { name: zoneName.value.trim(), sort: zones.value.length + 1 })
  zoneName.value = ''
  const res = await adminApi.zones(currentMarket.value.id)
  zones.value = res.data || []
  ElMessage.success('区域已添加')
}

onMounted(load)
</script>