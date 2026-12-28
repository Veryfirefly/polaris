<template>
  <a-drawer
    :title="title"
    :visible="true"
    :width="width"
    wrap-class-name="catalog-drawer"
    :mask-closable="false"
    @close="$emit('close')"
  >
    <div v-if="$slots.toolbar" class="drawer-toolbar"><slot name="toolbar" /></div>
    <div class="drawer-content"><slot /></div>
    <div class="drawer-footer">
      <slot name="footer" />
      <a-button @click="$emit('close')">{{ readonly ? '关闭' : '取消' }}</a-button>
      <a-button v-if="!readonly" type="primary" :loading="saving" @click="$emit('save')">{{ confirm }}</a-button>
    </div>
  </a-drawer>
</template>
<script>
export default {
  name: 'CatalogDrawer',
  props: {
    title: { type: String, required: true },
    width: { type: Number, default: 760 },
    confirm: { type: String, default: '保存' },
    saving: Boolean,
    readonly: Boolean
  }
}
</script>
