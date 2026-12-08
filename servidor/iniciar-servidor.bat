@echo off
rem Liga o Mulher+ no servidor (API + site). Veja LEIA-ME.txt.
title Mulher+ servidor
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0iniciar-servidor.ps1" %*
echo.
pause
