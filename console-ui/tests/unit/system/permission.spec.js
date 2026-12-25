import { createLocalVue, mount } from '@vue/test-utils'
import { readFileSync } from 'fs'
import { parseComponent } from 'vue-template-compiler'
import less from 'less'
import Alert from 'ant-design-vue/lib/alert'
import Button from 'ant-design-vue/lib/button'
import Checkbox from 'ant-design-vue/lib/checkbox'
import Drawer from 'ant-design-vue/lib/drawer'
import Input from 'ant-design-vue/lib/input'
import Modal from 'ant-design-vue/lib/modal'
import Icon from 'ant-design-vue/lib/icon'
import Select from 'ant-design-vue/lib/select'
import PermissionEditor from '@/views/system/components/PermissionEditor.vue'
import PermissionManagerDrawer from '@/views/system/menu/components/PermissionManagerDrawer.vue'
import SystemPermission from '@/views/system/permission/index.vue'
import { assignRolePermissions, getRole, listAllRoles, listPermissions } from '@/api/system'

jest.mock('@/api/system', () => ({
  assignRolePermissions: jest.fn(),
  getRole: jest.fn(),
  listAllRoles: jest.fn(),
  listPermissions: jest.fn()
}))

const localVue = createLocalVue()
for (const plugin of [Alert, Button, Checkbox, Drawer, Icon, Select, Input, Modal]) localVue.use(plugin)

const flush = () => new Promise(resolve => setTimeout(resolve, 0))
let wrapper

async function openPermissions (roles = ['system:permission:assign', 'test:read']) {
  wrapper = mount(SystemPermission, {
    localVue,
    stubs: { 'a-modal': { template: '<aside><slot /></aside>' } },
    mocks: {
      $store: { getters: { roles }, dispatch: jest.fn().mockResolvedValue() },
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

it('权限管理抽屉仅列表滚动，搜索栏位于滚动区外且表头吸顶', async () => {
  wrapper = mount(PermissionManagerDrawer, {
    localVue,
    attachTo: document.body,
    propsData: { permissions: [] }
  })
  await flush()
  // vue-jest 不会把组件的 Less 注入测试页面。
  const file = require.resolve('@/views/system/menu/components/PermissionManagerDrawer.vue')
  const { styles } = parseComponent(readFileSync(file, 'utf8'))
  const style = document.createElement('style')
  style.textContent = (await less.render(styles[0].content)).css
  document.head.appendChild(style)
  try {
    const drawer = document.querySelector('.resource-drawer')
    const list = drawer.querySelector('.definition-list')
    expect(getComputedStyle(drawer.querySelector('.ant-drawer-wrapper-body')).overflow).toBe('hidden')
    expect(drawer.querySelector('.manage-permissions + .definition-list')).toBe(list)
    expect(getComputedStyle(list).overflow).toBe('auto')
    expect(getComputedStyle(list.querySelector('.list-head')).position).toBe('sticky')
  } finally {
    style.remove()
  }
})

it('新建权限时，依赖选项在弹窗内展开并可多选', async () => {
  wrapper = mount(PermissionEditor, {
    localVue,
    attachTo: document.body,
    stubs: { 'a-modal': { template: '<aside role="dialog"><slot /></aside>' } },
    propsData: {
      record: {},
      permissions: [
        { id: 1, name: '查询用户', entity: 'system:user:query' },
        { id: 2, name: '查询角色', entity: 'system:role:query' }
      ]
    }
  })
  await wrapper.find('.ant-select-selection').trigger('click')
  await flush()
  const options = wrapper.element.querySelectorAll('.ant-select-dropdown-menu-item')
  expect(options).toHaveLength(2)
  options[0].click()
  await flush()
  options[1].click()
  await flush()
  expect(wrapper.vm.form.dependencyIds).toEqual([1, 2])
})

it('按路由预选角色，显示接口返回的权限并提交原始 ID', async () => {
  await openPermissions()
  expect(getRole).toHaveBeenCalledWith(2)
  expect(wrapper.text()).toContain('已选 1 / 2 项权限')
  const checks = wrapper.findAll('.permission-group .grant-row input[type="checkbox"]')
  expect(checks.at(0).element.disabled).toBe(true)
  await checks.at(1).setChecked()
  expect(wrapper.text()).toContain('已选 2 / 2 项权限')
  await wrapper.find('.grant-bar .ant-btn-primary').trigger('click')
  expect(wrapper.text()).toContain('授予 读取')
  expect(assignRolePermissions).not.toHaveBeenCalled()
  wrapper.findComponent({ name: 'PermissionChangesModal' }).vm.$emit('confirm')
  await flush()
  expect(assignRolePermissions).toHaveBeenCalledWith(2, [3, 5])
})

it('没有分配权限时只展示角色已有的权限', async () => {
  await openPermissions([])
  expect(wrapper.find('.permission-group .grant-row input[type="checkbox"]').element.checked).toBe(true)
  expect(wrapper.find('.permission-group .grant-row input[type="checkbox"]').element.disabled).toBe(true)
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
