param([int]$AppPort = 18089, [int]$DbPort = 55439)
$ErrorActionPreference = 'Stop'
$project = 'facturacion-acceptance-' + [guid]::NewGuid().ToString('N').Substring(0,12)
$env:DB_USERNAME = 'acceptance'
$env:DB_PASSWORD = [guid]::NewGuid().ToString('N')
$env:DB_PORT = "$DbPort"
$env:APP_PORT = "$AppPort"
$env:APP_BOOTSTRAP_ENABLED = 'true'
$env:APP_BOOTSTRAP_EMAIL = 'acceptance@example.test'
$env:APP_BOOTSTRAP_PASSWORD = [guid]::NewGuid().ToString('N')
$env:APP_BOOTSTRAP_NAME = 'Acceptance'
$base = "http://localhost:$AppPort"
function Request($method, $path, $body, $token) {
    $params = @{ Method=$method; Uri="$base$path"; ContentType='application/json'; TimeoutSec=15 }
    if ($null -ne $body) { $params.Body = ConvertTo-Json $body -Depth 10 }
    if ($token) { $params.Headers = @{ Authorization="Bearer $token" } }
    Invoke-RestMethod @params
}
function ExpectStatus($expected, $method, $path, $body, $token) {
    try { Request $method $path $body $token | Out-Null }
    catch {
        if ([int]$_.Exception.Response.StatusCode -eq $expected) { return }
        throw
    }
    throw "Expected HTTP $expected for $method $path"
}
try {
    # A unique Compose project ensures all created volumes belong to this test run.
    docker compose -p $project --profile app up --build -d
    if ($LASTEXITCODE -ne 0) { throw 'Compose startup failed' }
    $ready=$false
    for ($attempt=0; $attempt -lt 60; $attempt++) {
        try {
            $health=Invoke-RestMethod "$base/actuator/health" -TimeoutSec 3
            if ($health.status -eq 'UP') { $ready=$true; break }
        } catch { }
        Start-Sleep -Seconds 2
    }
    if (!$ready) { throw 'Backend did not become healthy' }
    $session=Request Post '/api/v1/auth/login' @{email=$env:APP_BOOTSTRAP_EMAIL;password=$env:APP_BOOTSTRAP_PASSWORD} $null
    $company=Request Post '/api/v1/companies' @{ruc='1799999999001';legalName='Acceptance company'} $session.accessToken
    $branch=Request Post "/api/v1/companies/$($company.id)/branches" @{code='001';name='Main'} $session.accessToken
    $customerBody=@{personType='NATURAL';identificationType='RUC';identification='1799999999003';legalName='Customer';status='ACTIVE';version=0}
    $customer=Request Post "/api/v1/companies/$($company.id)/customers" $customerBody $session.accessToken
    $customerPage=Request Get "/api/v1/companies/$($company.id)/customers?size=1" $null $session.accessToken
    if ($customerPage.totalElements -ne 1) { throw 'Customer pagination failed' }
    & "$PSScriptRoot/acceptance-erp.ps1" -Base $base -Token $session.accessToken -Company $company.id -Branch $branch.id -Customer $customer.id
    $userPassword=[guid]::NewGuid().ToString('N')
    $user=Request Post '/api/v1/users' @{email='member@example.test';password=$userPassword;fullName='Member';companyId=$company.id} $session.accessToken
    $member=Request Post '/api/v1/auth/login' @{email='member@example.test';password=$userPassword} $null
    ExpectStatus 403 Get "/api/v1/companies/$($company.id)" $null $member.accessToken
    $other=Request Post '/api/v1/companies' @{ruc='1799999999002';legalName='Other company'} $member.accessToken
    ExpectStatus 404 Get "/api/v1/companies/$($other.id)/customers/$($customer.id)" $null $member.accessToken
    ExpectStatus 404 Get "/api/v1/companies/$($other.id)" $null $session.accessToken
    ExpectStatus 401 Get "/api/v1/companies/$($company.id)" $null $null
    Request Put "/api/v1/companies/$($company.id)/members/$($user.id)/roles" @{roleCode='COMPANY_ADMIN'} $session.accessToken | Out-Null
    Request Get "/api/v1/companies/$($company.id)" $null $member.accessToken | Out-Null
    $rotated=Request Post '/api/v1/auth/refresh' @{refreshToken=$member.refreshToken} $null
    ExpectStatus 401 Get "/api/v1/companies/$($company.id)" $null $member.accessToken
    ExpectStatus 401 Post '/api/v1/auth/refresh' @{refreshToken=$member.refreshToken} $null
    ExpectStatus 401 Get "/api/v1/companies/$($company.id)" $null $rotated.accessToken
    $openapi=Request Get '/v3/api-docs' $null $null
    if (!$openapi.paths.'/api/v1/auth/login') { throw 'Missing OpenAPI login contract' }
    foreach($path in @('/api/v1/companies/{company}/catalog/products','/api/v1/companies/{company}/documents','/api/v1/companies/{company}/payments/methods','/api/v1/companies/{company}/reports/totals','/api/v1/companies/{company}/sri/invoices','/api/v1/me/sessions')) {
        if($openapi.paths.PSObject.Properties.Name -notcontains $path){throw "Missing OpenAPI contract: $path"}
    }
    Write-Output 'PASS: Compose, bootstrap, login, company/branch/user/customer creation, RBAC, isolation, pagination, refresh replay, OpenAPI.'
} finally {
    if ($project -notmatch '^facturacion-acceptance-[a-f0-9]{12}$') { throw 'Invalid test cleanup target' }
    docker compose -p $project --profile app down -v
    Remove-Item Env:DB_PASSWORD,Env:APP_BOOTSTRAP_PASSWORD -ErrorAction SilentlyContinue
}
