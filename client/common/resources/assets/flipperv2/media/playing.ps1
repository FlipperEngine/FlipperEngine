# Tells the game what Windows plays right now, and passes on play, pause, next, previous and seek.
# It uses the same media controls as the flyout that the volume keys open. It ends together with the game.
$ErrorActionPreference = 'Stop'
$utf8 = New-Object Text.UTF8Encoding $false
$in = New-Object IO.StreamReader ([Console]::OpenStandardInput()), $utf8
$out = New-Object IO.StreamWriter ([Console]::OpenStandardOutput()), $utf8
$out.AutoFlush = $true

try {
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
    $aboutType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
    $streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
    $inputType = [Windows.Storage.Streams.IInputStream, Windows.Storage.Streams, ContentType = WindowsRuntime]
    $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
    } | Select-Object -First 1
} catch {
    $out.WriteLine('X')
    exit 3
}

function Wait-For($operation, [type]$kind) {
    $task = $asTask.MakeGenericMethod($kind).Invoke($null, @($operation))
    if (-not $task.Wait(3000)) { throw 'No answer' }
    $task.Result
}

function Pack([string]$text) { [Convert]::ToBase64String($utf8.GetBytes($text)) }

function Get-Picture($thumbnail) {
    $stream = Wait-For ($thumbnail.OpenReadAsync()) $streamType
    $read = [IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [type[]]@($inputType)).Invoke($null, @($stream))
    $memory = New-Object IO.MemoryStream
    $read.CopyTo($memory)
    $read.Dispose()
    if ($memory.Length -eq 0 -or $memory.Length -gt 8MB) { return $null }
    [Convert]::ToBase64String($memory.ToArray())
}

# The one that plays, or else the one shown last, so that play goes back to what was paused, or else the one Windows itself would show.
# A tab that just closed can still be in the list and fail to answer: the others count all the same.
function Test-Plays($one) { try { [int]$one.GetPlaybackInfo().PlaybackStatus -eq 4 } catch { $false } }

function Get-Session($manager, [string]$before) {
    $current = $manager.GetCurrentSession()
    if ($current -and (Test-Plays $current)) { return $current }
    $known = $null
    foreach ($one in $manager.GetSessions()) {
        if (Test-Plays $one) { return $one }
        if ($before -and -not $known -and $one.SourceAppUserModelId -eq $before) { $known = $one }
    }
    if ($known) { return $known }
    $current
}

$manager = $null
$shown = ''
$song = $null
$pictured = $false
$tries = 0
$number = 0
$last = ''
$missed = 0
$line = $in.ReadLineAsync()

while ($true) {
    try {
        if (-not $manager) { $manager = Wait-For ($managerType::RequestAsync()) $managerType }
        $session = Get-Session $manager $shown

        if ($session) {
            $shown = $session.SourceAppUserModelId
            $about = Wait-For ($session.TryGetMediaPropertiesAsync()) $aboutType
            $info = $session.GetPlaybackInfo()
            $times = $session.GetTimelineProperties()
            $plays = [int]$info.PlaybackStatus -eq 4
            $position = $times.Position.TotalMilliseconds
            if ($plays -and $times.LastUpdatedTime.Year -gt 2000) { $position += ([DateTimeOffset]::Now - $times.LastUpdatedTime).TotalMilliseconds }
            $length = ($times.EndTime - $times.StartTime).TotalMilliseconds
            $now = "$($session.SourceAppUserModelId)|$($about.Title)|$($about.Artist)"
            if ($now -ne $song) { $song = $now; $pictured = $false; $tries = 0 }

            # Browsers hand in the picture a while after the title, and until then the one of the video before
            if (-not $pictured -and $tries -lt 24) {
                $tries++
                try {
                    if ($about.Thumbnail) {
                        $picture = Get-Picture $about.Thumbnail
                        if ($picture -and ($picture -cne $last -or $tries -gt 8)) {
                            $number++; $pictured = $true; $last = $picture
                            $out.WriteLine("P`t$number`t$picture")
                        }
                    }
                } catch { }
            }

            $art = if ($pictured) { $number } else { 0 }
            $seeks = [int][bool]$info.Controls.IsPlaybackPositionEnabled
            $skips = [int][bool]$info.Controls.IsNextEnabled
            $out.WriteLine(("T", (Pack $session.SourceAppUserModelId), (Pack $about.Title), (Pack $about.Artist), [int]$plays, [long]$position, [long]$length, $seeks, $skips, $art) -join "`t")
            $missed = 0
        } else {
            $song = $null
            $out.WriteLine('N')
        }
    } catch [IO.IOException] {
        break
    } catch {
        # Between two videos a browser may not answer for a moment
        $manager = $null
        $missed++
        if ($missed -gt 3) { $out.WriteLine('N') }
    }

    if ($line.Wait(500)) {
        $wish = $line.Result
        if ($null -eq $wish) { break }
        try {
            if ($session) {
                switch -Regex ($wish) {
                    '^toggle$' { $null = Wait-For ($session.TryTogglePlayPauseAsync()) ([bool]) }
                    '^next$' { $null = Wait-For ($session.TrySkipNextAsync()) ([bool]) }
                    '^previous$' { $null = Wait-For ($session.TrySkipPreviousAsync()) ([bool]) }
                    '^seek (\d+)$' { $null = Wait-For ($session.TryChangePlaybackPositionAsync([long]$Matches[1] * 10000)) ([bool]) }
                }
            }
        } catch { }
        $line = $in.ReadLineAsync()
        Start-Sleep -Milliseconds 80
    }
}
