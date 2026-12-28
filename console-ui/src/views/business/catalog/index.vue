<template>
  <section class="prd-page">
    <product-editor
      v-if="form"
      :form="form"
      :catalog="data"
      :library="library"
      :categories="categories"
      :can="can"
      :saving="saving"
      :start="start"
      @cancel="form = null"
      @save="save"
      @promote="promote"
      @correct="correct(active, $event)"
    />
    <template v-else>
      <div class="prd-heading">
        <h1>商品档案</h1>
        <a-button v-if="can('group', 'edit', 'price')" type="primary" icon="plus" @click="edit()">新增商品</a-button>
      </div>
      <div class="prd-list">
        <aside class="prd-card prd-tree">
          <div class="prd-section"><h3>商品分类</h3></div>
          <a-input v-model.trim="treeKey" allow-clear placeholder="搜索分类名称" />
          <div style="margin-top: 16px">
            <button
              type="button"
              class="prd-all"
              :aria-pressed="String(!category)"
              :aria-label="`全部商品，${groups.length} 款`"
              @click="category = undefined"
            >
              全部商品
              <product-count-badge :count="groups.length" />
            </button>
          </div>
          <a-tree
            v-if="tree.length"
            :key="treeKey + '-' + data.categories.length"
            default-expand-all
            :selected-keys="category ? [String(category)] : []"
            :tree-data="tree"
            @select="keys => (category = Number(keys[0]) || undefined)"
          >
            <template slot="branch" slot-scope="node">
              <button
                type="button"
                class="tree-title"
                :aria-label="`${node.label}，${node.total} 款商品`"
                :aria-pressed="String(node.key === String(category))"
              >
                <span>{{ node.label }}</span>
                <product-count-badge :count="node.total" :category="node.label" />
              </button>
            </template>
          </a-tree>
          <a-empty v-else description="暂无匹配分类" />
          <template v-if="can('categories')">
            <a-divider />
            <a @click="$router.push('/products/categories')">管理分类 ›</a>
          </template>
        </aside>
        <div class="prd-card">
          <div class="prd-tools">
            <a-input
              v-model.trim="keyword"
              allow-clear
              placeholder="商品名称、型号、SKU 编码或条形码"
              @pressEnter="search"
            />
            <a-select v-model="brand" placeholder="全部品牌" allow-clear show-search option-filter-prop="children">
              <a-select-option v-for="b in data.brands" :key="b.id" :value="b.id">{{ b.name }}</a-select-option>
            </a-select>
            <a-select v-model="state" allow-clear placeholder="全部状态">
              <a-select-option value="Y">启用</a-select-option>
              <a-select-option value="N">停用</a-select-option>
            </a-select>
            <a-button type="primary" @click="search">查询</a-button>
            <a-button @click="reset">重置</a-button>
            <a @click="advanced = !advanced">
              {{ advanced ? '收起筛选' : '更多筛选' }}
              <a-icon :type="advanced ? 'up' : 'down'" />
            </a>
          </div>
          <div v-if="advanced" class="prd-tools">
            <a-checkbox v-model="exact">精确匹配厂家型号</a-checkbox>
            <a-select
              v-model="key"
              placeholder="选择筛选属性"
              show-search
              option-filter-prop="children"
              allow-clear
              @change="value = []"
            >
              <a-select-option v-for="a in filters" :key="a.key">{{ a.name }}</a-select-option>
            </a-select>
            <div v-if="filter" style="flex: 1; min-width: 200px">
              <attribute-field v-model="value" :attribute="filter" filter />
            </div>
          </div>
          <a-alert v-if="matched" style="margin-bottom: 16px" type="info" show-icon :message="matched" />
          <div class="prd-section">
            <h2>
              {{ current ? current.name : '全部商品' }}
              <small>{{ current ? '含下级分类 · ' : '' }}{{ rows.length }} 款商品</small>
            </h2>
            <small>展开商品查看规格</small>
          </div>
          <a-table
            class="prd-product-table"
            row-key="id"
            :loading="busy"
            :columns="columns"
            :data-source="rows"
            :pagination="{ pageSize: 8, hideOnSinglePage: true }"
            :expanded-row-keys="expanded"
            @expand="expand"
          >
            <template slot="name" slot-scope="name, g">
              <a @click="expand(!expanded.includes(g.id), g)">
                <strong>{{ name }}</strong>
              </a>
              <div>
                <small>{{ categories.nodes.get(g.categoryId).name }}</small>
              </div>
              <product-common-attributes
                v-if="isMobile"
                :profile="g.profile"
                :library="library"
                :expanded="expanded.includes(g.id)"
              />
            </template>
            <template slot="attributes" slot-scope="_, g">
              <product-common-attributes :profile="g.profile" :library="library" :expanded="expanded.includes(g.id)">
                <span class="muted">—</span>
              </product-common-attributes>
            </template>
            <template slot="status" slot-scope="_, g">
              <product-status :variants="g.variants" />
            </template>
            <template slot="actions" slot-scope="_, g">
              <div class="prd-actions">
                <a v-if="writable" @click="edit(g)">编辑</a>
                <a
                  v-if="can('edit', 'price') && (can('group') || g.profile.fields.some(f => f.variant))"
                  @click="edit(g, { add: true })"
                >
                  加规格
                </a>
                <a v-if="!writable" @click="expand(!expanded.includes(g.id), g)">详情</a>
              </div>
            </template>
            <template slot="expandedRowRender" slot-scope="g">
              <div class="prd-nested">
                <a-table row-key="id" :columns="subcolumns" :data-source="g.variants" :pagination="false">
                  <template slot="status" slot-scope="_, variant">
                    <product-status :enabled="variant.enabled" />
                  </template>
                  <template slot="action" slot-scope="_, r">
                    <div class="prd-actions">
                      <a v-if="writable" @click="edit(g, r)">编辑</a>
                      <a
                        v-if="can('label')"
                        @click="
                          $refs.label.show({
                            ...r,
                            title: g.name + (r.caption === '默认规格' ? '' : ' · ' + r.caption)
                          })
                        "
                      >
                        标签
                      </a>
                      <a v-if="can('correct') && r.used" @click="correct(g, r)">纠错</a>
                    </div>
                  </template>
                </a-table>
              </div>
            </template>
          </a-table>
          <p class="prd-total">共 {{ rows.length }} 款商品</p>
        </div>
      </div>
    </template>
    <stock-label ref="label" />
    <correction-drawer
      v-if="correction"
      :group="active"
      :row="correction"
      :library="library"
      :saving="saving"
      @close="correction = null"
      @save="submitCorrection"
    />
  </section>
</template>
<script>
import { Empty, Tree } from 'ant-design-vue'
import { matchCode } from '../fields'
import { page, formOf, grouped, matchesAttribute } from './profile'
import { filterCategories, inCategory } from './categoryTree'
import ProductEditor from './ProductEditor'
import ProductCommonAttributes from './ProductCommonAttributes'
import ProductCountBadge from './ProductCountBadge'
import ProductStatus from './ProductStatus'
import AttributeField from './AttributeField'
import CorrectionDrawer from './CorrectionDrawer'
import StockLabel from '../components/StockLabel'

export default {
  name: 'ProductCatalog',
  components: {
    AEmpty: Empty,
    ATree: Tree,
    ProductEditor,
    ProductCommonAttributes,
    ProductCountBadge,
    ProductStatus,
    AttributeField,
    CorrectionDrawer,
    StockLabel
  },
  mixins: [page],
  data () {
    const { brand, category, product } = this.$route.query
    return {
      keyword: '',
      treeKey: '',
      brand: Number(brand) || undefined,
      category: Number(category) || undefined,
      product: Number(product) || undefined,
      state: undefined,
      exact: false,
      key: undefined,
      value: [],
      advanced: false,
      expanded: product ? [Number(product)] : [],
      showPrice: false,
      form: null,
      start: null,
      active: null,
      correction: null
    }
  },
  computed: {
    isMobile () {
      return this.$store.getters.isMobile
    },
    writable () {
      return ['group', 'edit', 'price'].some(k => this.can(k))
    },
    groups () {
      return grouped(this.data)
    },
    current () {
      return this.categories.nodes.get(this.category)
    },
    tree () {
      const map = nodes =>
        nodes.map(c => ({
          key: String(c.id),
          label: c.name,
          total: this.groups.filter(g => inCategory(this.categories, g.categoryId, c.id)).length,
          scopedSlots: { title: 'branch' },
          children: c.children ? map(c.children) : []
        }))
      return map(filterCategories(this.categories.roots, this.treeKey))
    },
    filters () {
      const fields = new Map(this.library)
      this.groups.forEach(g => g.profile.fields.filter(f => f.custom).forEach(f => fields.set(f.key, f.custom)))
      return [...fields.values()]
    },
    filter () {
      return this.filters.find(a => a.key === this.key)
    },
    rows () {
      const q = this.keyword.toLowerCase()
      return this.groups.filter(
        g =>
          (!this.product || this.product === g.id) &&
          (!this.brand || this.brand === g.brandId) &&
          inCategory(this.categories, g.categoryId, this.category) &&
          g.variants.some(v => {
            if (this.state && v.enabled !== (this.state === 'Y')) return false
            const model = v.model || g.profile.model || ''
            if (
              q &&
              (this.exact
                ? model.toLowerCase() !== q
                : ![g.name, model, v.caption, v.code, ...v.units.flatMap(u => u.barcodes)].some(t =>
                    t.toLowerCase().includes(q)
                  ))
            ) {
              return false
            }
            return matchesAttribute(this.filter, v.values[this.key] || g.profile.common[this.key], this.value)
          })
      )
    },
    matched () {
      if (!this.showPrice || this.exact) return ''
      const match = matchCode(
        this.rows
          .flatMap(g => g.variants)
          .filter(
            i =>
              (!this.state || i.enabled === (this.state === 'Y')) &&
              matchesAttribute(
                this.filter,
                i.values[this.key] || this.data.profiles[i.spuId].common[this.key],
                this.value
              )
          ),
        this.keyword
      )
      return match
        ? [match.item.title, match.unit.name, '换算数量 ' + match.unit.factor, '售价 ¥ ' + match.price].join('  ·  ')
        : ''
    },
    columns () {
      return [
        {
          title: '商品名称',
          dataIndex: 'name',
          width: this.isMobile ? 252 : '12%',
          scopedSlots: { customRender: 'name' }
        },
        {
          title: '品牌 / 型号',
          key: 'brand',
          width: this.isMobile ? undefined : '16%',
          customRender: (_, g) =>
            [(this.data.brands.find(b => b.id === g.brandId) || {}).name || '—', g.profile.model || '—'].join(' / ')
        },
        !this.isMobile && {
          title: '公共属性',
          key: 'attributes',
          scopedSlots: { customRender: 'attributes' }
        },
        { title: '规格数', dataIndex: 'variants', width: 64, customRender: v => v.length + ' 个' },
        {
          title: '零售价',
          key: 'price',
          width: 106,
          customRender: (_, g) => {
            const prices = g.variants.map(i => i.price)
            return prices.length ? '¥ ' + [...new Set([Math.min(...prices), Math.max(...prices)])].join(' – ') : '—'
          }
        },
        { title: '状态', key: 'state', width: 88, scopedSlots: { customRender: 'status' } },
        { title: '操作', scopedSlots: { customRender: 'actions' }, width: 108 }
      ].filter(Boolean)
    },
    subcolumns () {
      return [
        { title: '可售规格', dataIndex: 'caption', customRender: s => (s === '默认规格' ? '单规格' : s) },
        { title: 'SKU 编码', dataIndex: 'code', width: 165 },
        { title: '型号', dataIndex: 'model', customRender: (s, r) => s || this.data.profiles[r.spuId].model || '—' },
        { title: '基础单位', dataIndex: 'base.name' },
        { title: '零售价', dataIndex: 'price', customRender: p => '¥ ' + p },
        { title: '出库策略', dataIndex: 'policy' },
        { title: '状态', dataIndex: 'enabled', width: 82, scopedSlots: { customRender: 'status' } },
        { title: '操作', width: 130, scopedSlots: { customRender: 'action' } }
      ]
    }
  },
  watch: {
    keyword () {
      this.showPrice = false
    }
  },
  methods: {
    search () {
      this.showPrice = true
      if (this.keyword && this.rows.length === 1) this.expanded = [this.rows[0].id]
    },
    reset () {
      Object.assign(this, {
        keyword: '',
        treeKey: '',
        exact: false,
        category: undefined,
        product: undefined,
        brand: undefined,
        state: undefined,
        key: undefined,
        value: [],
        expanded: [],
        showPrice: false
      })
      if (Object.keys(this.$route.query).length) this.$router.replace({ path: this.$route.path })
    },
    expand (open, row) {
      this.expanded = open ? [...new Set([...this.expanded, row.id])] : this.expanded.filter(id => id !== row.id)
    },
    edit (group, start) {
      this.active = group
      this.form = formOf(group, this.category, this.brand)
      this.start = start
    },
    save (payload) {
      const path = this.can('group') ? 'spu' : this.can('edit') ? 'sku' : 'price'
      this.persist(path, payload, id => {
        this.form = null
        this.reset()
        this.expanded = [id]
      })
    },
    correct (group, row) {
      this.active = group
      this.correction = row
    },
    submitCorrection (body) {
      this.persist('corrections', body, () => {
        this.correction = null
        this.form = null
        this.expanded = [body.spuId]
      })
    },
    promote (field) {
      this.persist('attributes', field.custom, () => {
        this.$set(field, 'custom', null)
      })
    }
  }
}
</script>
