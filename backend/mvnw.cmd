@echo off
setlocal
set "M2_MVN=C:\Users\wu\.m2\wrapper\dists\apache-maven-3.10.2\029671b4cede4cdd1ecdf50317a87c5a891b68e78ab1d012b4086b815835387d\bin\mvn.cmd"
if exist "%M2_MVN%" (
    call "%M2_MVN%" %*
    exit /b %ERRORLEVEL%
)
where mvn >nul 2>&1
if %ERRORLEVEL% equ 0 (
    call mvn %*
    exit /b %ERRORLEVEL%
)
echo Maven not found. Please install Apache Maven 3.9+ or add mvn to PATH.
exit /b 1
