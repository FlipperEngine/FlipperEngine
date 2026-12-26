@echo off
rem Puts Flipper into every Minecraft you open, with the settings behind the code in always-inject.txt. Stop in its window ends it.
cd /d "%~dp0"
if not exist "runtime\bin\javaw.exe" (
  echo Extract the whole zip first, then run Always inject.bat from the extracted folder.
  pause
  exit /b 1
)
rem Options meant for other Java programs do not belong here.
set _JAVA_OPTIONS=
set JAVA_TOOL_OPTIONS=
set JDK_JAVA_OPTIONS=
start "" "%~dp0runtime\bin\javaw.exe" -Xmx96m -jar FlipperEngineV2.1.jar always
