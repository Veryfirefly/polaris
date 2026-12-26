import axios from 'axios'
import store from '@/store'
import storage from 'store'
import notification from 'ant-design-vue/es/notification'
import { VueAxios } from './axios'
import { AUTHENTICATION } from '@/store/mutation-types'

// 创建 axios 实例
const request = axios.create({
  // API 请求的默认前缀
  baseURL: process.env.VUE_APP_API_BASE_URL,
  timeout: 6000 // 请求超时时间
})

const LOGIN_PATH = '/user/login'

const isLoginRequest = config => config && /\/auth\/login(?:[?#]|$)/.test(config.url)

// 清理本地登录态并跳转登录页
const redirectToLogin = () => {
  storage.remove(AUTHENTICATION)
  store.commit('SET_AUTHENTICATION', {})
  store.commit('SET_ROLES', [])
  const redirect = window.location.pathname + window.location.search
  if (window.location.pathname.indexOf(LOGIN_PATH) === -1) {
    window.location.href = `${LOGIN_PATH}?redirect=${encodeURIComponent(redirect)}`
  }
}

// HTTP 错误: 状态码表达传输语义, 信封 message 提供可读信息
const errorHandler = (error) => {
  const response = error.response
  const login = isLoginRequest(error.config)
  if (!response) {
    if (!login) notification.error({ message: '网络异常', description: '无法连接到服务器, 请稍后重试' })
    return Promise.reject(new Error('网络异常, 请稍后重试'))
  }

  const body = response.data || {}
  const message = body.message || '请求失败'
  const status = response.status

  // 登录表单统一展示失败原因，避免重复弹窗或触发未登录跳转。
  if (login) {
    return Promise.reject(new Error(message))
  }

  if (status === 401) {
    notification.error({ message: '未认证', description: message })
    redirectToLogin()
    return Promise.reject(new Error(message))
  }

  if (status === 403) {
    notification.error({ message: '禁止访问', description: message })
    return Promise.reject(new Error(message))
  }

  if (status === 404) {
    notification.error({ message: '资源不存在', description: message })
    return Promise.reject(new Error(message))
  }

  if (status >= 500) {
    notification.error({ message: '服务异常', description: message })
    return Promise.reject(new Error(message))
  }

  // 其余 4xx(如 400 业务/参数错误): 由调用方展示
  return Promise.reject(new Error(message))
}

// request interceptor
request.interceptors.request.use(config => {
  const auth = storage.get(AUTHENTICATION)
  // token 存在时携带认证头
  if (auth && auth.token) {
    config.headers['Authorization'] = `Bearer ${auth.token}`
  }
  return config
}, errorHandler)

// response interceptor: 成功返回 data 载荷; 业务失败(code !== 0)转为 rejected
request.interceptors.response.use((response) => {
  const body = response.data
  if (body && typeof body.code === 'number') {
    if (body.code === 0) {
      return body.data
    }
    return Promise.reject(new Error(body.message || '操作失败'))
  }
  return body
}, errorHandler)

const installer = {
  vm: {},
  install (Vue) {
    Vue.use(VueAxios, request)
  }
}

export default request

export {
  installer as VueAxios,
  request as axios
}
