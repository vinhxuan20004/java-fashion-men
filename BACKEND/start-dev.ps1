$port = 8080
$process = Get-NetTCPConnection -LocalPort $port -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique
if ($process) {
    Write-Host "Đang tắt tiến trình $process đang chiếm dụng cổng $port..." -ForegroundColor Yellow
    Stop-Process -Id $process -Force
}
Write-Host "Đang khởi động Backend (Spring Boot)..." -ForegroundColor Green
.\mvnw spring-boot:run
