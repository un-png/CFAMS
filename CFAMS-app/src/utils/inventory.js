export function parseSnapshot(value) {
  try {
    const raw = typeof value === 'string' ? JSON.parse(value) : value || {}
    return { ...raw, locationId: raw.location_id, locationName: raw.location_name, conditionStatus: raw.condition_status }
  } catch { return {} }
}
