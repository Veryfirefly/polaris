<template>
  <system-page title="权限分配" class="grants">
    <div class="grant-bar">
      <label for="permission-role">角色</label>
      <a-select
        id="permission-role"
        v-model="selectedRoleId"
        placeholder="请选择要分配权限的角色"
        show-search
        option-filter-prop="title"
        :disabled="saving"
      >
        <a-select-option
          v-for="option in roles"
          :key="option.roleId"
          :value="option.roleId"
          :title="option.name + ' ' + option.entity"
        >{{ option.name }}（{{ option.entity }}）</a-select-option>
      </a-select>
      <template v-if="roleLoaded">
        <strong>已选 {{ checkedPermissionIds.length }} / {{ permissions.length }} 项权限</strong>
        <span>覆盖 {{ apiCount }} 条接口{{ linkCount ? `、${linkCount} 个外链` : '' }}</span>
      </template>
      <button class="view-changes" :disabled="!canSave" @click="review = true">查看变更</button>
      <a-button type="primary" icon="save" :disabled="!canSave" :loading="saving" @click="review = true">保存分配</a-button>
    </div>
    <div v-if="!roleLoaded" class="grant-empty">
      <a-icon :type="loading ? 'loading' : 'safety'" />
      <h2>{{ error || (loading ? '正在加载权限' : '请选择要分配权限的角色') }}</h2>
      <p>选择角色后，可查看已分配的功能权限、接口和外链。</p>
      <a-button v-if="error" @click="load">重新加载</a-button>
    </div>
    <div v-else class="grant-workspace">
      <section>
        <div class="grant-heading"><h2>功能权限</h2><span>勾选权限可授权接口和外链菜单</span></div>
        <div class="grant-filters">
          <a-input v-model="keyword" placeholder="搜索权限、外链名称或接口路径" allow-clear>
            <a-icon slot="prefix" type="search" />
          </a-input>
          <a-select v-model="module" placeholder="全部模块" allow-clear>
            <a-select-option v-for="name in modules" :key="name" :value="name">{{ name }}</a-select-option>
          </a-select>
          <a-checkbox v-model="selectedOnly">仅看已选</a-checkbox>
        </div>
        <div class="grant-list" :class="{ dense: permissions.length > 8 }">
          <div class="grant-row grant-columns">
            <span /><span>权限名称</span><span>权限码</span><strong>关联资源</strong>
          </div>
          <permission-group
            v-for="group in groups"
            :key="group.name"
            :group="group"
            :checked="checkedPermissionIds"
            :current="current && current.id"
            :collapsed="collapsed.includes(group.name)"
            :editable="editable"
            @toggle="toggleGroup(group.name)"
            @preview="previewId = $event"
            @select="select"
          />
          <p v-if="!groups.length" class="grant-none">暂无匹配的权限</p>
        </div>
        <footer>
          <span>共 {{ resultCount }} 项权限</span>
          <button :disabled="!removable.length" @click="select(removable, false)">清空已选</button>
        </footer>
      </section>
      <api-preview :item="current" :permissions="permissions" :can-manage="admin" />
    </div>
    <permission-changes-modal
      v-if="review && role"
      :role="role"
      :added="added"
      :removed="removed"
      :saving="saving"
      @cancel="review = false"
      @confirm="save"
    />
  </system-page>
</template>

<script>
import { listAllRoles, getRole, listPermissions, assignRolePermissions } from '@/api/system'
import SystemPage from '../components/SystemPage'
import ApiPreview from './components/ApiPreview'
import PermissionGroup from './components/PermissionGroup'
import PermissionChangesModal from './components/PermissionChangesModal'
import { changeSelection, groupPermissions } from './selection'

export default {
  name: 'SystemPermission',
  components: { SystemPage, PermissionGroup, ApiPreview, PermissionChangesModal },
  data: () => ({
    roles: [],
    permissions: [],
    selectedRoleId: undefined,
    checkedPermissionIds: [],
    original: [],
    loading: true,
    error: '',
    saving: false,
    roleLoaded: false,
    requestId: 0,
    review: false,
    previewId: undefined,
    selectedOnly: false,
    module: undefined,
    keyword: '',
    collapsed: []
  }),
  computed: {
    admin () { return !!(this.$store.getters.userInfo || {}).systemAdmin },
    role () { return this.roles.find(r => r.roleId === this.selectedRoleId) },
    modules () { return [...new Set(this.permissions.map(p => p.module))] },
    groups () {
      return groupPermissions(this.permissions, this.keyword, this.module, this.selectedOnly ? this.checkedPermissionIds : null)
    },
    results () { return this.groups.reduce((items, group) => items.concat(group.items), []) },
    resultCount () { return this.results.length },
    current () { return this.results.find(p => p.id === this.previewId) || this.results[0] },
    selected () { return this.permissions.filter(p => this.checkedPermissionIds.includes(p.id)) },
    removable () { return this.selected.filter(this.editable).map(p => p.id) },
    linkCount () { return this.selected.reduce((sum, p) => sum + p.externalLinks.length, 0) },
    apiCount () { return this.selected.reduce((sum, p) => sum + p.apis.length, 0) },
    added () { return this.selected.filter(p => !this.original.includes(p.id)) },
    removed () { return this.permissions.filter(p => this.original.includes(p.id) && !this.checkedPermissionIds.includes(p.id)) },
    canSave () { return this.roleLoaded && !this.saving && !!(this.added.length || this.removed.length) }
  },
  watch: {
    selectedRoleId: 'loadRole',
    '$route.query.roleId': 'selectPreset',
    keyword () { this.collapsed = [] },
    module () { this.collapsed = [] },
    selectedOnly () { this.collapsed = [] }
  },
  mounted () { this.load() },
  activated () {
    if (!this.loading && this.roles.length) this.load()
  },
  methods: {
    editable (item) {
      const codes = this.$store.getters.roles
      if (!this.role || this.saving || !this.roleLoaded || !item.enabled) return false
      if (this.role.systemAdmin && (!this.admin || item.builtin)) return false
      return codes.includes('system:permission:assign') && codes.includes(item.entity)
    },
    selectPreset () {
      if (!this.$route.query) return
      const id = Number(this.$route.query.roleId)
      if (this.roles.some(r => r.roleId === id)) this.selectedRoleId = id
    },
    async load () {
      this.error = ''
      this.loading = true
      this.roleLoaded = false
      const request = ++this.requestId
      try {
        const [roles, permissions] = await Promise.all([listAllRoles(), listPermissions()])
        if (request !== this.requestId) return
        this.roles = roles
        this.permissions = permissions.map(p => ({ enabled: true, module: '系统管理', apis: [], externalLinks: [], dependencyIds: [], ...p }))
        const previous = this.selectedRoleId
        this.selectPreset()
        if (previous && previous === this.selectedRoleId) await this.loadRole(previous)
      } catch (error) {
        this.report(error)
      } finally {
        if (request === this.requestId) this.loading = false
      }
    },
    async loadRole (id) {
      const request = ++this.requestId
      this.roleLoaded = false
      this.review = false
      this.error = ''
      this.loading = true
      this.checkedPermissionIds = []
      this.keyword = ''
      this.module = undefined
      this.selectedOnly = false
      this.previewId = undefined
      try {
        const role = await getRole(id)
        if (request !== this.requestId) return
        this.original = role.permissionIds || []
        this.checkedPermissionIds = [...this.original]
        this.collapsed = this.permissions.length > 8 ? this.modules.slice(1) : []
        this.roleLoaded = true
      } catch (error) {
        if (request === this.requestId) this.report(error)
      } finally {
        if (request === this.requestId) this.loading = false
      }
    },
    report (error) {
      this.error = error.message
      this.$message.error(error.message)
    },
    toggleGroup (name) {
      this.collapsed = this.collapsed.includes(name) ? this.collapsed.filter(n => n !== name) : [...this.collapsed, name]
    },
    select (ids, adding) {
      try {
        const next = changeSelection(this.permissions, this.checkedPermissionIds, ids, adding, this.editable)
        const roleId = this.selectedRoleId
        const apply = () => {
          if (roleId === this.selectedRoleId) this.checkedPermissionIds = next.ids
        }
        if (!next.cascade.length) return apply()
        this.$confirm({
          title: '同时取消依赖这些权限的操作？',
          content: next.cascade.join('、'),
          okText: '同时取消',
          cancelText: '返回修改',
          onOk: apply
        })
      } catch (error) {
        this.$message.warning(error.message)
      }
    },
    async save () {
      if (!this.canSave || !this.review) return
      this.saving = true
      try {
        await assignRolePermissions(this.selectedRoleId, this.checkedPermissionIds)
        this.original = [...this.checkedPermissionIds]
        this.$store.dispatch('GetInfo').catch(() => this.$message.warning('请刷新页面同步账号权限'))
        this.$message.success('权限分配成功')
        this.review = false
      } catch (error) {
        this.$message.error(error.message)
      } finally {
        this.saving = false
      }
    }
  }
}
</script>

<style lang="less" src="./permission.less"></style>
