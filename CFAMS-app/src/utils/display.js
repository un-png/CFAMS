export const states = {
  asset: ['在库', '借出', '维修中', '已报废'],
  borrow: ['待审核', '已驳回', '待领取', '借用中', '待归还确认', '已完成', '已取消'],
  repair: ['待受理', '已派工', '维修中', '待核验', '已完成', '已驳回'],
  inventory: ['未开始', '执行中', '待复核', '已完成'],
  condition: ['正常', '损坏', '待核验']
}
export const label = (type, value) => states[type]?.[value] ?? '状态待确认'
export const dateText = value => value ? String(value).replace('T', ' ').slice(0, 19) : '—'
export const show = value => value === undefined || value === null || value === '' ? '—' : value
export function go(path, params = {}) {
  const query = Object.entries(params).filter(([, v]) => v != null).map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(v)}`).join('&')
  uni.navigateTo({ url: `/pages/${path}${query ? '?' + query : ''}` })
}
export const notify = title => uni.showToast({ title, icon: 'none' })
export const confirm = content => new Promise(resolve => uni.showModal({ title: '确认操作', content, success: r => resolve(r.confirm), fail: () => resolve(false) }))
export const backTo = path => uni.redirectTo({ url: `/pages/${path}` })
