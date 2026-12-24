<template>
  <a-modal
    title="核对权限变更"
    visible
    centered
    :width="656"
    :confirm-loading="saving"
    ok-text="确认保存"
    cancel-text="返回修改"
    wrap-class-name="changes-modal"
    @cancel="$emit('cancel')"
    @ok="$emit('confirm')"
  >
    <div class="change-heading">
      <strong>{{ role.name }}（{{ role.entity }}）</strong>
      <span>新增 {{ added.length }} 项权限</span>
      <span>移除 {{ removed.length }} 项权限</span>
    </div>
    <div v-for="p in added.concat(removed)" :key="p.id" class="change-card" :class="{ removed: removed.includes(p) }">
      <div>
        <strong>{{ removed.includes(p) ? '－ 移除 ' : '＋ 授予 ' }}{{ p.name }}</strong>
        <span>{{ p.entity }}</span>
        <b>{{ p.apis.length + p.externalLinks.length }} 项关联资源</b>
      </div>
      <p v-for="(title, index) in p.externalLinks" :key="'link-' + index"><a-icon type="link" /> 外链 · {{ title }}</p>
      <p v-for="api in p.apis" :key="api.id">
        <http-method-tag :method="api.method" />{{ api.url }}<span>{{ api.title }}</span>
      </p>
    </div>
    <p class="change-info"><a-icon type="info-circle" /> 保存后，新权限将在下次请求时生效，刷新页面可更新侧栏。</p>
  </a-modal>
</template>

<script>
import HttpMethodTag from '../../components/HttpMethodTag'

export default {
  name: 'PermissionChangesModal',
  components: { HttpMethodTag },
  props: {
    role: { type: Object, required: true },
    added: { type: Array, required: true },
    removed: { type: Array, required: true },
    saving: Boolean
  }
}
</script>

<style lang="less">
.changes-modal {
  .ant-modal-content { border-radius: 12px; overflow: hidden; }
  .ant-modal-header { padding: 20px 24px; }
  .ant-modal-title { font-weight: 600; font-size: 18px; }
  .ant-modal-body { max-height: 65vh; overflow: auto; color: #28374d; }
  .ant-modal-footer { padding: 16px 24px; }
  .ant-btn { height: 36px; min-width: 96px; }
}
.change-heading {
  display: flex;
  gap: 18px;
  strong { margin-right: auto; }
  span { color: #087c5d; }
  span + span { color: #e63749; }
}
.change-card {
  margin-top: 18px;
  border: 1px solid #e7ecf2;
  border-radius: 7px;
  overflow: hidden;
  > div, p { display: flex; gap: 15px; align-items: center; padding: 0 14px; }
  > div { min-height: 46px; color: #087c5d; background: #edf9f4; }
  &.removed > div { background: #fff2f2; color: #e63749; }
  b, p span:last-child { margin-left: auto; font-weight: 500; }
  p { min-height: 40px; margin: 0; font-size: 13px; overflow-wrap: anywhere; border-top: 1px solid #e7ecf2; }
  p span:last-child, > div span { color: #65748b; font-size: 13px; }
}
.change-info { color: #65748b; margin: 32px 0 18px; }
</style>
