<template>
  <a-drawer
    :title="login ? '登录日志详情' : '操作日志详情'"
    :visible="!!record"
    width="min(620px, 100vw)"
    wrap-class-name="audit-drawer"
    @close="$emit('close')"
  >
    <article v-if="record">
      <header>
        <strong>{{ login ? eventNames[record.eventType] : record.operationName }}</strong>
        <span class="audit-tag" :class="{ error: record.result !== 'SUCCESS' }">{{ result }}</span>
        <div>{{ record.nickname || record.account || '—' }}&nbsp; ·&nbsp; {{ formatTime(record.createTime) }}</div>
      </header>
      <h3>{{ login ? '登录信息' : '操作信息' }}</h3>
      <dl>
        <div><dt>{{ login ? '用户账号' : '操作人' }}</dt><dd>{{ actor }}</dd></div>
        <div><dt>用户 ID</dt><dd>{{ record.userId || '—' }}</dd></div>
        <div v-if="record.operatorId && record.operatorId !== record.userId">
          <dt>操作人 ID</dt><dd>{{ record.operatorId }}</dd>
        </div>
        <div v-if="record.failureReason" class="wide">
          <dt>失败原因</dt><dd>{{ failureReasons[record.failureReason] || record.failureReason }}</dd>
        </div>
        <template v-if="!login">
          <div class="wide"><dt>请求地址</dt><dd>{{ record.reqMethod }}&nbsp; {{ record.url }}</dd></div>
          <div class="wide"><dt>权限码</dt><dd>{{ record.permissionCode || '—' }}</dd></div>
          <div v-if="record.targetId"><dt>目标 ID</dt><dd>{{ record.targetId }}</dd></div>
          <div v-if="record.sessionState"><dt>原会话状态</dt><dd>{{ sessions[record.sessionState] }}</dd></div>
        </template>
        <div v-else class="wide"><dt>事件 ID</dt><dd>{{ record.eventId }}</dd></div>
        <div class="wide"><dt>请求追踪 ID</dt><dd><request-id :value="record.requestId" /></dd></div>
      </dl>
      <h3>访问环境</h3>
      <dl>
        <div><dt>客户端 IP</dt><dd>{{ record.ipAddr || '—' }}</dd></div>
        <div><dt>访问地点</dt><dd>{{ location(record, true) }}</dd></div>
        <div><dt>设备类型</dt><dd>{{ devices[record.deviceType] || '未知' }}</dd></div>
        <div><dt>浏览器</dt><dd>{{ record.browser || '—' }} {{ record.browserVersion }}</dd></div>
        <div><dt>操作系统</dt><dd>{{ record.os || '—' }} {{ record.osVersion }}</dd></div>
        <div><dt>运营商</dt><dd>{{ record.isp || '—' }}</dd></div>
      </dl>
      <template v-if="!login">
        <h3>变更明细</h3>
        <table v-if="changes.length">
          <thead><tr><th>字段</th><th>变更前</th><th>变更后</th></tr></thead>
          <tbody>
            <tr v-for="(item, index) in changes" :key="index">
              <td>{{ fieldNames[item.field] || item.field }}</td>
              <td>{{ display(item.before) }}</td>
              <td>{{ display(item.after) }}</td>
            </tr>
          </tbody>
        </table>
        <p v-else>无字段变更记录</p>
        <h3>请求与响应</h3>
        <dl>
          <div class="wide"><dt>请求参数</dt><dd>{{ record.parameter || '—' }}</dd></div>
          <div class="wide"><dt>响应摘要</dt><dd>{{ record.response || '—' }}</dd></div>
          <div class="wide"><dt>事件 ID</dt><dd>{{ record.eventId }}</dd></div>
        </dl>
      </template>
      <h3>User-Agent</h3>
      <p>{{ record.userAgent || '—' }}</p>
    </article>
  </a-drawer>
</template>

<script>
import { formatTime } from '../records'
import { eventNames, failureReasons, loginResults, operationResults, fieldNames, location, parseChanges } from './audit'
import RequestId from './RequestId'

export default {
  name: 'AuditDetail',
  components: { RequestId },
  props: { login: Boolean, record: { type: Object, default: null } },
  data () {
    return {
      eventNames,
      fieldNames,
      failureReasons,
      devices: { DESKTOP: '桌面设备', TABLET: '平板设备', MOBILE: '移动设备', UNKNOWN: '未知' },
      sessions: { ACTIVE: '有效', ABSENT: '无有效会话', UNKNOWN: '状态未知' }
    }
  },
  computed: {
    result () { return (this.login ? loginResults : operationResults)[this.record.result] },
    actor () { return [this.record.nickname, this.record.account].filter(Boolean).join(' · ') || '—' },
    changes () { return parseChanges(this.record.changes) }
  },
  methods: {
    formatTime,
    location,
    display (value) {
      if (typeof value === 'boolean') return value ? '是' : '否'
      if (Array.isArray(value)) return value.join(', ') || '空'
      return value == null ? '—' : String(value)
    }
  }
}
</script>

<style lang="less">
.audit-drawer {
  .ant-drawer-mask { background: rgba(13, 27, 49, .46); }
  .ant-drawer-wrapper-body { display: flex; flex-direction: column; overflow: hidden !important; }
  .ant-drawer-header { padding: 20px 28px; flex: none; }
  .ant-drawer-title { font-size: 18px; font-weight: 600; line-height: 24px; }
  .ant-drawer-close { height: 64px; }
  .ant-drawer-body { padding: 24px 28px; overflow-y: auto; color: #28374d; overflow-wrap: anywhere; }

  header, table, p { background: #f4f7fa; border-radius: 8px; }
  header, p { padding: 16px 18px; }
  header {
    strong { margin-right: 14px; font-size: 17px; }
    div { margin-top: 10px; color: #65748b; }
  }
  h3 {
    margin: 24px 0 16px;
    line-height: 22px;
    font-weight: 600;
    &::before {
      display: inline-block;
      vertical-align: -2px;
      width: 3px;
      height: 16px;
      margin-right: 9px;
      background: #087c5d;
      content: '';
    }
  }
  dl {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px 24px;
    padding-bottom: 26px;
    border-bottom: 1px solid #e7ecf2;
    margin: 0;
    > div { display: grid; grid-template-columns: 100px 1fr; }
    .wide { grid-column: ~"1 / -1"; }
    dt { color: #65748b; }
    dd { margin: 0; min-width: 0; }
    @media (max-width: 540px) { grid-template-columns: minmax(0, 1fr); }
  }
  table {
    width: 100%;
    table-layout: fixed;
    th, td { text-align: left; padding: 9px 14px; }
    th { color: #65748b; font-weight: 400; }
    th:first-child { width: 27%; }
    td:last-child { color: #087c5d; }
  }
}
</style>
