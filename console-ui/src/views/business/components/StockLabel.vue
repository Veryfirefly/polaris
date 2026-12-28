<template>
  <a-modal title="内部标签" :visible="!!picture" ok-text="打印" @cancel="picture = ''" @ok="print">
    <div class="biz-label">
      <strong>{{ current.title || current.item }}</strong>
      <div><img :src="picture" alt="内部识别码" /></div>
      <div>{{ current.code }}</div>
    </div>
    <a-button type="link" @click="show(current, type, !qr)">切换为{{ qr ? '条形码' : '二维码' }}</a-button>
  </a-modal>
</template>
<script>
import { products } from '@/api/business'
export default {
  name: 'StockLabel',
  data: () => ({ picture: '', current: {}, type: 'sku', qr: false }),
  methods: {
    async show (item, type = 'sku', qr = false) {
      try {
        this.picture = await products.read('/labels/' + item.id, { qr, type })
        this.current = item
        this.type = type
        this.qr = qr
      } catch (e) {
        this.$message.error(e.message)
      }
    },
    print () {
      window.print()
    }
  }
}
</script>
<style>
.biz-label {
  text-align: center;
}
.biz-label img {
  max-width: 100%;
  margin: 10px auto;
}
@media print {
  body:has(.biz-label) * {
    visibility: hidden;
  }
  body .biz-label,
  body .biz-label * {
    visibility: visible;
  }
  .biz-label {
    position: fixed;
    inset: 0;
  }
}
</style>
