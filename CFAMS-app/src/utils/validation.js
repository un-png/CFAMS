export function borrowError(form, now = Date.now()) {
  if (!form.assetId) return '请先选择资产'
  if (!form.purpose?.trim()) return '请填写借用用途'
  const start = new Date(form.plannedStartTime.replace(/-/g, '/')).getTime()
  const end = new Date(form.plannedEndTime.replace(/-/g, '/')).getTime()
  if (!Number.isFinite(start) || !Number.isFinite(end)) return '请选择完整的借用时间'
  if (start < now) return '预计领取时间不能早于当前时间'
  if (end <= start) return '预计归还时间必须晚于领取时间'
  return ''
}
export function inventoryError(form) {
  if (form.missingFlag !== '1' && (!form.observedLocationId || !form.observedCondition)) return '请选择现场位置和完好情况'
  if ((form.missingFlag === '1' || form.observedCondition !== '0' || form.locationChanged) && !form.checkNote?.trim()) return '请填写异常情况说明'
  return ''
}
export function costError(value) {
  return /^(0|[1-9]\d{0,9})(\.\d{1,2})?$/.test(String(value)) ? '' : '费用须为非负金额，最多两位小数'
}
