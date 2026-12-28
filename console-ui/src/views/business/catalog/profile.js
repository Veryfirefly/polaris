import { catalogRows } from '../fields'
import { categoryIndex } from './categoryTree'
import { products } from '@/api/business'
import './catalog.less'
import '../controls.less'

export const types = {
  TEXT: '文本',
  INTEGER: '整数',
  DECIMAL: '小数',
  SINGLE: '单选枚举',
  MULTIPLE: '多选枚举',
  BOOLEAN: '布尔值',
  RANGE: '数值范围'
}
export const numeric = type => ['INTEGER', 'DECIMAL', 'RANGE'].includes(type)
export const validIntegerBound = value => value == null || value === '' || /^[+-]?\d+$/.test(String(value))

export function integerBoundsError (attribute) {
  if (attribute.type !== 'INTEGER') return ''
  if (!validIntegerBound(attribute.min)) return '最小值必须为整数'
  if (!validIntegerBound(attribute.max)) return '最大值必须为整数'
  return ''
}

// 连续键入 1.5 时，拦截小数点后也要拦截紧随的数字，防止拼成 15。
const rejectedFraction = new WeakSet()
export function guardInteger (event, type, previous) {
  if (type !== 'INTEGER') return true
  const { target, inputType, data } = event
  const typing = inputType === 'insertText' && target.value !== data
  if (!typing) rejectedFraction.delete(target)
  if (!rejectedFraction.has(target) && /^[+-]?\d*$/.test(target.value)) return true
  event.stopImmediatePropagation()
  target.value = previous == null ? '' : previous
  if (rejectedFraction.has(target)) return false
  if (typing) {
    rejectedFraction.add(target)
    target.addEventListener('blur', () => rejectedFraction.delete(target), { once: true })
  }
  this.$message.warning('该属性只能输入整数，请重新输入')
  return false
}

export const enumeration = type => ['SINGLE', 'MULTIPLE'].includes(type)
export const clone = value => JSON.parse(JSON.stringify(value))
export const uid = () =>
  'a' + Array.from(window.crypto.getRandomValues(new Uint32Array(4)), n => n.toString(16).padStart(8, '0')).join('')
export const definition = () => ({
  key: uid(),
  name: '',
  type: 'TEXT',
  unit: '',
  digits: 0,
  min: null,
  max: null,
  options: [],
  enabled: true,
  version: 0
})
export const productTypes = { GOODS: '实物商品', SERVICE: '服务商品' }
export const newItem = () => ({
  model: '',
  values: {},
  enabled: true,
  units: [{ name: '个', factor: 1, price: null, barcodes: [] }],
  warrantyMonths: 0,
  certificate: false,
  fractional: false,
  trackMaterial: false,
  threshold: null,
  strategy: null
})
export const emptyData = () => ({
  categories: [],
  brands: [],
  families: [],
  items: [],
  profiles: {},
  usage: [],
  attributes: [],
  templates: []
})

export const page = {
  data: () => ({ data: emptyData(), busy: false, saving: false }),
  computed: {
    categories () {
      return categoryIndex(this.data.categories)
    },
    library () {
      return new Map(this.data.attributes.map(a => [a.key, a]))
    }
  },
  created () {
    this.reload()
  },
  methods: {
    can (...actions) {
      return actions.every(a => this.$store.getters.roles.includes('biz:product:' + a))
    },
    async reload () {
      this.busy = true
      try {
        this.data = { ...emptyData(), ...(await products.read(this.$options.source || '')) }
      } catch (e) {
        this.$message.error(e.message)
      } finally {
        this.busy = false
      }
    },
    async persist (path, body, done) {
      if (this.saving) return
      this.saving = true
      try {
        const id = await products.save(path, body)
        this.$message.success('保存成功')
        await this.reload()
        if (done) done(id)
      } catch (e) {
        this.$message.error(e.message)
      } finally {
        this.saving = false
      }
    }
  }
}

// 只保存本级新增项和覆盖项。父级新增、移除或调整默认用途时，未覆盖的配置随之生效。
export function inheritedFields (data, id, includeSelf = true) {
  const node = categoryIndex(data.categories).nodes.get(id)
  if (!node) return []
  const entries = new Map()
  for (const cat of [...node.ancestors, ...(includeSelf ? [id] : [])]) {
    const template = data.templates.find(t => t.categoryId === cat)
    if (!template) continue
    const order = []
    template.fields.forEach(f => {
      const old = entries.get(f.key)
      if (f.inherited && !old) return
      entries.set(f.key, {
        ...f,
        variant: f.inherited && f.variant == null ? old.variant : f.variant,
        source: old ? old.source : cat
      })
      order.push(f.key)
    })
    if (order.length) {
      const tail = [...entries].filter(([key]) => !order.includes(key))
      tail.forEach(([key, v]) => {
        entries.delete(key)
        entries.set(key, v)
      })
    }
  }
  return [...entries.values()]
}

export function display (a, values) {
  if (!values || !values.length) return '—'
  if (enumeration(a.type)) return values.map(v => (a.options.find(o => o.id === v) || {}).label || v).join('、')
  if (a.type === 'BOOLEAN') return values[0] === 'true' ? '是' : '否'
  return values.join(' ~ ') + (a.unit ? ' ' + a.unit : '')
}
export function matchesAttribute (a, values, query) {
  if (!a || !query || !query.some(v => v !== null && v !== '' && v !== undefined)) return true
  if (!values || !values.length) return false
  if (numeric(a.type)) {
    const [lo, hi] = query
    return (!lo || Number(values[values.length - 1]) >= Number(lo)) && (!hi || Number(values[0]) <= Number(hi))
  }
  if (a.type === 'TEXT') return values[0].toLowerCase().includes(query[0].trim().toLowerCase())
  return query.every(v => values.includes(v))
}

export function grouped (data) {
  const groups = new Map(
    data.families.map(f => [
      f.id,
      { ...f, variants: [], profile: data.profiles[f.id] || { fields: [], common: {}, model: '', details: [] } }
    ])
  )
  const usage = new Map(data.usage.map(u => [u.skuId, u]))
  const definitions = new Map(data.attributes.map(a => [a.key, a]))
  for (const item of catalogRows(data)) {
    const group = groups.get(item.spuId)
    const profile = group.profile
    const detail = profile.details.find(d => d.id === item.id) || { model: '', values: {} }
    const impact = usage.get(item.id)
    const caption = profile.fields
      .filter(f => f.variant)
      .map(f => {
        const a = f.custom || definitions.get(f.key)
        return a.name + ' ' + display(a, detail.values[f.key])
      })
      .join(' · ')
    group.variants.push({
      ...item,
      ...detail,
      model: detail.model || '',
      caption: caption || item.spec,
      impact,
      used: !!(impact && impact.purchases + impact.flows + impact.other)
    })
  }
  return [...groups.values()]
}

export function formOf (group, categoryId, brandId) {
  return group
    ? clone({
        family: {
          id: group.id,
          name: group.name,
          version: group.version,
          kind: group.kind,
          strategy: group.strategy,
          categoryId: group.categoryId,
          brandId: group.brandId
        },
        profile: group.profile,
        items: group.variants
      })
    : {
        family: { name: '', kind: 'GOODS', strategy: 'BATCH', categoryId, brandId },
        profile: { model: '', common: {}, fields: [] },
        items: [newItem()]
      }
}
export function serialize (form, confirmed) {
  const items = form.items.map(
    ({
      id,
      version,
      strategy,
      enabled,
      fractional,
      trackMaterial,
      threshold,
      warrantyMonths,
      certificate,
      units
    }) => ({
      id,
      version,
      strategy: strategy || null,
      enabled,
      fractional,
      trackMaterial,
      threshold: trackMaterial ? threshold : null,
      warrantyMonths,
      certificate,
      units: units.map(u => ({ ...u, price: u.price === '' ? null : u.price }))
    })
  )
  const details = form.items.map(({ id, model, values }) => ({ id, model, values }))
  return { family: form.family, items, profile: { ...form.profile, details }, confirmed }
}
export function moveField (form, field) {
  const { key, variant } = field
  const shared = form.profile.common
  if (variant) {
    const values = form.items.map(i => i.values[key] || [])
    if (values.some(v => JSON.stringify(v) !== JSON.stringify(values[0]))) {
      throw new Error('各规格属性值不一致，无法转为公共属性')
    }
    if (values[0].length) form.profile.common = { ...shared, [key]: values[0] }
    form.items.forEach(i => {
      const copy = { ...i.values }
      delete copy[key]
      i.values = copy
    })
  } else {
    if (shared[key]) {
      form.items.forEach(i => {
        i.values = { ...i.values, [key]: [...shared[key]] }
      })
    }
    const copy = { ...shared }
    delete copy[key]
    form.profile.common = copy
  }
  field.variant = !variant
}
