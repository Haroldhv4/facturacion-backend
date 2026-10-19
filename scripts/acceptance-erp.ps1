param([string]$Base,[string]$Token,[string]$Company,[string]$Branch,[string]$Customer)
$ErrorActionPreference='Stop'
function Api($method,$path,$body) {
 $params=@{Method=$method;Uri="$Base/api/v1/companies/$Company$path";Headers=@{Authorization="Bearer $Token"};ContentType='application/json';TimeoutSec=20}
 if($null -ne $body){$params.Body=ConvertTo-Json $body -Depth 15}
 Invoke-RestMethod @params
}
function Key { [guid]::NewGuid().ToString() }
$address=Api Post "/customers/$Customer/addresses" @{label='Shipping';address='Quito test';countryCode='EC';active=$true;version=0}
if(!$address.id){throw 'Customer address creation failed'}
$category=Api Post '/catalog/lookups/categories' @{code='TEST';name='Test';active=$true}
$unit=Api Post '/catalog/lookups/units' @{code='UNIT';name='Unit';active=$true}
$tax=Api Post '/catalog/tax-rates' @{code='TEST_ZERO';name='Synthetic zero tax fixture';sriTaxCode='2';sriPercentageCode='0';rate=0;validFrom='2000-01-01'}
$product=Api Post '/catalog/products' @{sku='TEST';name='Synthetic product';kind='PRODUCT';categoryId=$category.id;unitId=$unit.id;price=10;taxRateIds=@($tax.id);active=$true;version=0}
$warehouse=Api Post '/inventory/warehouses' @{branchId=$Branch;code='MAIN';name='Main';active=$true}
$supplier=Api Post '/suppliers' @{identificationType='RUC';identification='1799999999004';legalName='Test supplier';active=$true;version=0}
$today=Get-Date -Format 'yyyy-MM-dd'
$purchase=Api Post '/documents' @{requestId=(Key);warehouseId=$warehouse.id;kind='PURCHASE';partyId=$supplier.id;documentDate=$today;lines=@(@{productId=$product.id;quantity=5;unitPrice=10;discount=0})}
Api Post "/documents/$($purchase.id)/confirm" @{requestId=(Key)} | Out-Null
$receipt=@{requestId=(Key);lines=@(@{lineId=$purchase.lines[0].id;quantity=5})}
Api Post "/documents/$($purchase.id)/receipts" $receipt | Out-Null
Api Post "/documents/$($purchase.id)/receipts" $receipt | Out-Null
$quote=Api Post '/documents' @{requestId=(Key);warehouseId=$warehouse.id;kind='QUOTE';partyId=$Customer;documentDate=$today;lines=@(@{productId=$product.id;quantity=2;unitPrice=10;discount=0})}
Api Post "/documents/$($quote.id)/confirm" @{requestId=(Key)} | Out-Null
$order=Api Post "/documents/$($quote.id)/convert" @{requestId=(Key);targetKind='ORDER'}
Api Post "/documents/$($order.id)/confirm" @{requestId=(Key)} | Out-Null
$sale=Api Post "/documents/$($order.id)/convert" @{requestId=(Key);targetKind='SALE'}
$confirm=@{requestId=(Key)}
Api Post "/documents/$($sale.id)/confirm" $confirm | Out-Null
Api Post "/documents/$($sale.id)/confirm" $confirm | Out-Null
$stock=Api Get "/inventory/warehouses/$($warehouse.id)/stock" $null
if($stock[0].quantity -ne 3){throw 'Stock reconciliation failed'}
$method=Api Post '/payments/methods' @{code='TEST';name='Test';sriCode='01';active=$true}
$pay=@{requestId=(Key);methodId=$method.id;amount=7;reference='Synthetic acceptance'}
Api Post "/payments/documents/$($sale.id)" $pay | Out-Null
Api Post "/payments/documents/$($sale.id)" $pay | Out-Null
$balance=Api Get "/documents/$($sale.id)" $null
if($balance.balance -ne 13){throw 'Payment balance failed'}
$totals=Api Get "/reports/totals?branchId=$Branch&kind=SALE&from=$today&to=$today" $null
if($totals.total -ne 20 -or $totals.documents -ne 1){throw 'Report reconciliation failed'}
Api Put "/sri/branches/$Branch/configuration" @{environment=1;emissionPoint='001';matrixAddress='Quito';branchAddress='Quito';accountingRequired=$false;providerRuc='1799999999001';fiscalProfile='GENERAL_NON_SPECIAL_NON_WITHHOLDING';fiscalValidFrom='2000-01-01'} | Out-Null
$fiscal=Api Get "/sri/branches/$Branch/configuration?environment=1" $null
if($fiscal.fiscalProfile -ne 'GENERAL_NON_SPECIAL_NON_WITHHOLDING' -or $fiscal.fiscalValidFrom -ne '2000-01-01'){throw 'Explicit synthetic fiscal profile was not persisted'}
$issue=@{requestId=(Key);saleId=$sale.id;environment=1;paymentMethodId=$method.id}
$invoice=Api Post '/sri/invoices' $issue
$replay=Api Post '/sri/invoices' $issue
if($invoice.id -ne $replay.id -or $invoice.accessKey.Length -ne 49){throw 'SRI idempotency failed'}
$processing=Api Get "/sri/invoices/$($invoice.id)/processing" $null
if($processing.initiatedBy -or $processing.authorizationNumber){throw 'Unprocessed invoice has processing metadata'}
$attempts=Api Get "/sri/invoices/$($invoice.id)/attempts?page=0&size=1" $null
if($null -ne $attempts -and @($attempts).Count -ne 0){throw 'Unprocessed invoice has transport attempts'}
$xml=Invoke-WebRequest "$Base/api/v1/companies/$Company/sri/invoices/$($invoice.id)/artifacts/GENERATED" -Headers @{Authorization="Bearer $Token"}
if(!$xml.Content.Contains('RUC Proveedor')){throw 'SRI XML failed'}
$rideDenied=$false
try{Api Get "/sri/invoices/$($invoice.id)/ride.pdf" $null | Out-Null}catch{if([int]$_.Exception.Response.StatusCode -eq 409){$rideDenied=$true}else{throw}}
if(!$rideDenied){throw 'PDF available before official authorization'}
$anonymousDenied=$false
try{Invoke-WebRequest "$Base/api/v1/companies/$Company/sri/invoices/$($invoice.id)/ride.pdf" | Out-Null}catch{if([int]$_.Exception.Response.StatusCode -eq 401){$anonymousDenied=$true}else{throw}}
if(!$anonymousDenied){throw 'PDF endpoint accepted anonymous access'}
$roles=Api Get '/roles' $null
if(!($roles | Where-Object code -eq 'CASHIER')){throw 'Operational role catalog missing'}
$audit=Api Get '/audit?size=100' $null
if(!($audit.content | Where-Object operation -eq 'payment.post')){throw 'Payment audit missing'}
$other=Invoke-RestMethod "$Base/api/v1/companies" -Method Post -Headers @{Authorization="Bearer $Token"} -ContentType 'application/json' -Body (@{ruc='1799999999005';legalName='Other ERP tenant'} | ConvertTo-Json)
foreach($path in @("/catalog/products/$($product.id)","/documents/$($sale.id)","/inventory/warehouses/$($warehouse.id)/stock","/sri/invoices/$($invoice.id)","/sri/invoices/$($invoice.id)/ride.pdf","/sri/invoices/$($invoice.id)/processing","/sri/invoices/$($invoice.id)/attempts","/payments/documents/$($sale.id)")){
 $denied=$false
 try{Invoke-RestMethod "$Base/api/v1/companies/$($other.id)$path" -Headers @{Authorization="Bearer $Token"} | Out-Null}catch{if([int]$_.Exception.Response.StatusCode -eq 404){$denied=$true}else{throw}}
 if(!$denied){throw "Cross-tenant resource exposed: $path"}
}
Write-Output 'PASS ERP: catalog, purchase receipt replay, quote/order/sale, stock, payment replay, reports, SRI XML and numbering. No external SRI call.'
Write-Output 'PASS HARDENING: multiple addresses, operational roles, audit, cross-tenant UUID substitution by an administrator of both companies.'
