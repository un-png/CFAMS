export function cleanQuery(data) {
  return Object.fromEntries(Object.entries(data || {}).filter(([, value]) => value !== undefined && value !== null && value !== ''))
}
