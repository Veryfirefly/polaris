<template>
  <section class="prd-page">
    <div class="prd-heading">
      <h1>品牌管理</h1>
      <a-button v-if="can('brand')" icon="plus" type="primary" @click="model = { enabled: true }">新增品牌</a-button>
    </div>
    <div class="prd-two">
      <div class="prd-card">
        <div class="prd-tools">
          <a-input v-model.trim="keyword" allow-clear placeholder="按品牌名称搜索" @pressEnter="selected = null" />
          <a-select v-model="state" allow-clear placeholder="全部状态">
            <a-select-option value="Y">启用</a-select-option>
            <a-select-option value="N">停用</a-select-option>
          </a-select>
          <a-button type="primary" @click="selected = null">查询</a-button>
          <a-button
            @click="
              state = undefined
              keyword = ''
              selected = null
            "
          >
            重置
          </a-button>
        </div>
        <a-table
          :loading="busy"
          row-key="id"
          :columns="columns"
          :data-source="rows"
          :row-class-name="r => (current && r.id === current.id ? 'prd-chosen' : '')"
          :pagination="{ hideOnSinglePage: true }"
          :scroll="{ x: 580 }"
        >
          <template slot="status" slot-scope="enabled">
            <product-status :enabled="enabled" />
          </template>
          <template slot="actions" slot-scope="_, row">
            <div class="prd-actions">
              <a v-if="can('brand')" @click="edit(row)">编辑</a>
              <a @click="selected = row.id">详情</a>
            </div>
          </template>
        </a-table>
        <p class="prd-total">共 {{ rows.length }} 个品牌</p>
      </div>
      <aside v-if="current" class="prd-card">
        <div class="prd-section">
          <h2>
            {{ current.name }}
            <product-status :enabled="current.enabled" />
          </h2>
          <a v-if="can('brand')" @click="edit(current)">编辑品牌</a>
        </div>
        <p class="muted">{{ current.groups.length }} 款商品 / {{ current.qty }} 个可售规格</p>
        <a-divider />
        <h3>商品分布</h3>
        <div v-for="row in breakdown" :key="'category-' + row.id" class="prd-row">
          <span>{{ row.name }}</span>
          <a-progress style="flex: 1" :percent="row.percent" stroke-color="#087c66" :show-info="false" />
          <span>{{ row.total }} 款</span>
        </div>
        <a-divider />
        <div class="prd-section">
          <h3>关联商品</h3>
          <a @click="view()">查看全部 ›</a>
        </div>
        <div v-for="g in current.groups.slice(0, 6)" :key="'product-' + g.id" class="prd-links">
          <div>
            <strong>{{ g.name }}</strong>
            <br />
            <small>{{ g.profile.model || categories.nodes.get(g.categoryId).name }}</small>
          </div>
          <a @click="view(g)">{{ g.variants.length }} 个规格 ›</a>
        </div>
        <a-empty v-if="!current.groups.length" description="暂无关联商品" />
      </aside>
    </div>
    <a-modal
      v-if="model"
      visible
      :title="model.id ? '编辑品牌' : '新增品牌'"
      :confirm-loading="saving"
      @cancel="model = null"
      @ok="persist('brands', model, () => (model = null))"
    >
      <business-fields
        :value="model"
        :fields="[
          ['name', '品牌名称'],
          ['enabled', '启用', 'bool']
        ]"
      />
    </a-modal>
  </section>
</template>
<script>
import { Empty } from 'ant-design-vue'
import { page, grouped } from './profile'
import BusinessFields from '../components/BusinessFields'
import ProductStatus from './ProductStatus'
export default {
  name: 'ProductBrands',
  components: { BusinessFields, ProductStatus, AEmpty: Empty },
  mixins: [page],
  source: '/brands',
  data: () => ({
    keyword: '',
    state: undefined,
    selected: null,
    model: null,
    columns: [
      { title: '品牌名称', dataIndex: 'name' },
      { title: '商品款数', dataIndex: 'groups', customRender: g => g.length },
      { title: '可售规格数', dataIndex: 'qty' },
      { title: '状态', dataIndex: 'enabled', width: 82, scopedSlots: { customRender: 'status' } },
      { title: '操作', scopedSlots: { customRender: 'actions' } }
    ]
  }),
  computed: {
    rows () {
      const groups = grouped(this.data)
      return this.data.brands
        .filter(
          b =>
            b.name.toLowerCase().includes(this.keyword.toLowerCase()) &&
            (!this.state || b.enabled === (this.state === 'Y'))
        )
        .map(b => {
          const list = groups.filter(g => g.brandId === b.id)
          return {
            ...b,
            groups: list,
            qty: list.reduce((sum, g) => sum + g.variants.filter(i => i.enabled).length, 0)
          }
        })
    },
    current () {
      return this.rows.find(b => b.id === this.selected) || this.rows[0]
    },
    breakdown () {
      const counts = new Map()
      this.current.groups.forEach(g => counts.set(g.categoryId, (counts.get(g.categoryId) || 0) + 1))
      return [...counts]
        .map(([id, total]) => ({
          id,
          total,
          name: this.categories.nodes.get(id).name,
          percent: Math.round((100 * total) / this.current.groups.length)
        }))
        .sort((a, b) => b.total - a.total)
    }
  },
  methods: {
    edit ({ name, id, enabled }) {
      this.model = { name, id, enabled }
    },
    view (g) {
      this.$router.push({ path: '/products/catalog', query: { brand: this.current.id, product: g && g.id } })
    }
  }
}
</script>
