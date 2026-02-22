# Instant Push script for Singularity
# Usage: Run this in a PowerShell terminal within the project directory.

$Watcher = New-Object IO.FileSystemWatcher
$Watcher.Path = $PSScriptRoot
$Watcher.IncludeSubdirectories = $true
$Watcher.EnableRaisingEvents = $true

Write-Host "Monitoring Singularity for changes... (Press Ctrl+C to stop)" -ForegroundColor Cyan

$Action = {
    $Path = $Event.SourceEventArgs.FullPath
    $Name = $Event.SourceEventArgs.Name
    $ChangeType = $Event.SourceEventArgs.ChangeType
    
    # Filter out common noise (git, idea, build folders)
    if ($Path -notmatch "\\.git\\" -and $Path -notmatch "\\.idea\\" -and $Path -notmatch "\\build\\") {
        Write-Host "Change detected: $Name ($ChangeType). Pushing..." -ForegroundColor Yellow
        git add .
        git commit -m "Auto-sync: $Name changed"
        git push origin main
    }
}

Register-ObjectEvent $Watcher "Changed" -Action $Action | Out-Null
Register-ObjectEvent $Watcher "Created" -Action $Action | Out-Null
Register-ObjectEvent $Watcher "Deleted" -Action $Action | Out-Null
Register-ObjectEvent $Watcher "Renamed" -Action $Action | Out-Null

while ($true) { Start-Sleep 1 }
