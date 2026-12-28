export function demandRows (all, line) {
  const rows = new Map()
  for (const entry of all.filter(d => d.skuId === line.skuId)) {
    const row = rows.get(entry.id) || { ...entry, pending: 0, other: 0 }
    if (entry.orderLineId === line.orderLineId) row.pending += Number(entry.pending)
    else row.other += Number(entry.pending)
    rows.set(entry.id, row)
  }
  return [...rows.values()].filter(r => r.shortage > r.other)
}

export function distribute (rows, line, continuous) {
  let available = line.actual == null ? line.qty * line.factor : line.actual
  const amounts = {}
  for (const row of rows) {
    const qty = continuous && row.pending > available ? 0 : Math.min(row.pending, available)
    if (qty > 0) amounts[row.id] = qty
    available = Number((available - qty).toFixed(6))
  }
  return amounts
}
