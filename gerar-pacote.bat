@echo off
rem Gera a pasta "pacote" com o Mulher+ pronto para o servidor. Veja o README.md.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0gerar-pacote.ps1" %*
echo.
pause
