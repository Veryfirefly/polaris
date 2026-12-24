<template>
  <div class="record-actions">
    <button v-if="allowEdit" type="button" @click="$emit('edit')">编辑</button>
    <slot />
    <a-popconfirm
      v-if="allowDelete"
      :title="deleteTitle"
      ok-text="删除"
      ok-type="danger"
      cancel-text="取消"
      overlay-class-name="record-delete"
      placement="topRight"
      @confirm="$emit('delete')"
    >
      <button type="button" class="record-actions__delete">删除</button>
    </a-popconfirm>
  </div>
</template>

<script>
export default {
  name: 'RecordActions',
  props: {
    deleteTitle: { type: String, required: true },
    allowEdit: { type: Boolean, default: true },
    allowDelete: { type: Boolean, default: true }
  }
}
</script>

<style lang="less">
@import '~ant-design-vue/es/style/themes/default.less';

.record-actions {
  display: flex;
  align-items: center;

  button {
    padding: 0;
    color: @primary-color;
    border: 0;
    background: none;
    cursor: pointer;
    line-height: 1;

    &:hover { text-decoration: underline; }
    & + button { padding-left: 10px; margin-left: 10px; border-left: 1px solid #d7dfe9; }
    &.record-actions__delete { color: @error-color; }
  }
}

.record-delete {
  .ant-popover-inner-content { min-width: 254px; padding: 18px; }
  .ant-popover-inner { border-radius: 9px; }
  .ant-popover-message {
    padding: 0 0 18px;
    font-size: 15px;
    line-height: 24px;
    > .anticon { top: 3px; font-size: 18px; }
    &-title { padding-left: 32px; }
  }
  .ant-popover-buttons { margin: 0; }
  .ant-btn { min-width: 64px; height: 32px; }
  .ant-btn-danger { color: #fff; background: @error-color; border-color: @error-color; }
}
</style>
