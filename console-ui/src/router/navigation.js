export function isExternalLink (path) {
  return /^https?:\/\//i.test(path)
}

// 侧栏保留外链，Vue Router 只注册站内路径。不能让外链成为自动跳转目标。
export function internalRoutes (menus) {
  const routes = []
  for (const menu of menus) {
    if (isExternalLink(menu.path)) continue
    if (!menu.children) {
      routes.push(menu)
      continue
    }
    const children = internalRoutes(menu.children)
    if (!children.length) continue
    const preferred = children.find(child => child.path === menu.redirect && !child.hidden)
    const first = preferred || children.find(child => !child.hidden) || children[0]
    routes.push({ ...menu, children, redirect: first.redirect || first.path })
  }
  return routes
}
