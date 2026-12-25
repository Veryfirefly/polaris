<template>
  <a-modal
    wrap-class-name="system-editor"
    :title="title"
    :visible="visible"
    :width="width"
    :confirm-loading="submitting"
    ok-text="确定"
    cancel-text="取消"
    centered
    destroy-on-close
    @ok="$emit('ok')"
    @cancel="$emit('cancel')"
  >
    <slot />
  </a-modal>
</template>

<script>
export default {
  name: 'EditorModal',
  props: {
    title: { type: String, required: true },
    visible: Boolean,
    submitting: Boolean,
    width: { type: Number, default: 640 }
  }
}
</script>

<style lang="less">
.system-editor {
  .ant-modal-content { border-radius: 12px; overflow: hidden; }
  .ant-modal-header { padding: 18px 24px 17px; }
  .ant-modal-title { font-size: 18px; font-weight: 600; line-height: 28px; }
  .ant-modal-close-x { width: 64px; height: 64px; line-height: 64px; }
  .ant-modal-body { padding: 22px 40px 15px 24px; }
  .ant-form-item {
    display: flex;
    margin-bottom: 20px;

    &:last-child { margin-bottom: 0; }
    &::before, &::after { display: none; }
  }
  .ant-form-item-label {
    flex: 0 0 96px;
    margin-right: 16px;
    padding: 0;
    text-align: right;
    line-height: 36px;
    label::after { display: none; }
  }

  .ant-form-item-control-wrapper { flex: 1; min-width: 0; }
  .ant-form-item-control { line-height: 36px; }
  .ant-form-item-children { display: block; }
  .ant-input[disabled] { background-color: #f4f7fa; color: #65748b; }
  input.ant-input { height: 36px; }
  textarea.ant-input { display: block; min-height: 82px; margin-bottom: 8px; }
  .ant-select, .ant-input-password { display: block; }
  .ant-select-selection--multiple {
    min-height: 36px;
    padding-bottom: 0;
    .ant-select-selection__rendered { margin: 0 8px; }
    .ant-select-selection__placeholder { line-height: 20px; }
  }
  .ant-select-selection--multiple .ant-select-selection__choice {
    height: 26px;
    line-height: 24px;
    margin: 4px 6px 4px 0;
    padding: 0 24px 0 10px;
    border: 0;
    border-radius: 4px;
    background: #eff4f9;
    font-size: 13px;
  }

  .ant-modal-footer {
    padding: 16px 24px;
    .ant-btn { min-width: 72px; height: 36px; }
    .ant-btn + .ant-btn { margin-left: 10px; }
  }

  @media (max-width: 576px) {
    .ant-modal-body { padding: 16px; }
    .ant-form-item-label { flex-basis: 76px; margin-right: 10px; }
  }
}
</style>
