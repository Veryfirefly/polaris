<template>
  <a-drawer
    title="权限管理"
    visible
    width="min(720px, 100vw)"
    wrap-class-name="resource-drawer permission-manager-drawer"
    @close="$emit('close')"
  >
    <div class="manage-permissions">
      <a-input v-model="keyword" allow-clear placeholder="搜索权限名称或权限码">
        <a-icon slot="prefix" type="search" />
      </a-input>
      <a-button type="primary" icon="plus" @click="editor = {}">新增权限</a-button>
    </div>
    <div class="definition-list">
      <div class="list-head"><span>权限名称</span><span>关联资源</span><span>依赖权限</span><span>操作</span></div>
      <template v-for="item in filtered">
        <div :key="item.id">
          <span>{{ item.name }}<small>{{ item.entity }}</small></span>
          <button @click="toggle(item.id)">{{ item.apis.length + (item.externalLinks || []).length }} 项 <a-icon :type="expanded === item.id ? 'up' : 'down'" /></button>
          <span>{{ item.dependencyIds.length }} 项</span>
          <span>
            <button @click="editor = item">编辑</button>
            <button v-if="!item.builtin" class="remove" @click="remove(item)">删除</button>
          </span>
        </div>
        <section v-if="expanded === item.id" :key="'detail-' + item.id">
          <p v-for="api in item.apis" :key="api.id"><http-method-tag :method="api.method" /> {{ api.url }} · {{ api.title }}</p>
          <p v-for="(title, index) in item.externalLinks" :key="'link-' + index"><a-icon type="link" /> 外链 · {{ title }}</p>
          依赖权限 {{ dependencies(item) || '无' }}
        </section>
      </template>
      <p v-if="!filtered.length">没有符合条件的权限</p>
    </div>
    <permission-editor v-if="editor" :record="editor" :permissions="permissions" @close="editor = null" @saved="refresh" />
  </a-drawer>
</template>

<script>
import PermissionEditor from '../../components/PermissionEditor'
import HttpMethodTag from '../../components/HttpMethodTag'
import { deletePermission } from '@/api/system'

export default {
  name: 'PermissionManagerDrawer',
  components: { PermissionEditor, HttpMethodTag },
  props: { permissions: { type: Array, required: true } },
  data: () => ({ keyword: '', editor: null, expanded: null }),
  computed: {
    filtered () {
      return this.permissions.filter(p => (p.name + p.entity).toLowerCase().includes(this.keyword.toLowerCase().trim()))
    }
  },
  methods: {
    toggle (id) {
      this.expanded = this.expanded === id ? null : id
    },
    dependencies (item) {
      return this.permissions.filter(p => item.dependencyIds.includes(p.id)).map(p => p.name).join('、')
    },
    refresh () {
      this.editor = null
      this.$emit('refresh')
    },
    remove (item) {
      this.$confirm({
        title: '确认删除权限「' + item.name + '」？',
        content: '已授权或有关联的权限无法删除。',
        okType: 'danger',
        okText: '确认删除',
        onOk: () => deletePermission(item.id).then(() => {
          this.$message.success('权限已删除')
          this.refresh()
        }).catch(error => this.$error({ title: '无法删除权限', content: error.message }))
      })
    }
  }
}
</script>

<style lang="less">
.permission-manager-drawer {
  .ant-drawer-wrapper-body, .ant-drawer-body {
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }
  .ant-drawer-body, .definition-list {
    flex: 1;
    min-height: 0;
  }
}
.manage-permissions { display: flex; gap: 12px; margin-bottom: 20px; }
.definition-list {
  overflow: auto;
  overscroll-behavior: contain;
  > div {
    display: grid;
    align-items: center;
    grid-template-columns: 1fr 96px 96px 110px;
    gap: 8px;
    padding: 12px;
    min-width: 540px;
    border-bottom: 1px solid #e7ecf2;
  }
  .list-head, section { background: #f4f7fa; padding: 12px; }
  .list-head { position: sticky; top: 0; z-index: 1; }
  small { display: block; color: #65748b; overflow-wrap: anywhere; }
  button { padding: 0; border: 0; background: none; color: #087c5d; text-align: left; cursor: pointer; }
  .remove { color: #e63749; margin-left: 16px; }
}
</style>
