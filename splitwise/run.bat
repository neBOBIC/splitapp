@echo off
echo ========================================
echo  SplitApp – Shared Expense Manager
echo ========================================
cd /d "%~dp0"
mvn -U javafx:run
pause
