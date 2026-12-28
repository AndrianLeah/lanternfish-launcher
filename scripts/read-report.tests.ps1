# Tests read-report.ps1 on a mapping and a report small enough to read. Needs what a build of the launcher leaves in Gradle's cache.
$ErrorActionPreference = 'Stop'
$script = Join-Path $PSScriptRoot 'read-report.ps1'
$work = Join-Path ([IO.Path]::GetTempPath()) "lanternfish-read-report-$([guid]::NewGuid())"
New-Item -ItemType Directory $work | Out-Null
$failed = 0

function Assert-Equal([string]$Name, $Expected, $Actual) {
    if (($Expected -join "`n") -ceq ($Actual -join "`n")) { Write-Output "ok   $Name"; return }
    Write-Output "FAIL $Name`n--- expected`n$($Expected -join "`n")`n--- actual`n$($Actual -join "`n")"
    $script:failed++
}

function Get-Refusal([scriptblock]$Call) {
    try { & $Call | Out-Null; 'nothing was refused' } catch { "$_" }
}

try {
    $mapping = Join-Path $work 'mapping.txt'
    [IO.File]::WriteAllText($mapping, @'
# compiler: R8
# {"id":"com.android.tools.r8.mapping","version":"2.2"}
io.github.andrianleah.lanternfish.core.data.NoFolder -> a1.c:
io.github.andrianleah.lanternfish.feature.home.StageKt -> g3.b0:
# {"id":"sourceFile","fileName":"Stage.kt"}
    1:3:void row(int):40:42 -> a
    4:4:void line(java.lang.String):12:12 -> a
    4:4:void row(int):43 -> a
'@)
    $packed = "$mapping.gz"
    $to = New-Object IO.Compression.GZipStream ([IO.File]::Create($packed)), ([IO.Compression.CompressionMode]::Compress)
    $bytes = [IO.File]::ReadAllBytes($mapping)
    $to.Write($bytes, 0, $bytes.Length)
    $to.Dispose()

    $report = Join-Path $work 'report.txt'
    $shrunk = @('It stopped as I opened an app.', '', 'Lanternfish Launcher 0.6.0', 'Screen: Home, Stage, 13 s after the start', '',
        'a1.c', 'at g3.b0.a:2', 'at g3.b0.a:4', 'at android.os.MessageQueue.nativePollOnce:native', "$([char]0x2026) 7 more lines",
        'wrapped in a1.c', 'at java.lang.Thread.run:1012')
    [IO.File]::WriteAllText($report, ($shrunk -join "`r`n"))
    $source = @('It stopped as I opened an app.', '', 'Lanternfish Launcher 0.6.0', 'Screen: Home, Stage, 13 s after the start', '',
        'io.github.andrianleah.lanternfish.core.data.NoFolder',
        'at io.github.andrianleah.lanternfish.feature.home.StageKt.row(Stage.kt:41)',
        'at io.github.andrianleah.lanternfish.feature.home.StageKt.line(Stage.kt:12)',
        'at io.github.andrianleah.lanternfish.feature.home.StageKt.row(Stage.kt:43)',
        'at android.os.MessageQueue.nativePollOnce(Native Method)', "$([char]0x2026) 7 more lines",
        'wrapped in io.github.andrianleah.lanternfish.core.data.NoFolder', 'at java.lang.Thread.run(SourceFile:1012)')

    Assert-Equal 'a report has its places back' $source (& $script $report -Mapping $mapping)
    Assert-Equal 'from a packed mapping too' $source (& $script $report -Mapping $packed)
    Assert-Equal 'and as it was copied' $source ($shrunk | & $script -Mapping $mapping)
    Assert-Equal 'what a terminal would obey is left out' (@('[31mred') + $source) (& { "$([char]27)[31mred$([char]7)"; $shrunk } | & $script -Mapping $mapping)
    Assert-Equal 'another text is refused' 'This is not a report: no line says which Lanternfish Launcher it is of' (Get-Refusal { 'Hello' | & $script -Mapping $mapping })
    Assert-Equal 'a version that is a path is no version' 'This is not a report: no line says which Lanternfish Launcher it is of' (Get-Refusal { 'Lanternfish Launcher ../../secret' | & $script })
    Assert-Equal 'a mapping that is not here says how to get it' $true ((Get-Refusal { 'Lanternfish Launcher 99.0.0' | & $script }) -like '*gh release download v99.0.0 --repo AndrianLeah/lanternfish-launcher --pattern lanternfish-launcher-mapping.txt.gz*')
} finally {
    Remove-Item -LiteralPath $work -Recurse -Force
}
if ($failed) { throw "$failed failed" }
