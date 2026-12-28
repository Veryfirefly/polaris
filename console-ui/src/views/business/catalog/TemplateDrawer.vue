<template>
  <catalog-drawer
    title="分类属性模板"
    confirm="保存模板"
    :saving="saving"
    :readonly="!editable"
    @save="save"
    @close="$emit('close')"
  >
    <div slot="toolbar">
      <h3>{{ node.path }}</h3>
      <p class="muted">继承的属性可单独隐藏，已保存的商品参数会保留。</p>
      <div v-if="editable" class="prd-tools">
        <a-select
          v-model="pick"
          style="flex: 1"
          allow-clear
          show-search
          option-filter-prop="children"
          placeholder="从属性库中选择"
        >
          <a-select-option v-for="a in choices" :key="a.key">{{ a.name }}</a-select-option>
        </a-select>
        <a-button v-if="define" @click="$emit('define')">新建属性</a-button>
        <a-button icon="plus" type="primary" :disabled="!pick" @click="add(pick)">加入模板</a-button>
      </div>
    </div>
    <a-table row-key="key" :columns="columns" :data-source="rows" :pagination="false" :scroll="{ x: 640 }">
      <template slot="rule" slot-scope="_, row">
        <a-select v-model="row.variant" :disabled="!editable" style="width: 115px">
          <a-select-option :value="0">公共属性</a-select-option>
          <a-select-option :value="1">规格属性</a-select-option>
        </a-select>
      </template>
      <template slot="actions" slot-scope="_, r, i">
        <div v-if="editable" class="prd-actions">
          <a v-if="i" title="上移" @click="move(i, -1)"><a-icon type="arrow-up" /></a>
          <a v-if="i + 1 < rows.length" title="下移" @click="move(i, 1)"><a-icon type="arrow-down" /></a>
          <a v-if="r.source !== node.id" @click="r.hidden = !r.hidden">{{ r.hidden ? '恢复' : '隐藏' }}</a>
          <a v-else @click="rows.splice(i, 1)">移除</a>
        </div>
      </template>
    </a-table>
    <p class="prd-total">
      共 {{ rows.length }} 项属性，{{ rows.filter(f => f.source !== node.id).length }} 项来自上级分类
    </p>
  </catalog-drawer>
</template>
<script>
import CatalogDrawer from './CatalogDrawer'
import { inheritedFields } from './profile'
import { categoryIndex } from './categoryTree'
export default {
  name: 'TemplateDrawer',
  components: { CatalogDrawer },
  props: {
    catalog: { type: Object, required: true },
    node: { type: Object, required: true },
    editable: Boolean,
    define: Boolean,
    saving: Boolean
  },
  data () {
    return {
      pick: undefined,
      rows: inheritedFields(this.catalog, this.node.id).map(f => ({ ...f, variant: Number(f.variant) })),
      version: (this.catalog.templates.find(t => t.categoryId === this.node.id) || {}).version || 0
    }
  },
  computed: {
    choices () {
      return this.catalog.attributes.filter(a => a.enabled && !this.rows.some(f => f.key === a.key))
    },
    columns () {
      const nodes = categoryIndex(this.catalog.categories).nodes
      return [
        {
          title: '属性',
          dataIndex: 'key',
          customRender: key => this.catalog.attributes.find(a => a.key === key).name
        },
        {
          title: '来源',
          dataIndex: 'source',
          customRender: id => (id === this.node.id ? '当前分类' : nodes.get(id).name)
        },
        { title: '默认用途', scopedSlots: { customRender: 'rule' } },
        { title: '显示', dataIndex: 'hidden', customRender: v => (v ? '隐藏' : '显示') },
        { title: '操作', scopedSlots: { customRender: 'actions' } }
      ]
    }
  },
  methods: {
    add (key) {
      if (!this.rows.some(r => r.key === key)) {
        this.rows.push({ key, source: this.node.id, variant: 0, hidden: false })
      }
      this.pick = undefined
    },
    move (i, n) {
      const entry = this.rows.splice(i, 1)[0]
      this.rows.splice(i + n, 0, entry)
    },
    save () {
      const inherited = inheritedFields(this.catalog, this.node.id, false)
      const fields = this.rows.map(f => {
        const parent = inherited.find(p => p.key === f.key)
        return {
          key: f.key,
          variant: parent && parent.variant === !!f.variant ? null : !!f.variant,
          hidden: !!f.hidden,
          inherited: !!parent
        }
      })
      this.$emit('save', { categoryId: this.node.id, fields, version: this.version })
    }
  }
}
</script>
