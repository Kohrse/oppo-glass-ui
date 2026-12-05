#!/bin/sh
# Gradle wrapper launcher (POSIX). Needs gradle/wrapper/gradle-wrapper.jar next to it.

app_path=$0
# Resolve symlinks so APP_HOME is always the real project folder.
while [ -h "$app_path" ]; do
    ls=$( ls -ld -- "$app_path" )
    link=${ls#*' -> '}
    case $link in
        /*) app_path=$link ;;
        *)  app_path=$( dirname -- "$app_path" )/$link ;;
    esac
done
APP_HOME=$( cd -- "$( dirname -- "$app_path" )" > /dev/null && pwd -P ) || exit 1

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar
if [ ! -f "$CLASSPATH" ]; then
    echo "ERROR: $CLASSPATH not found." >&2
    echo "Copy gradle-wrapper.jar there (see SETUP.md, section 'gradle-wrapper.jar')." >&2
    exit 1
fi

if [ -n "$JAVA_HOME" ]; then
    if [ -x "$JAVA_HOME/jre/sh/java" ]; then JAVACMD=$JAVA_HOME/jre/sh/java; else JAVACMD=$JAVA_HOME/bin/java; fi
    [ -x "$JAVACMD" ] || { echo "ERROR: JAVA_HOME is invalid: $JAVA_HOME" >&2; exit 1; }
else
    JAVACMD=java
    command -v java > /dev/null 2>&1 || { echo "ERROR: JAVA_HOME not set and no 'java' in PATH." >&2; exit 1; }
fi

DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'

# shellcheck disable=SC2086
eval "set -- $DEFAULT_JVM_OPTS $JAVA_OPTS $GRADLE_OPTS \"-Dorg.gradle.appname=gradlew\" -classpath \"\$CLASSPATH\" org.gradle.wrapper.GradleWrapperMain \"\$@\""
exec "$JAVACMD" "$@"
