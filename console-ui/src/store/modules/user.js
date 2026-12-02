import storage from 'store'
import { login, getInfo, logout } from '@/api/login'
import { AUTHENTICATION } from '@/store/mutation-types'
import { welcome } from '@/utils/util'

const user = {
  state: {
    authentication: {},
    name: '',
    welcome: '',
    avatar: '',
    roles: [],
    info: {}
  },

  mutations: {
    SET_NAME: (state, { name, welcome }) => {
      state.name = name
      state.welcome = welcome
    },
    SET_AVATAR: (state, avatar) => {
      state.avatar = avatar
    },
    SET_ROLES: (state, roles) => {
      state.roles = roles
    },
    SET_INFO: (state, info) => {
      state.info = info
    },
    SET_AUTHENTICATION: (state, authentication) => {
      state.authentication = authentication
    }
  },

  actions: {
    // 登录: 载荷为 { access_token, expires_in, token_type }
    Login ({ commit }, userInfo) {
      return new Promise((resolve, reject) => {
        login(userInfo).then(data => {
          if (!data || !data.access_token) {
            reject(new Error('登录响应缺少访问令牌'))
            return
          }

          const authentication = { token: data.access_token, expiresIn: data.expires_in }
          storage.set(AUTHENTICATION, authentication, data.expires_in * 1000)
          commit('SET_AUTHENTICATION', authentication)

          resolve()
        }).catch(error => {
          reject(error)
        })
      })
    },

    // 获取用户信息(含权限码)
    GetInfo ({ commit }) {
      return new Promise((resolve, reject) => {
        getInfo().then(data => {
          if (data && Array.isArray(data.permissions)) {
            commit('SET_ROLES', data.permissions)
            commit('SET_INFO', data)

            commit('SET_NAME', { name: data.nickname, welcome: welcome() })
            commit('SET_AVATAR', data.avatar)

            resolve(data)
          } else {
            reject(new Error('获取用户信息失败'))
          }
        }).catch(error => {
          reject(error)
        })
      })
    },

    // 登出
    Logout ({ commit }) {
      return new Promise((resolve) => {
        logout().catch(() => {
          // 会话可能已失效, 忽略登出请求错误, 继续清理本地状态
        }).finally(() => {
          commit('SET_AUTHENTICATION', {})
          commit('SET_ROLES', [])
          commit('SET_ROUTERS', [])
          commit('SET_INFO', {})
          commit('SET_NAME', '')
          commit('SET_AVATAR', '')
          storage.remove(AUTHENTICATION)
          resolve()
        })
      })
    }

  }
}

export default user
