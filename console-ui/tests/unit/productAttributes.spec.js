import { createLocalVue, mount } from '@vue/test-utils'
import { Alert, Badge, Button, Drawer, Icon, Input, InputNumber, Modal, Radio, Select, Switch, Table } from 'ant-design-vue'
import { webcrypto } from 'crypto'
import { readFileSync } from 'fs'
import { parseComponent } from 'vue-template-compiler'
import less from 'less'
import { products } from '@/api/business'
import Categories from '@/views/business/catalog/Categories.vue'
import ProductEditor from '@/views/business/catalog/ProductEditor.vue'
import DefinitionForm from '@/views/business/catalog/DefinitionForm.vue'
import AttributeField from '@/views/business/catalog/AttributeField.vue'
import AttributeLibrary from '@/views/business/catalog/AttributeLibrary.vue'
import TemplateDrawer from '@/views/business/catalog/TemplateDrawer.vue'
import Catalog from '@/views/business/catalog/index.vue'
import { categoryIndex } from '@/views/business/catalog/categoryTree'
import { emptyData, formOf } from '@/views/business/catalog/profile'

jest.mock('@/api/business', () => ({ products: { read: jest.fn(), save: jest.fn() } }))

const localVue = createLocalVue()
for (const plugin of [Alert, Badge, Button, Drawer, Icon, Input, InputNumber, Modal, Radio, Select, Switch, Table]) {
  localVue.use(plugin)
}

const attribute = { key: 'holes', name: '孔数', type: 'INTEGER', enabled: true, version: 0 }
const flush = () => new Promise(resolve => setTimeout(resolve, 0))

function mountEditor (catalog = {}, form = formOf()) {
  const data = { ...emptyData(), ...catalog }
  return mount(ProductEditor, {
    localVue,
    attachTo: document.body,
    propsData: {
      form,
      catalog: data,
      library: new Map(data.attributes.map(a => [a.key, a])),
      categories: categoryIndex(data.categories),
      can: () => true
    },
    stubs: { VariantForm: true, DefinitionForm: true, AttributeField: true }
  })
}

it('属性库按抽屉可用高度分页，缩放时保留浏览位置，筛选后从第一页开始', async () => {
  const attributes = Array.from({ length: 36 }, (_, i) => ({ ...attribute, name: '孔数' + i, key: 'holes' + i }))
  const wrapper = mount(AttributeLibrary, {
    localVue,
    attachTo: document.body,
    propsData: { catalog: { ...emptyData(), attributes } }
  })
  try {
    await flush()
    const table = document.querySelector('.attribute-list')
    const header = table.querySelector('.ant-table-thead')
    Object.defineProperty(header, 'offsetHeight', { value: 47 })
    Object.defineProperty(table, 'clientWidth', { value: 704 })
    const resize = async height => {
      Object.defineProperty(table, 'clientHeight', { value: height, configurable: true })
      const cell = table.querySelector('.ant-table-row td')
      cell.style.cssText = 'line-height:21px;padding:16px 12px;border-bottom:1px solid'
      window.dispatchEvent(new Event('resize'))
      await flush()
    }
    const names = () => Array.from(table.querySelectorAll('.ant-table-row td:first-child'), el => el.textContent)
    await resize(662)
    expect(names()).toHaveLength(11)
    document.querySelector('.attribute-pagination .ant-pagination-item-3').click()
    await flush()
    expect(names()[0]).toBe('孔数22')
    await resize(482)
    expect(names()).toHaveLength(8)
    expect(names()).toContain('孔数22')
    await resize(842)
    expect(names()).toHaveLength(14)
    expect(names()).toContain('孔数22')
    await wrapper.setData({ keyword: '孔数3' })
    expect(names()[0]).toBe('孔数3')
    expect(document.querySelector('.attribute-pagination .ant-pagination')).toBeNull()
    await wrapper.setData({ keyword: '' })
    expect(names()[0]).toBe('孔数0')
    await resize(240)
    expect(names()).toHaveLength(5)
  } finally {
    wrapper.destroy()
  }
})

it('属性库点击新建打开空白弹窗，取消不提交，再次打开后仅保存当前草稿', async () => {
  const previous = window.crypto
  if (!previous) window.crypto = webcrypto
  const wrapper = mount(AttributeLibrary, {
    localVue,
    attachTo: document.body,
    propsData: { catalog: emptyData() }
  })
  try {
    await flush()
    const open = async () => {
      document.querySelector('.drawer-toolbar .ant-btn-primary').click()
      await flush()
      const input = document.querySelector('.prd-dialog .definition-basic input')
      expect(input).not.toBeNull()
      expect(document.activeElement).toBe(input)
      expect(input.value).toBe('')
      return input
    }
    const draft = await open()
    draft.value = '不保存'
    draft.dispatchEvent(new Event('input'))
    document.querySelector('.prd-dialog .ant-modal-close').click()
    await flush()
    expect(wrapper.emitted('save')).toBeUndefined()
    const input = await open()
    input.value = '功率'
    input.dispatchEvent(new Event('input'))
    document.querySelector('.prd-dialog .ant-modal-footer .ant-btn-primary').click()
    await flush()
    expect(wrapper.emitted('save')).toEqual([[expect.objectContaining({ name: '功率', version: 0 })]])
  } finally {
    wrapper.destroy()
    if (!previous) delete window.crypto
  }
})

it('属性保存失败保留草稿，连续新增和编辑成功后只关闭弹窗，刷新列表并保留筛选', async () => {
  const created = { ...attribute, version: 1 }
  const edited = { ...created, name: '插孔数', version: 2 }
  products.read
    .mockResolvedValueOnce({ attributes: [] })
    .mockResolvedValueOnce({ attributes: [created] })
    .mockResolvedValueOnce({ attributes: [edited] })
  products.save.mockRejectedValueOnce(new Error('保存失败')).mockResolvedValue(attribute.key)
  const wrapper = mount(Categories, {
    localVue,
    attachTo: document.body,
    mocks: {
      $store: { getters: { roles: ['biz:product:attribute'] } },
      $message: { success: jest.fn(), error: jest.fn() },
      $confirm: ({ onOk }) => onOk()
    }
  })
  try {
    await wrapper.find('.prd-heading button').trigger('click')
    const library = wrapper.findComponent(AttributeLibrary)
    await library.setData({ keyword: '孔', type: 'INTEGER', model: { ...attribute } })
    await flush()
    const save = async () => {
      document.querySelector('.prd-dialog .ant-modal-footer .ant-btn-primary').click()
      await flush()
    }
    await save()
    expect(document.querySelector('.definition-basic input').value).toBe('孔数')
    await save()
    expect(document.querySelector('.prd-dialog')).toBeNull()
    expect(document.querySelector('.drawer-content').textContent).toContain('孔数')
    document.querySelector('.drawer-content .prd-actions a').click()
    await flush()
    const input = document.querySelector('.definition-basic input')
    input.value = '插孔数'
    input.dispatchEvent(new Event('input'))
    await save()
    expect(document.querySelector('.prd-dialog')).toBeNull()
    expect(document.querySelector('.drawer-content').textContent).toContain('插孔数')
    expect(wrapper.findComponent(AttributeLibrary).vm).toBe(library.vm)
    expect(library.vm.keyword).toBe('孔')
    expect(library.vm.type).toBe('INTEGER')
    expect(products.read).toHaveBeenCalledTimes(3)
  } finally {
    wrapper.destroy()
  }
})

async function installControlStyles () {
  const style = document.createElement('style')
  const buttons = readFileSync(require.resolve('ant-design-vue/lib/button/style/index.css'), 'utf8')
  const catalog = readFileSync(require.resolve('@/views/business/catalog/catalog.less'), 'utf8')
  const controls = readFileSync(require.resolve('@/views/business/controls.less'), 'utf8')
  style.textContent = buttons + (await less.render(catalog + controls)).css
  document.head.appendChild(style)
  return style
}

function expectDisabledColors (element) {
  const style = getComputedStyle(element)
  expect(style.backgroundColor).toBe('rgb(243, 246, 250)')
  expect(style.color).toBe('rgb(82, 102, 124)')
}

it('加入商品禁用时文字清晰，选择属性后可加入，加入后恢复禁用', async () => {
  const style = await installControlStyles()
  const wrapper = mountEditor({ attributes: [attribute] })
  try {
    await wrapper.setData({ settings: true })
    await flush()
    const button = document.querySelector('.drawer-content .prd-tools button')
    expectDisabledColors(button)
    await wrapper.setData({ selection: attribute.key })
    expect(button.disabled).toBe(false)
    button.click()
    await flush()
    expect(button.disabled).toBe(true)
    expectDisabledColors(button)
  } finally {
    wrapper.destroy()
    style.remove()
  }
})

it('加入模板按钮禁用时为浅底深色字，选中属性后恢复主色，加入后再次禁用', async () => {
  const style = await installControlStyles()
  const node = { id: 1, name: '插座' }
  const wrapper = mount(TemplateDrawer, {
    localVue,
    attachTo: document.body,
    propsData: { node, editable: true, catalog: { ...emptyData(), categories: [node], attributes: [attribute] } }
  })
  try {
    await flush()
    const button = document.querySelector('.drawer-toolbar .ant-btn-primary')
    const expectDisabled = () => {
      expect(button.disabled).toBe(true)
      expectDisabledColors(button)
    }
    expectDisabled()
    await wrapper.setData({ pick: attribute.key })
    expect(button.disabled).toBe(false)
    expect(getComputedStyle(button).backgroundColor).toBe('rgb(8, 124, 102)')
    expect(getComputedStyle(button).color).toBe('rgb(255, 255, 255)')
    button.click()
    await flush()
    expectDisabled()
  } finally {
    wrapper.destroy()
    style.remove()
  }
})

it('加载权限编辑器样式后，商品属性的名称、类型和启用开关仍对齐', async () => {
  // vue-jest 不加载页面的 Less，显式重现先访问菜单管理再打开属性库的样式环境。
  const file = require.resolve('@/views/system/components/PermissionEditor.vue')
  const { styles } = parseComponent(readFileSync(file, 'utf8'))
  const style = document.createElement('style')
  style.textContent = (await less.render(styles[0].content)).css
  document.head.appendChild(style)
  const wrapper = mount(DefinitionForm, { localVue, attachTo: document.body, propsData: { model: { ...attribute } } })
  try {
    await wrapper.vm.$nextTick()
    const labels = wrapper.element.querySelectorAll('.definition-basic label')
    expect(labels).toHaveLength(3)
    expect(new Set(Array.from(labels, label => getComputedStyle(label).marginTop)).size).toBe(1)
  } finally {
    wrapper.destroy()
    style.remove()
  }
})

it('整数边界拒绝粘贴小数和连续键入的小数部分，支持负数、零和清空', async () => {
  const model = { ...attribute, min: null, max: null }
  const warning = jest.fn()
  const wrapper = mount(DefinitionForm, { localVue, propsData: { model }, mocks: { $message: { warning } } })
  try {
    const inputs = wrapper.findAll('.definition-numbers .ant-input-number-input')
    const min = inputs.at(0)
    const max = inputs.at(1)
    await min.setValue('-12')
    await min.setValue('-1.25')
    expect(min.element.value).toBe('-12')
    expect(model.min).toBe(-12)
    await max.setValue('1')
    for (const data of ['.', '5']) {
      max.element.value += data
      await max.trigger('input', { data, inputType: 'insertText' })
    }
    expect(max.element.value).toBe('1')
    expect(model.max).toBe(1)
    expect(warning).toHaveBeenCalled()
    await max.setValue('0')
    expect(model.max).toBe(0)
    await min.setValue('')
    await min.trigger('blur')
    expect(min.element.value).toBe('')
  } finally {
    wrapper.destroy()
  }
})

it('历史小数边界原样显示，修正前禁止把整数属性保存到属性库或商品', async () => {
  const model = { ...attribute, version: 1, min: -1.25, max: 3.6 }
  const wrapper = mount(DefinitionForm, { localVue, propsData: { model } })
  const vm = { custom: model, $message: { warning: jest.fn() }, $confirm: jest.fn(), addField: jest.fn() }
  try {
    const inputs = wrapper.findAll('.definition-numbers .ant-input-number-input')
    expect(inputs.at(0).element.value).toBe('-1.25')
    expect(inputs.at(1).element.value).toBe('3.6')
    expect(wrapper.text()).toContain('最小值必须为整数')
    AttributeLibrary.methods.submit.call(vm, model)
    expect(vm.$confirm).not.toHaveBeenCalled()
    await inputs.at(0).setValue('-2')
    expect(wrapper.text()).toContain('最大值必须为整数')
    ProductEditor.methods.addCustom.call(vm)
    expect(vm.addField).not.toHaveBeenCalled()
    await inputs.at(1).setValue('4')
    ProductEditor.methods.addCustom.call(vm)
    expect(vm.addField).toHaveBeenCalledWith(attribute.key, expect.objectContaining({ min: -2, max: 4 }))
  } finally {
    wrapper.destroy()
  }
})

it('整数属性值拒绝小数，切换为小数或区间后保留小数输入', async () => {
  const wrapper = mount(AttributeField, {
    localVue,
    propsData: { attribute, value: ['2'] },
    mocks: { $message: { warning: jest.fn() } }
  })
  try {
    await wrapper.find('input').setValue('2.75')
    expect(wrapper.find('input').element.value).toBe('2')
    expect(wrapper.emitted('input')).toBeUndefined()
    for (const type of ['DECIMAL', 'RANGE']) {
      await wrapper.setProps({ attribute: { ...attribute, type } })
      await wrapper.find('input').setValue('2.75')
    }
    expect(wrapper.emitted('input')).toEqual([[['2.75']], [['2.75']]])
  } finally {
    wrapper.destroy()
  }
})

it('属性表单按类型展示数值规则和枚举选项，已引用选项只能停用', async () => {
  const model = { ...attribute, digits: 0, options: [] }
  const wrapper = mount(DefinitionForm, { localVue, propsData: { model } })
  try {
    expect(wrapper.find('.definition-numbers').text()).not.toContain('小数位数')
    expect(wrapper.findAll('.ant-input-number')).toHaveLength(2)
    await wrapper.setProps({ model: { ...model, type: 'DECIMAL' } })
    expect(wrapper.findAll('.ant-input-number')).toHaveLength(3)
    const options = [{ id: 'a', label: '白色', enabled: true }]
    await wrapper.setProps({ model: { ...model, type: 'SINGLE', options }, locked: true })
    expect(wrapper.find('.definition-numbers').exists()).toBe(false)
    expect(wrapper.find('.definition-option .ant-switch').exists()).toBe(true)
    expect(wrapper.find('.definition-option .ant-btn-link').exists()).toBe(false)
    await wrapper.setProps({ locked: false })
    await wrapper.find('.definition-option .ant-btn-link').trigger('click')
    expect(wrapper.find('.definition-option').exists()).toBe(false)
  } finally {
    wrapper.destroy()
  }
})

it('在弹窗内新增自定义参数后，当前抽屉立即显示该行', async () => {
  const wrapper = mountEditor()
  try {
    await wrapper.setData({ settings: true })
    await flush()
    await wrapper.setData({ custom: { ...attribute } })
    await flush()
    document.querySelector('.ant-modal-footer .ant-btn-primary').click()
    await flush()
    expect(document.querySelector('.drawer-content').textContent).toContain('孔数')
  } finally {
    wrapper.destroy()
  }
})

it('级联分类回填完整路径，选择上下级时按分类 ID 切换模板，停用分类不可选', async () => {
  const catalog = {
    categories: [
      { id: 1, enabled: true, name: '电工' },
      { id: 2, enabled: true, name: '开关插座', parentId: 1 },
      { id: 3, enabled: true, name: '五孔插座', parentId: 2 },
      { id: 4, enabled: false, name: '旧分类', parentId: 2 }
    ],
    attributes: [attribute],
    templates: [{ categoryId: 3, fields: [{ key: attribute.key, variant: false }] }]
  }
  const wrapper = mountEditor(catalog, formOf(null, 3))
  try {
    const picker = wrapper.findComponent({ name: 'ACascader' })
    expect(picker.props('value')).toEqual([1, 2, 3])
    expect(picker.props('showSearch')).toBe(true)
    expect(picker.props('changeOnSelect')).toBe(true)
    expect(picker.props('options')[0].children[0].children[1].disabled).toBe(true)
    expect(wrapper.vm.shared).toEqual([attribute])
    picker.vm.$emit('change', [1, 2])
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.family.categoryId).toBe(2)
    expect(wrapper.vm.shared).toEqual([])
    picker.vm.$emit('change', [1, 2, 4])
    expect(wrapper.vm.family.categoryId).toBe(2)
    picker.vm.$emit('change', [1, 2, 3])
    await flush()
    expect(wrapper.vm.family.categoryId).toBe(3)
    expect(wrapper.vm.shared).toEqual([attribute])
    expect(picker.text()).toContain('电工 / 开关插座 / 五孔插座')
  } finally {
    wrapper.destroy()
  }
})

it('已加入商品的库属性仍可见，不能重复添加，移除后可以重选', async () => {
  const wrapper = mountEditor({ attributes: [{ ...attribute, version: 1 }] })
  try {
    await wrapper.setData({ settings: true })
    await flush()
    wrapper.vm.addField(attribute.key)
    wrapper.vm.addField(attribute.key)
    await flush()
    expect(wrapper.vm.profile.fields).toHaveLength(1)
    const select = document.querySelector('.drawer-content .ant-select-selection')
    select.click()
    await flush()
    const option = () => document.querySelector('.ant-select-dropdown-menu-item')
    expect(option().textContent).toContain('孔数（已加入商品）')
    expect(option().classList.contains('ant-select-dropdown-menu-item-disabled')).toBe(true)
    wrapper.vm.remove(wrapper.vm.profile.fields[0])
    await flush()
    expect(option().textContent.trim()).toBe('孔数')
    expect(option().classList.contains('ant-select-dropdown-menu-item-disabled')).toBe(false)
  } finally {
    wrapper.destroy()
  }
})

it('加入属性库时关闭确认框，重复触发不能发送空属性', () => {
  const field = { key: attribute.key, custom: attribute }
  const persist = jest.fn((path, body, done) => done())
  const parent = { persist, $set: (obj, key, value) => { obj[key] = value } }
  const editor = {
    $confirm: jest.fn(),
    $emit (action, payload) {
      Catalog.methods[action].call(parent, payload)
      return this
    }
  }
  ProductEditor.methods.promote.call(editor, field)
  const { onOk } = editor.$confirm.mock.calls[0][0]
  expect(onOk()).toBeUndefined()
  expect(field.custom).toBeNull()
  onOk()
  expect(persist).toHaveBeenCalledTimes(1)
  expect(persist).toHaveBeenCalledWith('attributes', attribute, expect.any(Function))
})

it('编辑或停用已有属性后，确认回调不会把组件实例返回给弹窗', () => {
  const model = { ...attribute, version: 1, enabled: false }
  const vm = { impactOf: () => ({ hint: '影响范围' }), $confirm: jest.fn(), $emit: jest.fn().mockReturnThis() }
  AttributeLibrary.methods.submit.call(vm, model)
  const { onOk } = vm.$confirm.mock.calls[0][0]
  expect(onOk()).toBeUndefined()
  expect(vm.$emit).toHaveBeenCalledWith('save', model)
})
