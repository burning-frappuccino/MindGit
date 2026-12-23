@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME (
 for /d %%D in ("%USERPROFILE%\.jdks\*") do if exist "%%~fD\bin\javac.exe" set "JAVA_HOME=%%~fD"
)
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where java.exe >nul 2>&1 || (echo Please install Java 21 or newer and set JAVA_HOME. & pause & exit /b 1)
java -version 2>&1 | findstr /R /C:"version .2[1-9]" /C:"version .[3-9][0-9]" >nul || (echo Please select Java 21 or newer. & pause & exit /b 1)
set "CP=app\MindGit.jar;lib/*"
if not exist "app\MindGit.jar" (
 powershell.exe -NoProfile -File "%~dp0build.ps1" || (pause & exit /b 1)
 set "CP=out;lib/*"
)
if "%~1"=="--follow" (
 start "" javaw.exe --enable-native-access=ALL-UNNAMED -cp "%CP%" DesktopApp --follow
 exit /b
)
if "%~1"=="" (
 start "" javaw.exe --enable-native-access=ALL-UNNAMED -cp "%CP%" DesktopApp
 exit /b
)
java.exe -Dstdout.encoding=UTF-8 --enable-native-access=ALL-UNNAMED -cp "%CP%" %*
