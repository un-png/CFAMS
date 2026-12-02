export const APP_USE = 'campus:app:use'
export const REPAIR_EXECUTE = 'campus:repair:execute'
export const INVENTORY_EXECUTE = 'campus:inventory:execute'
export const BUSINESS_PERMISSIONS = [APP_USE, REPAIR_EXECUTE, INVENTORY_EXECUTE]
export const TASK_PERMISSIONS = [REPAIR_EXECUTE, INVENTORY_EXECUTE]

// 业务能力由后端按人员名册类型计算；前端消费结果，不从角色或本地身份自行授权。
export function hasAppPermission(permissions, permission) {
  return Array.isArray(permissions)
    && permissions.includes('campus:app:login')
    && permissions.includes(permission)
}

export function appNavigation(permissions) {
  const tabs = []
  if (hasAppPermission(permissions, APP_USE)) {
    tabs.push({ key: 'assets', text: '资产', url: '/pages/assets/index' })
  }
  if (hasAppPermission(permissions, 'campus:repair:execute')
      || hasAppPermission(permissions, 'campus:inventory:execute')) {
    tabs.push({ key: 'tasks', text: '任务', url: '/pages/tasks/index' })
  }
  tabs.push({ key: 'messages', text: '消息', url: '/pages/messages/index' },
    { key: 'profile', text: '我的', url: '/pages/profile/index' })
  return tabs
}

export function appHome(permissions) {
  if (hasAppPermission(permissions, APP_USE)) return '/pages/assets/index'
  if (TASK_PERMISSIONS.some(permission => hasAppPermission(permissions, permission))) return '/pages/tasks/index'
  return '/pages/profile/index'
}

export function personTypeLabel(type) {
  return { '1': '学生', '2': '教职工', '3': '维修人员' }[String(type)] || '校园用户'
}
