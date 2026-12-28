// 分类接口返回平铺数据，按 ID 建立树并保留各层原有顺序。
export function categoryIndex (categories) {
  const nodes = new Map(categories.map(row => [row.id, { ...row }]))
  const roots = []
  for (const node of nodes.values()) {
    const parent = nodes.get(node.parentId)
    if (parent) {
      if (!parent.children) parent.children = []
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  }
  const entries = []
  function visit (node, ancestors) {
    node.path = [...ancestors.map(a => a.name), node.name].join(' / ')
    node.ancestors = ancestors.map(a => a.id)
    entries.push(node)
    if (node.children) node.children.forEach(child => visit(child, [...ancestors, node]))
  }
  roots.forEach(root => visit(root, []))
  return { roots, nodes, entries }
}

export function categoryOptions (nodes, excludeId) {
  return nodes.filter(node => node.id !== excludeId).map(node => {
    const option = {
      value: node.id,
      label: node.enabled ? node.name : node.name + '（停用）',
      disabled: !node.enabled
    }
    // 停用的上级仍可展开，便于选择其中已启用的下级。
    if (node.children) {
      const children = categoryOptions(node.children, excludeId)
      if (children.length) option.children = children
      if (children.some(child => !child.disabled)) option.disabled = false
    }
    return option
  })
}

// 命中下级时保留完整上级路径，命中父级时展示其全部下级。
export function filterCategories (nodes, keyword) {
  const search = keyword.trim().toLowerCase()
  if (!search) return nodes
  return nodes.reduce((result, node) => {
    if (node.name.toLowerCase().includes(search)) {
      result.push(node)
    } else if (node.children) {
      const children = filterCategories(node.children, search)
      if (children.length) result.push({ ...node, children })
    }
    return result
  }, [])
}

export function inCategory (index, categoryId, parentId) {
  if (parentId == null || categoryId === parentId) return true
  const node = index.nodes.get(categoryId)
  return Boolean(node && node.ancestors.includes(parentId))
}
