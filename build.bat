@echo off
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot
set MVN=%~dp0.maven\apache-maven-3.9.6\bin\mvn.cmd
echo JAVA_HOME=%JAVA_HOME%
echo Building GumballZPay...
call "%MVN%" package -DskipTests --no-transfer-progress
if %ERRORLEVEL% EQU 0 (
    echo.
    echo BUILD THANH CONG!
    echo Copy file JAR trong folder target\ vao plugins\ cua server Minecraft.
    dir target\GumballZPay*.jar
) else (
    echo.
    echo BUILD THAT BAI! Xem loi phia tren.
)
pause
