import { createLocalVue, mount, RouterLinkStub } from '@vue/test-utils'
import { Badge, Button, Divider, Input, Progress, Select, Table, Tooltip } from 'ant-design-vue'
import { products } from '@/api/business'
import Brands from '@/views/business/catalog/Brands.vue'
import CategoryCascader from '@/views/business/catalog/CategoryCascader.vue'
import Catalog from '@/views/business/catalog/index.vue'
import Categories from '@/views/business/catalog/Categories.vue'
import ProductStatus from '@/views/business/catalog/ProductStatus.vue'
import {
  inheritedFields,
  grouped,
  formOf,
  moveField,
  matchesAttribute,
  serialize
} from '@/views/business/catalog/profile'
import { categoryIndex, categoryOptions, filterCategories, inCategory } from '@/views/business/catalog/categoryTree'

jest.mock('@/api/business', () => ({ products: { read: jest.fn() } }))

const data = {
  categories: [
    { id: 3, name: '五孔插座', parentId: 2, enabled: true },
    { id: 1, name: '电工', enabled: true },
    { id: 2, name: '开关插座', parentId: 1, enabled: true },
    { id: 4, name: '水暖', enabled: true },
    { id: 5, name: '已停用', enabled: false }
  ],
  brands: [{ id: 1, name: '公牛' }],
  families: [{ id: 7, categoryId: 3, name: '五孔墙插', kind: 'GOODS', strategy: 'BATCH' }],
  items: [
    {
      id: 8,
      enabled: true,
      code: 'SKU-8',
      spec: '白色',
      spuId: 7,
      units: [{ name: '只', price: 15, factor: 1, barcodes: ['69000'] }]
    }
  ]
}
const index = categoryIndex(data.categories)

it.each([
  [{ enabled: true }, 'success', '启用'],
  [{ enabled: false }, 'default', '停用'],
  [{ variants: [{ enabled: true }, { enabled: false }] }, 'warning', '部分启用'],
  [{ variants: [{ enabled: true }] }, 'success', '启用'],
  [{ variants: [{ enabled: false }] }, 'default', '停用']
])('商品中心用圆点和文字区分状态 %j', (propsData, status, text) => {
  const wrapper = mount(ProductStatus, { propsData, stubs: { 'a-badge': Badge } })
  try {
    expect(wrapper.find('.ant-badge-status-' + status).exists()).toBe(true)
    expect(wrapper.text()).toBe(text)
  } finally {
    wrapper.destroy()
  }
})

it('切换品牌时分类与商品可以具有相同 ID，两个列表均正确更新且不产生重复键警告', async () => {
  const localVue = createLocalVue()
  for (const plugin of [Badge, Button, Divider, Input, Progress, Select, Table]) localVue.use(plugin)
  products.read.mockResolvedValueOnce({
    categories: data.categories,
    brands: [{ id: 2, name: '其他品牌', enabled: true }, ...data.brands],
    families: [{ ...data.families[0], id: 3, brandId: 1 }]
  })
  const error = jest.spyOn(console, 'error')
  const wrapper = mount(Brands, { localVue, mocks: { $store: { getters: { roles: [] } } } })
  try {
    await new Promise(resolve => setTimeout(resolve, 0))
    await wrapper.findAll('.prd-actions a').at(1).trigger('click')
    expect(wrapper.find('aside .prd-row').text()).toContain('五孔插座')
    expect(wrapper.find('aside .prd-links').text()).toContain('五孔墙插')
    expect(error.mock.calls.flat().join(' ')).not.toContain('Duplicate keys detected')
  } finally {
    wrapper.destroy()
    error.mockRestore()
  }
})

it('保留三级路径和上级节点，分类筛选含下级，编辑时排除自身及所有下级', () => {
  expect(index.nodes.get(3).path).toBe('电工 / 开关插座 / 五孔插座')
  const rows = filterCategories(index.roots, '五孔')
  expect(rows).toHaveLength(1)
  expect(rows[0].children[0].children[0].id).toBe(3)
  expect(inCategory(index, 3, 1)).toBe(true)
  expect(inCategory(index, 3, 4)).toBe(false)
  const choices = categoryOptions(index.roots, 2)
  expect(choices.filter(c => !c.disabled).map(c => c.value)).toEqual([1, 4])
  expect(choices[0].children).toBeUndefined()
  expect(index.roots).toHaveLength(3)
  expect(data.categories[1].children).toBeUndefined()
})

it('上级分类支持回填和清空，排除当前分类的整棵子树', async () => {
  const wrapper = mount(CategoryCascader, {
    propsData: { categories: index, value: 1, excludeId: 2, allowClear: true }
  })
  try {
    const picker = wrapper.findComponent({ name: 'ACascader' })
    expect(picker.props('value')).toEqual([1])
    expect(picker.props('options')[0].children).toBeUndefined()
    picker.vm.$emit('change', [1, 2])
    picker.vm.$emit('change', [1, 2, 3])
    picker.vm.$emit('change', [5])
    expect(wrapper.emitted('input')).toBeUndefined()
    picker.vm.$emit('change', [])
    await wrapper.setProps({ value: null })
    expect(picker.props('value')).toEqual([])
    picker.vm.$emit('change', [4])
    expect(wrapper.emitted('input')).toEqual([[null], [4]])
  } finally {
    wrapper.destroy()
  }
})

it('进入分类页时展开所有父节点，折叠再展开后保留下级展开状态', () => {
  const ctx = { tab: 'categories', categories: index }
  Categories.methods.expandAll.call(ctx)
  expect(ctx.expanded).toEqual([1, 2])
  Categories.methods.toggleCategory.call(ctx, false, { id: 1 })
  expect(ctx.expanded).toEqual([2])
  Categories.methods.toggleCategory.call(ctx, true, { id: 1 })
  expect(ctx.expanded).toEqual([2, 1])
})

it('分类搜索仅按名称过滤，品牌和分类不再复用扫码入口', () => {
  expect(filterCategories(index.roots, '69000')).toEqual([])
  expect(Categories.methods.search).toBeUndefined()
})

const catalog = {
  attributes: [],
  ...data,
  profiles: { 7: { model: 'GN-A', fields: [], common: {}, details: [{ id: 8, values: {}, model: 'GN-B' }] } },
  usage: []
}
const ctx = { categories: index, groups: grouped(catalog), keyword: '69000', showPrice: true, data: catalog }

it('商品主表直接显示公共属性，可独立展开更多，规格值仅在子表展示', async () => {
  const localVue = createLocalVue()
  for (const plugin of [Badge, Input, Select, Table, Tooltip]) localVue.use(plugin)
  products.read.mockResolvedValueOnce({
    ...catalog,
    attributes: [
      { key: 'power', name: '功率', type: 'INTEGER', unit: 'W' },
      { key: 'panel', name: '面板材质', type: 'SINGLE', options: [{ id: 'pc', label: '聚碳酸酯' }] }
    ],
    profiles: {
      7: {
        fields: [
          { key: 'power' },
          { key: 'panel' },
          { key: 'waterproof', custom: { name: '防水', type: 'BOOLEAN' } },
          { key: 'length', custom: { name: '线长', type: 'DECIMAL', unit: 'm' } },
          { key: 'holes', custom: { name: '孔数', type: 'INTEGER' } },
          { key: 'empty', custom: { name: '未填写', type: 'TEXT' } },
          { key: 'color', variant: true, custom: { name: '颜色', type: 'TEXT' } }
        ],
        common: { power: ['2500'], panel: ['pc'], waterproof: ['false'], length: ['0'], holes: ['5'], empty: [] },
        details: [{ id: 8, values: { color: ['白色'] } }]
      }
    }
  })
  const wrapper = mount(Catalog, {
    localVue,
    mocks: { $route: { query: {} }, $store: { getters: { roles: [] } } },
    stubs: { 'a-icon': true, 'a-button': true, StockLabel: true }
  })
  try {
    await new Promise(resolve => setTimeout(resolve, 0))
    expect(wrapper.find('thead').text()).toContain('公共属性')
    const cell = wrapper.find('.prd-common-attributes')
    for (const value of ['功率', '2500 W', '聚碳酸酯', '否', '0 m']) expect(cell.text()).toContain(value)
    expect(cell.text()).not.toContain('孔数')
    await cell.find('button').trigger('click')
    expect(cell.text()).toContain('孔数')
    expect(cell.text()).not.toMatch(/未填写|颜色|白色/)
    expect(wrapper.vm.expanded).toEqual([])
    await cell.find('button').trigger('click')
    expect(cell.text()).not.toContain('孔数')
    await wrapper.find('.ant-table-row-expand-icon').trigger('click')
    await new Promise(resolve => setTimeout(resolve, 0))
    expect(wrapper.find('.prd-common-attributes').text()).toContain('孔数')
    expect(wrapper.find('.prd-nested').text()).toContain('颜色 白色')
    expect(wrapper.find('.prd-nested').text()).toContain('启用')
    expect(wrapper.find('.prd-nested').text()).not.toContain('功率')
  } finally {
    wrapper.destroy()
  }
})

it('商品档案点击分类数量可筛选下级商品、空分类及全部商品', async () => {
  const localVue = createLocalVue()
  for (const plugin of [Badge, Input, Select, Tooltip]) localVue.use(plugin)
  products.read.mockResolvedValueOnce(catalog)
  const wrapper = mount(Catalog, {
    localVue,
    mocks: { $route: { query: {} }, $store: { getters: { roles: [] } } },
    stubs: { 'a-table': true, 'a-icon': true, 'a-button': true, StockLabel: true }
  })
  try {
    await new Promise(resolve => setTimeout(resolve, 0))
    const badges = wrapper.findAll('.tree-title .prd-count')
    expect(wrapper.find('.prd-all').findComponent(Tooltip).props('title')).toBe('查看全部 1 款商品')
    expect(wrapper.find('.tree-title').findComponent(Tooltip).props('title')).toBe('查看「电工」及下级分类的 1 款商品')
    await badges.at(0).trigger('click')
    expect(wrapper.find('.tree-title[aria-pressed="true"]').text()).toContain('电工')
    expect(wrapper.find('.prd-total').text()).toContain('1 款商品')
    await badges.at(3).trigger('click')
    expect(wrapper.find('.prd-total').text()).toContain('0 款商品')
    await wrapper.find('.prd-all .prd-count').trigger('click')
    expect(wrapper.find('.prd-all').attributes('aria-pressed')).toBe('true')
    expect(wrapper.find('.prd-total').text()).toContain('1 款商品')
  } finally {
    wrapper.destroy()
  }
})

it('商品分类的数量徽标保留零值和三位数，链接指向对应分类的商品档案', async () => {
  const localVue = createLocalVue()
  for (const plugin of [Badge, Button, Input, Table, Tooltip]) localVue.use(plugin)
  const families = Array.from({ length: 123 }, (_, id) => ({ id, categoryId: 3 }))
  products.read.mockResolvedValueOnce({ categories: data.categories, families })
  const wrapper = mount(Categories, {
    localVue,
    mocks: { $store: { getters: { roles: [] } } },
    stubs: { RouterLink: RouterLinkStub }
  })
  try {
    await new Promise(resolve => setTimeout(resolve, 0))
    const links = wrapper.findAllComponents(RouterLinkStub)
    const parent = links.at(0)
    expect(parent.props('to')).toEqual({ path: '/products/catalog', query: { category: 1 } })
    expect(parent.findComponent(Tooltip).props('title')).toBe('查看「电工」及下级分类的 123 款商品')
    expect(parent.text()).not.toContain('99+')
    expect(links.at(3).find('.ant-badge-count').text()).toBe('0')
  } finally {
    wrapper.destroy()
  }
})

it('扫码受分类筛选限制，型号精确查询以独立型号为准', () => {
  const run = filters => {
    const vm = { ...ctx, ...filters }
    vm.rows = Catalog.computed.rows.call(vm)
    return vm
  }
  expect(Catalog.computed.matched.call(run({ category: 1 }))).toContain('售价 ¥ 15')
  expect(Catalog.computed.matched.call(run({ category: 4 }))).toBe('')
  expect(run({ keyword: 'GN-A', exact: true }).rows).toHaveLength(0)
  expect(run({ keyword: 'GN-B', exact: true }).rows).toHaveLength(1)
})
it('继承上级默认用途，保留本级隐藏和新增配置', () => {
  const parent = { key: 'a', variant: true, hidden: false }
  const templates = [
    { categoryId: 1, fields: [parent] },
    {
      categoryId: 2,
      fields: [
        { key: 'a', hidden: true, variant: null, inherited: true },
        { key: 'b', variant: false }
      ]
    }
  ]
  const inherited = () => inheritedFields({ ...data, templates }, 3)
  expect(inherited()[0]).toMatchObject({ key: 'a', variant: true, hidden: true, source: 1 })
  parent.variant = false
  expect(inherited()[0].variant).toBe(false)
  templates[0].fields = []
  expect(inherited().map(f => f.key)).toEqual(['b'])
})
it('保留原 SKU 身份并继承公共值，值不一致时拒绝降级', () => {
  const form = formOf(ctx.groups[0])
  const field = { key: 'color', variant: false }
  form.profile.fields.push(field)
  form.profile.common.color = ['white']
  moveField(form, field)
  expect(serialize(form, true).profile.details[0]).toMatchObject({ id: 8, values: { color: ['white'] } })
  form.items.push({ values: { color: ['black'] } })
  expect(() => moveField(form, field)).toThrow()
})
it('数值与区间查询支持上下边界和枚举多选', () => {
  expect(matchesAttribute({ type: 'DECIMAL' }, ['1.8'], ['1', '1.8'])).toBe(true)
  expect(matchesAttribute({ type: 'RANGE' }, ['-15', '20'], ['21'])).toBe(false)
  expect(matchesAttribute({ type: 'MULTIPLE' }, ['a', 'b'], ['b'])).toBe(true)
})
