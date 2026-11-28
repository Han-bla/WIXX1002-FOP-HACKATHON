# Phase 7 HTTP functional tests.
# Requires the Spring Boot app to be running on http://localhost:8080
# with a fresh data directory, for example backend/target/phase7-http-data.

$base = 'http://localhost:8080'
$script:results = @()

function Invoke-Api {
  param(
    [string]$Method,
    [string]$Path,
    $Body,
    [string]$Token
  )

  $url = $base + $Path
  $headers = @{}
  if ($Token) {
    $headers['Authorization'] = 'Bearer ' + $Token
  }

  $json = $null
  if ($null -ne $Body) {
    $json = $Body | ConvertTo-Json -Depth 12 -Compress
  }

  $status = 0
  $text = ''

  try {
    if ($null -ne $json) {
      $response = Invoke-WebRequest -Uri $url -Method $Method -Headers $headers -ContentType 'application/json' -Body $json -UseBasicParsing -ErrorAction Stop
    } else {
      $response = Invoke-WebRequest -Uri $url -Method $Method -Headers $headers -UseBasicParsing -ErrorAction Stop
    }
    $status = [int]$response.StatusCode
    $text = [string]$response.Content
  } catch {
    $response = $_.Exception.Response
    if ($null -ne $response) {
      $status = [int]$response.StatusCode
      $stream = $response.GetResponseStream()
      if ($null -ne $stream) {
        $reader = New-Object System.IO.StreamReader($stream)
        $text = $reader.ReadToEnd()
        $reader.Dispose()
      }
    } else {
      $status = 0
      $text = $_.Exception.Message
    }
  }

  return [pscustomobject]@{ Status = $status; Body = $text }
}

function Short {
  param([string]$Text, [int]$Length = 220)
  if (-not $Text) {
    return ''
  }
  $clean = $Text -replace '\s+', ' '
  if ($clean.Length -gt $Length) {
    return $clean.Substring(0, $Length) + '...'
  }
  return $clean
}

function Parse-Json {
  param([string]$Text)
  try {
    return $Text | ConvertFrom-Json
  } catch {
    return $null
  }
}

function Check {
  param(
    [string]$Id,
    [string]$Name,
    [int]$Expected,
    [object]$Response,
    [bool]$ExtraOk = $true,
    [string]$Detail = ''
  )

  $passed = ($Expected -eq $Response.Status) -and $ExtraOk
  $result = if ($passed) { 'PASS' } else { 'FAIL' }
  $line = "$Id`t$Name`t$Expected`t$($Response.Status)`t$result`t$(Short -Text $Detail)"
  $script:results += $line
  Write-Output $line
}

$tomorrow = (Get-Date).AddDays(1).ToString('yyyy-MM-dd')
$yesterday = (Get-Date).AddDays(-1).ToString('yyyy-MM-dd')
$deadline = "${tomorrow}T18:00"
$impossibleDeadline = "${tomorrow}T09:05"
$pastDeadline = "${yesterday}T18:00"

Write-Output 'ID`tTEST`tEXPECTED`tACTUAL`tRESULT`tDETAIL'

# ---------------------------------------------------------------------------
# A. System integration and health
# ---------------------------------------------------------------------------
$r = Invoke-Api -Method GET -Path '/api/health'
Check 'A01' 'Health endpoint' 200 $r $true $r.Body

# ---------------------------------------------------------------------------
# B. Student registration and login
# ---------------------------------------------------------------------------
$studentRegister = @{
  role = 'STUDENT'
  username = 'phase7student'
  password = 'Student@123'
  fullName = 'Phase Seven Student'
  email = 'phase7.student@campus.edu'
  phone = '0120000001'
  studentNumber = 'P7001'
}
$r = Invoke-Api -Method POST -Path '/api/auth/register' -Body $studentRegister
$studentToken = (Parse-Json $r.Body).token
$studentId = (Parse-Json $r.Body).user.id
Check 'B01' 'Valid student registration' 201 $r ($studentToken -and $studentId -eq 1) "studentId=$studentId"

$r = Invoke-Api -Method POST -Path '/api/auth/register' -Body $studentRegister
Check 'B02' 'Duplicate student registration' 409 $r $true $r.Body

$badStudent = @{
  role = 'STUDENT'
  username = 'x'
  password = 'short'
  fullName = 'Bad Student'
  email = 'not-an-email'
  phone = '0120000009'
  studentNumber = 'P7009'
}
$r = Invoke-Api -Method POST -Path '/api/auth/register' -Body $badStudent
Check 'B03' 'Invalid student registration' 400 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'phase7student'; password = 'Student@123' }
Check 'B04' 'Student login by username' 200 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'phase7.student@campus.edu'; password = 'Student@123' }
Check 'B05' 'Student login by email' 200 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'phase7student'; password = 'Wrong@123' }
Check 'B06' 'Invalid student login password' 401 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'ghostuser'; password = 'Ghost@123' }
Check 'B07' 'Unknown login identifier' 401 $r $true $r.Body

$r = Invoke-Api -Method GET -Path '/api/auth/me' -Token $studentToken
Check 'B08' 'Authenticated identity' 200 $r ((Parse-Json $r.Body).id -eq $studentId) $r.Body

$r = Invoke-Api -Method GET -Path '/api/auth/me' -Token 'not-a-real-token'
Check 'B09' 'Invalid Bearer token' 401 $r $true $r.Body

# ---------------------------------------------------------------------------
# C. Vendor registration and login
# ---------------------------------------------------------------------------
$vendorRegister = @{
  role = 'VENDOR'
  username = 'phase7vendor'
  password = 'Vendor@123'
  fullName = 'Phase Seven Vendor'
  email = 'phase7.vendor@campus.edu'
  phone = '0120000002'
  businessName = 'Phase Seven Services'
  businessLocation = 'Block A'
}
$r = Invoke-Api -Method POST -Path '/api/auth/register' -Body $vendorRegister
$vendorToken = (Parse-Json $r.Body).token
$vendorId = (Parse-Json $r.Body).user.id
Check 'C01' 'Valid vendor registration' 201 $r ($vendorToken -and $vendorId -eq 2) "vendorId=$vendorId"

$r = Invoke-Api -Method POST -Path '/api/auth/register' -Body $vendorRegister
Check 'C02' 'Duplicate vendor registration' 409 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'phase7vendor'; password = 'Vendor@123' }
Check 'C03' 'Vendor login' 200 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/login' -Body @{ identifier = 'phase7vendor'; password = 'Wrong@123' }
Check 'C04' 'Invalid vendor login' 401 $r $true $r.Body

# ---------------------------------------------------------------------------
# D. Service creation, validation, search, detail and availability
# ---------------------------------------------------------------------------
$service1Body = @{
  title = 'A4 assignment printing'
  description = 'Black-and-white A4 printing with stapling.'
  category = 'PRINTING'
  price = 7.00
  location = 'Library'
  openTime = '08:00'
  closeTime = '18:00'
  durationMinutes = 15
}
$r = Invoke-Api -Method POST -Path '/api/services' -Body $service1Body -Token $vendorToken
$service1Id = (Parse-Json $r.Body).id
Check 'D01' 'Create printing service' 201 $r ($service1Id -eq 1) "serviceId=$service1Id"

$service2Body = @{
  title = 'Parcel collection at Block C'
  description = 'Collect a parcel and deliver it to the library.'
  category = 'PARCEL'
  price = 8.00
  location = 'Block C'
  openTime = '08:00'
  closeTime = '18:00'
  durationMinutes = 20
}
$r = Invoke-Api -Method POST -Path '/api/services' -Body $service2Body -Token $vendorToken
$service2Id = (Parse-Json $r.Body).id
Check 'D02' 'Create parcel service' 201 $r ($service2Id -eq 2) "serviceId=$service2Id"

$service3Body = @{
  title = 'Notebook and stationery pickup'
  description = 'Pick up notebooks, pens and stationery.'
  category = 'ESSENTIALS'
  price = 5.00
  location = 'Student Center'
  openTime = '08:00'
  closeTime = '18:00'
  durationMinutes = 10
}
$r = Invoke-Api -Method POST -Path '/api/services' -Body $service3Body -Token $vendorToken
$service3Id = (Parse-Json $r.Body).id
Check 'D03' 'Create essentials service' 201 $r ($service3Id -eq 3) "serviceId=$service3Id"

$r = Invoke-Api -Method POST -Path '/api/services' -Body $service1Body
Check 'D04' 'Create service without token' 401 $r $true $r.Body

$badService = @{
  title = 'Bad price service'
  description = 'Should be rejected.'
  category = 'PRINTING'
  price = -1
  location = 'Library'
  openTime = '08:00'
  closeTime = '18:00'
  durationMinutes = 15
}
$r = Invoke-Api -Method POST -Path '/api/services' -Body $badService -Token $vendorToken
Check 'D05' 'Invalid service price' 400 $r $true $r.Body

$r = Invoke-Api -Method GET -Path '/api/services?keyword=parcel'
Check 'D06' 'Service keyword search' 200 $r ((Parse-Json $r.Body).count -eq 1) "count=$((Parse-Json $r.Body).count)"

$r = Invoke-Api -Method GET -Path '/api/services?category=PRINTING'
Check 'D07' 'Service category filter' 200 $r ((Parse-Json $r.Body).count -eq 1) "count=$((Parse-Json $r.Body).count)"

$r = Invoke-Api -Method GET -Path '/api/services?location=Library'
Check 'D08' 'Service location filter' 200 $r ((Parse-Json $r.Body).count -eq 1) "count=$((Parse-Json $r.Body).count)"

$r = Invoke-Api -Method GET -Path '/api/services?minPrice=7&maxPrice=8'
Check 'D09' 'Service price range filter' 200 $r ((Parse-Json $r.Body).count -eq 2) "count=$((Parse-Json $r.Body).count)"

$r = Invoke-Api -Method GET -Path '/api/services?category=GHOST'
Check 'D10' 'Invalid category filter' 400 $r $true $r.Body

$r = Invoke-Api -Method GET -Path '/api/services?minPrice=20&maxPrice=1'
Check 'D11' 'Invalid price range filter' 400 $r $true $r.Body

$r = Invoke-Api -Method GET -Path "/api/services/$service1Id"
Check 'D12' 'Service detail by id' 200 $r ((Parse-Json $r.Body).title -eq 'A4 assignment printing') $r.Body

$r = Invoke-Api -Method GET -Path '/api/services/999999'
Check 'D13' 'Invalid service id detail' 404 $r $true $r.Body

$r = Invoke-Api -Method GET -Path "/api/services/$service1Id/availability?time=10:00"
Check 'D14' 'Service availability at open time' 200 $r $true $r.Body

$r = Invoke-Api -Method GET -Path "/api/services/$service1Id/availability?time=25:00"
Check 'D15' 'Invalid availability time' 400 $r $true $r.Body

# ---------------------------------------------------------------------------
# E. Smart Errand Assistant
# ---------------------------------------------------------------------------
$errands = @(
  @{
    name = 'Buy notebook'
    category = 'ESSENTIALS'
    priority = 'MEDIUM'
    preferredCompletionTime = '17:30'
    estimatedDurationMinutes = 10
    location = 'Student Center'
  },
  @{
    name = 'Collect parcel'
    category = 'PARCEL'
    priority = 'URGENT'
    preferredCompletionTime = '17:10'
    estimatedDurationMinutes = 15
    location = 'Block C'
  },
  @{
    name = 'Print assignment'
    category = 'PRINTING'
    priority = 'HIGH'
    preferredCompletionTime = '16:50'
    estimatedDurationMinutes = 10
    location = 'Library'
  }
)

$planBody = @{
  startingLocation = 'Library'
  startTime = '09:00'
  deadline = $deadline
  errands = $errands
}

$r = Invoke-Api -Method POST -Path '/api/errands/plan' -Body $planBody -Token $studentToken
$plan = Parse-Json $r.Body
$planOk = ($null -ne $plan) -and ($plan.stopCount -eq 3) -and ($plan.optimal -eq $false) -and ($plan.stops.Count -eq 3)
Check 'E01' 'Valid errand schedule' 200 $r $planOk "feasible=$($plan.feasible), feasibility=$($plan.feasibility), stops=$($plan.stopCount), optimal=$($plan.optimal), completion=$($plan.estimatedCompletionTime)"

$impossibleBody = @{
  startingLocation = 'Library'
  startTime = '09:00'
  deadline = $impossibleDeadline
  errands = $errands
}
$r = Invoke-Api -Method POST -Path '/api/errands/plan' -Body $impossibleBody -Token $studentToken
$impossiblePlan = Parse-Json $r.Body
Check 'E02' 'Impossible deadline returns infeasible plan' 200 $r ($impossiblePlan.feasible -eq $false) "feasible=$($impossiblePlan.feasible), slack=$($impossiblePlan.slackMinutes), completion=$($impossiblePlan.estimatedCompletionTime)"

$r = Invoke-Api -Method POST -Path '/api/errands/plan' -Body @{ startingLocation = 'Library'; deadline = $deadline } -Token $studentToken
Check 'E03' 'Plan with missing errands' 400 $r $true $r.Body

$invalidErrandPlan = @{
  startingLocation = 'Library'
  startTime = '09:00'
  deadline = $deadline
  errands = @(
    @{
      name = 'Bad duration'
      category = 'PRINTING'
      priority = 'HIGH'
      estimatedDurationMinutes = 0
      location = 'Library'
    }
  )
}
$r = Invoke-Api -Method POST -Path '/api/errands/plan' -Body $invalidErrandPlan -Token $studentToken
Check 'E04' 'Plan with invalid errand duration' 400 $r $true $r.Body

$pastPlan = @{
  startingLocation = 'Library'
  startTime = '09:00'
  deadline = $pastDeadline
  errands = $errands
}
$r = Invoke-Api -Method POST -Path '/api/errands/plan' -Body $pastPlan -Token $studentToken
Check 'E05' 'Plan with past deadline' 400 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/errands/plan' -Body $planBody -Token $vendorToken
Check 'E06' 'Vendor cannot use student planner' 403 $r $true $r.Body

# ---------------------------------------------------------------------------
# F. Booking creation, cancellation and status updates
# ---------------------------------------------------------------------------
$booking1Body = @{
  serviceId = $service1Id
  scheduledDate = $tomorrow
  scheduledTime = '09:00'
  notes = 'Phase 7 printing test.'
}
$r = Invoke-Api -Method POST -Path '/api/bookings' -Body $booking1Body -Token $studentToken
$booking1Id = (Parse-Json $r.Body).id
$booking1Price = (Parse-Json $r.Body).totalPrice
Check 'F01' 'Create booking' 201 $r ($booking1Id -eq 1) "bookingId=$booking1Id, price=$booking1Price"

$booking2Body = @{
  serviceId = $service2Id
  scheduledDate = $tomorrow
  scheduledTime = '10:00'
  notes = 'Phase 7 parcel test.'
}
$r = Invoke-Api -Method POST -Path '/api/bookings' -Body $booking2Body -Token $studentToken
$booking2Id = (Parse-Json $r.Body).id
Check 'F02' 'Create second booking for status flow' 201 $r ($booking2Id -eq 2) "bookingId=$booking2Id"

$r = Invoke-Api -Method POST -Path '/api/bookings' -Body @{ serviceId = 999999; scheduledDate = $tomorrow; scheduledTime = '09:00' } -Token $studentToken
Check 'F03' 'Booking with invalid service id' 404 $r $true $r.Body

$r = Invoke-Api -Method POST -Path '/api/bookings' -Body @{ scheduledDate = $tomorrow; scheduledTime = '09:00' } -Token $studentToken
Check 'F04' 'Booking with missing service id' 400 $r $true $r.Body

$r = Invoke-Api -Method GET -Path "/api/bookings/student/$studentId" -Token $studentToken
Check 'F05' 'Student booking list' 200 $r ((Parse-Json $r.Body).count -eq 2) "count=$((Parse-Json $r.Body).count)"

$r = Invoke-Api -Method GET -Path "/api/bookings/vendor/$vendorId" -Token $vendorToken
Check 'F06' 'Vendor booking list' 200 $r ((Parse-Json $r.Body).count -eq 2) "count=$((Parse-Json $r.Body).count)"

$r = Invoke-Api -Method PATCH -Path "/api/bookings/$booking1Id/status" -Body @{ status = 'CANCELLED' } -Token $studentToken
Check 'F07' 'Student cancels booking' 200 $r ((Parse-Json $r.Body).status -eq 'CANCELLED') "status=$((Parse-Json $r.Body).status)"

$r = Invoke-Api -Method PATCH -Path "/api/bookings/$booking2Id/status" -Body @{ status = 'COMPLETED' } -Token $vendorToken
Check 'F08' 'Illegal pending to completed transition' 400 $r $true $r.Body

$r = Invoke-Api -Method PATCH -Path '/api/bookings/999999/status' -Body @{ status = 'ACCEPTED' } -Token $vendorToken
Check 'F09' 'Invalid booking id status update' 404 $r $true $r.Body

$r = Invoke-Api -Method PATCH -Path "/api/bookings/$booking2Id/status" -Body @{ status = 'ACCEPTED' } -Token $vendorToken
Check 'F10' 'Vendor accepts booking' 200 $r ((Parse-Json $r.Body).status -eq 'ACCEPTED') "status=$((Parse-Json $r.Body).status)"

$r = Invoke-Api -Method PATCH -Path "/api/bookings/$booking2Id/status" -Body @{ status = 'IN_PROGRESS' } -Token $vendorToken
Check 'F11' 'Vendor starts booking' 200 $r ((Parse-Json $r.Body).status -eq 'IN_PROGRESS') "status=$((Parse-Json $r.Body).status)"

$r = Invoke-Api -Method PATCH -Path "/api/bookings/$booking2Id/status" -Body @{ status = 'READY_FOR_COLLECTION' } -Token $vendorToken
Check 'F12' 'Vendor marks booking ready' 200 $r ((Parse-Json $r.Body).status -eq 'READY_FOR_COLLECTION') "status=$((Parse-Json $r.Body).status)"

$r = Invoke-Api -Method PATCH -Path "/api/bookings/$booking2Id/status" -Body @{ status = 'COMPLETED' } -Token $vendorToken
Check 'F13' 'Vendor completes booking' 200 $r ((Parse-Json $r.Body).status -eq 'COMPLETED') "status=$((Parse-Json $r.Body).status)"

# ---------------------------------------------------------------------------
# G. Service editing, unavailability and deletion
# ---------------------------------------------------------------------------
$update1 = @{
  title = 'A4 assignment printing'
  description = 'Black-and-white A4 printing with stapling.'
  category = 'PRINTING'
  price = 7.50
  location = 'Library'
  openTime = '08:00'
  closeTime = '18:00'
  durationMinutes = 15
  available = $true
}
$r = Invoke-Api -Method PUT -Path "/api/services/$service1Id" -Body $update1 -Token $vendorToken
Check 'G01' 'Edit service price' 200 $r ((Parse-Json $r.Body).price -eq 7.5) "price=$((Parse-Json $r.Body).price)"

$badUpdate = @{
  title = 'A4 assignment printing'
  description = 'Black-and-white A4 printing with stapling.'
  category = 'PRINTING'
  price = -1
  location = 'Library'
  openTime = '08:00'
  closeTime = '18:00'
  durationMinutes = 15
  available = $true
}
$r = Invoke-Api -Method PUT -Path "/api/services/$service1Id" -Body $badUpdate -Token $vendorToken
Check 'G02' 'Invalid service edit' 400 $r $true $r.Body

$update3 = @{
  title = 'Notebook and stationery pickup'
  description = 'Pick up notebooks, pens and stationery.'
  category = 'ESSENTIALS'
  price = 5.00
  location = 'Student Center'
  openTime = '08:00'
  closeTime = '18:00'
  durationMinutes = 10
  available = $false
}
$r = Invoke-Api -Method PUT -Path "/api/services/$service3Id" -Body $update3 -Token $vendorToken
Check 'G03' 'Mark service unavailable' 200 $r ((Parse-Json $r.Body).available -eq $false) "available=$((Parse-Json $r.Body).available)"

$r = Invoke-Api -Method GET -Path "/api/services/$service3Id/availability?time=10:00"
Check 'G04' 'Availability check on unavailable service' 200 $r ((Parse-Json $r.Body).available -eq $false) $r.Body

$r = Invoke-Api -Method POST -Path '/api/bookings' -Body @{ serviceId = $service3Id; scheduledDate = $tomorrow; scheduledTime = '09:00' } -Token $studentToken
Check 'G05' 'Booking unavailable service' 409 $r $true $r.Body

$r = Invoke-Api -Method DELETE -Path "/api/services/$service3Id" -Token $vendorToken
Check 'G06' 'Soft delete service' 200 $r $true $r.Body

$r = Invoke-Api -Method GET -Path '/api/services?availableOnly=true'
Check 'G07' 'Available services after deletion' 200 $r ((Parse-Json $r.Body).count -eq 2) "count=$((Parse-Json $r.Body).count)"

$r = Invoke-Api -Method GET -Path '/api/services?availableOnly=false'
Check 'G08' 'All services including inactive' 200 $r ((Parse-Json $r.Body).count -eq 3) "count=$((Parse-Json $r.Body).count)"

# ---------------------------------------------------------------------------
# H. Logout session invalidation
# ---------------------------------------------------------------------------
$logoutRegister = @{
  role = 'STUDENT'
  username = 'phase7logout'
  password = 'Student@123'
  fullName = 'Logout Test Student'
  email = 'phase7.logout@campus.edu'
  phone = '0120000003'
  studentNumber = 'P7003'
}
$r = Invoke-Api -Method POST -Path '/api/auth/register' -Body $logoutRegister
$logoutToken = (Parse-Json $r.Body).token
Check 'H01' 'Register logout test student' 201 $r ([bool]$logoutToken) $r.Body

$r = Invoke-Api -Method POST -Path '/api/auth/logout' -Token $logoutToken
Check 'H02' 'Logout' 204 $r $true $r.Body

$r = Invoke-Api -Method GET -Path '/api/auth/me' -Token $logoutToken
Check 'H03' 'Token invalid after logout' 401 $r $true $r.Body

# ---------------------------------------------------------------------------
# Summary
# ---------------------------------------------------------------------------
$passes = @($script:results | Where-Object { $_ -match "`tPASS`t" }).Count
$fails = @($script:results | Where-Object { $_ -match "`tFAIL`t" }).Count
Write-Output "SUMMARY`tTOTAL $($script:results.Count)`tPASS $passes`tFAIL $fails"
