<template>
  <system-page title="菜单管理" class="menu-management">
    <div slot="actions" class="menu-buttons">
      <a-button v-if="admin" icon="safety" @click="manage = true">权限管理</a-button>
      <a-button v-if="can('create')" type="primary" icon="plus" @click="add()">新增菜单</a-button>
    </div>
    <div class="menu-tools">
      <a-input v-model="keyword" placeholder="搜索名称、路径或权限码" allow-clear @pressEnter="search">
        <a-icon slot="prefix" type="search" />
      </a-input>
      <a-select v-model="type" placeholder="全部类型" allow-clear>
        <a-select-option v-for="(label, key) in types" :key="key" :value="key">{{ label }}</a-select-option>
      </a-select>
      <a-button type="primary" icon="search" @click="search">查询</a-button>
      <a-button @click="reset">重置</a-button>
      <div class="menu-buttons">
        <button @click="expand"><a-icon type="column-height" /> 展开全部</button>
        <button @click="expanded = []"><a-icon type="shrink" /> 收起全部</button>
      </div>
    </div>
    <a-spin :spinning="loading">
      <menu-tree-table
        :rows="rows"
        :expanded="expanded"
        :admin="admin"
        :can="can"
        @toggle="toggle"
        @add="add"
        @edit="editor = $event"
        @remove="remove"
      />
    </a-spin>
    <footer class="menu-summary">
      <strong>共 {{ records.length }} 个节点</strong>
      {{ counts }}
      <span><a-icon type="info-circle" /> 接口仅用于鉴权，不显示在侧栏</span>
    </footer>
    <menu-editor-drawer
      v-if="editor"
      :record="editor"
      :nodes="nodes"
      :permissions="permissions"
      :admin="admin"
      @refresh="loadPermissions"
      @close="editor = null"
      @saved="saved"
    />
    <permission-manager-drawer
      v-if="manage && admin"
      :permissions="permissions"
      @close="manage = false"
      @refresh="refresh"
    />
  </system-page>
</template>

<script>
import SystemPage from '../components/SystemPage'
import MenuTreeTable from './components/MenuTreeTable'
import MenuEditorDrawer from './components/MenuEditorDrawer'
import PermissionManagerDrawer from './components/PermissionManagerDrawer'
import { listMenus, deleteMenu, listPermissions } from '@/api/system'
import { types, menuTree, flatten } from './tree'

export default {
  name: 'SystemMenu',
  components: { SystemPage, MenuTreeTable, MenuEditorDrawer, PermissionManagerDrawer },
  data: () => ({
    types,
    keyword: '',
    type: undefined,
    filters: {},
    loading: false,
    manage: false,
    records: [],
    permissions: [],
    expanded: [],
    editor: null
  }),
  computed: {
    admin () {
      return this.$store.getters.userInfo.systemAdmin
    },
    nodes () {
      return flatten(menuTree(this.records))
    },
    rows () {
      return flatten(menuTree(this.records, this.filters), this.expanded)
    },
    counts () {
      return types.map((label, index) =>
        this.records.filter(item => item.type === index).length + ' 个' + label).join('、')
    }
  },
  mounted () {
    this.refresh(true)
  },
  activated () {
    if (!this.loading && this.records.length) this.refresh()
  },
  methods: {
    can (action) {
      return this.$store.getters.roles.includes('system:menu:' + action)
    },
    refresh (initial) {
      if (this.admin || this.$store.getters.roles.includes('system:permission:assign')) this.loadPermissions()
      this.loading = true
      listMenus().then(records => {
        this.records = records
        if (initial) this.reset()
      }).catch(error => this.$message.error(error.message)).finally(() => { this.loading = false })
    },
    loadPermissions () {
      listPermissions().then(data => { this.permissions = data }).catch(error => this.$message.error(error.message))
    },
    reset () {
      this.keyword = ''
      this.type = undefined
      this.filters = {}
      const first = this.nodes.find(item => item.type === 1 && item.childCount)
      this.expanded = this.nodes.filter(item => item.type === 0 || item === first).map(item => item.id)
    },
    expand () {
      this.expanded = this.nodes.filter(item => item.childCount).map(item => item.id)
    },
    search () {
      this.filters = { keyword: this.keyword, type: this.type }
      this.expand()
    },
    toggle (id) {
      this.expanded = this.expanded.includes(id) ? this.expanded.filter(key => key !== id) : [...this.expanded, id]
    },
    add (parent) {
      this.editor = { parentId: parent ? parent.id : 0, type: parent && parent.type === 1 ? 2 : 1, sort: 0 }
    },
    saved (parentId) {
      this.editor = null
      if (parentId && !this.expanded.includes(parentId)) this.expanded.push(parentId)
      this.refresh()
    },
    remove (node) {
      if (node.childCount || node.builtin) {
        this.$warning({
          title: '无法删除「' + node.title + '」',
          content: node.childCount ? '请先移动或删除下级节点：' + this.records.filter(child => child.parentId === node.id).map(child => child.title).join('、') : '系统核心资源不可删除。',
          okText: '我知道了'
        })
        return
      }
      this.$confirm({
        title: '确认删除' + types[node.type] + '「' + node.title + '」？',
        content: node.type === 2
          ? node.method + ' ' + node.url + ' 的鉴权配置将被移除，权限定义和后端接口仍保留。'
          : '删除后该节点将不再出现在导航中。',
        okText: '确认删除',
        okType: 'danger',
        cancelText: '取消',
        onOk: () => deleteMenu(node.id).then(() => {
          this.$message.success('删除成功')
          this.refresh()
        }).catch(error => this.$message.error(error.message))
      })
    }
  }
}
</script>

<style lang="less">
.menu-buttons, .menu-tools, .menu-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.menu-tools {
  margin-bottom: 22px;
  .ant-input-affix-wrapper { width: 288px; }
  .ant-input-prefix { color: #8493a9; }
  .ant-select { width: 144px; margin: 0 6px 0 2px; }
  .ant-select-selection__placeholder { color: #28374d; }
  .menu-buttons { margin-left: auto; }
  button:not(.ant-btn) {
    padding: 0 6px;
    background: none;
    border: 0;
    cursor: pointer;
    line-height: 16px;
    color: #087c5d;
    & + button { padding-left: 16px; border-left: 1px solid #d7dfe9; color: #65748b; }
  }
}
.menu-summary {
  min-height: 54px;
  padding-top: 18px;
  color: #65748b;
  strong { color: #28374d; border-right: 1px solid #d7dfe9; padding-right: 16px; font-weight: 500; }
  span { margin-left: auto; }
  i { margin-right: 6px; }
}
@media (max-width: 640px) {
  .menu-management .system-page__heading { align-items: flex-start; flex-direction: column; gap: 12px; }
  .menu-tools .ant-input-affix-wrapper { width: 100%; }
  .menu-tools .ant-select { flex: 1; min-width: 94px; margin: 0; }
}
</style>
