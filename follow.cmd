@echo off
cd /d "%~dp0"
where node >nul || (echo Node.js is required & pause & exit /b 1)
if not exist .codex mkdir .codex
if exist .codex\hooks.json (
  fc /b ".codex\hooks.json" "hooks\hooks.json" >nul || (echo Existing hooks were not changed. Merge hooks/hooks.json manually. & pause & exit /b 1)
) else (
  copy /-y hooks\hooks.json .codex\hooks.json || exit /b 1
)
echo Review the project UserPromptSubmit hook with /hooks in Codex.
call run.cmd --follow

