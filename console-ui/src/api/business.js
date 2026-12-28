import request from '@/utils/request'

export function businessApi (context) {
  const url = '/api/' + context
  return {
    read: (path = '', params) => request({ url: url + path, method: 'get', params }),
    save: (path, data) => request({ url: url + '/' + path, method: 'post', data })
  }
}
export const products = businessApi('products')
export const purchases = businessApi('procurement')
export const inventory = businessApi('inventory')
