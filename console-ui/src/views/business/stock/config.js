import { choices, options } from '../fields'

const inventory = { item: '商品', code: 'SKU 编码', qty: '在库数量' }
const batches = {
  code: '批次',
  item: '商品',
  supplier: '供应商',
  source: '来源',
  qty: '库存',
  reserved: '批次占用',
  available: '批次余量'
}
const reservations = {
  code: '预占编号',
  referenceNo: '业务单号',
  item: '商品',
  requested: '需求',
  held: '占用',
  used: '已领',
  shortage: '缺货',
  suggested: '待采购',
  neededAt: '预计使用',
  expiresAt: '预占到期',
  warning: '提醒',
  state: '状态'
}
const flows = {
  id: '流水号',
  referenceNo: '业务单号',
  item: '商品',
  batch: '批次',
  action: '操作',
  qty: '数量变动',
  balance: '结余',
  note: '备注',
  operatorId: '操作人',
  createdAt: '发生时间'
}

export const names = {
  open: '期初入库',
  preview: '导入期初',
  countPreview: '导入实盘结果',
  issue: '领料出库',
  reserve: '库存预占',
  release: '释放或延期',
  allocate: '关联采购',
  count: '新建盘点',
  confirm: '盘点确认',
  defect: '登记不良品',
  resolve: '不良品处置',
  correct: '数量调整',
  reverse: '冲销'
}

export const paths = {
  open: 'opening',
  issue: 'issues',
  reserve: 'reservations',
  release: 'releases',
  allocate: 'allocations',
  count: 'counts',
  defect: 'defects',
  correct: 'corrections',
  reverse: 'reversals'
}

export function stockViews (costs) {
  const amount = costs ? { cost: '成本金额' } : {}
  return {
    levels: [
      '库存总览',
      { ...inventory, unit: '单位', held: '占用', available: '可用', longest: '最长连续', suggested: '待采购' },
      ['reserve', '库存预占'],
      () => [
        ['issue', '领料'],
        ['reserve', '预占']
      ]
    ],
    batches: [
      '批次',
      { ...batches, ...amount },
      ['open', '期初入库'],
      () => [
        ['label', '标签'],
        ['correct', '调整'],
        ['defect', '转不良品']
      ]
    ],
    rolls: [
      '余料',
      {
        id: '材料 ID',
        code: '材料编号',
        item: '商品',
        batch: '批次',
        qty: '剩余长度',
        reserved: '占用',
        available: '可用',
        warning: '提醒'
      },
      null,
      () => [
        ['label', '标签'],
        ['issue', '裁切'],
        ['correct', '报损']
      ]
    ],
    reservations: [
      '预占与缺货',
      reservations,
      ['reserve', '预占'],
      r =>
        r.state === 'OPEN'
          ? [r.held > 0 && ['issue', '领用'], ['release', '释放'], r.suggested > 0 && ['allocate', '采购']]
          : []
    ],
    allocations: [
      '到货关联',
      {
        item: '商品',
        referenceNo: '业务单',
        orderNo: '采购订单',
        qty: '关联数量',
        delivered: '已到货',
        closed: '已结束'
      }
    ],
    counts: [
      '动态盘点',
      {
        id: '明细 ID',
        code: '盘点单',
        item: '商品',
        batchId: '批次 ID',
        materialId: '材料 ID',
        defectId: '不良品 ID',
        snapshot: '快照',
        expected: '清点时账面',
        actual: '实盘',
        difference: '差异',
        state: '状态'
      },
      ['count', '新建盘点'],
      r => (r.state === 'OPEN' ? [['confirm', '录入实盘']] : [])
    ],
    defects: [
      '不良品',
      {
        code: '不良品编号',
        item: '商品',
        supplier: '供应商',
        qty: '数量',
        source: '来源',
        reason: '故障描述',
        state: '状态',
        ...amount
      },
      ['defect', '登记故障'],
      r => (['STORE', 'REPAIR', 'SENT'].includes(r.state) ? [['resolve', '处置']] : [])
    ],
    defectSummary: [
      '待处理汇总',
      {
        supplier: '供应商',
        item: '商品',
        inStore: '在店',
        atSupplier: '已交供应商',
        repairing: '维修中',
        pending: '待处理合计',
        ...amount
      }
    ],
    losses: [
      '不良品流水',
      {
        code: '不良品编号',
        action: '操作',
        qty: '数量',
        reason: '说明',
        createdAt: '时间',
        ...(costs ? { amount: '损失金额' } : {})
      }
    ],
    flows: [
      '库存流水',
      { ...flows, ...amount },
      null,
      r => (['OPENING', 'GAIN', 'LOSS', 'CORRECT'].includes(r.action) ? [['reverse', '冲销']] : [])
    ],
    notices: ['业务提醒', { referenceNo: '来源单号', message: '提醒内容', createdAt: '时间' }]
  }
}

export function fieldsFor (mode, form, records, items, catalog, supply) {
  const item = items.find(i => i.id === form.skuId)
  const material = item && item.trackMaterial
  const code = ['code', '单据编号']
  const sku = ['skuId', '实物商品', options(items, 'title')]
  const ref = ['referenceNo', '业务单号']
  const qty = ['qty', '基础数量', 'num']
  const price = ['unitCost', '单位成本', 'num']
  const reason = ['reason', '原因或说明']
  const batch = [
    'batchId',
    '库存批次',
    options(
      (records.batches || []).filter(b => b.skuId === form.skuId && b.qty > 0),
      'code'
    )
  ]
  const roll = material && [
    'materialId',
    '材料编号',
    options(
      (records.rolls || [])
        .filter(r => r.skuId === form.skuId && r.available > 0 && (!form.batchId || r.batchId === form.batchId))
        .map(r => ({ ...r, label: r.code + ' · 可用 ' + r.available })),
      'label'
    )
  ]
  const until = ['expiresAt', '有效期至', 'datetime-local']
  const supplier = ['supplierId', '供应商 ID', 'num']
  const source = ['action', '来源', choices({ STORE: '门店检查', RETURN: '销售退货', WARRANTY: '质保换货' })]
  const category = ['categoryId', '商品分类', options(catalog.categories)]
  const target = material || !item || item.policy !== '先进先出'
  return (
    {
      open: [
        code,
        sku,
        qty,
        price,
        ['estimated', '估算成本', 'bool'],
        supplier,
        ['channelId', '采购渠道 ID', 'num'],
        ['sourceDate', '原采购日期', 'date'],
        material && ['rolls', '各卷长度', null, '逗号分隔'],
        ['defective', '不良品', 'bool'],
        reason
      ],
      issue: [code, !form.reservationId && ref, !form.reservationId && sku, qty, target && batch, roll, reason],
      reserve: [
        code,
        ref,
        ['businessType', '业务类型', choices({ REPAIR: '维修工单', PROJECT: '装修项目', RETAIL: '零售预订' })],
        sku,
        qty,
        target && batch,
        roll,
        ['neededAt', '预计使用时间', 'datetime-local'],
        until,
        form.businessType === 'RETAIL' && ['paid', '已收订金或全款', 'bool']
      ],
      release: [
        code,
        ['cancel', '取消业务并关闭需求', 'bool'],
        !form.cancel && until,
        !form.cancel && !form.expiresAt && ['qty', '释放数量', 'num'],
        reason
      ],
      allocate: [code, ['orderLineId', '采购订单明细', options(supply, 'title')], qty],
      count: [code, category, sku, batch, ['defective', '盘点店内不良品', 'bool']],
      confirm: [
        ['actual', '实盘数量', 'num'],
        ['countedAt', '清点时刻（默认现在）', 'datetime-local'],
        ['unitCost', '盘盈单位成本', 'num'],
        reason,
        ['releaseConflicts', '确认受影响的占用转为缺货', 'bool']
      ],
      defect: [
        code,
        ref,
        source,
        sku,
        qty,
        form.action === 'STORE' && batch,
        form.action === 'STORE' && roll,
        form.action !== 'STORE' && price,
        form.action !== 'STORE' && supplier,
        reason
      ],
      resolve: [
        code,
        [
          'action',
          '处理方式',
          choices({
            STORE: '退回店内',
            REPAIR: '送修',
            SENT: '已交供应商',
            RESTORE: '修复合格入库',
            REPLACED: '供应商同款换新',
            REFUNDED: '供应商退款',
            LOSS: '报损'
          })
        ],
        supplier,
        form.action === 'REFUNDED' && ['unitCost', '每件退款', 'num'],
        reason
      ],
      correct: [
        code,
        ['qty', '增减数量（减少填负数）', 'num'],
        form.qty > 0 && price,
        form.qty < 0 && ['action', '类型', choices({ LOSS: '报损', CORRECT: '纠错' })],
        reason
      ],
      reverse: [code, reason]
    }[mode] || []
  )
}
