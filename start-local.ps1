$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$JavaCmd = Get-Command java -ErrorAction SilentlyContinue
$JavaExe = if ($JavaCmd) { $JavaCmd.Source } else { "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot\bin\java.exe" }
$JarPath = Join-Path $Root "backend\target\medicare-backend-1.0.0.jar"

Write-Host "Starting MediCare Backend on http://localhost:8080 (H2 profile)..." -ForegroundColor Cyan
Start-Process -FilePath $JavaExe -ArgumentList "-jar", "`"$JarPath`"", "--spring.profiles.active=h2" -WorkingDirectory (Join-Path $Root "backend")

Write-Host "Starting MediCare Frontend on http://localhost:5173 ..." -ForegroundColor Cyan
Start-Process -FilePath "npm.cmd" -ArgumentList "run", "dev", "--", "--host", "--port", "5173" -WorkingDirectory (Join-Path $Root "frontend")

Write-Host "MediCare is launching! Open http://localhost:5173 in your browser." -ForegroundColor Green
