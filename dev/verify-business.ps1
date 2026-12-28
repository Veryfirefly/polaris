#Requires -Version 7.0
# 仅用于一次性联调环境。脚本会写入合成业务单据，保留所有记录供复查。
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateRange(1024,65535)][int]$IsolatedPort,
    [Parameter(Mandatory)][PSCredential]$Credential
)
$ErrorActionPreference = 'Stop'
$base = "http://127.0.0.1:$IsolatedPort/api/"
$headers = @{}
$prefix = 'BIZ-' + [guid]::NewGuid().ToString('N').Substring(0,10)

function Invoke-PolarisBusinessRequest([string]$Path, $Body) {
    $params = @{ Uri = $base + $Path; Headers = $headers; MaximumRedirection = 0 }
    if ($null -ne $Body) {
        $params.Method = 'POST'
        $params.ContentType = 'application/json; charset=utf-8'
        $params.Body = [Text.Encoding]::UTF8.GetBytes((ConvertTo-Json -InputObject $Body -Compress -Depth 10))
    }
    $response = Invoke-RestMethod @params
    if ($response.code -ne 0) { throw "$Path 请求失败" }
    return $response.data
}

function Assert-PolarisRejected([string]$Path, $Body) {
    try { $null = Invoke-PolarisBusinessRequest $Path $Body }
    catch {
        if ([int]$_.Exception.Response.StatusCode -eq 400) { return }
        throw
    }
    throw "$Path 应拒绝此操作"
}

$login = Invoke-PolarisBusinessRequest 'auth/login' @{
    account = $Credential.UserName
    password = $Credential.GetNetworkCredential().Password
}
$headers.Authorization = 'Bearer ' + $login.access_token
$category = Invoke-PolarisBusinessRequest 'products/categories' @{name = $prefix; enabled = $true}
$units = @(@{name = '个'; price = 15; factor = 1; barcodes = @($prefix)})
$sheet = @{
    family = @{categoryId = $category; name = "$prefix-电器"; kind = 'GOODS'; strategy = 'BATCH'}
    items = @(@{units = $units; enabled = $true})
    profile = @{fields = @(); common = @{}; details = @(@{values = @{}})}
}
$spu = Invoke-PolarisBusinessRequest 'products/spu' $sheet
$sku = ((Invoke-PolarisBusinessRequest 'products').items | Where-Object spuId -EQ $spu).id
$sheet.family.name = "$prefix-重复条码"
Assert-PolarisRejected 'products/spu' $sheet
if ((Invoke-PolarisBusinessRequest 'products').families.name -contains $sheet.family.name) { throw '重复条码提交未回滚' }
Write-Output "P1 通过，测试编号 $prefix"

$supplier = Invoke-PolarisBusinessRequest 'procurement/suppliers' @{name = $prefix}
$channel = Invoke-PolarisBusinessRequest 'procurement/channels' @{name = $prefix}
$order = Invoke-PolarisBusinessRequest 'procurement/orders' @{
    code = "$prefix-PO"; supplierId = $supplier; channelId = $channel; fee = 5
    lines = @(@{skuId = $sku; unit = '个'; qty = 10; price = 8})
}
$line = (Invoke-PolarisBusinessRequest 'procurement').lines | Where-Object orderId -EQ $order
$receipt = @{orderId = $order; code = "$prefix-GR"; lines = @(@{skuId = $sku; orderLineId = $line.id; qty = 10})}
$receiptId = Invoke-PolarisBusinessRequest 'procurement/receipts' $receipt
$reversalPath = "procurement/receipts/$receiptId/reverse"
$null = Invoke-PolarisBusinessRequest $reversalPath @{code = "$prefix-R"; reason = '测试整单冲销'}
Assert-PolarisRejected $reversalPath @{code = "$prefix-R2"; reason = '重复冲销'}
$reopened = (Invoke-PolarisBusinessRequest 'procurement').orders | Where-Object id -EQ $order
if ($reopened.state -ne 'OPEN' -or $reopened.outstanding -ne 5) { throw '冲销未恢复订单费用' }
$receipt.code = "$prefix-GR2"
$receiptId = Invoke-PolarisBusinessRequest 'procurement/receipts' $receipt
$batch = (Invoke-PolarisBusinessRequest 'inventory/costs').batches | Where-Object { $_.skuId -eq $sku -and $_.qty -gt 0 }
if ($batch.qty -ne 10 -or $batch.cost -ne 85) { throw '入库数量或成本错误' }
Write-Output 'P2 通过，整单冲销、重复冲销拦截与恢复收货正常'

$null = Invoke-PolarisBusinessRequest 'inventory/reservations' @{
    code = "$prefix-H"; referenceNo = $prefix; skuId = $sku; qty = 3; businessType = 'REPAIR'
}
$issue = @{code = "$prefix-OUT"; skuId = $sku; batchId = $batch.id; qty = 8; referenceNo = "$prefix-OTHER"}
Assert-PolarisRejected 'inventory/issues' $issue
$issue.qty = 7
$null = Invoke-PolarisBusinessRequest 'inventory/issues' $issue
Assert-PolarisRejected "procurement/receipts/$receiptId/reverse" @{code = "$prefix-INVALID"; reason = '已有领用'}
$balance = (Invoke-PolarisBusinessRequest 'inventory').levels | Where-Object skuId -EQ $sku
if ($balance.qty -ne 3 -or $balance.held -ne 3 -or $balance.available -ne 0) { throw '库存或预占被破坏' }
Write-Output 'P3 通过，预占、越量拒绝与领用后禁止冲销正常'

$key = "$prefix-length"
$attr = @{key=$key;name="$prefix 线长";type='DECIMAL';digits=2;unit='m';min=0;max=20;enabled=$true}
$null=Invoke-PolarisBusinessRequest 'products/attributes' $attr
$null=Invoke-PolarisBusinessRequest 'products/templates' @{categoryId=$category;fields=@(@{key=$key;variant=$true})}
function Get-ProductSheet {
    $catalog=Invoke-PolarisBusinessRequest 'products'
    return @{
        family=($catalog.families | Where-Object id -EQ $spu)
        items=@($catalog.items | Where-Object spuId -EQ $spu)
        profile=$catalog.profiles."$spu"
        confirmed=$true
    }
}
$edit=Get-ProductSheet
$edit.profile.fields=@(@{key=$key;variant=$true})
$edit.profile.details[0].values=@{$key=@('1.80')}
$edit.profile.model='test-model'
$null=Invoke-PolarisBusinessRequest 'products/spu' $edit
Assert-PolarisRejected 'products/spu' $edit
$edit=Get-ProductSheet
$edit.items[0].units[0].price=0
Assert-PolarisRejected 'products/price' $edit
$edit.items[0].units[0].price=15
$edit.profile.details[0].values."$key"=@('1.5')
Assert-PolarisRejected 'products/sku' $edit
$attr.version=1
$attr.max=1
Assert-PolarisRejected 'products/attributes' $attr
$usage=(Invoke-PolarisBusinessRequest 'products').usage | Where-Object skuId -EQ $sku
$correction=@{spuId=$spu;skuId=$sku;version=$edit.family.version;impact=$usage;detail=$edit.profile.details[0];reason='实物核对'}
$null=Invoke-PolarisBusinessRequest 'products/corrections' $correction
$changed=Get-ProductSheet
if ($changed.profile.details[0].values."$key"[0] -ne '1.5' -or $changed.items[0].id -ne $sku) { throw '纠错未保留 SKU 身份' }
$original=(Invoke-PolarisBusinessRequest 'procurement').lines | Where-Object skuId -EQ $sku
if ($original.productSnapshot -ne "$prefix-电器") { throw '历史单据快照异常' }
Write-Output '008 通过，单规格升级、版本冲突、标准定价、属性范围、规格纠错及历史快照正常'
