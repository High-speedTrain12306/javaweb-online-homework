@echo off
chcp 65001 >nul
rem 双击运行：默认用 admin / 123456 登录并展示接口返回
rem 也可以带参数：try-login.cmd JXUST001 123456
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0try-login.ps1" %*
echo.
pause