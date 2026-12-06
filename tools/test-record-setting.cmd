@echo off
setlocal EnableExtensions DisableDelayedExpansion
rem Manual ADB feasibility test on a user-authorized USB-connected Samsung.
rem No root, no arbitrary keys, no file access, no automatic recording service.
set "ADB=adb.exe"
if exist "%~dp0adb.exe" set "ADB=%~dp0adb.exe"
if exist "%~dp0platform-tools\adb.exe" set "ADB=%~dp0platform-tools\adb.exe"
if exist "%~dp0..\platform-tools\adb.exe" set "ADB=%~dp0..\platform-tools\adb.exe"
set "KEY=record_calls_automatically_on_off"
echo Samsung Automation - ADB manual feasibility test
echo Only one USB device, SM-G780G / Android 13, is supported.
"%ADB%" version >nul 2>&1
if errorlevel 1 goto missing
"%ADB%" -d get-state
if errorlevel 1 goto disconnected
set "MODEL="
set "SDK="
for /f "delims=" %%A in ('"%ADB%" -d shell getprop ro.product.model') do set "MODEL=%%A"
for /f "delims=" %%A in ('"%ADB%" -d shell getprop ro.build.version.sdk') do set "SDK=%%A"
echo Model: %MODEL%
echo SDK: %SDK%
if not "%MODEL%"=="SM-G780G" goto unsupported
if not "%SDK%"=="33" goto unsupported
echo.
echo Verify Phone version 14.7.60 and Telephony UI 14.5.01.56 before proceeding.
echo No call may be in progress. Use only your own authorized device.
echo Samsung recording terms and any required notification/consent must be satisfied.
echo In Samsung Phone, manually enable Auto record calls using the normal UI.
echo If the feature is not available, do NOT continue.
choice /C YN /N /M "Is the switch ON and are all conditions met? [Y/N] "
if errorlevel 2 goto stop
call :read
echo Initial value: %VALUE%
if not "%VALUE%"=="1" goto unsupported
echo.
echo Test 1 will turn OFF only the observed recording setting.
choice /C YN /N /M "Proceed with one ADB write to 0? [Y/N] "
if errorlevel 2 goto restore
"%ADB%" -d shell settings --user current put system %KEY% 0
if errorlevel 1 goto failed
call :read
echo Test 1 readback: %VALUE%
if not "%VALUE%"=="0" goto failed
echo Open Samsung Phone manually and inspect the actual switch. Do not change it yet.
choice /C YN /N /M "Is the Samsung switch OFF? [Y/N] "
if errorlevel 2 goto mismatch
echo Test 1: readback and UI confirmed by user.
echo.
echo Test 2 will restore ON, only if you explicitly agree and all recording consent requirements are met.
choice /C YN /N /M "Test restoring ON by ADB? [Y/N] "
if errorlevel 2 goto restore
call :read
if not "%VALUE%"=="0" goto failed
"%ADB%" -d shell settings --user current put system %KEY% 1
if errorlevel 1 goto failed
call :read
echo Test 2 readback: %VALUE%
if not "%VALUE%"=="1" goto failed
echo Open Samsung Phone manually and inspect the switch.
choice /C YN /N /M "Is the Samsung switch ON? [Y/N] "
if errorlevel 2 goto mismatch
echo Test 2: readback and UI confirmed by user.
echo Both directions passed this manual test. Actual call behavior and background scheduling remain unverified.
goto restore
:read
set "VALUE="
for /f "delims=" %%A in ('"%ADB%" -d shell settings --user current get system %KEY%') do set "VALUE=%%A"
exit /b
:missing
echo adb.exe not found. Download official Android SDK Platform-Tools and put this file next to adb.exe.
goto stop
:disconnected
echo Connect one USB phone, enable USB debugging, and approve only your trusted computer.
goto stop
:unsupported
echo Unexpected model, Android SDK, or value. No further writes.
goto restore
:mismatch
echo UI mismatch. Stop; do not retry or change other keys.
goto restore
:failed
echo ADB write failed or readback was unexpected. Stop; do not retry or change other keys.
:restore
echo Restore the ORIGINAL pre-test recording preference manually in Samsung Phone.
echo Return to your original state even if the script stopped after a write.
echo Send only the test results and any error; no device serial, call content or phone number.
echo Disable USB debugging or revoke the computer authorization if no longer needed.
:stop
pause
endlocal
