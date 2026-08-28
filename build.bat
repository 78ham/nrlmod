@echo off
rem NRL Radio Communicator 构建辅助脚本 (78han 团队研发)
rem 自动定位 JDK 25 并调用 Gradle Wrapper, 用法: build.bat [gradle参数]
setlocal
cd /d "%~dp0"

if defined JAVA_HOME (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
) else (
    for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-25*") do set "PATH=%%D\bin;%PATH%"
)

call gradlew.bat %*
