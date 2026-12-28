@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Install a JDK such as Eclipse Temurin 21 and enable Add to PATH.
  echo Then reopen this launcher.
  pause
  exit /b 1
)
if not exist "caredesk.jar" (
  echo Building CareDesk. The first build needs internet access and JDK 17 or 21.
  call mvnw.cmd -B -ntp clean package
  if errorlevel 1 (
    echo The build did not finish. Review the message above.
    pause
    exit /b 1
  )
  set "JAR=target\caredesk.jar"
) else (
  set "JAR=caredesk.jar"
)
if not defined PORT set "PORT=8080"
echo Keep this window open. Stop the app with Ctrl+C.
echo Open http://127.0.0.1:%PORT% after the server starts.
start "" /b powershell.exe -NoProfile -Command "for ($i=0; $i -lt 70; $i++) { try { $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 'http://127.0.0.1:%PORT%/'; if ($r.Content -match 'CareDesk') { Start-Process 'http://127.0.0.1:%PORT%/'; break } } catch {}; Start-Sleep 1 }"
java -jar "%JAR%"
if errorlevel 1 (
  echo Check that Java 17 or 21 is on PATH and the port is free.
  pause
  exit /b 1
)
