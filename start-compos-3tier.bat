@echo off
setlocal
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-compos-3tier.ps1" %*
endlocal
