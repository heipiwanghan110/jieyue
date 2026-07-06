# 捷粤系统本地开发一键启动
# 用法: powershell -ExecutionPolicy Bypass -File D:\WorkGZJA\start-dev.ps1

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$JavaHome = "D:\Java\jdk-17.0.18"

function Test-Port([int]$Port) {
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $client.Connect("127.0.0.1", $Port)
        $client.Close()
        return $true
    } catch {
        return $false
    }
}

Write-Host "检查后端 (8080)…" -ForegroundColor Cyan
if (-not (Test-Port 8080)) {
    Write-Host "启动后端 Spring Boot…" -ForegroundColor Yellow
    $env:JAVA_HOME = $JavaHome
    Start-Process powershell -ArgumentList @(
        "-NoExit", "-Command",
        "Set-Location '$Root\jieyue-backend'; `$env:JAVA_HOME='$JavaHome'; mvn spring-boot:run"
    ) | Out-Null
    Write-Host "等待后端就绪…"
    $retries = 0
    while (-not (Test-Port 8080) -and $retries -lt 60) {
        Start-Sleep -Seconds 2
        $retries++
    }
    if (-not (Test-Port 8080)) {
        Write-Host "后端启动超时，请检查 jieyue-backend 窗口中的错误。" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "后端已在运行。" -ForegroundColor Green
}

Write-Host "检查前端 (5173)…" -ForegroundColor Cyan
if (-not (Test-Port 5173)) {
    Write-Host "启动前端 Vite…" -ForegroundColor Yellow
    Start-Process powershell -ArgumentList @(
        "-NoExit", "-Command",
        "Set-Location '$Root\jieyue-frontend'; npm.cmd run dev"
    ) | Out-Null
    $retries = 0
    while (-not (Test-Port 5173) -and $retries -lt 30) {
        Start-Sleep -Seconds 1
        $retries++
    }
} else {
    Write-Host "前端已在运行。" -ForegroundColor Green
}

Write-Host ""
Write-Host "访问登录页: http://127.0.0.1:5173/" -ForegroundColor Green
Write-Host "测试账号: admin / admin123" -ForegroundColor Green
Write-Host ""
Write-Host "若页面仍空白，请在浏览器控制台执行 localStorage.clear() 后刷新。" -ForegroundColor DarkYellow
