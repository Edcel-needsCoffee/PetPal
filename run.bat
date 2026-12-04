@echo off
setlocal
pushd "%~dp0" || exit /b 1

if not exist "logs" mkdir "logs" >nul 2>&1

where javaw.exe >nul 2>&1
if errorlevel 1 (
    >>"logs\app.log" echo [%DATE% %TIME%] ERROR: Java 17 or later was not found on PATH.
    powershell.exe -NoProfile -WindowStyle Hidden -Command "Add-Type -AssemblyName System.Windows.Forms; [System.Windows.Forms.MessageBox]::Show('Java 17 or later is required to run PetPal. Install a 64-bit JRE or JDK 17+ and try again.','PetPal startup error','OK','Error') | Out-Null"
    popd
    exit /b 1
)

set "PETPAL_JAR=target\startup\PetPal-clean-login.jar"
if not exist "%PETPAL_JAR%" set "PETPAL_JAR=target\petpal.jar"
if not exist "%PETPAL_JAR%" set "PETPAL_JAR=petpal.jar"
if not exist "%PETPAL_JAR%" (
    >>"logs\app.log" echo [%DATE% %TIME%] ERROR: PetPal.jar was not found.
    powershell.exe -NoProfile -WindowStyle Hidden -Command "Add-Type -AssemblyName System.Windows.Forms; [System.Windows.Forms.MessageBox]::Show('PetPal.jar was not found. Build the project with Maven or restore the application JAR.','PetPal startup error','OK','Error') | Out-Null"
    popd
    exit /b 1
)

if not exist "config.properties" (
    >>"logs\app.log" echo [%DATE% %TIME%] ERROR: config.properties was not found beside run.bat.
    powershell.exe -NoProfile -WindowStyle Hidden -Command "Add-Type -AssemblyName System.Windows.Forms; [System.Windows.Forms.MessageBox]::Show('config.properties was not found. Place it beside run.bat and enter your MySQL settings.','PetPal startup error','OK','Error') | Out-Null"
    popd
    exit /b 1
)

start "" javaw -jar "%PETPAL_JAR%" >>"logs\app.log" 2>&1
popd
exit /b 0



