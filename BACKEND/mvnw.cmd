@echo off
setlocal

@REM Kill port 8080 only if running the app
echo %* | findstr /i "spring-boot:run" > nul
if %errorlevel% equ 0 (
    echo [Antigravity] Dang giai phong cong 8080 de khoi dong Backend...
    powershell -Command "Stop-Process -Id (Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue).OwningProcess -Force -ErrorAction SilentlyContinue"
)
set "DIR=%~dp0"
set "WRAPPER_JAR=%DIR%.mvn\wrapper\maven-wrapper.jar"
set "MAIN_CLASS=org.apache.maven.wrapper.MavenWrapperMain"

if not exist "%WRAPPER_JAR%" (
    echo Đang tải Maven Wrapper jar...
    powershell -Command "& { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; (New-Object System.Net.WebClient).DownloadFile('https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar', '%WRAPPER_JAR%') }"
)

set "JAVA_CMD=java"
if defined JAVA_HOME set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"

set "FIXED_DIR=%DIR%"
if "%FIXED_DIR:~-1%"=="\" set "FIXED_DIR=%FIXED_DIR:~0,-1%"

"%JAVA_CMD%" -classpath "%WRAPPER_JAR%" "-Dmaven.multiModuleProjectDirectory=%FIXED_DIR%" %MAIN_CLASS% %*
