<template>
  <aside class="api-preview">
    <div class="grant-heading">
      <h2>关联资源 <small>{{ item ? item.apis.length + item.externalLinks.length : 0 }}</small></h2>
      <span>只读</span>
    </div>
    <template v-if="item">
      <div class="preview-name">
        <strong>{{ item.name }}</strong>
        <span><a-icon type="link" /> {{ item.entity }}</span>
      </div>
      <div v-if="dependencies.length" class="preview-dependencies">依赖权限 {{ dependencies.join('、') }}</div>
      <div v-for="api in item.apis" :key="api.id" class="preview-api">
        <http-method-tag :method="api.method" />
        <div><strong>{{ api.title }}</strong><p>{{ api.url }}</p></div>
      </div>
      <div v-for="(title, index) in item.externalLinks" :key="'link-' + index" class="preview-api">
        <a-icon type="link" /><div><strong>{{ title }}</strong><p>侧栏外链 · 在新标签页打开</p></div>
      </div>
      <p v-if="!item.apis.length && !item.externalLinks.length" class="empty-apis">当前权限尚未关联资源</p>
      <p v-if="canManage" class="api-info">
        <a-icon type="info-circle" /> 关联资源可在
        <router-link to="/system/menu">菜单管理</router-link> 中调整。 <a-icon type="right" />
      </p>
    </template>
    <p v-else class="empty-apis">请选择要查看的权限</p>
  </aside>
</template>

<script>
import HttpMethodTag from '../../components/HttpMethodTag'

export default {
  name: 'ApiPreview',
  components: { HttpMethodTag },
  props: {
    item: { type: Object, default: null },
    permissions: { type: Array, required: true },
    canManage: Boolean
  },
  computed: {
    dependencies () {
      return this.permissions.filter(p => this.item.dependencyIds.includes(p.id)).map(p => p.name)
    }
  }
}
</script>
