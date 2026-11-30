import test from 'node:test'
import assert from 'node:assert/strict'
import { borrowError, inventoryError, costError } from '../src/utils/validation.js'
import { cleanQuery } from '../src/utils/query.js'
import { parseSnapshot } from '../src/utils/inventory.js'

test('inventory snapshot maps persisted snake_case fields', () => {
  const value = parseSnapshot('{"location_id":12,"location_name":"实验室","condition_status":"0"}')
  assert.equal(value.locationId, 12)
  assert.equal(value.locationName, '实验室')
  assert.equal(value.conditionStatus, '0')
  assert.deepEqual(parseSnapshot('invalid'), {})
})

test('GET queries omit empty filters but retain false and zero', () => {
  assert.deepEqual(cleanQuery({ status: '', id: null, unused: undefined, pageNum: 1, zero: 0, flag: false }), { pageNum: 1, zero: 0, flag: false })
})
test('borrow validates future, strictly ordered times and purpose', () => {
  const form = { assetId: 1, purpose: '实验', plannedStartTime: '2026-12-01 09:00:00', plannedEndTime: '2026-12-01 10:00:00' }
  assert.equal(borrowError(form, new Date('2026/12/01 08:00:00').getTime()), '')
  assert.match(borrowError({ ...form, plannedEndTime: form.plannedStartTime }, 0), /必须晚于/)
  assert.match(borrowError({ ...form, purpose: ' ' }, 0), /用途/)
  assert.match(borrowError(form, new Date('2026/12/01 09:30:00').getTime()), /不能早于/)
})
test('inventory location change and damage coexist; missing is explicit', () => {
  assert.equal(inventoryError({ observedLocationId: 2, observedCondition: '1', locationChanged: true, missingFlag: '0', checkNote: '移到302且屏幕损坏' }), '')
  assert.match(inventoryError({ observedLocationId: 2, observedCondition: '0', locationChanged: true, missingFlag: '0', checkNote: '' }), /异常/)
  assert.equal(inventoryError({ missingFlag: '1', checkNote: '已核查房间及借用登记，未找到' }), '')
  assert.match(inventoryError({ missingFlag: '0' }), /现场位置/)
})
test('repair cumulative cost rejects negative, exponent and excess precision', () => {
  for (const value of ['0', '12.5', '999.99']) assert.equal(costError(value), '')
  for (const value of ['-1', '1e3', '1.234', '', 'abc']) assert.notEqual(costError(value), '')
})
