// 对整份权限目录计算闭包，搜索和折叠只影响展示。
export function changeSelection (permissions, current, ids, adding, editable) {
  const byId = new Map(permissions.map(item => [item.id, item]))
  const selected = new Set(current)
  const affected = new Set(ids)
  const queue = [...ids]
  while (queue.length) {
    const id = queue.shift()
    const related = adding
      ? (byId.get(id) || { dependencyIds: [] }).dependencyIds
      : permissions.filter(p => selected.has(p.id) && p.dependencyIds.includes(id)).map(p => p.id)
    related.forEach(key => {
      if (!affected.has(key)) {
        affected.add(key)
        queue.push(key)
      }
    })
  }
  const cascade = []
  affected.forEach(id => {
    if (selected.has(id) === adding) return
    const permission = byId.get(id)
    if (!permission || !editable(permission)) throw new Error('操作涉及只读权限，无法变更')
    if (!adding && !ids.includes(id)) cascade.push(permission.name)
    if (adding) selected.add(id)
    else selected.delete(id)
  })
  return { ids: [...selected], cascade }
}

export function groupPermissions (permissions, query, module, selected) {
  const groups = new Map()
  const keyword = query.trim().toLowerCase()
  permissions.forEach(item => {
    if (module && module !== item.module) return
    if (selected && !selected.includes(item.id)) return
    const fields = [item.name, item.entity, ...(item.externalLinks || []), ...item.apis.map(api => api.url)]
    if (!fields.some(field => field.toLowerCase().includes(keyword))) return
    if (!groups.has(item.module)) groups.set(item.module, [])
    groups.get(item.module).push(item)
  })
  return [...groups].map(([name, items]) => ({ name, items }))
}
