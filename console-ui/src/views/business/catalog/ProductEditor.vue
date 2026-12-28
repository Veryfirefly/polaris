<template>
  <div>
    <div class="prd-heading">
      <h1>{{ family.id ? '编辑商品' : '新增商品' }}</h1>
      <div class="prd-actions">
        <a-button @click="$emit('cancel')">取消</a-button>
        <a-button type="primary" :loading="saving" @click="save">保存商品</a-button>
      </div>
    </div>
    <section class="prd-card">
      <div class="prd-section"><h2>基本资料</h2></div>
      <div class="prd-fields">
        <label>
          商品名称 *
          <a-input v-model.trim="family.name" :max-length="96" :disabled="!groupable" placeholder="请输入商品名称" />
        </label>
        <label>
          商品类型
          <a-select v-model="family.kind" :disabled="!!family.id || !groupable" @change="changeKind">
            <a-select-option v-for="(v, k) in productTypes" :key="k">{{ v }}</a-select-option>
          </a-select>
        </label>
        <label>
          商品分类 *
          <category-cascader
            v-model="family.categoryId"
            :categories="categories"
            :disabled="!groupable"
            @input="applyTemplate"
          />
        </label>
        <label>
          品牌
          <a-select
            v-model="family.brandId"
            :disabled="!groupable"
            allow-clear
            placeholder="选择品牌"
            show-search
            option-filter-prop="children"
          >
            <a-select-option v-for="b in catalog.brands" :key="b.id" :value="b.id" :disabled="!b.enabled">
              {{ b.name }}
            </a-select-option>
          </a-select>
        </label>
        <label>
          厂家型号
          <a-input
            v-model.trim="profile.model"
            :disabled="!groupable"
            placeholder="选填，可在规格中单独设置"
            :max-length="96"
          />
        </label>
        <label v-if="goods">
          默认出库策略
          <a-select v-model="family.strategy" :disabled="!groupable">
            <a-select-option v-for="(v, k) in strategy" :key="k">{{ v }}</a-select-option>
          </a-select>
        </label>
      </div>
    </section>
    <section class="prd-card">
      <div class="prd-section">
        <h2>
          商品参数
          <small>选填，同款规格共用</small>
        </h2>
        <div v-if="groupable" class="prd-actions">
          <a @click="settings = true">管理规格属性</a>
          <a @click="settings = true">
            <a-icon type="plus" />
            添加参数
          </a>
        </div>
      </div>
      <div v-if="shared.length" class="prd-fields">
        <label v-for="a in shared" :key="a.key">
          {{ a.name }}{{ !a.enabled ? '（停用）' : '' }}
          <attribute-field
            :attribute="a"
            :value="profile.common[a.key]"
            :disabled="!groupable || !a.enabled"
            @input="setCommon(a.key, $event)"
          />
        </label>
      </div>
      <small v-else>暂无公共参数，可从分类模板选择或添加自定义参数。</small>
    </section>
    <section class="prd-card">
      <div class="prd-section">
        <h2>
          可售规格
          <small>每条规格独立计价、采购和盘点</small>
        </h2>
        <a-radio-group
          :value="multiple"
          :disabled="!groupable || !editable"
          @change="switchMode($event.target.value)"
        >
          <a-radio :value="false">单规格</a-radio>
          <a-radio :value="true">多规格</a-radio>
        </a-radio-group>
        <a-button v-if="multiple && editable && priceable" icon="plus" @click="addSku">添加规格</a-button>
      </div>
      <template v-if="multiple">
        <a-alert
          v-if="!axes.length"
          show-icon
          type="info"
          message="请在「管理规格属性」中选择区分库存的属性，如颜色或线长。"
        />
        <a-table
          :columns="columns"
          :row-key="(_, idx) => String(idx)"
          :data-source="form.items"
          :pagination="false"
          :scroll="{ x: 800 }"
        >
          <template slot="status" slot-scope="enabled">
            <product-status :enabled="enabled" />
          </template>
          <template slot="actions" slot-scope="_, r, i">
            <div class="prd-actions">
              <a @click="editSku(i)">编辑</a>
              <a @click="editSku(i)">单位与条码</a>
              <a v-if="!r.id && form.items.length > 1" @click="form.items.splice(i, 1)">移除</a>
              <a v-if="r.used && can('correct')" @click="correct(r)">纠错</a>
            </div>
          </template>
        </a-table>
      </template>
      <variant-form v-else v-bind="variantProps" :item="form.items[0]" />
    </section>

    <catalog-drawer
      v-if="settings"
      title="管理商品参数与规格"
      confirm="完成"
      @close="settings = false"
      @save="settings = false"
    >
      <div class="prd-tools">
        <a-select
          v-model="selection"
          placeholder="从属性库选择"
          style="flex: 1"
          show-search
          option-filter-prop="children"
        >
          <a-select-option v-for="a in enabledAttributes" :key="a.key" :disabled="fieldKeys.has(a.key)">
            {{ a.name }}{{ fieldKeys.has(a.key) ? '（已加入商品）' : '' }}
          </a-select-option>
        </a-select>
        <a-button :disabled="!selection" @click="addField(selection)">加入商品</a-button>
        <a-button icon="plus" type="primary" @click="custom = definition()">自定义属性</a-button>
      </div>
      <a-alert show-icon message="公共属性可选填。规格属性必须为每个 SKU 填写，组合不可重复。" />
      <div v-for="field in profile.fields" :key="field.key" class="prd-links">
        <div>
          <strong>{{ resolve(field).name }}</strong>

          <small>
            {{ types[resolve(field).type] }} {{ resolve(field).unit }} · {{ field.custom ? '自定义' : '属性库' }}
          </small>
        </div>
        <div class="prd-actions">
          <a v-if="field.custom && can('attribute')" @click="promote(field)">加入属性库</a>
          <a-radio-group :value="!!field.variant" :disabled="!editable" @change="toggle(field)">
            <a-radio :value="false">公共属性</a-radio>
            <a-radio :value="true">规格属性</a-radio>
          </a-radio-group>
          <a v-if="!field.variant && !originalKeys.includes(field.key)" @click="remove(field)">移除</a>
        </div>
      </div>
    </catalog-drawer>
    <a-modal
      v-if="custom"
      visible
      centered
      title="自定义属性"
      ok-text="添加属性"
      :width="620"
      wrap-class-name="prd-dialog"
      @cancel="custom = null"
      @ok="addCustom"
    >
      <definition-form :model="custom" />
    </a-modal>
    <catalog-drawer
      v-if="draft"
      :title="activeIndex === -1 ? '添加可售规格' : '编辑可售规格'"
      confirm="应用到商品"
      @close="draft = null"
      @save="applySku"
    >
      <a-alert v-if="draft.used" message="已发生业务的规格值请通过「规格纠错」修改。" show-icon />
      <variant-form v-bind="variantProps" :item="draft" />
    </catalog-drawer>
  </div>
</template>
<script>
import { strategy } from '../fields'
import CategoryCascader from './CategoryCascader'
import {
  definition,
  clone,
  inheritedFields,
  integerBoundsError,
  types,
  productTypes,
  newItem,
  display,
  moveField,
  serialize
} from './profile'
import AttributeField from './AttributeField'
import DefinitionForm from './DefinitionForm'
import CatalogDrawer from './CatalogDrawer'
import VariantForm from './VariantForm'
import ProductStatus from './ProductStatus'
export default {
  name: 'ProductEditor',
  components: { CategoryCascader, AttributeField, DefinitionForm, CatalogDrawer, VariantForm, ProductStatus },
  props: {
    form: { type: Object, required: true },
    catalog: { type: Object, required: true },
    library: { type: Map, required: true },
    categories: { type: Object, required: true },
    can: { type: Function, required: true },
    saving: Boolean,
    start: { type: Object, default: null }
  },
  data () {
    return {
      strategy,
      types,
      productTypes,
      settings: false,
      custom: null,
      selection: undefined,
      draft: null,
      activeIndex: -1,
      preferMulti: false,
      originalKeys: this.form.profile.fields.filter(f => f.variant).map(f => f.key),
      initial: JSON.stringify(serialize(this.form, false))
    }
  },
  computed: {
    family () {
      return this.form.family
    },
    profile () {
      return this.form.profile
    },
    goods () {
      return this.family.kind === 'GOODS'
    },
    editable () {
      return this.can('edit')
    },
    groupable () {
      return this.can('group')
    },
    priceable () {
      return this.can('price')
    },
    axes () {
      return this.profile.fields.filter(f => f.variant).map(this.resolve)
    },
    shared () {
      return this.profile.fields.filter(f => !f.variant).map(this.resolve)
    },
    multiple () {
      return this.preferMulti || this.axes.length > 0 || this.form.items.length > 1
    },
    variantProps () {
      return {
        model: this.profile.model,
        defaultStrategy: this.family.strategy,
        originalKeys: this.originalKeys,
        axes: this.axes,
        editable: this.editable,
        priceable: this.priceable,
        goods: this.goods
      }
    },
    fieldKeys () {
      return new Set(this.profile.fields.map(f => f.key))
    },
    enabledAttributes () {
      return this.catalog.attributes.filter(a => a.enabled)
    },
    columns () {
      return [
        { title: 'SKU 编码', dataIndex: 'code', customRender: v => v || '保存时生成' },
        ...this.axes.map(a => ({ title: a.name, key: a.key, customRender: (_, r) => display(a, r.values[a.key]) })),
        { title: '基础单位', dataIndex: 'units', customRender: u => u[0].name },
        {
          title: '零售价',
          key: 'price',
          customRender: (_, r) => (r.units[0].price ? '¥ ' + r.units[0].price : '待填写')
        },
        { title: '状态', dataIndex: 'enabled', width: 82, scopedSlots: { customRender: 'status' } },
        { title: '操作', width: 210, scopedSlots: { customRender: 'actions' } }
      ]
    }
  },
  created () {
    if (!this.family.id && this.family.categoryId) this.applyTemplate(this.family.categoryId)
    if (this.start && this.start.add) this.addSku()
    else if (this.multiple && this.start && this.start.id) {
      this.editSku(this.form.items.findIndex(i => i.id === this.start.id))
    }
  },
  methods: {
    definition,
    resolve (f) {
      return f.custom || this.library.get(f.key)
    },
    setCommon (key, value) {
      if (value.length) this.$set(this.profile.common, key, value)
      else this.$delete(this.profile.common, key)
    },
    changeKind (kind) {
      this.family.strategy = kind === 'SERVICE' ? null : 'BATCH'
      if (kind === 'SERVICE') {
        this.form.items.forEach(i =>
          Object.assign(i, {
            strategy: null,
            trackMaterial: false,
            certificate: false,
            warrantyMonths: 0,
            threshold: null
          })
        )
      }
    },
    applyTemplate (id) {
      const inherited = inheritedFields(this.catalog, id)
      const existing = this.family.id ? this.catalog.profiles[this.family.id].fields : []
      this.profile.fields = this.profile.fields.filter(
        f =>
          f.custom ||
          existing.some(x => x.key === f.key) ||
          this.profile.common[f.key] ||
          this.form.items.some(i => i.values[f.key])
      )
      for (const field of inherited) {
        if (!field.hidden && this.groupable && !this.fieldKeys.has(field.key) && this.library.get(field.key)?.enabled) {
          this.profile.fields.push({ key: field.key, variant: this.editable && !!field.variant })
        }
      }
    },
    addCustom () {
      if (!this.custom.name) return this.$message.warning('请填写属性名称')
      const error = integerBoundsError(this.custom)
      if (error) return this.$message.warning(error)
      this.addField(this.custom.key, this.custom)
      this.custom = null
    },
    addField (key, custom) {
      if (this.fieldKeys.has(key)) return
      this.profile.fields.push({ key, variant: false, custom })
      this.selection = undefined
    },
    promote (field) {
      const error = integerBoundsError(field.custom)
      if (error) return this.$message.warning(error)
      this.$confirm({
        title: '将该属性加入全局属性库？',
        content: '属性会立即入库，保存商品后改为引用全局定义。',
        onOk: () => {
          if (field.custom) this.$emit('promote', field)
        }
      })
    },
    toggle (field) {
      try {
        moveField(this.form, field)
        this.preferMulti = false
      } catch (e) {
        this.$message.warning(e.message)
      }
    },
    remove (f) {
      this.setCommon(f.key, [])
      this.profile.fields = this.profile.fields.filter(x => x !== f)
    },
    switchMode (multi) {
      if (!multi && (this.form.items.length > 1 || this.axes.length)) {
        this.settings = true
        return this.$message.warning('仅保留一条规格且将规格属性转为公共属性后可切换')
      }
      this.preferMulti = multi
      if (multi) this.settings = true
    },
    addSku () {
      if (!this.multiple || !this.axes.length) {
        this.settings = true
        this.preferMulti = true
        return
      }
      this.activeIndex = -1
      this.draft = newItem()
      if (!this.goods) this.draft.units[0].name = '次'
    },
    editSku (i) {
      this.activeIndex = i
      this.draft = clone(this.form.items[i])
    },
    validate (item) {
      if (this.axes.some(a => !(item.values[a.key] || []).length)) return '请填齐每个 SKU 的规格属性'
      if (!item.units[0].price || item.units.some(u => u.price != null && u.price !== '' && u.price <= 0)) {
        return '请为每个规格设置大于零的零售价'
      }
      if (item.units.some(u => !u.name || !u.factor)) return '请填写单位及换算系数'
    },
    applySku () {
      const error = this.validate(this.draft)
      if (error) return this.$message.warning(error)
      if (this.activeIndex < 0) this.form.items.push(this.draft)
      else this.$set(this.form.items, this.activeIndex, this.draft)
      this.draft = null
    },
    correct (row) {
      if (this.initial !== JSON.stringify(serialize(this.form, false))) {
        return this.$message.warning('请先保存商品修改，再进行独立纠错')
      }
      this.$emit('correct', row)
    },
    save () {
      if (!this.family.name || !this.family.categoryId) return this.$message.warning('请填写商品名称并选择分类')
      if (this.multiple && !this.axes.length) return this.$message.warning('请至少选择一项规格属性')
      for (const [i, item] of this.form.items.entries()) {
        const error = this.validate(item)
        if (error) {
          this.$message.warning(error)
          if (this.multiple) this.editSku(i)
          return
        }
      }
      const submit = () => {
        this.$emit('save', serialize(this.form, true))
      }
      const changed =
        this.family.id &&
        this.originalKeys.slice().sort().join(',') !==
          this.axes
            .map(a => a.key)
            .sort()
            .join(',')
      if (!changed) return submit()
      this.$confirm({
        title: '确认调整规格属性？',
        content:
          '影响 ' +
          this.form.items.length +
          ' 条规格，含 ' +
          this.form.items.filter(i => i.used).length +
          ' 条已有业务的规格。保留 SKU 编码、库存和历史单据。',
        onOk: submit
      })
    }
  }
}
</script>
