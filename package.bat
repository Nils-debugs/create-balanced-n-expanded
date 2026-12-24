@echo off
rem Builds the file that players import: dist\Create-Balanced-n-Expanded.mrpack
rem "package.bat auto" does not wait for a key at the end.
setlocal
cd /d "%~dp0"
set "OUT=Create-Balanced-n-Expanded.mrpack"
set "MISSING="
set "FOREIGN="
set "RESULT=1"

for /f "usebackq tokens=1,2,3" %%A in ("bundled-mods.txt") do call :check %%A "%%B" "%%C"
rem nothing else may slip into the pack
for %%F in ("overrides\mods\*") do call :known "%%~nxF"
if exist "overrides\options.txt" call :foreign "overrides\options.txt"
if exist "overrides\servers.dat" call :foreign "overrides\servers.dat"

if defined MISSING echo Download these into overrides\mods, then run this script again.
if defined FOREIGN echo Take these files out, then run this script again.
if defined MISSING goto end
if defined FOREIGN goto end

if not exist dist mkdir dist
del /q "dist\%OUT%" "dist\pack.zip" 2>nul
"%SystemRoot%\System32\tar.exe" -a -c -f "dist\pack.zip" modrinth.index.json overrides
if errorlevel 1 goto end
ren "dist\pack.zip" "%OUT%"
echo Done: dist\%OUT%
set "RESULT=0"

:end
if /i not "%~1"=="auto" pause
exit /b %RESULT%

:check
if not exist "overrides\mods\%~2" (
  echo Missing: %~2
  echo   %~3
  set "MISSING=1"
  exit /b 0
)
certutil -hashfile "overrides\mods\%~2" SHA256 | findstr /i /x "%~1" >nul
if errorlevel 1 (
  echo Wrong file: %~2
  echo   %~3
  set "MISSING=1"
)
exit /b 0

:known
set "NAME=%~1"
if /i "%NAME:~0,15%"=="andesite-fixes-" exit /b 0
if /i "%NAME:~0,15%"=="andesite-veins-" exit /b 0
findstr /i /l /c:" %NAME% " bundled-mods.txt >nul
if errorlevel 1 call :foreign "overrides\mods\%NAME%"
exit /b 0

:foreign
echo Not part of the pack: %~1
set "FOREIGN=1"
exit /b 0
