// Pro Layout 的菜单图标支持 Ant 图标名或 Vue 组件，接口只保存图标名。
function outline (path) {
  return {
    functional: true,
    render: h => h('svg', {
      attrs: {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        stroke: 'currentColor',
        'stroke-width': 1.7,
        'stroke-linecap': 'round',
        'stroke-linejoin': 'round',
        'aria-hidden': true
      }
    }, [h('path', { attrs: { d: path } })])
  }
}

const products = [
  {
    route: 'BusinessProductPage',
    key: 'polaris-product',
    label: '商品档案',
    icon: outline('M12 2 3 7v10l9 5 9-5V7L12 2ZM3 7l9 5 9-5M12 12v10M7.5 4.5l9 5v3.2')
  },
  {
    route: 'ProductCategory',
    key: 'polaris-category',
    label: '商品分类',
    icon: outline('M9 3h6v5H9zM3 16h6v5H3zM15 16h6v5h-6zM12 8v4M6 16v-4h12v4')
  },
  {
    route: 'ProductBrand',
    key: 'polaris-brand',
    label: '品牌管理',
    icon: outline('M3 4a1 1 0 0 1 1-1h8l9 9a1.5 1.5 0 0 1 0 2l-7 7a1.5 1.5 0 0 1-2 0l-9-9V4ZM9 7.5a1.5 1.5 0 1 1-3 0 1.5 1.5 0 1 1 3 0ZM11 16l5-5')
  }
]

export const productIconNames = products.map(item => item.key)

export function defaultMenuIcon (name) {
  return products.find(item => item.route === name)?.key
}

export function iconLabel (type) {
  return products.find(item => item.key === type)?.label || type
}

export function iconComponent (type) {
  return products.find(item => item.key === type)?.icon
}

export function menuIcon ({ name, icon }) {
  const type = icon || defaultMenuIcon(name)
  return iconComponent(type) || type
}
