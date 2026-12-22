<template>
  <a-switch
    :checked="active"
    :disabled="disabled"
    :checked-children="activeText"
    :un-checked-children="inactiveText"
    @change="confirmChange"
  />
</template>

<script>
export default {
  name: 'StatusSwitch',
  props: {
    active: Boolean,
    disabled: Boolean,
    activeText: { type: String, default: '启用' },
    inactiveText: { type: String, default: '禁用' },
    subject: { type: String, required: true },
    warning: { type: String, required: true }
  },
  methods: {
    confirmChange (checked) {
      const action = checked ? '启用' : this.inactiveText
      this.$confirm({
        class: 'system-confirm',
        icon: 'exclamation-circle',
        centered: true,
        width: 460,
        title: `确认${action}该${this.subject}？`,
        content: checked ? '' : this.warning,
        okText: `确认${action}`,
        okType: checked ? 'primary' : 'danger',
        cancelText: '取消',
        onOk: () => {
          this.$emit('confirm', checked)
        }
      })
    }
  }
}
</script>

<style lang="less" scoped>
.ant-switch {
  width: 56px;
  height: 24px;

  &:not(.ant-switch-checked) { background: #9cacc0; }
  &::after { top: 2px; left: 2px; }
  &.ant-switch-checked::after { left: calc(100% - 2px); }
}
</style>
