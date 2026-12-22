export function createPagination () {
  return {
    current: 1,
    pageSize: 10,
    total: 0,
    showSizeChanger: true,
    showTotal: total => `共 ${total} 条`
  }
}

export function formatTime (value) {
  return value ? value.replace('T', ' ').substring(0, 19) : '-'
}
