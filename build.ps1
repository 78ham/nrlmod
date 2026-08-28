# NRL Radio Communicator 构建辅助脚本 (78han 团队研发)
# 自动定位 JDK 25 并调用 Gradle Wrapper, 用法: .\build.ps1 [gradle参数]
if (-not $env:JAVA_HOME) {
    $jdk = Get-ChildItem "$env:ProgramFiles\Eclipse Adoptium" -Directory -Filter 'jdk-25*' -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($jdk) {
        $env:JAVA_HOME = $jdk.FullName
        $env:Path = "$env:JAVA_HOME\bin;$env:Path"
    }
}
Set-Location $PSScriptRoot
& "$PSScriptRoot\gradlew.bat" @args
