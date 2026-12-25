# only the program's own classes, into the built package
S=/tmp/claude-0/s/864290648139/scratchpad; cd /home/user/project/FlipperEngine; J=$S/jdk/lin/jdk-21.0.13.1+2/bin; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
$J/javac -nowarn -d build/injector $(find shared/src injector/src build/license client/common/src/dev/lvstrng/FrTlean/media -name '*.java') 2>&1 | grep -A3 error
$J/jar cfm build/FlipperEngineV2.1-linux/FlipperEngineV2.1.jar build/injector.mf -C build/injector .
