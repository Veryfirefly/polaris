<template>
  <div>
    <catalog-drawer v-if="!createOnly" title="属性库" readonly @close="$emit('close')">
      <div slot="toolbar" class="prd-tools">
        <a-input v-model.trim="keyword" allow-clear placeholder="搜索属性名称" />
        <a-select v-model="type" allow-clear placeholder="全部类型">
          <a-select-option v-for="(name, key) in types" :key="key">{{ name }}</a-select-option>
        </a-select>
        <a-button class="prd-spacer" type="primary" icon="plus" @click="model = definition()">新建属性</a-button>
      </div>
      <a-table
        ref="table"
        class="attribute-list"
        row-key="key"
        :pagination="false"
        :columns="columns"
        :data-source="pageRows"
        :scroll="{ x: 610 }"
        @hook:mounted="observeTable"
      >
        <template slot="status" slot-scope="enabled">
          <product-status :enabled="enabled" />
        </template>
        <template slot="action" slot-scope="_, row">
          <div class="prd-actions">
            <a @click="model = clone(row)">编辑</a>
            <a @click="submit({ ...row, enabled: !row.enabled })">{{ row.enabled ? '停用' : '启用' }}</a>
          </div>
        </template>
      </a-table>
      <div slot="footer" class="attribute-pagination">
        <span>共 {{ rows.length }} 条</span>
        <a-pagination
          :current="currentPage"
          :page-size="pageSize"
          :total="rows.length"
          :simple="compact"
          hide-on-single-page
          @change="changePage"
        />
      </div>
    </catalog-drawer>
    <a-modal
      v-if="model"
      visible
      centered
      :title="model.version ? '编辑属性' : '新建属性'"
      :width="620"
      wrap-class-name="prd-dialog"
      ok-text="保存属性"
      :confirm-loading="saving"
      :mask-closable="false"
      @cancel="!saving && closeEditor(model)"
      @ok="submit(model)"
    >
      <definition-form :model="model" :locked="impact.locked" />
      <a-alert v-if="model.version" type="warning" show-icon message="变更影响" :description="impact.hint" />
    </a-modal>
  </div>
</template>
<script>
import { Pagination } from 'ant-design-vue'
import CatalogDrawer from './CatalogDrawer'
import DefinitionForm from './DefinitionForm'
import ProductStatus from './ProductStatus'
import { types, clone, definition, inheritedFields, integerBoundsError } from './profile'

// 以单行文字和单元格间距计算行高，长属性名换行不改变其他页的容量。
function singleRowHeight (table) {
  const cell = table.querySelector('.ant-table-row td')
  if (!cell) return 54
  const style = getComputedStyle(cell)
  const height = ['lineHeight', 'paddingTop', 'paddingBottom', 'borderBottomWidth']
    .reduce((sum, key) => sum + parseFloat(style[key]), 0)
  return height || 54
}

export default {
  name: 'AttributeLibrary',
  components: { CatalogDrawer, DefinitionForm, ProductStatus, APagination: Pagination },
  props: { catalog: { type: Object, required: true }, saving: Boolean, createOnly: Boolean },
  data () {
    return {
      keyword: '',
      type: undefined,
      types,
      model: this.createOnly ? definition() : null,
      pageSize: 10,
      firstIndex: 0,
      compact: false
    }
  },
  computed: {
    rows () {
      return this.catalog.attributes.filter(
        a => (!this.type || a.type === this.type) && a.name.toLowerCase().includes(this.keyword.toLowerCase())
      )
    },
    currentPage () {
      const lastPage = Math.max(1, Math.ceil(this.rows.length / this.pageSize))
      return Math.min(lastPage, Math.floor(this.firstIndex / this.pageSize) + 1)
    },
    pageRows () {
      const start = (this.currentPage - 1) * this.pageSize
      return this.rows.slice(start, start + this.pageSize)
    },
    columns () {
      return [
        { title: '属性名称', dataIndex: 'name' },
        { title: '数据类型', dataIndex: 'type', width: 100, customRender: t => types[t] },
        { title: '单位', dataIndex: 'unit', width: 80, customRender: v => v || '—' },
        { title: '使用商品', width: 96, customRender: (_, r) => this.usage(r.key) + ' 款' },
        { title: '状态', dataIndex: 'enabled', width: 82, scopedSlots: { customRender: 'status' } },
        { title: '操作', width: 110, scopedSlots: { customRender: 'action' } }
      ]
    },
    impact () {
      return this.model?.version ? this.impactOf(this.model.key) : { locked: false }
    }
  },
  watch: {
    keyword: 'resetPage',
    type: 'resetPage'
  },
  beforeDestroy () {
    if (this.tableObserver) this.tableObserver.disconnect()
    window.removeEventListener('resize', this.fitPage)
  },
  methods: {
    definition,
    clone,
    observeTable () {
      this.fitPage()
      if (window.ResizeObserver) {
        this.tableObserver = new window.ResizeObserver(this.fitPage)
        this.tableObserver.observe(this.$refs.table.$el)
      } else {
        window.addEventListener('resize', this.fitPage)
      }
    },
    fitPage () {
      const table = this.$refs.table?.$el
      if (!table?.clientHeight) return
      const header = table.querySelector('.ant-table-thead')
      const body = table.querySelector('.ant-table-body')
      const scrollbar = body.offsetHeight - body.clientHeight
      const available = table.clientHeight - header.offsetHeight - scrollbar
      this.pageSize = Math.max(5, Math.floor(available / singleRowHeight(table)))
      this.compact = table.clientWidth < 560
    },
    resetPage () {
      this.changePage(1)
    },
    changePage (page) {
      this.firstIndex = (page - 1) * this.pageSize
      if (this.$refs.table) this.$refs.table.$el.scrollTop = 0
    },
    usage (key) {
      return Object.values(this.catalog.profiles).filter(p => p.fields.some(f => f.key === key)).length
    },
    impactOf (key) {
      const linked = this.catalog.categories.filter(c => inheritedFields(this.catalog, c.id).some(f => f.key === key)).length
      const used = this.usage(key)
      const locked = !!(linked || used)
      const lock = locked ? '已被引用，类型和单位已锁定。' : ''
      const hint = `关联 ${linked} 个分类、${used} 款商品。${lock}保存前将校验已有属性值，停用后保留历史资料。`
      return { locked, hint }
    },
    closeEditor (model) {
      if (model !== this.model) return
      if (this.createOnly) this.$emit('close')
      else this.model = null
    },
    submit (model) {
      if (this.saving) return
      if (!model.name) return this.$message.warning('请填写属性名称')
      const error = integerBoundsError(model)
      if (error) return this.$message.warning(error)
      const save = () => {
        this.$emit('save', model)
      }
      if (!model.version) return save()
      const { hint } = model === this.model ? this.impact : this.impactOf(model.key)
      this.$confirm({ title: '确认修改属性「' + model.name + '」？', content: hint, onOk: save })
    }
  }
}
</script>
