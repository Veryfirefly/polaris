import { getCurrentUserNav } from '@/api/login'
import navigation from '@/store/modules/async-router'
import { internalRoutes } from '@/router/navigation'

jest.mock('@/api/login', () => ({ getCurrentUserNav: jest.fn() }))
jest.mock('@/config/router.config', () => ({ constantRouterMap: [] }))
jest.mock('@/layouts', () => ({}))

const link = { path: 'https://example.org', meta: { target: '_blank' } }
const users = { path: '/system/user' }
const folder = { path: '/system', children: [link, users], redirect: link.path }

it('外链可排在侧栏首位，登录和目录重定向仍落在站内页面', () => {
  const menus = [link, folder]
  const routes = internalRoutes(menus)
  expect(routes).toHaveLength(1)
  expect(routes[0].redirect).toBe(users.path)
  expect(routes[0].children).toEqual([users])
  expect(menus[0]).toBe(link)
  expect(folder.children).toEqual([link, users])
})

it('仅授权外链时不生成外部路由，也不保留空目录', () => {
  expect(internalRoutes([{ ...folder, children: [link] }])).toEqual([])
})

it('保留可访问的站内重定向', () => {
  const roles = { path: '/system/role' }
  const routes = internalRoutes([{ ...folder, children: [users, roles], redirect: roles.path }])
  expect(routes[0].redirect).toBe(roles.path)
})

it('登录时分别保存侧栏数据和可供 Vue Router 注册的站内路由', async () => {
  getCurrentUserNav.mockResolvedValue([
    { id: 10, path: link.path, name: 'Monitor', title: '外部服务', sort: 0 },
    { id: 11, path: users.path, name: 'SystemUser', component: 'system/user/index', sort: 1 }
  ])
  const state = {}
  await navigation.actions.GenerateRoutes({
    commit: (name, payload) => navigation.mutations[name](state, payload)
  })
  expect(state.menus[0]).toMatchObject(link)
  expect(state.addRouters[0].redirect).toBe(users.path)
  expect(state.addRouters[0].children.map(route => route.path)).toEqual([users.path])
})
