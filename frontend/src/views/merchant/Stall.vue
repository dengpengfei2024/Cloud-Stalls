<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">摊位与出摊</div>
        <div class="page-head-desc">维护摊位资料、证照、出摊打卡和经营版套餐。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="editVisible = true">编辑摊位资料</button>
        <button class="swiss-btn primary" type="button" @click="checkIn">今日出摊打卡</button>
      </div>
    </div>

    <div class="grid-2" style="align-items: start">
      <section class="panel">
        <div class="panel-title">摊位档案</div>
        <div class="kv"><span>摊位名称</span><strong>{{ stall?.name || '—' }}</strong></div>
        <div class="kv"><span>摊位编号</span><strong class="mono">{{ stall?.code || '—' }}</strong></div>
        <div class="kv"><span>所属市集</span><strong>{{ stall?.marketName || '—' }}</strong></div>
        <div class="kv"><span>分类</span><strong>{{ stall?.category || '—' }}</strong></div>
        <div class="kv"><span>信用分</span><strong class="mono">{{ stall?.creditScore ?? '—' }}</strong></div>
        <div class="kv"><span>今日状态</span><strong>{{ stall?.openToday ? '已出摊' : '未出摊' }}</strong></div>
        <div class="kv"><span>套餐</span><strong>{{ stall?.subscriptionType === 2 ? '经营版' : '展示版' }} · {{ stall?.subscriptionExpire ? shortTime(stall.subscriptionExpire) : '未开通' }}</strong></div>
        <p class="console-note" style="margin-top: 12px">{{ stall?.intro || '还没有填写摊位介绍。' }}</p>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>出摊日历</span>
          <span class="tiny muted">{{ month }}</span>
        </div>
        <div class="calendar">
          <div v-for="week in ['一', '二', '三', '四', '五', '六', '日']" :key="week" class="cal-head">{{ week }}</div>
          <div v-for="n in firstWeekday" :key="`empty-${n}`" class="cal-empty"></div>
          <div
            v-for="day in days"
            :key="day.date"
            class="cal-day"
            :class="{ present: day.status === 1, leave: day.status === 2, today: day.date === today }"
          >
            <span>{{ Number(day.date.slice(-2)) }}</span>
            <small>{{ day.status === 1 ? '出摊' : day.status === 2 ? '请假' : '' }}</small>
          </div>
        </div>
        <div class="row gap-8 wrap" style="margin-top: 14px">
          <el-date-picker v-model="leaveDate" type="date" value-format="YYYY-MM-DD" placeholder="选择请假日期" size="small" />
          <button class="swiss-btn" type="button" @click="leave">提交请假</button>
        </div>
      </section>
    </div>

    <div class="grid-2 mt-24" style="align-items: start">
      <section class="panel">
        <div class="panel-title">
          <span>证照台账</span>
          <button class="swiss-btn ghost" type="button" @click="certVisible = true">＋ 登记证照</button>
        </div>
        <div v-for="cert in certificates" :key="cert.id" class="cert-row">
          <div>
            <div class="strong small">{{ cert.certType }}</div>
            <div class="row-sub">{{ cert.certNo || '无编号' }} · 到期 {{ cert.expireDate || '长期' }}</div>
          </div>
          <span class="order-status" :class="cert.status === 1 ? 'status-1' : cert.status === 2 ? 'status-0' : 'status-8'">
            {{ ['待核验', '有效', '即将到期', '已过期'][cert.status] || '待核验' }}
          </span>
        </div>
        <div v-if="!certificates.length" class="console-note">还没有证照，建议补充营业执照与食品经营许可证。</div>
      </section>

      <section class="panel">
        <div class="panel-title">套餐与经营权限</div>
        <div class="console-note">
          展示版可以上架商品但不能接单；经营版可以接单收款。Demo 环境点击下方按钮直接开通经营版 1 个月（不真实扣费）。
        </div>
        <div class="row-between" style="margin-top: 16px">
          <div>
            <div class="stat-label">CURRENT PLAN</div>
            <div class="stat-value" style="font-size: 24px">{{ subscription?.subscriptionType === 2 ? '经营版' : '展示版' }}</div>
          </div>
          <button class="swiss-btn primary" type="button" @click="purchase">开通 / 续费经营版</button>
        </div>
        <div class="kpi-rule" style="margin-top: 18px"></div>
        <div v-for="record in subscription?.records || []" :key="record.id" class="row-between" style="padding: 6px 0; font-size: 11px">
          <span class="muted">{{ shortTime(record.startTime) }} → {{ shortTime(record.endTime) }}</span>
          <span class="mono">¥{{ money(record.amount) }}</span>
        </div>
      </section>
    </div>

    <el-dialog v-model="editVisible" title="编辑摊位资料" width="520px">
      <el-form label-position="top">
        <el-form-item label="摊位名称"><el-input v-model="form.name" maxlength="64" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="item in ['美食', '饮品', '文创', '服务']" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="封面 URL"><el-input v-model="form.cover" /></el-form-item>
        <el-form-item label="摊位介绍"><el-input v-model="form.intro" type="textarea" :rows="4" maxlength="1000" /></el-form-item>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="editVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="saveStall">保存</button>
      </template>
    </el-dialog>

    <el-dialog v-model="certVisible" title="登记证照" width="480px">
      <el-form label-position="top">
        <el-form-item label="证照类型">
          <el-select v-model="certForm.certType" style="width: 100%">
            <el-option label="营业执照" value="BUSINESS_LICENSE" />
            <el-option label="食品经营许可证" value="FOOD_PERMIT" />
            <el-option label="健康证" value="HEALTH_CERT" />
          </el-select>
        </el-form-item>
        <el-form-item label="证照编号"><el-input v-model="certForm.certNo" /></el-form-item>
        <el-form-item label="文件 URL"><el-input v-model="certForm.fileUrl" placeholder="上传图片后的 /files/..." /></el-form-item>
        <el-form-item label="到期日期">
          <el-date-picker v-model="certForm.expireDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="certVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="saveCert">保存</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { merchantApi } from '../../api'
import { money, shortTime } from '../../api/http'

const stall = ref(null)
const certificates = ref([])
const subscription = ref(null)
const attendance = ref([])
const leaveDate = ref('')
const editVisible = ref(false)
const certVisible = ref(false)
const form = reactive({ name: '', category: '', cover: '', intro: '' })
const certForm = reactive({ certType: 'BUSINESS_LICENSE', certNo: '', fileUrl: '', expireDate: '' })

const now = new Date()
const month = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
const today = now.toISOString().slice(0, 10)
const daysInMonth = new Date(now.getFullYear(), now.getMonth() + 1, 0).getDate()
const firstWeekday = (new Date(now.getFullYear(), now.getMonth(), 1).getDay() + 6) % 7
const days = computed(() => {
  const map = new Map(attendance.value.map((d) => [d.date, d]))
  return Array.from({ length: daysInMonth }, (_, i) => {
    const date = `${month}-${String(i + 1).padStart(2, '0')}`
    return { date, status: map.get(date)?.status ?? 0 }
  })
})

async function load() {
  const [stallRes, certRes, subRes, attRes] = await Promise.allSettled([
    merchantApi.stall(),
    merchantApi.certificates(),
    merchantApi.subscription(),
    merchantApi.attendanceCalendar(month)
  ])
  if (stallRes.status === 'fulfilled') {
    stall.value = stallRes.value.data
    Object.assign(form, {
      name: stall.value?.name || '',
      category: stall.value?.category || '',
      cover: stall.value?.cover || '',
      intro: stall.value?.intro || ''
    })
  }
  if (certRes.status === 'fulfilled') certificates.value = certRes.value.data || []
  if (subRes.status === 'fulfilled') subscription.value = subRes.value.data
  if (attRes.status === 'fulfilled') attendance.value = attRes.value.data || []
}

async function checkIn() {
  await merchantApi.checkIn()
  ElMessage.success('今日出摊打卡成功')
  await load()
}

async function leave() {
  if (!leaveDate.value) {
    ElMessage.warning('请选择请假日期')
    return
  }
  await merchantApi.leave(leaveDate.value)
  ElMessage.success('已提交请假')
  await load()
}

async function saveStall() {
  await merchantApi.updateStall(form)
  ElMessage.success('摊位资料已更新')
  editVisible.value = false
  await load()
}

async function saveCert() {
  if (!certForm.certType) {
    ElMessage.warning('请选择证照类型')
    return
  }
  await merchantApi.saveCertificate(certForm)
  ElMessage.success('证照已保存')
  certVisible.value = false
  await load()
}

async function purchase() {
  await merchantApi.purchase({ subscriptionType: 2, months: 1 })
  ElMessage.success('已开通经营版（演示不扣费）')
  await load()
}

onMounted(load)
</script>

<style scoped>
.kv {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 9px 0;
  border-bottom: 1px solid #e7e1d6;
  font-size: 12px;
}
.kv span { color: #8b8377; flex: 0 0 auto; }
.kv strong { text-align: right; font-weight: 600; }
.calendar {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 4px;
}
.cal-head {
  text-align: center;
  font-size: 10px;
  color: #8b8377;
  padding: 4px 0;
}
.cal-empty { min-height: 38px; }
.cal-day {
  min-height: 38px;
  border: 1px solid #e7e1d6;
  background: #f7f3eb;
  padding: 4px 5px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  font-size: 11px;
  color: #6f685e;
}
.cal-day small { font-size: 9px; color: #8b8377; }
.cal-day.present { background: #eaf2ec; border-color: #b9d2c2; color: #2f6b4f; }
.cal-day.leave { background: #fbf1df; border-color: #e3c99e; color: #9a651d; }
.cal-day.today { box-shadow: inset 0 0 0 1px #111; }
.cert-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid #e7e1d6;
}
.mt-24 { margin-top: 24px; }
</style>