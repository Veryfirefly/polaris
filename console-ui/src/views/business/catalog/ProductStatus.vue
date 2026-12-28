<template>
  <a-badge class="prd-status" v-bind="badge" />
</template>
<script>
const active = { status: 'success', text: '启用' }
const inactive = { status: 'default', text: '停用' }
const partial = { status: 'warning', text: '部分启用' }

export default {
  name: 'ProductStatus',
  props: { enabled: Boolean, variants: { type: Array, default: null } },
  computed: {
    badge () {
      if (!this.variants) return this.enabled ? active : inactive
      if (this.variants.every(item => item.enabled)) return active
      return this.variants.some(item => item.enabled) ? partial : inactive
    }
  }
}
</script>
