$port = 3000
$process = Get-NetTCPConnection -LocalPort $port -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique
if ($process) {
    Write-Host "Đang tắt tiến trình $process đang chiếm dụng cổng $port..." -ForegroundColor Yellow
    Stop-Process -Id $process -Force
}
Write-Host "Đang khởi động Frontend (Next.js)..." -ForegroundColor Green
npm run dev
