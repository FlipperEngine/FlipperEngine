@echo off
rem Lets the owner of FlipperEngine start the client for you. It asks you first, and "Stop owner control" ends it.
cd /d "%~dp0"
if not exist "runtime\bin\javaw.exe" (
  echo Extract the whole zip first, then run Owner control.bat from the extracted folder.
  pause
  exit /b 1
)
rem Options meant for other Java programs do not belong here.
set _JAVA_OPTIONS=
set JAVA_TOOL_OPTIONS=
set JDK_JAVA_OPTIONS=
start "" "%~dp0runtime\bin\javaw.exe" -Xmx96m -jar FlipperEngineV2.1.jar owner
