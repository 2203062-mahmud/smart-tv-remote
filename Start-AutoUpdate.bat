@echo off
title StreamControl Wi-Fi Auto-Update Watcher
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\auto_sync_wifi.ps1"
pause
