@echo off
rem Local demo launcher for Windows. Loads .env, starts backend (8085) and frontend (5173).
setlocal EnableDelayedExpansion
cd /d "%~dp0"

set "JAR=backend\target\card-advisor-backend-0.1.0-SNAPSHOT.jar"

rem 1) Load .env before any service starts
if not exist ".env" (
  echo Missing .env. Copy .env.example to .env and fill in the values.
  exit /b 1
)
for /f "usebackq eol=# tokens=1,* delims==" %%A in (".env") do (
  if not "%%A"=="" set "%%A=%%B"
)

rem 2) Start backend
if not exist "%JAR%" (
  pushd backend
  call mvn -q -B -DskipTests package
  popd
)
start "card-advisor-backend" cmd /c "java -jar %JAR%"

rem 3) Wait for the health endpoint (about 3 minutes max)
echo Waiting for backend on http://localhost:8085 ...
set /a TRIES=0
:waitloop
powershell -NoProfile -Command "try { (Invoke-WebRequest -UseBasicParsing http://localhost:8085/api/health).StatusCode | Out-Null; exit 0 } catch { exit 1 }" >nul 2>&1
if errorlevel 1 (
  set /a TRIES+=1
  if !TRIES! GEQ 90 (
    echo Backend not ready. Check the backend window for errors.
    exit /b 1
  )
  timeout /t 2 /nobreak >nul
  goto waitloop
)
echo Backend is ready.

rem 4) Start frontend
if not exist "frontend\node_modules" (
  pushd frontend
  call npm install
  popd
)
start "card-advisor-frontend" cmd /c "cd /d %~dp0frontend && node_modules\.bin\vite.cmd --port 5173 --strictPort --host localhost"

rem 5) Open the browser
start "" "http://localhost:5173"

rem 6) Stop instructions
echo.
echo Demo running: http://localhost:5173
echo Stop: close the "card-advisor-backend" and "card-advisor-frontend" windows.
endlocal
