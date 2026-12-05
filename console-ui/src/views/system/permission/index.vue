<template>
  <a-card :bordered="false">
    <a-form layout="inline">
      <a-form-item label="角色">
        <a-select
          v-model="selectedRoleId"
          placeholder="请选择要分配权限的角色"
          style="width: 280px"
          @change="handleRoleChange"
        >
          <a-select-option v-for="role in roles" :key="role.roleId" :value="role.roleId">
            {{ role.name }}（{{ role.entity }}）
          </a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item>
        <a-button
          type="primary"
          icon="save"
          :disabled="!canAssign || !selectedRoleId"
          :loading="saving"
          @click="handleSave"
        >保存分配</a-button>
      </a-form-item>
    </a-form>

    <a-divider />

    <a-alert
      v-if="!roles.length"
      type="info"
      show-icon
      message="暂无可分配权限的角色"
      style="margin-bottom: 16px"
    />

    <a-checkbox-group v-model="checkedPermissionIds" :disabled="!canAssign || !selectedRoleId">
      <a-row :gutter="16">
        <a-col :span="8" v-for="permission in permissions" :key="permission.id" style="margin-bottom: 12px">
          <a-checkbox :value="permission.id">
            {{ permission.name }}
            <a-tag color="blue">{{ permission.entity }}</a-tag>
          </a-checkbox>
        </a-col>
      </a-row>
    </a-checkbox-group>
  </a-card>
</template>

<script>
import { listAllRoles, getRole, listPermissions, assignRolePermissions } from '@/api/system'

export default {
  name: 'SystemPermission',
  data () {
    return {
      roles: [],
      permissions: [],
      selectedRoleId: undefined,
      checkedPermissionIds: [],
      saving: false
    }
  },
  computed: {
    canAssign () {
      return this.$store.getters.roles.includes('system:permission:assign')
    }
  },
  mounted () {
    this.loadRoles()
    this.loadPermissions()
  },
  methods: {
    loadRoles () {
      listAllRoles().then(data => {
        this.roles = data
        const presetRoleId = this.$route.query.roleId
        if (presetRoleId) {
          this.selectedRoleId = Number(presetRoleId)
          this.loadRolePermissions(this.selectedRoleId)
        }
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    loadPermissions () {
      listPermissions().then(data => {
        this.permissions = data
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    handleRoleChange (roleId) {
      this.checkedPermissionIds = []
      if (roleId) {
        this.loadRolePermissions(roleId)
      }
    },
    loadRolePermissions (roleId) {
      getRole(roleId).then(role => {
        this.checkedPermissionIds = role.permissionIds || []
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    handleSave () {
      if (!this.selectedRoleId) {
        return
      }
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
