<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">摊位管理</div>
        <div class="page-head-desc">查看摊位状态、信用分与套餐；可手动调整营业/停业状态。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <div class="filter-bar">
      <input v-model="keyword" class="swiss-input" placeholder="摊位名 / 编号" style="width: 220px" @keyup.enter="load" />
      <select v-model="statusFilter" class="swiss-input" style="width: 130px" @change="load">
        <option :value="null">全部状态</option>
        <option :value="1">营业</option>
        <option :value="2">停业</option>
        <option :value="3">关闭</option>
        <option :value="0">待审核</option>
      </select>
      <button class="swiss-btn" type="button" @click="load">查询</button>
      <div class="spacer"></div>
      <span class="console-note">共 {{ total }} 个摊位</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>摊位</th><th>市集 / 区域</th><th>摊主</th><th>信用</th><th>套餐</th><th>状态</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="stall in stalls" :key="stall.id">
            <td>
              <div class="row-title">{{ stall.name }}</div>
              <div class="row-sub mono">{{ stall.code }} · {{ stall.category || '未分类' }}</div>
            </td>
            <td>{{ stall.marketName || '—' }}<div class="row-sub">{{ stall.zoneName || '—' }}</div></td>
            <td class="mono">{{ stall.ownerUserId || '—' }}</td>
            <td><span class="order-status" :class="stall.creditScore >= 100 ? 'status-1' : 'status-0'">{{ stall.creditScore }}</span></td>
            <td>{{ stall.subscriptionType === 2 ? '经营版' : '展示版' }}<div class="row-sub">{{ stall.subscriptionExpire ? shortTime(stall.subscriptionExpire) : '—' }}</div></td>
            <td>
              <span class="order-status" :class="`status-${stall.status === 1 ? 1 : stall.status === 2 ? 0 : 6}`">
                {{ ['待审核', '营业', '停业', '关闭'][stall.status] || '未知' }}
              </span>
            </td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <button class="swiss-btn" type="button" @click="detail(stall)">详情</button>
                <button class="swiss-btn" type="button" @click="toggle(stall)">{{ stall.status === 1 ? '停业' : '营业' }}</button>
                <button class="swiss-btn primary" type="button" @click="openPackage(stall)">套餐</button>
              </div>
            </td>
          </tr>
          <tr v-if="!stalls.length"><td colspan="7" class="muted">没有匹配的摊位。</td></tr>
        </tbody>
      </table>
    </div>

    <el-drawer v-model="detailVisible" :title="current?.name || '摊位详情'" size="460px">
      <template v-if="current">
        <div class="kv"><span>摊位编号</span><strong class="mono">{{ current.code }}</strong></div>
        <div class="kv"><span>所属市集</span><strong>{{ current.marketName }}</strong></div>
        <div class="kv"><span>区域</span><strong>{{ current.zoneName || '—' }}</strong></div>
        <div class="kv"><span>摊主 ID</span><strong class="mono">{{ current.ownerUserId }}</strong></div>
        <div class="kv"><span>信用分</span><strong class="mono">{{ current.creditScore }}</strong></div>
        <div class="kv"><span>套餐</span><strong>{{ current.subscriptionType === 2 ? '经营版' : '展示版' }}</strong></div>
        <div class="kv"><span>到期</span><strong>{{ shortTime(current.subscriptionExpire) }}</strong></div>
        <p class="console-note" style="margin-top: 14px">{{ current.intro || '暂无介绍' }}</p>
        <div class="kpi-rule" style="margin-top: 18px"></div>
        <div class="panel-title">证照</div>
        <div v-for="cert in certificates" :key="cert.id" class="row-between" style="padding: 8px 0; border-bottom: 1px solid #e7e1d6">
          <span>{{ cert.certType }}</span>
          <span class="order-status" :class="cert.status === 1 ? 'status-1' : 'status-0'">
            {{ ['待核验', '有效', '即将到期', '已过期'][cert.status] }}
          </span>
        </div>
        <div v-if="!certificates.length" class="console-note">暂无证照记录。</div>
      </template>
    </el-drawer>

    <el-dialog v-model="packageVisible" title="开通 / 续费套餐" width="420px">
      <el-form label-position="top">
        <el-form-item label="套餐">
          <el-radio-group v-model="packageForm.subscriptionType">
            <el-radio :value="2">经营版</el-radio>
            <el-radio :value="1">展示版</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="月数">
          <el-input-number v-model="packageForm.months" :min="1" :max="12" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="packageVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="savePackage">确认开通</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api'
import { shortTime } from '../../api/http'

const keyword = ref('')
const statusFilter = ref(null)
const stalls = ref([])
const total = ref(0)
const detailVisible = ref(false)
const packageVisible = ref(false)
const current = ref(null)
const certificates = ref([])
const packageForm = reactive({ subscriptionType: 2, months: 1 })

async function load() {
  const res = await adminApi.stalls({
    page: 1,
    size: 100,
    marketId: 1,
    keyword: keyword.value || undefined,
    status: statusFilter.value ?? undefined
  })
  stalls.value = res.data?.list || []
  total.value = res.data?.total || 0
}

async function detail(stall) {
  current.value = stall
  detailVisible.value = true
  try {
    const res = await adminApi.certificates(stall.id)
    certificates.value = res.data || []
  } catch (e) {
    certificates.value = []
  }
}

async function toggle(stall) {
  await adminApi.stallStatus(stall.id, stall.status === 1 ? 2 : 1)
  ElMessage.success('状态已更新')
  await load()
}

function openPackage(stall) {
  current.value = stall
  packageForm.subscriptionType = 2
  packageForm.months = 1
  packageVisible.value = true
}

async function savePackage() {
  await adminApi.package(current.value.id, { ...packageForm })
  ElMessage.success('套餐已开通（演示不扣费）')
  packageVisible.value = false
  await load()
}

onMounted(load)
</script>

<style scoped>
.kv {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 9px 0;
  border-bottom: 1px solid #e7e1d6;
  font-size: 12px;
}
.kv span { color: #8b8377; }
</style>