@echo off
cd /d "%~dp0"
call run.cmd Store "MindGit Project" demo.json
if errorlevel 1 pause
