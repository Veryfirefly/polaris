export const options = (rows, key = 'name') => (rows || []).map(r => ({ value: r.id, label: r[key] }))
export const choices = labels => Object.keys(labels).map(value => ({ value, label: labels[value] }))
export const ticket = prefix => prefix + '-' + Date.now() + '-' + Math.floor(Math.random() * 100000)
export const strategy = { BATCH: '实际批次', FIFO: '先进先出' }

export function catalogRows (catalog) {
  const families = new Map(catalog.families.map(f => [f.id, f]))
  return catalog.items.map(item => {
    const family = families.get(item.spuId)
    const base = item.units[0]
    return {
      ...item,
      family,
      title: item.spec === '默认规格' ? family.name : family.name + ' · ' + item.spec,
      base,
      price: base.price,
      policy: strategy[item.strategy || family.strategy] || '服务'
    }
  })
}

export function matchCode (items, code) {
  if (!code) return
  for (const item of items) {
    const unit = item.code === code ? item.units[0] : item.units.find(u => u.barcodes.includes(code))
    if (unit) {
      const price = unit.price == null ? Number((item.units[0].price * unit.factor).toFixed(4)) : unit.price
      return { item, unit, price }
    }
  }
}
