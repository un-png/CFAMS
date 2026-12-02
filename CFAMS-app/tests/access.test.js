import test from 'node:test'
import assert from 'node:assert/strict'
import { APP_USE, REPAIR_EXECUTE, INVENTORY_EXECUTE, hasAppPermission, appNavigation, appHome, personTypeLabel } from '../src/utils/access.js'

const login = 'campus:app:login'
test('student capabilities get assets, messages and profile with no execution entry', () => {
  const permissions = [login, APP_USE]
  assert.deepEqual(appNavigation(permissions).map(item => item.key), ['assets', 'messages', 'profile'])
  assert.equal(appHome(permissions), '/pages/assets/index')
  assert.equal(hasAppPermission(permissions, REPAIR_EXECUTE), false)
})
test('repairer capabilities start at tasks and do not get ordinary business', () => {
  const permissions = [login, REPAIR_EXECUTE]
  assert.deepEqual(appNavigation(permissions).map(item => item.key), ['tasks', 'messages', 'profile'])
  assert.equal(appHome(permissions), '/pages/tasks/index')
  assert.equal(hasAppPermission(permissions, APP_USE), false)
})
test('staff capabilities provide ordinary business and assigned inventory tasks', () => {
  const permissions = [login, APP_USE, INVENTORY_EXECUTE]
  assert.deepEqual(appNavigation(permissions).map(item => item.key), ['assets', 'tasks', 'messages', 'profile'])
  assert.equal(hasAppPermission(permissions, REPAIR_EXECUTE), false)
  assert.equal(hasAppPermission(permissions, INVENTORY_EXECUTE), true)
})
test('UI only consumes server capabilities; local identity labels cannot grant access', () => {
  const permissions = [login, APP_USE, REPAIR_EXECUTE, INVENTORY_EXECUTE]
  assert.deepEqual(appNavigation(permissions).map(item => item.key), ['assets', 'tasks', 'messages', 'profile'])
  for (const type of ['1', '2', '3']) {
    assert.ok(personTypeLabel(type))
    assert.equal(appHome([login]), '/pages/profile/index')
    assert.equal(hasAppPermission([login], REPAIR_EXECUTE), false)
  }
})
test('revocation and PC wildcard cannot preserve App capabilities', () => {
  assert.equal(hasAppPermission([login, '*:*:*'], APP_USE), false)
  assert.equal(hasAppPermission([REPAIR_EXECUTE], REPAIR_EXECUTE), false)
  assert.equal(hasAppPermission([], APP_USE), false)
  assert.equal(appHome([login]), '/pages/profile/index')
  assert.deepEqual(appNavigation([]).map(item => item.key), ['messages', 'profile'])
})
