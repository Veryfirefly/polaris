<template>
  <system-page :title="title" class="audit-page">
    <form class="audit-filters" @submit.prevent="search">
      <a-input v-model.trim="form.keyword" :placeholder="login ? '搜索账号' : '账号或姓名'" allow-clear>
        <a-icon slot="prefix" type="search" />
      </a-input>
      <a-input v-model.trim="form.ip" placeholder="客户端 IP" allow-clear />
      <a-select v-if="login" v-model="form.eventType" placeholder="全部事件" allow-clear>
        <a-select-option v-for="(text, value) in eventNames" :key="value" :value="value">{{ text }}</a-select-option>
      </a-select>
      <a-input v-else v-model.trim="form.operationName" placeholder="操作名称" allow-clear />
      <a-select v-model="form.result" placeholder="全部结果" allow-clear>
        <a-select-option v-for="(text, value) in results" :key="value" :value="value">{{ text }}</a-select-option>
      </a-select>
      <a-range-picker v-model="form.dates" separator="—" />
      <a-input v-model.trim="form.requestId" class="trace" placeholder="请求追踪 ID" allow-clear />
      <div class="buttons">
        <a-button type="primary" icon="search" html-type="submit">查询</a-button>
        <a-button @click="reset">重置</a-button>
      </div>
    </form>

    <a-table
      row-key="id"
      :columns="columns"
      :data-source="records"
      :loading="loading"
      :pagination="pagination"
      @change="changePage"
    >
      <span slot="time" slot-scope="value">{{ formatTime(value) }}</span>
      <span slot="actor" slot-scope="text, row" :title="row.account">{{ row.nickname || row.account || '—' }}</span>
      <span slot="event" slot-scope="value">{{ eventNames[value] || value }}</span>
      <span slot="method" slot-scope="value" class="audit-tag" :class="value">{{ value }}</span>
      <span slot="place" slot-scope="text, row">{{ location(row) }}</span>
      <span slot="result" slot-scope="value" class="audit-tag" :class="{ error: value !== 'SUCCESS' }">
        {{ results[value] || value }}
      </span>
      <request-id slot="trace" slot-scope="value" :value="value" compact />
      <a slot="action" slot-scope="text, row" @click="showDetail(row.id)">详情</a>
    </a-table>
    <audit-detail v-if="canView" :login="login" :record="detail" @close="close" />
  </system-page>
</template>

<script>
import { listAuditLogs, getAuditLog } from '@/api/audit'
import SystemPage from '../components/SystemPage'
import { createPagination, formatTime } from '../records'
import { eventNames, loginResults, operationResults, location, queryParams } from './audit'
import AuditDetail from './AuditDetail'
import RequestId from './RequestId'

const filters = () => ({ dates: [], keyword: '', ip: '', requestId: '' })
const column = (title, dataIndex, width, slot) => ({
  title, dataIndex, width, ellipsis: true, scopedSlots: slot ? { customRender: slot } : undefined
})

export default {
  name: 'AuditPage',
  components: { SystemPage, RequestId, AuditDetail },
  props: { kind: { type: String, required: true } },
  data () {
    return {
      eventNames,
      form: filters(),
      pagination: createPagination(),
      records: [],
      loading: false,
      request: 0,
      selected: null,
      detail: null
    }
  },
  computed: {
    login () { return this.kind === 'login' },
    title () { return this.login ? '登录日志' : '操作日志' },
    results () { return this.login ? loginResults : operationResults },
    canView () { return this.$store.getters.roles.includes('audit:' + this.kind + ':detail') },
    columns () {
      const fields = [
        column(this.login ? '发生时间' : '操作时间', 'createTime', 180, 'time'),
        column(this.login ? '用户账号' : '操作人', 'account', 132, 'actor'),
        ...(this.login ? [
          column('事件类型', 'eventType', 132, 'event'),
          column('客户端 IP', 'ipAddr', 146),
          column('登录地点', 'city', 144, 'place')
        ] : [
          column('操作名称', 'operationName', 148),
          column('请求方法', 'reqMethod', 108, 'method'),
          column('客户端 IP', 'ipAddr', 146)
        ]),
        column('执行结果', 'result', this.login ? 100 : 112, 'result'),
        column('请求追踪 ID', 'requestId', 200, 'trace')
      ]
      if (this.canView) fields.push(column('操作', 'id', 84, 'action'))
      return fields
    }
  },
  created () { this.load() },
  methods: {
    location,
    formatTime,
    async load () {
      const request = ++this.request
      this.loading = true
      try {
        const data = await listAuditLogs(this.kind, queryParams(this.form, this.pagination))
        if (request !== this.request) return
        this.records = data.records
        this.pagination.total = data.total
      } catch (error) {
        if (request === this.request) this.$message.error(error.message)
      } finally {
        if (request === this.request) this.loading = false
      }
    },
    search () {
      this.pagination.current = 1
      this.load()
    },
    reset () {
      this.form = filters()
      this.search()
    },
    changePage ({ current, pageSize }) {
      this.pagination.current = current
      this.pagination.pageSize = pageSize
      this.load()
    },
    async showDetail (id) {
      if (!this.canView) return
      this.selected = id
      try {
        const data = await getAuditLog(this.kind, id)
        if (this.selected === id) this.detail = data
      } catch (error) {
        this.$message.error(error.message)
      }
    },
    close () {
      this.selected = null
      this.detail = null
    }
  }
}
</script>

<style lang="less" src="../records.less"></style>
<style lang="less">
.audit-filters {
  display: grid;
  grid-template-columns: 1.3fr 1fr 1fr .9fr 2.4fr;
  gap: 14px 12px;
  margin-bottom: 24px;
  .ant-calendar-picker { width: 100%; }
  .trace, .buttons { grid-column: span 2; }
  .buttons { display: flex; gap: 12px; }
  .ant-input-prefix { color: #65748b; }

  @media (max-width: 1250px) {
    grid-template-columns: repeat(4, 1fr);
    .ant-calendar-picker { grid-column: span 2; }
  }
  @media (max-width: 850px) { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

.audit-page .ant-table-tbody > tr > td {
  height: 51px;
  .audit-request-id { font-size: 13px; color: #65748b; }
}
.audit-page .system-panel .ant-table-pagination.ant-pagination { margin-top: 6px; }
.audit-page .system-panel { padding-bottom: 10px; }
.audit-page .buttons .ant-btn-primary { min-width: 90px; }

.audit-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 13px;
  line-height: 20px;
  background: #e3f6ee;
  color: #087c5d;
  &.error, &.DELETE { color: #c03f40; background: #ffefef; }
  &.PUT, &.PATCH { color: #a75a0c; background: #fff4e5; }
  &.POST { color: #1a6db1; background: #ebf4ff; }
}
</style>
