export const types = ['目录', '菜单', '接口']
export const icons = ['folder', 'layout', 'code']

export function menuTree (records, { keyword = '', type } = {}) {
  const nodes = new Map(records.map(node => [node.id, { ...node, children: [] }]))
  const roots = []
  nodes.forEach(node => {
    const parent = nodes.get(node.parentId)
    if (parent) parent.children.push(node)
    else roots.push(node)
  })
  const search = keyword.trim().toLowerCase()
  function visit (node) {
    const match = (type == null || type === node.type) &&
      [node.title, node.name, node.path, node.url, node.permissionCode].some(value =>
        value && value.toLowerCase().includes(search))
    node.childCount = node.children.length
    node.children = node.children.filter(visit)
    return match || node.children.length
  }
  return roots.filter(visit)
}

export function flatten (nodes, expanded, parents = [], prefix = '') {
  const rows = []
  nodes.forEach((node, index) => {
    const last = index === nodes.length - 1
    const label = prefix + node.title
    rows.push({ ...node, parents, last, label })
    if (!expanded || expanded.includes(node.id)) {
      rows.push(...flatten(node.children || [], expanded, [...parents, !last], label + ' / '))
    }
  })
  return rows
}

export function overlaps (a, b) {
  if (a.type !== 2 || a.method !== b.method || a.id === b.id || !a.url || !b.url) return false
  const left = a.url.split('/')
  const right = b.url.split('/')
  for (let i = 1; i < Math.max(left.length, right.length); i++) {
    const x = left[i]
    const y = right[i]
    if (x === '**' || y === '**') return true
    if (!x || !y) return false
    if (x !== y && ![x, y].some(part => part === '*' || part.startsWith('{'))) return false
  }
  return true
}
