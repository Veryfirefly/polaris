<template>
  <system-page title="权限分配">
    <div class="permission-toolbar">
      <label for="permission-role">角色</label>
      <a-select
        id="permission-role"
        v-model="selectedRoleId"
        placeholder="请选择要分配权限的角色"
        :disabled="saving"
      >
        <a-select-option v-for="role in roles" :key="role.roleId" :value="role.roleId">
          {{ role.name }}（{{ role.entity }}）
        </a-select-option>
      </a-select>
      <a-button type="primary" icon="save" :disabled="!editable" :loading="saving" @click="handleSave">
        保存分配
      </a-button>
    </div>
    <a-alert v-if="!roles.length && !loadingRoles" type="info" show-icon message="暂无可分配权限的角色" />

    <div class="permission-heading">
      <h2>功能权限</h2>
      <span v-if="selectedRoleId">已选择 {{ checkedPermissionIds.length }} / {{ permissions.length }} 项</span>
      <span v-else>选择角色后可分配权限</span>
    </div>

    <a-checkbox-group v-model="checkedPermissionIds" class="permission-grid" :disabled="!editable || saving">
      <a-checkbox
        v-for="permission in permissions"
        :key="permission.id"
        :value="permission.id"
        class="permission-card"
        :class="{ 'is-selected': checkedPermissionIds.includes(permission.id) }"
      >
        <a-icon :type="permission.icon" />
        <strong>{{ permission.name }}</strong>
        <span class="permission-description">{{ permission.description }}</span>
        <span class="permission-code">{{ permission.entity }}</span>
      </a-checkbox>
    </a-checkbox-group>
  </system-page>
</template>

<script>
import { listAllRoles, getRole, listPermissions, assignRolePermissions } from '@/api/system'
import SystemPage from '../components/SystemPage'

const permissionDetails = {
  'system:user:manage': { icon: 'user', description: '维护用户资料、角色和账号状态' },
  'system:role:manage': { icon: 'team', description: '维护角色信息和启用状态' },
  'system:permission:assign': { icon: 'safety', description: '为角色分配系统权限' }
}

export default {
  name: 'SystemPermission',
  components: { SystemPage },
  data () {
    return {
      roles: [],
      permissions: [],
      selectedRoleId: undefined,
      checkedPermissionIds: [],
      loadingRoles: true,
      roleLoaded: false,
      saving: false
    }
  },
  computed: {
    editable () {
      return this.roleLoaded && this.$store.getters.roles.includes('system:permission:assign')
    }
  },
  watch: {
    selectedRoleId (roleId) {
      this.roleLoaded = false
      this.checkedPermissionIds = []
      if (roleId) this.loadRolePermissions(roleId)
    }
  },
  mounted () {
    this.loadRoles()
    this.loadPermissions()
  },
  activated () {
    this.selectPresetRole()
  },
  methods: {
    selectPresetRole () {
      const roleId = Number(this.$route.query.roleId)
      if (this.roles.some(role => role.roleId === roleId)) this.selectedRoleId = roleId
    },
    loadRoles () {
      listAllRoles().then(data => {
        this.roles = data
        this.selectPresetRole()
      }).catch(error => {
        this.$message.error(error.message)
      }).finally(() => {
        this.loadingRoles = false
      })
    },
    loadPermissions () {
      listPermissions().then(data => {
        this.permissions = data.map(permission => ({
          icon: 'safety',
          ...permission,
          ...permissionDetails[permission.entity]
        }))
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    loadRolePermissions (roleId) {
      getRole(roleId).then(role => {
        if (roleId !== this.selectedRoleId) return
        this.checkedPermissionIds = role.permissionIds || []
        this.roleLoaded = true
      }).catch(error => {
        if (roleId === this.selectedRoleId) this.$message.error(error.message)
      })
    },
    handleSave () {
      if (!this.editable || this.saving) return
      this.saving = true
      assignRolePermissions(this.selectedRoleId, this.checkedPermissionIds)
        .then(() => {
          this.$message.success('权限分配成功')
        })
        .catch(error => {
          this.$message.error(error.message)
        })
        .finally(() => {
          this.saving = false
        })
    }
  }
}
</script>

<style lang="less">
@import '~ant-design-vue/es/style/themes/default.less';

.permission-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  padding-bottom: 24px;
  border-bottom: 1px solid #e7ecf2;

  label { flex: none; font-weight: 500; }
  .ant-select { width: 312px; }
  .ant-btn { min-width: 118px; margin-left: auto; }

  @media (max-width: 700px) {
    flex-wrap: wrap;
    .ant-select { width: calc(100% - 44px); }
  }
}

.permission-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 24px 0 21px;
  color: #65748b;

  h2 { margin: 0; font-weight: 600; font-size: 18px; line-height: 28px; }
}

.permission-grid.ant-checkbox-group {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;

  @media (max-width: 1200px) { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  @media (max-width: 820px) { grid-template-columns: 1fr; }
}

.permission-card.ant-checkbox-wrapper {
  position: relative;
  min-height: 186px;
  margin: 0;
  padding: 20px;
  border-radius: 9px;
  box-shadow: inset 0 0 0 1px #d7dfe9;
  overflow-wrap: anywhere;
  color: #65748b;

  .ant-checkbox { position: absolute; top: 21px; right: 22px; }
  .ant-checkbox-inner { border-radius: 4px; }
  .ant-checkbox + span { display: block; padding: 0; color: inherit; }
  .anticon {
    display: grid;
    place-items: center;
    width: 38px;
    height: 38px;
    background: #eaf0f7;
    border-radius: 9px;
    font-size: 20px;
  }

  strong { display: block; margin: 14px 0 6px; color: @heading-color; font-size: 17px; line-height: 24px; }
  .permission-description { display: block; line-height: 22px; min-height: 22px; }
  .permission-code {
    display: inline-block;
    padding: 0 8px;
    margin-top: 16px;
    line-height: 22px;
    font-size: 12px;
    border: 1px solid #e7ecf2;
    border-radius: 4px;
    background: #f3f6fa;
  }

  &.ant-checkbox-wrapper-disabled {
    background: #f8f9fb;
    strong { color: #65748b; }
  }

  &:not(.ant-checkbox-wrapper-disabled):hover, &:focus-within { box-shadow: inset 0 0 0 1px @primary-color; }
  &.is-selected {
    background: #f0fbf6;
    box-shadow: inset 0 0 0 1px #48bb8b;

    .anticon { color: @primary-color; background: #d8f4e7; }
    .permission-code { color: @primary-color; background: #e9f9f0; border-color: #cff0df; }
  }
}
</style>
