<template>
  <system-page title="用户管理">
    <a-button v-if="can('create')" slot="actions" type="primary" icon="plus" @click="openCreate">新建用户</a-button>

    <list-filters
      v-model="searchForm.keyword"
      placeholder="账号 / 昵称"
      @search="handleSearch"
      @reset="handleReset"
    >
      <label for="user-status">状态</label>
      <a-select id="user-status" v-model="searchForm.status" placeholder="全部" allow-clear>
        <a-select-option :value="1">正常</a-select-option>
        <a-select-option :value="0">冻结</a-select-option>
        <a-select-option :value="2">未激活</a-select-option>
      </a-select>
    </list-filters>

    <a-table
      row-key="userId"
      :columns="columns"
      :data-source="records"
      :loading="loading"
      :pagination="pagination"
      @change="handleTableChange"
    >
      <div slot="roleNames" slot-scope="names" class="role-tags">
        <a-tag v-for="name in names" :key="name">{{ name }}</a-tag>
        <span v-if="!names || !names.length">-</span>
      </div>

      <status-switch
        slot="status"
        slot-scope="status, record"
        :active="status === 1"
        :disabled="!can('status') || !record.manageable || isSelf(record)"
        subject="用户"
        active-text="正常"
        inactive-text="冻结"
        :warning="`冻结后，${record.nickname || record.account} 将立即下线，且无法登录。`"
        @confirm="handleStatusChange(record, $event)"
      />

      <record-actions
        slot="action"
        slot-scope="text, record"
        :allow-edit="can('update') && !!record.manageable"
        delete-title="确认删除该用户？"
        :allow-delete="can('delete') && !!record.manageable && !isSelf(record)"
        @edit="openEdit(record)"
        @delete="handleDelete(record)"
      />
    </a-table>

    <editor-modal
      :title="modal.title"
      :visible="modal.visible"
      :submitting="modal.submitting"
      @ok="handleSubmit"
      @cancel="closeModal"
    >
      <a-form :form="form">
        <a-form-item label="账号">
          <a-input
            :disabled="modal.mode === 'edit'"
            :auto-focus="modal.mode === 'create'"
            placeholder="6-20 位字母或数字"
            v-decorator="['account', { rules: [{ required: modal.mode === 'create', message: '请输入账号' }] }]"
          />
        </a-form-item>
        <a-form-item v-if="modal.mode === 'create'" label="初始密码">
          <a-input-password
            placeholder="请输入初始密码"
            v-decorator="['password', { rules: [{ required: true, message: '请输入初始密码' }] }]"
          />
        </a-form-item>
        <a-form-item label="昵称">
          <a-input
            placeholder="请输入昵称"
            v-decorator="['nickname', { rules: [{ required: true, message: '请输入昵称' }] }]"
          />
        </a-form-item>
        <a-form-item label="邮箱">
          <a-input placeholder="请输入邮箱" v-decorator="['email']" />
        </a-form-item>
        <a-form-item label="手机号">
          <a-input placeholder="请输入手机号" v-decorator="['contact']" />
        </a-form-item>
        <a-form-item label="联系地址">
          <a-input placeholder="请输入联系地址" v-decorator="['address']" />
        </a-form-item>
        <a-form-item label="角色">
          <a-select mode="multiple" :disabled="ownRolesLocked" placeholder="请选择角色" v-decorator="['roleIds', { rules: [{ required: true, type: 'array', min: 1, message: '请选择角色' }] }]">
            <a-select-option v-for="role in allRoles" :key="role.roleId" :disabled="!role.assignable" :value="role.roleId">
              {{ role.name }}
            </a-select-option>
          </a-select>
        </a-form-item>
      </a-form>
    </editor-modal>
  </system-page>
</template>

<script>
import { listUsers, createUser, updateUser, changeUserStatus, deleteUser, listAllRoles } from '@/api/system'
import SystemPage from '../components/SystemPage'
import ListFilters from '../components/ListFilters'
import StatusSwitch from '../components/StatusSwitch'
import RecordActions from '../components/RecordActions'
import EditorModal from '../components/EditorModal'
import { createPagination, formatTime } from '../records'

export default {
  name: 'SystemUser',
  components: { SystemPage, ListFilters, StatusSwitch, RecordActions, EditorModal },
  data () {
    return {
      form: this.$form.createForm(this),
      loading: false,
      records: [],
      allRoles: [],
      searchForm: { keyword: '', status: undefined },
      pagination: createPagination(),
      modal: { visible: false, mode: 'create', title: '新建用户', submitting: false, record: null }
    }
  },
  computed: {
    columns () {
      const columns = [
        { title: '账号', dataIndex: 'account', width: 136 },
        { title: '昵称', dataIndex: 'nickname', width: 136, ellipsis: true },
        { title: '角色', dataIndex: 'roleNames', scopedSlots: { customRender: 'roleNames' } },
        { title: '邮箱', dataIndex: 'email', width: 188, className: 'record-detail' },
        { title: '手机号', dataIndex: 'contact', width: 136, className: 'record-detail' },
        { title: '状态', dataIndex: 'status', width: 94, scopedSlots: { customRender: 'status' } },
        { title: '创建时间', dataIndex: 'createTime', width: 199, className: 'record-detail', customRender: formatTime }
      ]
      if (this.can('update') || this.can('delete')) {
        columns.push({ title: '操作', width: 122, scopedSlots: { customRender: 'action' } })
      }
      return columns
    },

    ownRolesLocked () {
      return this.modal.record && this.isSelf(this.modal.record) && !this.$store.getters.userInfo.systemAdmin
    },
    currentUserId () {
      const userInfo = this.$store.getters.userInfo || {}
      return userInfo.userId
    }
  },
  mounted () {
    this.loadData()
    if (this.can('create') || this.can('update')) this.loadRoles()
  },
  methods: {
    can (action) {
      return this.$store.getters.roles.includes('system:user:' + action)
    },
    loadData () {
      this.loading = true
      const { current, pageSize } = this.pagination
      listUsers({
        page: current,
        size: pageSize,
        keyword: this.searchForm.keyword || undefined,
        status: this.searchForm.status
      }).then(data => {
        this.records = data.records
        this.pagination.total = data.total
      }).catch(error => {
        this.$message.error(error.message)
      }).finally(() => {
        this.loading = false
      })
    },
    loadRoles () {
      listAllRoles().then(data => {
        this.allRoles = data
      }).catch(error => this.$message.error(error.message))
    },
    handleSearch () {
      this.pagination.current = 1
      this.loadData()
    },
    handleReset () {
      this.searchForm = { keyword: '', status: undefined }
      this.handleSearch()
    },
    handleTableChange (pagination) {
      this.pagination.current = pagination.current
      this.pagination.pageSize = pagination.pageSize
      this.loadData()
    },
    openCreate () {
      this.modal = { visible: true, mode: 'create', title: '新建用户', submitting: false, record: null }
      this.$nextTick(() => this.form.resetFields())
    },
    openEdit (record) {
      this.modal = { visible: true, mode: 'edit', title: '编辑用户', submitting: false, record }
      this.$nextTick(() => {
        this.form.setFieldsValue({
          account: record.account,
          nickname: record.nickname,
          email: record.email,
          contact: record.contact,
          address: record.address,
          roleIds: record.roleIds
        })
      })
    },
    closeModal () {
      this.modal.visible = false
    },
    handleSubmit () {
      this.form.validateFields((error, values) => {
        if (error) {
          return
        }
        this.modal.submitting = true
        const profile = {
          nickname: values.nickname,
          email: values.email,
          contact: values.contact,
          address: values.address,
          roleIds: this.ownRolesLocked ? this.modal.record.roleIds : values.roleIds || []
        }
        const request = this.modal.mode === 'create'
          ? createUser({ account: values.account, password: values.password, ...profile })
          : updateUser(this.modal.record.userId, profile)

        request.then(() => {
          this.$message.success('保存成功')
          this.closeModal()
          this.loadData()
        }).catch(error => {
          this.$message.error(error.message)
        }).finally(() => {
          this.modal.submitting = false
        })
      })
    },
    isSelf (record) {
      return this.currentUserId !== undefined && this.currentUserId === record.userId
    },
    handleStatusChange (record, checked) {
      if (this.isSelf(record)) {
        this.$message.warning('不能修改当前登录用户的状态')
        return
      }
      changeUserStatus(record.userId, checked ? 1 : 0).then(() => {
        this.$message.success(checked ? '已启用' : '已冻结')
        this.loadData()
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    handleDelete (record) {
      deleteUser(record.userId).then(() => {
        this.$message.success('删除成功')
        this.loadData()
      }).catch(error => {
        this.$message.error(error.message)
      })
    }
  }
}
</script>

<style lang="less" src="../records.less"></style>
