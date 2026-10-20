#requires -Version 7.0
[CmdletBinding()]
param([string]$InventoryPath="$PSScriptRoot/../target/dependencies-runtime.json",[switch]$Online)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$reportPath=Join-Path $root 'target/dependency-audit.json'
New-Item -ItemType Directory -Path (Split-Path $reportPath -Parent) -Force | Out-Null
$report=[ordered]@{checkedAt=[DateTimeOffset]::UtcNow.ToString('o');source='OSV';status='INCOMPLETE';packageCount=0;findings=@();limitations='Runtime Maven coordinates only; excludes JDK, OS images, build/test tooling, exploitability and unpublished vulnerabilities.'}
# Replace stale success evidence even if loading/parsing the inventory fails.
$report | ConvertTo-Json -Depth 10 | Set-Content -LiteralPath $reportPath
$tree=Get-Content -LiteralPath $InventoryPath -Raw | ConvertFrom-Json -Depth 100
$packages=@{}
function Collect($node){
    if(!$node.groupId -or !$node.artifactId -or !$node.version){throw 'Invalid dependency inventory.'}
    $name="$($node.groupId):$($node.artifactId)"
    $packages["$name@$($node.version)"]=@{package=@{ecosystem='Maven';name=$name};version=[string]$node.version}
    foreach($child in $node.children){Collect $child}
}
# Only dependencies: the private project root is never sent to OSV.
foreach($child in $tree.children){Collect $child}
if($packages.Count -eq 0){throw 'Empty inventory is not a successful security audit.'}
$report.packageCount=$packages.Count
if(!$Online){$report.status='NOT_QUERIED';$report | ConvertTo-Json -Depth 10 | Set-Content -LiteralPath $reportPath;Write-Output "Inventory: $($packages.Count) dependencies. No vulnerability service queried. Use -Online explicitly.";return}
Write-Output "Querying OSV for $($packages.Count) dependency coordinates/versions only; no source, credentials or taxpayer data."
try{
    $active=@($packages.Values)
    $findings=[Collections.Generic.List[object]]::new()
    $seen=[Collections.Generic.HashSet[string]]::new()
    for($page=0;$active.Count -gt 0;$page++){
        if($page -ge 50){throw 'OSV pagination limit reached; audit incomplete.'}
        $next=[Collections.Generic.List[object]]::new()
        for($start=0;$start -lt $active.Count;$start+=100){
            $batch=@($active[$start..([Math]::Min($start+99,$active.Count-1))])
            $response=Invoke-RestMethod -Method Post -Uri 'https://api.osv.dev/v1/querybatch' -ContentType 'application/json' -Body (@{queries=$batch} | ConvertTo-Json -Depth 8) -TimeoutSec 45 -MaximumRedirection 0
            if(@($response.results).Count -ne $batch.Count){throw 'Incomplete OSV response.'}
            for($i=0;$i -lt $batch.Count;$i++){
                $result=$response.results[$i];$query=$batch[$i]
                foreach($vulnerability in $result.vulns){
                    if(!$vulnerability.id){throw 'Invalid OSV finding.'}
                    $key="$($query.package.name)@$($query.version)/$($vulnerability.id)"
                    if($seen.Add($key)){$findings.Add(@{package=$query.package.name;version=$query.version;id=$vulnerability.id})}
                }
                if($result.next_page_token){$next.Add(@{package=$query.package;version=$query.version;page_token=$result.next_page_token})}
            }
        }
        $active=@($next.ToArray())
    }
    $report.findings=@($findings.ToArray());$report.status=if($findings.Count){'FINDINGS'}else{'NO_KNOWN_FINDINGS'}
    $report | ConvertTo-Json -Depth 10 | Set-Content -LiteralPath $reportPath
    Write-Output "$($report.status): $($packages.Count) packages, $($findings.Count) findings. Evidence: $reportPath"
    if($findings.Count){exit 2}
}catch{
    $report.status='INCOMPLETE';$report | ConvertTo-Json -Depth 10 | Set-Content -LiteralPath $reportPath
    throw 'Dependency audit incomplete; check connectivity/inventory and rerun. This is not a clean security result.'
}
