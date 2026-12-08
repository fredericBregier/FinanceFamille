@echo off
setlocal
set "APP_DIR=%~dp0"
set "JAVA_EXE=javaw.exe"
set "JAR_PATH=%APP_DIR%quarkus-app\quarkus-run.jar"

set "LOGLEVEL=-Dquarkus.log.category."org.famille.finances".level=DEBUG"
set "LOGLEVEL="

start "" "%JAVA_EXE%" "%LOGLEVEL%" -jar "%JAR_PATH%" %*
endlocal