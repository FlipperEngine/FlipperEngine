@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "FlipperEngineV2.1.jar" (
  echo Extract the whole zip first, then run FlipperEngine.bat from the extracted folder.
  pause
  exit /b 1
)
title FlipperEngine
color 0F
echo(                                      ..
echo(                                  .:----::....:..
echo(                              ..............:::-===-:
echo(                          ....:....:-=---------==++***+-.
echo(                      ..::--:..::--====++==+**+++**######+-
echo(                   .::----:..-*==++**#*##**+===+++=*#######*=.
echo(                .::--==--:-*%%@@%%##**+=+=====*@@@%%+**#%%@%%%%####*+-.
echo(              .:--==++*#*#@@@+--==++++++==-==-*@@%%:    .=*#@%%%%#*+=:
echo(            ::--=*#%%#+: .@@%%---=+***+==+***+====%%@@:        :=#%%%%=:--:
echo(          ::-=#%%#=:     %%@%%-==++*+:      :*#**##*%%@%%            .=*#*-+-:.
echo(        -+*##=:        :@@*==++#*          *%%#+-=*@@-              -*:.
echo(    ..:-#=.            -@@+===+*=          =###+==@@=          :=+=.
echo(    .:--#*-            .@@#=+==+#.        .%%%%###*#@@:       -+*-
echo(         .=**-          *@@=-=+***=:.  .:+#++===+@@*    .=**:
echo(             -++-.       #@@*===++++**#+*++*+=-+@@# .-+#*:
echo(                :=**=:    =@@%%*=-==-===-==---+#@@@*##+:
echo(                    .=***++*@@@@#*+---==**#%%%%%%%%#*+=-.
echo(                        ...:--:===+++++--:..:-=-:
echo(                             ...............
echo.
echo   FlipperEngine is starting...
rem Options meant for other Java programs do not belong here.
set _JAVA_OPTIONS=
set JAVA_TOOL_OPTIONS=
set JDK_JAVA_OPTIONS=
rem The Java that came with Minecraft: first where the launchers keep it, then the one of a game that is open.
set JAVA=
for %%v in (1 [2-9]) do for %%r in ("%APPDATA%\.minecraft\runtime" "%LOCALAPPDATA%\Packages\Microsoft.4297127D64EC6_8wekyb3d8bbwe\LocalCache\Local\runtime" "%ProgramFiles(x86)%\Minecraft Launcher\runtime" "%APPDATA%\PrismLauncher\java" "%APPDATA%\ModrinthApp\meta\java_versions" "%APPDATA%\com.modrinth.theseus\meta\java_versions" "%USERPROFILE%\curseforge\minecraft\Install\runtime" "%USERPROFILE%\.lunarclient\jre" "%APPDATA%\ATLauncher\runtimes" "%USERPROFILE%\.jdks" "%ProgramFiles%\Java" "%ProgramFiles%\Eclipse Adoptium" "%ProgramFiles%\Microsoft" "%ProgramFiles%\Zulu") do if not defined JAVA if exist "%%~r\" for /r "%%~r" %%f in (javaw.ex?) do if not defined JAVA call :fits "%%f" "%%v"
if not defined JAVA for /f "delims=" %%q in ('powershell -NoProfile -Command "[Console]::OutputEncoding=[Text.Encoding]::UTF8; Get-Process javaw,java -ErrorAction SilentlyContinue | ForEach-Object Path" 2^>nul') do if not defined JAVA call :fits "%%~dpqjavaw.exe" "[1-9]"
if not defined JAVA (
  echo.
  echo   FlipperEngine uses the Java that comes with Minecraft, and there is none yet.
  echo   Open Minecraft 1.21.1 or 1.21.11, wait for the title screen, then open FlipperEngine again.
  echo.
  pause
  exit /b 1
)
start "" "%JAVA%" -XX:+IgnoreUnrecognizedVMOptions -XX:+UseSerialGC -Xms24m -Xmx192m -XX:TieredStopAtLevel=1 -XX:+ForceTimeHighResolution -Dsun.java2d.uiScale=1 -jar FlipperEngineV2.1.jar
rem Leaves the eye on the screen while the window of the injector comes up.
ping -n 5 127.0.0.1 >nul
exit /b

:fits
if not exist "%~dp1attach.dll" exit /b
findstr /b /r /c:"JAVA_VERSION=.2%~2" "%~dp1..\release" >nul 2>nul && set "JAVA=%~1"
exit /b
