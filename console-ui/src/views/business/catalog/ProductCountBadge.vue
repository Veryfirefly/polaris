<template>
  <a-tooltip :title="category ? `查看「${category}」及下级分类的 ${count} 款商品` : `查看全部 ${count} 款商品`">
    <a-badge class="prd-count" :count="count" :overflow-count="count" show-zero aria-hidden="true" />
  </a-tooltip>
</template>
<script>
export default {
  name: 'ProductCountBadge',
  props: {
    count: { type: Number, required: true },
    category: { type: String, default: '' }
  }
}
</script>
