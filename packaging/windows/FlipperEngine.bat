@echo off
cd /d "%~dp0"
if not exist "runtime\bin\javaw.exe" (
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
start "" "%~dp0runtime\bin\javaw.exe" -XX:+ForceTimeHighResolution -Dsun.java2d.uiScale=1 -jar FlipperEngineV2.1.jar
rem The first start also prepares the classes of Java, in the background, so that later starts are quicker.
if not exist "runtime\bin\server\classes.jsa" start "" /low "%~dp0runtime\bin\javaw.exe" -Xshare:dump
rem Leaves the eye on the screen while the window of the injector comes up.
ping -n 5 127.0.0.1 >nul
