<#
.SYNOPSIS
  Runs the instructor's hidden tests against a student's copy of a practice project.

.DESCRIPTION
  1. Copies <ProjectFolder> to a temporary folder (without target/ and .idea/), so the student's folder is never touched.
  2. Optionally applies the instructor's solution.patch (-ApplySolution) - useful to check the answer key.
  3. Copies hidden-tests\ into src\test\java\ (package com.practice.<domain>.hidden).
  4. Runs "mvnw test" and prints a pass/fail table for hidden and visible tests.
  5. Deletes the temporary copy (unless -KeepCopy).

.EXAMPLE
  .\run-hidden-tests.ps1 C:\JavaProjects\aws-practice-projects\aws-practice-1-loan-wallet
  .\run-hidden-tests.ps1 C:\Students\anna\aws-practice-3-issue-tracker -KeepCopy
  .\run-hidden-tests.ps1 C:\JavaProjects\aws-practice-projects\aws-practice-2-movie-watchlist -ApplySolution
#>
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$ProjectFolder,
    [switch]$ApplySolution,
    [switch]$KeepCopy
)

$ErrorActionPreference = 'Stop'
$instructorRoot = $PSScriptRoot

$project = (Resolve-Path $ProjectFolder).Path
$pomPath = Join-Path $project 'pom.xml'
if (-not (Test-Path $pomPath)) { throw "No pom.xml in $project" }

# The pom's artifactId names the answer-key folder (loan-wallet, movie-watchlist, issue-tracker).
[xml]$pom = Get-Content $pomPath
$key = $pom.project.artifactId
$keyFolder = Join-Path $instructorRoot $key
$hiddenTests = Join-Path $keyFolder 'hidden-tests'
if (-not (Test-Path $hiddenTests)) { throw "No hidden tests for artifactId '$key' (expected $hiddenTests)" }

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$work = Join-Path ([IO.Path]::GetTempPath()) "hidden-run-$key-$stamp"
Write-Host "Copying $project -> $work"
robocopy $project $work /E /XD target .idea /NFL /NDL /NJH /NJS /NP | Out-Null
if ($LASTEXITCODE -ge 8) { throw "robocopy failed with exit code $LASTEXITCODE" }

try {
    Push-Location $work

    if ($ApplySolution) {
        $patch = Join-Path $keyFolder 'solution.patch'
        Write-Host "Applying $patch"
        git apply --whitespace=nowarn $patch
        if ($LASTEXITCODE -ne 0) { throw "solution.patch did not apply cleanly" }
    }

    Write-Host "Adding hidden tests from $hiddenTests"
    Copy-Item -Path (Join-Path $hiddenTests '*') -Destination (Join-Path $work 'src\test\java') -Recurse -Force

    Write-Host "Running mvnw test (this takes a minute)..."
    $log = Join-Path $work 'hidden-run.log'
    & cmd /c "cd /d `"$work`" && .\mvnw.cmd -B test -Dmaven.test.failure.ignore=true > `"$log`" 2>&1"
    $mvnExit = $LASTEXITCODE

    $reports = Get-ChildItem (Join-Path $work 'target\surefire-reports') -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue
    if (-not $reports) {
        Write-Host "No test reports - the build probably failed to compile. Last lines of the log:" -ForegroundColor Red
        Get-Content $log -Tail 40
        exit 2
    }

    $results = foreach ($report in $reports) {
        [xml]$xml = Get-Content $report.FullName
        foreach ($case in $xml.testsuite.testcase) {
            $status = 'PASS'
            if ($case.failure) { $status = 'FAIL' }
            elseif ($case.error) { $status = 'ERROR' }
            elseif ($case.skipped) { $status = 'SKIP' }
            [pscustomobject]@{
                Kind   = $(if ($case.classname -like '*.hidden.*') { 'hidden' } else { 'visible' })
                Class  = ($case.classname -split '\.')[-1]
                Test   = $case.name
                Status = $status
            }
        }
    }

    foreach ($kind in 'hidden', 'visible') {
        $set = @($results | Where-Object Kind -eq $kind | Sort-Object Class, Test)
        $passed = @($set | Where-Object Status -eq 'PASS').Count
        Write-Host ""
        Write-Host ("=== {0} tests: {1} / {2} passed ===" -f $kind.ToUpper(), $passed, $set.Count) -ForegroundColor Cyan
        foreach ($r in $set) {
            $color = if ($r.Status -eq 'PASS') { 'Green' } else { 'Red' }
            Write-Host ("  [{0,-5}] {1}.{2}" -f $r.Status, $r.Class, $r.Test) -ForegroundColor $color
        }
    }
    Write-Host ""
    Write-Host "Maven exit code: $mvnExit   Full log: $log$(if (-not $KeepCopy) { ' (deleted with the copy)' })"
}
finally {
    Pop-Location
    if (-not $KeepCopy) {
        Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue
    } else {
        Write-Host "Kept working copy: $work"
    }
}
