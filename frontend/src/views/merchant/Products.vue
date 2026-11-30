<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">商品管理</div>
        <div class="page-head-desc">上架今晚的菜单。商品改名、改价、下架后，ES 索引会同步更新。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
        <button class="swiss-btn primary" type="button" @click="openCreate">＋ 新建商品</button>
      </div>
    </div>

    <div class="filter-bar">
      <input v-model="keyword" class="swiss-input" placeholder="搜索商品名" style="width: 220px" @keyup.enter="load" />
      <select v-model="statusFilter" class="swiss-input" style="width: 130px" @change="load">
        <option :value="null">全部状态</option>
        <option :value="1">上架中</option>
        <option :value="0">已下架</option>
      </select>
      <button class="swiss-btn" type="button" @click="load">查询</button>
      <div class="spacer"></div>
      <span class="console-note">共 {{ total }} 个商品</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>商品</th><th>价格</th><th>日限售</th><th>排序</th><th>状态</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="product in products" :key="product.id">
            <td>
              <div class="row-title">{{ product.name }}</div>
              <div class="row-sub">{{ product.unit || '份' }} · {{ product.intro || '暂无描述' }}</div>
            </td>
            <td class="mono">¥{{ money(product.price) }}</td>
            <td class="mono">{{ product.dailyLimit || '不限' }}</td>
            <td class="mono">{{ product.sort ?? 0 }}</td>
            <td>
              <button class="swiss-btn ghost" type="button" @click="toggleStatus(product)">
                <span class="order-status" :class="product.status === 1 ? 'status-1' : 'status-6'">
                  {{ product.status === 1 ? '上架中' : '已下架' }}
                </span>
              </button>
            </td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <button class="swiss-btn" type="button" @click="openEdit(product)">编辑</button>
                <button class="swiss-btn danger" type="button" @click="remove(product)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="!products.length"><td colspan="6" class="muted">还没有商品，先建一个今晚的招牌。</td></tr>
        </tbody>
      </table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑商品' : '新建商品'" width="560px">
      <el-form label-position="top">
        <div class="grid-2">
          <el-form-item label="商品名称">
            <el-input v-model="form.name" maxlength="64" placeholder="例如：手打柠檬茶" />
          </el-form-item>
          <el-form-item label="规格单位">
            <el-input v-model="form.unit" maxlength="16" placeholder="杯 / 份 / 串" />
          </el-form-item>
          <el-form-item label="售价（元）">
            <el-input-number v-model="form.price" :min="0.01" :precision="2" :step="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="划线价（可选）">
            <el-input-number v-model="form.originPrice" :min="0" :precision="2" :step="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="日限售（0 不限）">
            <el-input-number v-model="form.dailyLimit" :min="0" :step="10" style="width: 100%" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="form.sort" :min="0" :step="1" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="封面图 URL（可选）">
          <el-input v-model="form.cover" placeholder="https://... 或 /files/..." />
        </el-form-item>
        <el-form-item label="商品简介">
          <el-input v-model="form.intro" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上架</el-radio>
            <el-radio :value="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { merchantApi } from '../../api'
import { money } from '../../api/http'

const keyword = ref('')
const statusFilter = ref(null)
const products = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const saving = ref(false)
const form = reactive({
  id: null,
  name: '',
  unit: '份',
  price: 12,
  originPrice: null,
  dailyLimit: 0,
  sort: 0,
  cover: '',
  intro: '',
  status: 1
})

async function load() {
  const res = await merchantApi.products({
    page: 1,
    size: 100,
    keyword: keyword.value || undefined,
    status: statusFilter.value ?? undefined
  })
  products.value = res.data?.list || []
  total.value = res.data?.total || 0
}

function resetForm() {
  Object.assign(form, {
    id: null,
    name: '',
    unit: '份',
    price: 12,
    originPrice: null,
    dailyLimit: 0,
    sort: 0,
    cover: '',
    intro: '',
    status: 1
  })
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(product) {
  resetForm()
  Object.assign(form, { ...product, originPrice: product.originPrice || null })
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请填写商品名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      unit: form.unit,
      price: form.price,
      originPrice: form.originPrice || null,
      dailyLimit: form.dailyLimit || 0,
      sort: form.sort || 0,
      cover: form.cover || null,
      intro: form.intro,
      status: form.status
    }
    if (form.id) {
      await merchantApi.updateProduct(form.id, payload)
    } else {
      await merchantApi.createProduct(payload)
    }
    ElMessage.success('已保存，搜索索引同步中')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(product) {
  const next = product.status === 1 ? 0 : 1
  await merchantApi.productStatus(product.id, next)
  ElMessage.success(next === 1 ? '已上架' : '已下架')
  await load()
}

async function remove(product) {
  await ElMessageBox.confirm(`确定删除「${product.name}」吗？`, '删除商品', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
  await merchantApi.deleteProduct(product.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>