param(
    [Parameter(Mandatory=$true)]
    [string]$Message
)

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$historyFile = Join-Path $root "..\CHAT_HISTORY.md"
$timestamp = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'

Add-Content -Path $historyFile -Value ""
Add-Content -Path $historyFile -Value "## [$timestamp] Chat entry"
Add-Content -Path $historyFile -Value $Message
