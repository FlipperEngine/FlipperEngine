# Tells the game which notifications of Discord Windows shows. It only reads what Windows lists in its notification center, and ends together with the game.
$ErrorActionPreference = 'Stop'
$utf8 = New-Object Text.UTF8Encoding $false
$in = New-Object IO.StreamReader ([Console]::OpenStandardInput()), $utf8
$out = New-Object IO.StreamWriter ([Console]::OpenStandardOutput()), $utf8
$out.AutoFlush = $true

try {
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $listenerType = [Windows.UI.Notifications.Management.UserNotificationListener, Windows.UI.Notifications.Management, ContentType = WindowsRuntime]
    $accessType = [Windows.UI.Notifications.Management.UserNotificationListenerAccessStatus, Windows.UI.Notifications.Management, ContentType = WindowsRuntime]
    $noteType = [Windows.UI.Notifications.UserNotification, Windows.UI.Notifications, ContentType = WindowsRuntime]
    $kindsType = [Windows.UI.Notifications.NotificationKinds, Windows.UI.Notifications, ContentType = WindowsRuntime]
    $listType = [Type]::GetType('System.Collections.Generic.IReadOnlyList`1').MakeGenericType($noteType)
    $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
    } | Select-Object -First 1
    $listener = $listenerType::Current
} catch {
    $out.WriteLine('X')
    exit 3
}

function Wait-For($operation, [type]$kind) {
    $task = $asTask.MakeGenericMethod($kind).Invoke($null, @($operation))
    if (-not $task.Wait(3000)) { throw 'No answer' }
    , $task.Result
}

function Pack([string]$text) { [Convert]::ToBase64String($utf8.GetBytes($text)) }

$allowed = $false
$seen = $null
$missed = 0
$line = $in.ReadLineAsync()

while ($true) {
    try {
        if (-not $allowed) {
            $allowed = [int](Wait-For ($listener.RequestAccessAsync()) $accessType) -eq 1
            $out.WriteLine($(if ($allowed) { 'R' } else { 'D' }))
        }

        if ($allowed) {
            $now = @{}
            foreach ($note in (Wait-For ($listener.GetNotificationsAsync($kindsType::Toast)) $listType)) {
                $now[$note.Id] = $true
                # What was there before the game listened is old
                if ($null -eq $seen -or $seen.ContainsKey($note.Id)) { continue }
                try {
                    $app = $note.AppInfo.DisplayInfo.DisplayName
                    $words = @($note.Notification.Visual.GetBinding('ToastGeneric').GetTextElements() | ForEach-Object { $_.Text })
                    if ($words.Count -gt 0) {
                        $rest = if ($words.Count -gt 1) { $words[1..($words.Count - 1)] -join ' ' } else { '' }
                        $out.WriteLine(('M', (Pack $app), (Pack $words[0]), (Pack $rest)) -join "`t")
                    }
                } catch [IO.IOException] {
                    throw
                } catch { }
            }
            $seen = $now
        }
        $missed = 0
    } catch [IO.IOException] {
        break
    } catch {
        $missed++
        if ($missed -eq 5) { $out.WriteLine('X') }
    }

    $pause = if ($allowed) { 400 } else { 5000 }
    if ($line.Wait($pause)) { break }
}
