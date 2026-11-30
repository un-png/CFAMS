import { reactive } from 'vue'
import { getProfile } from '../api/auth'
import { getToken, setToken, removeToken } from '../utils/session-token'
import { hasAppPermission, appHome } from '../utils/access'

export const session = reactive({ token: '', user: null, permissions: [], bindingTicket: '' })
let profileRequest = null
let sessionRevision = 0
export function clearSession() {
  sessionRevision++
  profileRequest = null
  removeToken()
  Object.assign(session, { token: '', user: null, permissions: [], bindingTicket: '' })
}
export function restoreSession() {
  session.token = getToken()
  uni.$off('session-expired', clearSession)
  uni.$on('session-expired', clearSession)
}
export async function loadProfile() {
  if (profileRequest) return profileRequest
  const revision = sessionRevision
  const request = (async () => {
    try {
      const res = await getProfile()
      const data = res.data
      if (!data?.userId) throw new Error('个人资料响应缺少用户信息')
      if (!hasAppPermission(data.permissions, 'campus:app:login')) throw new Error('App使用权限已撤销')
      if (revision !== sessionRevision) throw new Error('登录会话已变化')
      session.user = data
      session.permissions = [...data.permissions]
      return data
    } catch (error) {
      if (revision === sessionRevision) { session.user = null; session.permissions = [] }
      throw error
    }
  })()
  profileRequest = request
  try { return await request } finally { if (profileRequest === request) profileRequest = null }
}
export async function signIn(token) {
  if (!token) throw new Error('登录响应未返回凭据')
  clearSession()
  setToken(token)
  session.token = token
  try { await loadProfile() } catch (error) { clearSession(); throw error }
}
export function can(permission) {
  return hasAppPermission(session.permissions, permission)
}
export function openHome() {
  uni.switchTab({ url: appHome(session.permissions) })
}
export function requireLogin() {
  if (getToken()) return true
  uni.navigateTo({ url: '/pages/auth/login' })
  return false
}
