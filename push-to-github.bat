@echo off
chcp 65001 >nul
echo StudyBuddy - GitHub-e upload korar script (Git install thaka lagbe)
echo.
set /p REPO=Apnar GitHub repository URL din (jemon https://github.com/USER/StudyBuddy.git): 
git init
git add -A
git commit -m "StudyBuddy v2"
git branch -M main
git remote remove origin 2>nul
git remote add origin %REPO%
git push -u origin main
echo.
echo Upload shesh. GitHub e Actions tab dekhun.
pause
