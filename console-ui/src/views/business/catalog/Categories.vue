<template>
  <section class="prd-page">
    <div class="prd-heading">
      <h1>商品分类</h1>
      <div class="prd-actions">
        <a-button v-if="can('attribute')" @click="showLibrary = true">属性库</a-button>
        <a-button v-if="can('category')" type="primary" icon="plus" @click="edit()">新增顶级分类</a-button>
      </div>
    </div>
    <div class="prd-card">
      <div class="prd-tools">
        <a-input v-model.trim="keyword" placeholder="按分类名称搜索" allow-clear @pressEnter="expandAll" />
        <a-button type="primary" @click="expandAll">查询</a-button>
        <a-button
          @click="
            keyword = ''
            expandAll()
          "
        >
          重置
        </a-button>
        <div class="prd-spacer prd-actions">
          <a @click="expandAll">展开全部</a>
          <a @click="expanded = []">收起全部</a>
        </div>
      </div>
      <a-table
        :columns="columns"
        :data-source="rows"
        row-key="id"
        :loading="busy"
        :expanded-row-keys="expanded"
        :indent-size="32"
        :scroll="{ x: 850 }"
        :pagination="{ hideOnSinglePage: true }"
        @expand="toggleCategory"
      >
        <template slot="name" slot-scope="value, row">
          <strong v-if="row.children">{{ value }}</strong>
          <span v-else>{{ value }}</span>
        </template>
        <template slot="count" slot-scope="_, row">
          <router-link
            class="prd-count-link"
            :to="{ path: '/products/catalog', query: { category: row.id } }"
            :aria-label="`查看${row.name}及下级分类的 ${counts.get(row.id) || 0} 款商品`"
          >
            <product-count-badge :count="counts.get(row.id) || 0" :category="row.name" />
          </router-link>
        </template>
        <template slot="status" slot-scope="enabled">
          <product-status :enabled="enabled" />
        </template>
        <template slot="actions" slot-scope="_, row">
          <div class="prd-actions">
            <a @click="templateNode = row">属性模板</a>
            <template v-if="can('category')">
              <a v-if="row.enabled" @click="edit(null, row.id)">新增下级</a>
              <a @click="edit(row)">编辑</a>
            </template>
          </div>
        </template>
      </a-table>
      <p class="prd-total">{{ categories.roots.length }} 个顶级分类 · 共 {{ data.families.length }} 款商品</p>
    </div>
    <a-modal
      v-if="model"
      visible
      centered
      wrap-class-name="prd-dialog"
      :title="model.id ? '编辑分类' : '新增分类'"
      :confirm-loading="saving"
      @cancel="model = null"
      @ok="persist('categories', model, () => (model = null))"
    >
      <div class="prd-fields category-fields">
        <label>
          分类名称
          <a-input v-model="model.name" placeholder="请输入分类名称" />
        </label>
        <label>
          启用
          <a-switch v-model="model.enabled" />
        </label>
        <label>
          上级分类
          <category-cascader
            v-model="model.parentId"
            :categories="categories"
            :exclude-id="model.id"
            allow-clear
            placeholder="顶级分类（无上级）"
          />
        </label>
      </div>
    </a-modal>
    <template-drawer
      v-if="templateNode"
      ref="template"
      :catalog="data"
      :node="templateNode"
      :editable="can('template') && templateNode.enabled"
      :define="can('attribute')"
      :saving="saving"
      @save="saveTemplate"
      @define="showLibrary = true"
      @close="templateNode = null"
    />
    <attribute-library
      v-if="showLibrary"
      ref="attributeLibrary"
      :catalog="data"
      :create-only="!!templateNode"
      :saving="saving"
      @close="showLibrary = false"
      @save="saveAttribute"
    />
  </section>
</template>
<script>
import { page } from './profile'
import { filterCategories } from './categoryTree'
import CategoryCascader from './CategoryCascader'
import TemplateDrawer from './TemplateDrawer'
import AttributeLibrary from './AttributeLibrary'
import ProductCountBadge from './ProductCountBadge'
import ProductStatus from './ProductStatus'
export default {
  name: 'ProductCategories',
  components: { TemplateDrawer, CategoryCascader, AttributeLibrary, ProductCountBadge, ProductStatus },
  mixins: [page],
  source: '/categories',
  data: () => ({ keyword: '', model: null, expanded: [], templateNode: null, showLibrary: false }),
  computed: {
    rows () {
      return filterCategories(this.categories.roots, this.keyword)
    },
    counts () {
      const counts = new Map()
      this.data.families.forEach(f => {
        const c = this.categories.nodes.get(f.categoryId)
        if (c) [...c.ancestors, c.id].forEach(id => counts.set(id, (counts.get(id) || 0) + 1))
      })
      return counts
    },
    columns () {
      return [
        { title: '分类名称', dataIndex: 'name', width: '29%', scopedSlots: { customRender: 'name' } },
        {
          title: '上级分类路径',
          dataIndex: 'parentId',
          customRender: id => (id ? this.categories.nodes.get(id).path : '顶级分类')
        },
        { title: '商品数（含下级）', width: 150, scopedSlots: { customRender: 'count' } },
        { title: '状态', dataIndex: 'enabled', width: 82, scopedSlots: { customRender: 'status' } },
        { title: '操作', scopedSlots: { customRender: 'actions' }, width: 225 }
      ]
    }
  },
  watch: { keyword: 'expandAll', data: 'expandAll' },
  methods: {
    expandAll () {
      this.expanded = this.categories.entries.filter(c => c.children).map(c => c.id)
    },
    toggleCategory (open, { id }) {
      this.expanded = open ? [...this.expanded, id] : this.expanded.filter(k => k !== id)
    },
    edit (row, parentId) {
      this.model = row
        ? { id: row.id, name: row.name, enabled: row.enabled, parentId: row.parentId }
        : { enabled: true, parentId }
    },
    saveTemplate (t) {
      this.persist('templates', t, () => {
        this.templateNode = null
      })
    },
    saveAttribute (attribute) {
      this.persist('attributes', attribute, key => {
        if (this.$refs.attributeLibrary) this.$refs.attributeLibrary.closeEditor(attribute)
        if (!attribute.version && this.$refs.template) this.$refs.template.add(key)
      })
    }
  }
}
</script>
