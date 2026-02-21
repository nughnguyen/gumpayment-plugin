# ===================================================
# Build script cho GumballZPay plugin
# Tự động download Maven nếu chưa có, rồi build JAR
# ===================================================

$ErrorActionPreference = "Stop"
$pluginDir = $PSScriptRoot

Write-Host "=== GumballZPay Build Script ===" -ForegroundColor Cyan

# Auto-detect JAVA_HOME nếu chưa set
if (-not $env:JAVA_HOME) {
    $javaPath = (Get-Command java -ErrorAction SilentlyContinue).Source
    if ($javaPath) {
        # java.exe -> bin -> JDK root
        $javaHome = (Get-Item $javaPath).Directory.Parent.FullName
        $env:JAVA_HOME = $javaHome
        Write-Host "JAVA_HOME auto-set to: $javaHome" -ForegroundColor Green
    }
    else {
        Write-Host "ERROR: Java not found in PATH!" -ForegroundColor Red
        exit 1
    }
}
else {
    Write-Host "JAVA_HOME: $env:JAVA_HOME" -ForegroundColor Green
}

$mvnCmd = $null
try {
    $mvnCmd = (Get-Command mvn -ErrorAction Stop).Source
    Write-Host "Maven found: $mvnCmd" -ForegroundColor Green
}
catch {
    Write-Host "Maven not found. Downloading Maven 3.9.6..." -ForegroundColor Yellow
    
    $mavenVersion = "3.9.6"
    $mavenUrl = "https://archive.apache.org/dist/maven/maven-3/$mavenVersion/binaries/apache-maven-$mavenVersion-bin.zip"
    $mavenZip = "$pluginDir\maven.zip"
    $mavenDir = "$pluginDir\.maven"
    
    if (-not (Test-Path "$mavenDir\apache-maven-$mavenVersion")) {
        Write-Host "Downloading from $mavenUrl ..." -ForegroundColor Gray
        Invoke-WebRequest -Uri $mavenUrl -OutFile $mavenZip -UseBasicParsing
        Write-Host "Extracting..."
        Expand-Archive -Path $mavenZip -DestinationPath $mavenDir -Force
        Remove-Item $mavenZip
    }
    
    $mvnCmd = "$mavenDir\apache-maven-$mavenVersion\bin\mvn.cmd"
    Write-Host "Maven ready at: $mvnCmd" -ForegroundColor Green
}

# Build plugin
Write-Host "`nBuilding plugin..." -ForegroundColor Cyan
Set-Location $pluginDir
& $mvnCmd package -DskipTests --no-transfer-progress

if ($LASTEXITCODE -eq 0) {
    $jarFile = Get-ChildItem "$pluginDir\target\GumballZPay-*.jar" | Where-Object { $_.Name -notlike "*-shaded*" } | Select-Object -First 1
    if (-not $jarFile) {
        $jarFile = Get-ChildItem "$pluginDir\target\*.jar" | Select-Object -First 1
    }
    Write-Host "`n✅ BUILD THÀNH CÔNG!" -ForegroundColor Green
    Write-Host "File JAR: $($jarFile.FullName)" -ForegroundColor Yellow
    Write-Host "Copy file này vào folder plugins/ của server Minecraft." -ForegroundColor Cyan
}
else {
    Write-Host "`n❌ BUILD THẤT BẠI! Xem lỗi ở trên." -ForegroundColor Red
    exit 1
}
