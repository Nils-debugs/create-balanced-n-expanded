@echo off
rem Turns this folder into a server: fetches the mods of mods.txt and installs NeoForge.
rem Files that are already right stay, so run it again after an update or a lost connection.
rem "install.bat auto" does not wait for a key at the end.
setlocal
cd /d "%~dp0"
set "NEO=21.1.266"
set "NEO_SUM=4f312ec39ff935c661f4053ef398056a8f946057b04be1c1eebf0518a18b2ba2"
set "RESULT=1"
set "FAILED="
set "FOREIGN="
setlocal enabledelayedexpansion

if not exist mods mkdir mods
set /a ALL=0, NOW=0
for /f "usebackq" %%A in ("mods.txt") do set /a ALL+=1
echo Checking !ALL! mods
for /f "usebackq tokens=1,2,3 delims=|" %%A in ("mods.txt") do (
  set "SUM=%%A"
  set "NAME=%%B"
  set "LINK=%%C"
  call :mod
)
for %%F in ("mods\*.jar") do (
  set "NAME=%%~nxF"
  call :known
)
if defined FOREIGN echo Delete these files, unless you added them yourself.
if defined FAILED (
  echo Some mods are missing. Run this script again.
  goto end
)

if exist "libraries\net\neoforged\neoforge\%NEO%\win_args.txt" if exist run.bat goto done
set "JAVA="
where java >nul 2>nul
if not errorlevel 1 (
  java -version 2>&1 | findstr /r /c:"version .21[^0-9]" >nul
  if not errorlevel 1 set "JAVA=21"
)
if not defined JAVA (
  echo The mods are ready. NeoForge needs Java 21: https://adoptium.net/temurin/releases/?version=21
  echo Install it, then run this script again.
  goto end
)
echo Installing NeoForge %NEO%, this takes a minute
set "FILE=neoforge-installer.jar"
set "SUM=%NEO_SUM%"
set "LINK=https://maven.neoforged.net/releases/net/neoforged/neoforge/%NEO%/neoforge-%NEO%-installer.jar"
call :fetch
if errorlevel 1 (
  echo NeoForge could not be downloaded. Run this script again.
  goto end
)
java -jar "%FILE%" --installServer >neoforge-installer.log 2>&1
if not exist "libraries\net\neoforged\neoforge\%NEO%\win_args.txt" (
  echo NeoForge could not be installed. neoforge-installer.log says why.
  goto end
)
del "%FILE%" installer.log neoforge-installer.log 2>nul

:done
echo.
echo Done. Start the server with run.bat.
if not exist eula.txt echo The first start stops by itself. Open eula.txt, change false to true if you agree to the EULA, and start it again.
set "RESULT=0"

:end
if /i not "%~1"=="auto" pause
exit /b %RESULT%

:mod
set /a NOW+=1
set "FILE=mods\!NAME!"
call :right
if not errorlevel 1 exit /b 0
if "!LINK!"=="-" (
  echo Missing: !FILE!, unpack the zip again
  set "FAILED=1"
  exit /b 0
)
echo [!NOW!/!ALL!] !NAME!
call :fetch
if errorlevel 1 (
  echo   Failed: !LINK!
  set "FAILED=1"
)
exit /b 0

:right
if not exist "!FILE!" exit /b 1
certutil -hashfile "!FILE!" SHA256 | findstr /i /x "!SUM!" >nul
exit /b %errorlevel%

:fetch
for /l %%T in (1,1,3) do (
  "%SystemRoot%\System32\curl.exe" -f -s -S -L --connect-timeout 20 -o "!FILE!" "!LINK!"
  if not errorlevel 1 (
    call :right
    if not errorlevel 1 exit /b 0
  )
)
del "!FILE!" 2>nul
exit /b 1

:known
findstr /i /l /c:"|!NAME!|" mods.txt >nul
if errorlevel 1 (
  echo Not part of the pack: mods\!NAME!
  set "FOREIGN=1"
)
exit /b 0
