/**
 * 向后端请求用户的菜单，动态生成路由
 */
import { constantRouterMap } from '@/config/router.config'
import { generatorDynamicRouter } from '@/router/generator-routers'
import { menuIcon } from '@/components/IconSelector/menuIcons'

const permission = {
  state: {
    routers: constantRouterMap,
    addRouters: [],
    menus: []
  },
  mutations: {
    SET_MENU_ICON: (state, change) => {
      const update = menus => menus.some(item => {
        if (item.name !== change.name) return item.children && update(item.children)
        item.meta.icon = menuIcon(change)
        return true
      })
      update(state.menus)
    },
    SET_ROUTERS: (state, { routers, menus }) => {
      state.menus = menus
      state.addRouters = routers
      state.routers = constantRouterMap.concat(routers)
    }
  },
  actions: {
    GenerateRoutes ({ commit }) {
      return generatorDynamicRouter().then(navigation => commit('SET_ROUTERS', navigation))
    }
  }
}

export default permission
