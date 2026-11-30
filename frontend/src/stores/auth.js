import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '../api'
import { tokenStore, userStore } from '../api/http'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(tokenStore.get())
  const user = ref(userStore.get())
  const loading = ref(false)

  const isLogin = computed(() => Boolean(token.value))
  const userType = computed(() => Number(user.value?.userType || 0))
  const isAdmin = computed(() => [1, 2].includes(userType.value))
  const isMerchant = computed(() => userType.value === 3)
  const isConsumer = computed(() => userType.value === 4)

  const homePath = computed(() => {
    if (isAdmin.value) return '/admin/dashboard'
    if (isMerchant.value) return '/merchant/dashboard'
    return '/home'
  })

  function setSession(loginData) {
    token.value = loginData.token
    user.value = loginData.user
    tokenStore.set(loginData.token)
    userStore.set(loginData.user)
  }

  async function sendCode(phone) {
    const res = await authApi.sendCode(phone)
    return res.data
  }

  async function login(phone, code) {
    loading.value = true
    try {
      const res = await authApi.login(phone, code)
      setSession(res.data)
      return res.data
    } finally {
      loading.value = false
    }
  }

  async function refreshProfile() {
    if (!token.value) return null
    const res = await authApi.me()
    user.value = res.data
    userStore.set(res.data)
    return res.data
  }

  async function logout() {
    try {
      if (token.value) await authApi.logout()
    } catch (e) {
      // 忽略登出接口异常，本地仍清理
    } finally {
      token.value = null
      user.value = null
      tokenStore.clear()
      userStore.set(null)
    }
  }

  return {
    token,
    user,
    loading,
    isLogin,
    userType,
    isAdmin,
    isMerchant,
    isConsumer,
    homePath,
    sendCode,
    login,
    logout,
    refreshProfile
  }
})