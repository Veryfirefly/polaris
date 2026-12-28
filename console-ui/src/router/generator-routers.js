/**
 * 动态路由生成
 *
 * <p>契约: GET /api/auth/menus 返回扁平菜单列表(按 parentId 关联), 由前端组装成路由树.
 *
 * @since 1.0
 */
// eslint-disable-next-line
import * as loginService from '@/api/login'
import { internalRoutes, isExternalLink } from './navigation'
import { menuIcon } from '@/components/IconSelector/menuIcons'
// eslint-disable-next-line
import { BasicLayout, BlankLayout, PageView, RouteView } from '@/layouts'

// 前端路由表
const constantRouterComponents = {
  // 基础页面 layout 必须引入
  BasicLayout: BasicLayout,
  BlankLayout: BlankLayout,
  RouteView: RouteView,
  PageView: PageView,
  '403': () => import(/* webpackChunkName: "error" */ '@/views/exception/403'),
  '404': () => import(/* webpackChunkName: "error" */ '@/views/exception/404'),
  '500': () => import(/* webpackChunkName: "error" */ '@/views/exception/500'),

  // 你需要动态引入的页面组件
  'Workplace': () => import('@/views/dashboard/Workplace'),
  'Analysis': () => import('@/views/dashboard/Analysis'),

  // form
  'BasicForm': () => import('@/views/form/basicForm'),
  'StepForm': () => import('@/views/form/stepForm/StepForm'),
  'AdvanceForm': () => import('@/views/form/advancedForm/AdvancedForm'),

  // list
  'TableList': () => import('@/views/list/TableList'),
  'StandardList': () => import('@/views/list/BasicList'),
  'CardList': () => import('@/views/list/CardList'),
  'SearchLayout': () => import('@/views/list/search/SearchLayout'),
  'SearchArticles': () => import('@/views/list/search/Article'),
  'SearchProjects': () => import('@/views/list/search/Projects'),
  'SearchApplications': () => import('@/views/list/search/Applications'),
  'ProfileBasic': () => import('@/views/profile/basic'),
  'ProfileAdvanced': () => import('@/views/profile/advanced/Advanced'),

  // result
  'ResultSuccess': () => import(/* webpackChunkName: "result" */ '@/views/result/Success'),
  'ResultFail': () => import(/* webpackChunkName: "result" */ '@/views/result/Error'),

  // exception
  'Exception403': () => import(/* webpackChunkName: "fail" */ '@/views/exception/403'),
  'Exception404': () => import(/* webpackChunkName: "fail" */ '@/views/exception/404'),
  'Exception500': () => import(/* webpackChunkName: "fail" */ '@/views/exception/500'),

  // account
  'AccountCenter': () => import('@/views/account/center'),
  'AccountSettings': () => import('@/views/account/settings/Index'),
  'BaseSettings': () => import('@/views/account/settings/BaseSetting'),
  'SecuritySettings': () => import('@/views/account/settings/Security'),
  'CustomSettings': () => import('@/views/account/settings/Custom'),
  'BindingSettings': () => import('@/views/account/settings/Binding'),
  'NotificationSettings': () => import('@/views/account/settings/Notification'),

  // system management
  'business/catalog/Categories': () => import('@/views/business/catalog/Categories.vue'),
  'business/catalog/Brands': () => import('@/views/business/catalog/Brands.vue'),
  'system/audit/login': () => import('@/views/system/audit/LoginHistory'),
  'system/audit/operation': () => import('@/views/system/audit/OperationHistory'),
  'system/menu/index': () => import('@/views/system/menu/index'),
  'system/user/index': () => import('@/views/system/user/index'),
  'system/role/index': () => import('@/views/system/role/index'),
  'system/permission/index': () => import('@/views/system/permission/index')
}

// 前端未找到页面路由（固定不用改）
const notFoundRouter = {
  path: '*', redirect: '/404', hidden: true
}

const rootRouter = {
  path: '/',
  name: 'index',
  component: BasicLayout,
  meta: { title: 'menu.home' }
}

/**
 * 动态生成菜单
 *
 * @returns {Promise<{routers: Array, menus: Array}>}
 */
export const generatorDynamicRouter = () => {
  return new Promise((resolve, reject) => {
    loginService.getCurrentUserNav().then(menus => {
      if (!Array.isArray(menus)) {
        reject(new Error('菜单数据格式不正确'))
        return
      }

      const sidebar = generator(buildMenuTree(menus))
      if (!sidebar.length) {
        reject(new Error('当前账号没有可访问的菜单，请联系管理员'))
        return
      }
      const children = internalRoutes(sidebar)
      const first = children.find(item => !item.hidden) || children[0]
      const root = { ...rootRouter, children, redirect: first && (first.redirect || first.path) }
      resolve({ routers: [root, notFoundRouter], menus: sidebar })
    }).catch(err => {
      reject(err)
    })
  })
}

/**
 * 将后端返回的扁平菜单列表按 parentId 组装为树, 并按 sort 排序
 *
 * @param menus 扁平菜单列表
 * @returns {Array}
 */
export const buildMenuTree = (menus) => {
  const nodes = menus.map(item => ({ ...item, children: [] }))
  const nodeMap = new Map(nodes.map(node => [node.id, node]))
  const roots = []

  nodes.forEach(node => {
    const parent = node.parentId ? nodeMap.get(node.parentId) : null
    if (parent) {
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  })

  const sortTree = (list) => {
    list.sort((a, b) => (a.sort || 0) - (b.sort || 0))
    list.forEach(item => sortTree(item.children))
  }
  sortTree(roots)

  return roots
}

/**
 * 格式化树形结构数据 生成 vue-router 层级路由表
 *
 * @param routerMap 菜单树
 * @returns {Array}
 */
export const generator = (routerMap) => {
  return routerMap.map(item => {
    const currentRouter = {
      path: item.path,
      name: item.name,
      hidden: !!item.hidden,
      hiddenChildrenInMenu: !!item.hiddenChildrenInMenu,
      meta: {
        title: item.title,
        icon: menuIcon(item),
        keepAlive: !!item.cacheable,
        hiddenHeaderContent: !!item.hiddenHeader,
        target: isExternalLink(item.path) ? '_blank' : undefined
      }
    }

    if (currentRouter.meta.target) return currentRouter
    if (!item.component) {
      currentRouter.component = RouteView
    } else {
      currentRouter.component = constantRouterComponents[item.component] || (() => import(`@/views/${item.component}`))
    }

    // 重定向
    if (item.redirect) {
      currentRouter.redirect = item.redirect
    }

    // 是否有子菜单，并递归处理
    if (item.children && item.children.length > 0) {
      currentRouter.children = generator(item.children)
    }

    return currentRouter
  })
}
