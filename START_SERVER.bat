@echo off
setlocal EnableExtensions
title Spring Boot - Labs 10 and 11
if not defined LAB_DB_PORT set "LAB_DB_PORT=15432"
set "LAB_DB_CONTAINER=springlab-lab10-db-%LAB_DB_PORT%"
set "SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:%LAB_DB_PORT%/springlab"
set "SPRING_DATASOURCE_USERNAME=springlab"
set "SPRING_DATASOURCE_PASSWORD=springlab"
set "LAB_PROJECT_ROOT=%~dp0"
set "LAB_JAVA_HOME="
echo ====================================================
echo Starting Spring Boot Server on http://localhost:8080
echo Local PostgreSQL port: %LAB_DB_PORT%
echo Keep this window OPEN while testing in browser!
echo ====================================================
cd /d "%~dp0"
if not exist pom.xml (
    echo Put START_SERVER.bat in the extracted project folder, next to pom.xml.
    goto failure
)
docker info >nul 2>&1
if errorlevel 1 (
    echo Docker is not ready. Open Docker Desktop and wait for Engine running.
    goto failure
)
docker container inspect "%LAB_DB_CONTAINER%" >nul 2>&1
if errorlevel 1 (
    docker run --name "%LAB_DB_CONTAINER%" -e POSTGRES_DB=springlab -e POSTGRES_USER=springlab -e POSTGRES_PASSWORD=springlab -p "127.0.0.1:%LAB_DB_PORT%:5432" -d postgres:16
) else (
    docker start "%LAB_DB_CONTAINER%" >nul
)
if errorlevel 1 goto failure
for /L %%i in (1,1,60) do (
    docker exec "%LAB_DB_CONTAINER%" pg_isready -U springlab -d springlab >nul 2>&1
    if not errorlevel 1 goto ready
    timeout /t 1 /nobreak >nul
)
goto failure
:ready
call :find_java25
if defined LAB_JAVA_HOME goto java_ready
echo Java 25 was not found. Downloading a portable Eclipse Temurin JDK into this project.
echo This can take a few minutes. The archive SHA-256 is checked before extraction.
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; $ProgressPreference='SilentlyContinue'; $tools=Join-Path $env:LAB_PROJECT_ROOT '.tools'; $jdkName='jdk-25.0.5+8'; $jdkHome=Join-Path $tools $jdkName; if (Test-Path -LiteralPath $jdkHome) { throw 'The cached Java folder is unusable. Check the .tools folder before retrying.' }; New-Item -ItemType Directory -Path $tools -Force | Out-Null; $archive=Join-Path $tools 'OpenJDK25U-jdk_x64_windows_hotspot_25.0.5_8.zip'; if (!(Test-Path -LiteralPath $archive)) { $partial=$archive+'.part'; Invoke-WebRequest -UseBasicParsing -Uri 'https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5%%2B8/OpenJDK25U-jdk_x64_windows_hotspot_25.0.5_8.zip' -OutFile $partial -TimeoutSec 600; Move-Item -LiteralPath $partial -Destination $archive }; if ((Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash.ToLowerInvariant() -ne '636bdc13dc649ddc7d5921c5c7d23cca6e44fd19d662b45cc9c02135a6c96c42') { throw 'Java archive checksum mismatch. The archive will not be extracted or used.' }; $stage=Join-Path $tools ('.jdk-install-'+[guid]::NewGuid().ToString('N')); try { Expand-Archive -LiteralPath $archive -DestinationPath $stage; $unpacked=Join-Path $stage $jdkName; if (!(Test-Path -LiteralPath (Join-Path $unpacked 'bin/java.exe')) -or !(Test-Path -LiteralPath (Join-Path $unpacked 'bin/javac.exe'))) { throw 'The Java archive does not contain the required JDK executables.' }; Move-Item -LiteralPath $unpacked -Destination $jdkHome } finally { if (Test-Path -LiteralPath $stage) { Remove-Item -LiteralPath $stage -Recurse -Force } }"
if errorlevel 1 goto failure
call :try_java25 "%LAB_PROJECT_ROOT%.tools\jdk-25.0.5+8"
if not defined LAB_JAVA_HOME (
    echo Downloaded Java could not be started. This download requires 64-bit Intel or AMD Windows.
    goto failure
)
:java_ready
set "JAVA_HOME=%LAB_JAVA_HOME%"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Using Java from: "%JAVA_HOME%"
"%JAVA_HOME%\bin\javac.exe" -version
call mvnw.cmd -B -ntp -DskipTests package
if errorlevel 1 goto failure
"%JAVA_HOME%\bin\java.exe" -jar "target\spring-lab-01-0.0.1-SNAPSHOT.jar"
if errorlevel 1 goto failure
goto end
:failure
echo Start failed. Check the error above. Docker Desktop and Java 25 are required.
echo The database uses local port %LAB_DB_PORT%. If it is unavailable, select another free port with LAB_DB_PORT.
:end
pause
endlocal
exit /b

:find_java25
if defined JAVA_HOME call :try_java25 "%JAVA_HOME%"
call :try_java25 "%LAB_PROJECT_ROOT%.tools\jdk-25.0.5+8"
for /f "delims=" %%J in ('where javac 2^>nul') do call :try_java25 "%%~dpJ.."
for /d %%J in ("%USERPROFILE%\.jdks\*") do call :try_java25 "%%~fJ"
for /d %%J in ("%ProgramFiles%\Eclipse Adoptium\*") do call :try_java25 "%%~fJ"
for /d %%J in ("%ProgramFiles%\Java\*") do call :try_java25 "%%~fJ"
for /d %%J in ("%ProgramFiles%\Microsoft\jdk-*") do call :try_java25 "%%~fJ"
exit /b

:try_java25
if defined LAB_JAVA_HOME exit /b
if not exist "%~1\bin\java.exe" exit /b
if not exist "%~1\bin\javac.exe" exit /b
"%~1\bin\javac.exe" -version 2>&1 | findstr /R /C:"^javac 25[. ]" >nul
if errorlevel 1 exit /b
set "LAB_JAVA_HOME=%~f1"
exit /b
