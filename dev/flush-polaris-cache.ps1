# =====================================================================
# 清理 Polaris 在 Redis 中的缓存键(polaris:*)
#
# 使用场景: 直接修改数据库(如执行 dev/data.sql 或手工 SQL)后,
#           角色/权限/会话缓存不会自动失效; 执行本脚本后立即生效,
#           无需重启应用. 应用内正常写操作(接口调用)会自动失效, 无需本脚本.
#
# 用法:
#   powershell -ExecutionPolicy Bypass -File dev/flush-polaris-cache.ps1
# =====================================================================
param(
    [string]$RedisHost = '127.0.0.1',
    [int]$RedisPort = 6379,
    [string]$Password = '123456'
)

[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$client = New-Object System.Net.Sockets.TcpClient($RedisHost, $RedisPort)
$stream = $client.GetStream()
$encoder = [System.Text.Encoding]::ASCII

function Send-RedisCommand([string]$command) {
    $bytes = $encoder.GetBytes($command + "`r`n")
    $stream.Write($bytes, 0, $bytes.Length)
    Start-Sleep -Milliseconds 200
    $buffer = New-Object byte[] 65536
    $read = $stream.Read($buffer, 0, $buffer.Length)
    return [System.Text.Encoding]::UTF8.GetString($buffer, 0, $read)
}

try {
    if ($Password) {
        Write-Host ('AUTH: ' + (Send-RedisCommand "AUTH $Password").Trim())
    }

    $keysResponse = Send-RedisCommand 'KEYS polaris:*'
    $keys = @()
    foreach ($line in ($keysResponse -split "`r`n")) {
        if ($line -match '^polaris:') {
            $keys += $line
        }
    }

    if ($keys.Count -eq 0) {
        Write-Host '没有需要清理的 polaris 缓存键.'
        return
    }

    Write-Host ('待清理键: ' + ($keys -join ', '))
    $deleted = Send-RedisCommand ('DEL ' + ($keys -join ' '))
    Write-Host ('DEL 结果: ' + $deleted.Trim())
}
finally {
    $client.Close()
}
