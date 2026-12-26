<template>
  <span class="audit-request-id" :title="value">
    {{ compact ? value.slice(0, 8) + '…' + value.slice(-6) : value }}
    <button type="button" aria-label="复制请求追踪 ID" @click="copy"><a-icon type="copy" /></button>
  </span>
</template>

<script>
export default {
  name: 'RequestId',
  props: {
    value: { type: String, required: true },
    compact: Boolean
  },
  methods: {
    copy () {
      this.$copyText(this.value).then(() => this.$message.success('请求追踪 ID 已复制'))
        .catch(() => this.$message.error('复制失败，请手动复制'))
    }
  }
}
</script>

<style scoped lang="less">
.audit-request-id {
  overflow-wrap: anywhere;

  button {
    margin-left: 8px;
    padding: 2px 4px;
    background: none;
    color: #65748b;
    cursor: pointer;
    border: none;
    &:hover { color: #087c5d; }
  }
}
</style>
