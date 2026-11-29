@echo off
setlocal
set "MAVEN_VERSION=3.9.9"
set "MAVEN_ROOT=%USERPROFILE%\.m2\wrapper\dists"
set "MAVEN_HOME=%MAVEN_ROOT%\apache-maven-%MAVEN_VERSION%"
if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
  if not exist "%MAVEN_ROOT%" mkdir "%MAVEN_ROOT%"
  powershell -NoProfile -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile '%TEMP%\apache-maven-%MAVEN_VERSION%-bin.zip'; Expand-Archive -Force '%TEMP%\apache-maven-%MAVEN_VERSION%-bin.zip' '%MAVEN_ROOT%'"
  if errorlevel 1 exit /b %errorlevel%
)
call "%MAVEN_HOME%\bin\mvn.cmd" %*
