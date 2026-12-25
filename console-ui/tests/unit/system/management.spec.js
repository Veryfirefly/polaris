import { shallowMount } from '@vue/test-utils'
import MenuTreeTable from '@/views/system/menu/components/MenuTreeTable.vue'
import { flatten, menuTree, overlaps } from '@/views/system/menu/tree'
import { changeSelection, groupPermissions } from '@/views/system/permission/selection'

const nodes = [
  { id: 1, title: '系统', parentId: 0, type: 0 },
  { id: 2, title: '账户', parentId: 1, type: 0 },
  { id: 3, title: '用户', parentId: 2, type: 1 },
  { id: 4, title: '查询', parentId: 3, type: 2, method: 'GET', url: '/users/{userId}', permissionCode: 'user:read' },
  { id: 5, title: '角色', parentId: 2, type: 1 }
]

const permissions = [
  { id: 1, name: '查询', entity: 'user:query', module: '用户', dependencyIds: [], apis: [nodes[3]] },
  { id: 2, name: '新增', entity: 'user:create', module: '用户', dependencyIds: [1], apis: [] },
  { id: 3, name: '导入', entity: 'role:import', module: '角色', dependencyIds: [2], apis: [] }
]

it('筛选接口保留祖先和真实子节点数，折叠不改变原始数据', () => {
  const tree = menuTree(nodes, { keyword: 'USER:read', type: 2 })
  expect(flatten(tree).map(x => x.id)).toEqual([1, 2, 3, 4])
  expect(tree[0].children[0].childCount).toBe(2)
  expect(flatten(tree, [1]).map(x => x.id)).toEqual([1, 2])
  expect(flatten(menuTree(nodes))).toHaveLength(5)
})

it('同级菜单为展开按钮保留相同位置，只有存在可见子节点时才能展开', async () => {
  const expanded = [1, 2]
  const wrapper = shallowMount(MenuTreeTable, {
    propsData: { rows: flatten(menuTree(nodes), expanded), expanded, can: () => false },
    stubs: { 'a-icon': true }
  })
  const menus = wrapper.findAll('.kind-1 .node-name')
  expect(menus).toHaveLength(2)
  for (const menu of menus.wrappers) {
    expect(menu.findAll('.branch')).toHaveLength(2)
    expect(menu.find('.node-toggle + .node-icon').exists()).toBe(true)
  }
  expect(menus.at(1).find('button').exists()).toBe(false)
  await menus.at(0).find('button').trigger('click')
  expect(wrapper.emitted().toggle).toEqual([[3]])

  await wrapper.setProps({ rows: flatten(menuTree(nodes, { type: 1 }), expanded) })
  expect(wrapper.findAll('.kind-1 .node-toggle')).toHaveLength(2)
  expect(wrapper.find('.kind-1 .node-name button').exists()).toBe(false)
  wrapper.destroy()
})

it('接口规则按方法和路径提示重叠', () => {
  expect(overlaps(nodes[3], { url: '/users/**', method: 'GET' })).toBe(true)
  expect(overlaps(nodes[3], { url: '/users/1', method: 'POST' })).toBe(false)
})

it('递归补齐跨模块依赖，撤销前列出级联影响', () => {
  const added = changeSelection(permissions, [], [3], true, () => true)
  expect(added.ids).toEqual([3, 2, 1])
  const removed = changeSelection(permissions, added.ids, [1], false, () => true)
  expect(removed).toEqual({ ids: [], cascade: ['新增', '导入'] })
  expect(added.ids).toHaveLength(3)
})

it('批量操作不能变更只读权限', () => {
  expect(() => changeSelection(permissions, [], [3], true, p => p.id !== 1)).toThrow('只读')
  expect(() => changeSelection(permissions, [1, 2, 3], [2], false, p => p.id !== 3)).toThrow('只读')
})

it('按 URL 和已选权限联合筛选', () => {
  expect(groupPermissions(permissions, '/users', '用户', [1])[0].items).toEqual([permissions[0]])
  expect(groupPermissions(permissions, '/users', '用户', [2])).toEqual([])
})
