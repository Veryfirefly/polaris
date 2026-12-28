<template>
  <a-cascader
    :value="path"
    :options="options"
    :disabled="disabled"
    :allow-clear="allowClear"
    change-on-select
    :show-search="true"
    :placeholder="placeholder"
    popup-class-name="prd-category-menu"
    @change="select"
  />
</template>
<script>
import { Cascader } from 'ant-design-vue'
import { categoryOptions, inCategory } from './categoryTree'

export default {
  name: 'CategoryCascader',
  components: { ACascader: Cascader },
  props: {
    categories: { type: Object, required: true },
    value: { type: Number, default: null },
    excludeId: { type: Number, default: null },
    disabled: Boolean,
    allowClear: Boolean,
    placeholder: { type: String, default: '请选择或搜索商品分类' }
  },
  computed: {
    options () {
      return categoryOptions(this.categories.roots, this.excludeId)
    },
    path () {
      const node = this.categories.nodes.get(this.value)
      return node ? [...node.ancestors, node.id] : []
    }
  },
  methods: {
    select (path) {
      if (this.disabled) return
      if (!path.length) {
        if (this.allowClear) this.$emit('input', null)
        return
      }
      const id = path[path.length - 1]
      if (id === this.value || !this.categories.nodes.get(id)?.enabled) return
      if (this.excludeId != null && inCategory(this.categories, id, this.excludeId)) return
      this.$emit('input', id)
    }
  }
}
</script>
