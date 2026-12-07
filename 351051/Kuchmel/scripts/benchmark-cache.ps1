param(
    [ValidateRange(1, 500)]
    [int]$Requests = 120,
    [string]$Publisher = 'http://localhost:24110'
)

$ErrorActionPreference = 'Stop'
$client = [System.Net.Http.HttpClient]::new()
$client.Timeout = [TimeSpan]::FromSeconds(10)
$baseUrl = $Publisher.TrimEnd('/') + '/api/v1.0/'
$recordPaths = [System.Collections.Generic.List[string]]::new()

function Invoke-Api([string]$Method, [string]$Path, [int]$ExpectedStatus, $Body = $null) {
    $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Method), $baseUrl + $Path)
    try {
        if ($null -ne $Body) {
            $request.Content = [System.Net.Http.StringContent]::new(
                ($Body | ConvertTo-Json -Compress), [Text.Encoding]::UTF8, 'application/json'
            )
        }
        $response = $client.SendAsync($request).GetAwaiter().GetResult()
        try {
            $status = [int]$response.StatusCode
            if ($status -ne $ExpectedStatus) {
                throw "$Method $Path returned $status, expected $ExpectedStatus"
            }
            if ($ExpectedStatus -ne 204) {
                $text = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
                return ConvertFrom-Json -InputObject $text
            }
        } finally {
            $response.Dispose()
        }
    } finally {
        $request.Dispose()
    }
}

function New-Record([string]$Resource, $Body) {
    $created = Invoke-Api POST $Resource 201 $Body
    $recordPaths.Add("$Resource/$($created.id)")
    return $created
}

function Measure-Reads([string]$Phase, [long[]]$Ids) {
    $durations = [System.Collections.Generic.List[double]]::new()
    $batch = [Diagnostics.Stopwatch]::StartNew()
    foreach ($id in $Ids) {
        $requestTime = [Diagnostics.Stopwatch]::StartNew()
        $post = Invoke-Api GET "posts/$id" 200
        $durations.Add($requestTime.Elapsed.TotalMilliseconds)
        if ($post.id -ne $id -or $post.state -ne 'APPROVE') {
            throw "Unexpected response for post $id"
        }
    }
    $batch.Stop()

    $sorted = @($durations | Sort-Object)
    [pscustomobject]@{
        phase = $Phase
        requests = $Ids.Count
        concurrency = 1
        mean_ms = [math]::Round(($durations | Measure-Object -Average).Average, 3)
        p50_ms = [math]::Round($sorted[[int][math]::Ceiling($Ids.Count * 0.50) - 1], 3)
        p95_ms = [math]::Round($sorted[[int][math]::Ceiling($Ids.Count * 0.95) - 1], 3)
        requests_per_second = [math]::Round($Ids.Count / $batch.Elapsed.TotalSeconds, 2)
    }
}

try {
    $suffix = [guid]::NewGuid().ToString('N').Substring(0, 12)
    $user = New-Record users @{login="cache-bench-$suffix"; password='benchmark-only'; firstname='Cache'; lastname='Benchmark'}
    $issue = New-Record issues @{userId=$user.id; title="Cache benchmark $suffix"; content='Temporary benchmark issue'}
    $ids = [System.Collections.Generic.List[long]]::new()
    for ($i = 1; $i -le $Requests; $i++) {
        $post = New-Record posts @{issueId=$issue.id; content="Benchmark message $i"}
        $ids.Add($post.id)
    }

    $barrier = New-Record posts @{issueId=$issue.id; content='Benchmark warmup message'}
    for ($i = 0; $i -lt 20; $i++) {
        $null = Invoke-Api GET "posts/$($barrier.id)" 200
    }
    Measure-Reads cold $ids.ToArray()
    Measure-Reads warm $ids.ToArray()
} finally {
    for ($i = $recordPaths.Count - 1; $i -ge 0; $i--) {
        try {
            Invoke-Api DELETE $recordPaths[$i] 204
        } catch {
            Write-Warning "Cleanup failed for $($recordPaths[$i]): $_"
        }
    }
    $client.Dispose()
}
