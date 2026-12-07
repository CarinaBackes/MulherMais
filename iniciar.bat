@echo off
rem Inicia o Mulher+ (API + site) neste computador. Veja o README.md.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0iniciar.ps1" %*
echo.
pause
