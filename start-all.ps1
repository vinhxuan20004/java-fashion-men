Write-Host "Đang chuẩn bị khởi động toàn bộ dự án..." -ForegroundColor Cyan

# Khởi động Backend (Port 8080)
Start-Process powershell -ArgumentList "-NoExit -Command cd BACKEND; .\start-dev.ps1"
Write-Host "Backend đang khởi động trong một cửa sổ mới..." -ForegroundColor Green

# Khởi động Frontend (Port 3000)
Start-Process powershell -ArgumentList "-NoExit -Command cd FRONTEND; .\start-dev.ps1"
Write-Host "Frontend đang khởi động trong một cửa sổ mới..." -ForegroundColor Green

Write-Host "Hoàn tất! Bạn có thể xem kết quả trong các cửa sổ mới." -ForegroundColor Cyan
