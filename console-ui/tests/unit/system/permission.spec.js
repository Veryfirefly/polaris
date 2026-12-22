import { createLocalVue, mount } from '@vue/test-utils'
import Alert from 'ant-design-vue/lib/alert'
import Button from 'ant-design-vue/lib/button'
import Checkbox from 'ant-design-vue/lib/checkbox'
import Icon from 'ant-design-vue/lib/icon'
import Select from 'ant-design-vue/lib/select'
import SystemPermission from '@/views/system/permission/index.vue'
import { assignRolePermissions, getRole, listAllRoles, listPermissions } from '@/api/system'

jest.mock('@/api/system', () => ({
  assignRolePermissions: jest.fn(),
  getRole: jest.fn(),
  listAllRoles: jest.fn(),
  listPermissions: jest.fn()
}))

const localVue = createLocalVue()
for (const plugin of [Alert, Button, Checkbox, Icon, Select]) localVue.use(plugin)

const flush = () => new Promise(resolve => setTimeout(resolve, 0))
let wrapper

async function openPermissions (roles = ['system:permission:assign']) {
  wrapper = mount(SystemPermission, {
    localVue,
    mocks: {
      $store: { getters: { roles } },
      $route: { query: { roleId: '2' } },
      $message: { success: jest.fn(), error: jest.fn() }
    }
  })
  await flush()
}

beforeEach(() => {
  listAllRoles.mockResolvedValue([{ roleId: 2, name: '运营主管', entity: 'ops_lead' }])
  listPermissions.mockResolvedValue([
    { id: 3, entity: 'system:user:manage', name: '用户管理' },
    { id: 5, entity: 'test:read', name: '读取', description: '读取测试内容' }
  ])
  getRole.mockResolvedValue({ permissionIds: [3] })
  assignRolePermissions.mockResolvedValue(null)
})

afterEach(() => {
  wrapper.destroy()
  jest.clearAllMocks()
})

it('按路由预选角色，显示接口返回的权限并提交原始 ID', async () => {
  await openPermissions()
  expect(getRole).toHaveBeenCalledWith(2)
  expect(wrapper.text()).toContain('已选择 1 / 2 项')
  expect(wrapper.text()).toContain('读取测试内容')
  await wrapper.findAll('input[type="checkbox"]').at(1).setChecked()
  expect(wrapper.text()).toContain('已选择 2 / 2 项')
  await wrapper.find('button').trigger('click')
  expect(assignRolePermissions).toHaveBeenCalledWith(2, [3, 5])
})

it('没有分配权限时只展示角色已有的权限', async () => {
  await openPermissions([])
  expect(wrapper.find('input[type="checkbox"]').element.checked).toBe(true)
  expect(wrapper.find('input[type="checkbox"]').element.disabled).toBe(true)
  expect(wrapper.find('button').element.disabled).toBe(true)
  expect(assignRolePermissions).not.toHaveBeenCalled()
})

it('角色读取失败时不允许保存空权限', async () => {
  getRole.mockRejectedValueOnce(new Error('请求失败'))
  await openPermissions()
  expect(wrapper.vm.$message.error).toHaveBeenCalledWith('请求失败')
  expect(wrapper.find('button').element.disabled).toBe(true)
})

it('快速切换角色时，旧角色的迟到响应不会覆盖当前选择', async () => {
  let resolveFirst
  getRole.mockImplementationOnce(() => new Promise(resolve => { resolveFirst = resolve }))
  getRole.mockResolvedValueOnce({ permissionIds: [5] })
  await openPermissions()
  expect(wrapper.find('button').element.disabled).toBe(true)
  await wrapper.setData({ selectedRoleId: 3 })
  await flush()
  resolveFirst({ permissionIds: [3] })
  await flush()
  expect(wrapper.vm.checkedPermissionIds).toEqual([5])
})
