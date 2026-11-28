# Phase 7 persistence verification after a Spring Boot restart.
# Run against the same app.data-dir used by phase-7-http-tests.ps1.

$base = 'http://localhost:8080'
$tomorrow = (Get-Date).AddDays(1).ToString('yyyy-MM-dd')

function Invoke-Api {
  param([string]$Method, [string]$Path, $Body, [string]$Token)
  $url = $base + $Path
  $headers = @{}
  if ($Token) { $headers['Authorization'] = 'Bearer ' + $Token }
  $json = $null
  if ($null -ne $Body) { $json = $Body | ConvertTo-Json -Depth 12 -Compress }
  try {
    if ($null -ne $json) {
      $r = Invoke-WebRequest -Uri $url -Method $Method -Headers $headers -ContentType 'application/json' -Body $json -UseBasicParsing -ErrorAction Stop
    } else {
      $r = Invoke-WebRequest -Uri $url -Method $Method -Headers $headers -UseBasicParsing -ErrorAction Stop
    }
    return [pscustomobject]@{ Status = [int]$r.StatusCode; Body = [string]$r.Content }
  } catch {
    $response = $_.Exception.Response
    if ($null -ne $response) {
      $stream = $response.GetResponseStream()
      $text = ''
      if ($null -ne $stream) {
        $reader = New-Object System.IO.StreamReader($stream)
        $text = $reader.ReadToEnd()
        $reader.Dispose()
      }
      return [pscustomobject]@{ Status = [int]$response.StatusCode; Body = $text }
    }
    return [pscustomobject]@{ Status = 0; Body = $_.Exception.Message }
  }
}

function Parse-Json {
  param([string]$Text)
  try { return $Text | ConvertFrom-Json } catch { return $null }
}

function Check {
  param([string]$Id, [string]$Name, [int]$Expected, [object]$Response, [bool]$ExtraOk, [string]$Detail)
  $result = if (($Expected -eq $Response.Status) -and $ExtraOk) { 'PASS' } else { 'FAIL' }
  Write-Output "$Id`t$Name`t$Expected`t$($Response.Status)`t$result`t$Detail"
}

Write-Output 'ID`tTEST`tEXPECTED`tACTUAL`tRESULT`tDETAIL'

$r = Invoke-Api -Method GET -Path '/api/health'
Check 'P01' 'Backend restarted and healthy' 200 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'phase7student'; password = 'Student@123' }
$studentToken = (Parse-Json $r.Body).token
Check 'P02' 'Student account restored' 200 $r ([bool]$studentToken) 'phase7student login'

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'phase7vendor'; password = 'Vendor@123' }
$vendorToken = (Parse-Json $r.Body).token
Check 'P03' 'Vendor account restored' 200 $r ([bool]$vendorToken) 'phase7vendor login'

$r = Invoke-Api -Method GET -Path '/api/services?availableOnly=false'
$data = Parse-Json $r.Body
Check 'P04' 'All three services restored' 200 $r ($data.count -eq 3) "count=$($data.count)"

$r = Invoke-Api -Method GET -Path '/api/services?availableOnly=true'
$data = Parse-Json $r.Body
Check 'P05' 'Availability flag restored' 200 $r ($data.count -eq 2) "count=$($data.count)"

$r = Invoke-Api -Method GET -Path '/api/services/1'
$data = Parse-Json $r.Body
Check 'P06' 'Edited price restored' 200 $r ($data.price -eq 7.5) "price=$($data.price)"

$r = Invoke-Api -Method GET -Path '/api/bookings/student/1' -Token $studentToken
$data = Parse-Json $r.Body
$status1 = ($data.bookings | Where-Object { $_.id -eq 1 }).status
$status2 = ($data.bookings | Where-Object { $_.id -eq 2 }).status
Check 'P07' 'Student bookings and statuses restored' 200 $r (($data.count -eq 2) -and ($status1 -eq 'CANCELLED') -and ($status2 -eq 'COMPLETED')) "count=$($data.count), booking1=$status1, booking2=$status2"

$r = Invoke-Api -Method GET -Path '/api/bookings/vendor/2' -Token $vendorToken
$data = Parse-Json $r.Body
Check 'P08' 'Vendor booking view restored' 200 $r ($data.count -eq 2) "count=$($data.count)"

$planBody = @{
  startingLocation = 'Library'
  startTime = '09:00'
  deadline = "${tomorrow}T18:00"
  errands = @(
    @{ name = 'Buy notebook'; category = 'ESSENTIALS'; priority = 'MEDIUM'; preferredCompletionTime = '17:30'; estimatedDurationMinutes = 10; location = 'Student Center' },
    @{ name = 'Collect parcel'; category = 'PARCEL'; priority = 'URGENT'; preferredCompletionTime = '17:10'; estimatedDurationMinutes = 15; location = 'Block C' },
    @{ name = 'Print assignment'; category = 'PRINTING'; priority = 'HIGH'; preferredCompletionTime = '16:50'; estimatedDurationMinutes = 10; location = 'Library' }
  )
}
$r = Invoke-Api -Method POST -Path '/api/errands/plan' -Body $planBody -Token $studentToken
$data = Parse-Json $r.Body
Check 'P09' 'Assistant works with restored data' 200 $r ($data.stopCount -eq 3) "stops=$($data.stopCount), feasible=$($data.feasible)"
