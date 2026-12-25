<#
.SYNOPSIS
  编译并运行 spring-lab 的实验（Spring Boot 4.1.0 / Spring Framework 7.0.x）。
.DESCRIPTION
  -Lab <name>   只编译并运行指定实验 (Ioc / Aop / Tx / Mybatis / Boot / Mvc)
  -All          编译全部并逐个运行, 输出写入 logs/<name>.out
.EXAMPLE
  .\scripts\run-lab.ps1 -Lab Tx
  .\scripts\run-lab.ps1 -All
#>
[CmdletBinding()]
param(
    [ValidateSet('all', 'Ioc', 'Aop', 'Tx', 'Mybatis', 'Boot', 'Mvc')]
    [string]$Lab = 'all'
)

$ErrorActionPreference = 'Stop'
$lab    = Split-Path $PSScriptRoot -Parent
$logs   = Join-Path $lab 'logs'
$cpFile = Join-Path $lab 'cp.txt'
$classes = Join-Path $lab 'target\classes'
$env:JAVA_HOME = 'D:\soft\.jdks\openjdk-25.0.2'
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
$mvn    = 'D:\soft\apache-maven-3.9.9\bin\mvn.cmd'

New-Item -ItemType Directory -Force -Path $logs | Out-Null

Write-Host "== 编译 =="
Push-Location $lab
try {
    & $mvn -q -DskipTests compile
    if ($LASTEXITCODE -ne 0) { throw "Maven 编译失败" }
} finally { Pop-Location }

# classpath 清单：存在则复用，否则用 maven 生成
if (-not (Test-Path $cpFile)) {
    Write-Host "== 生成 classpath ($cpFile) =="
    Push-Location $lab
    try {
        & $mvn -q -DincludeScope=runtime dependency:build-classpath "-Dmdep.outputFile=$cpFile"
        if ($LASTEXITCODE -ne 0) { throw "生成 classpath 失败" }
    } finally { Pop-Location }
}
$cp = "$classes;" + (Get-Content $cpFile -Raw)

$map = @{
    'Ioc'     = 'com.example.springlab.lab.IocLab'
    'Aop'     = 'com.example.springlab.lab.AopLab'
    'Tx'      = 'com.example.springlab.lab.TxLab'
    'Mybatis' = 'com.example.springlab.lab.MybatisLab'
    'Boot'    = 'com.example.springlab.lab.BootLab'
    'Mvc'     = 'com.example.springlab.lab.MvcLab'
}

$targets = if ($Lab -eq 'all') { $map } else { @{ $Lab = $map[$Lab] } }

foreach ($k in $targets.Keys) {
    $cls  = $targets[$k]
    $logf = Join-Path $logs "$($k.ToLower()).out"
    Write-Host "== 运行 $k -> $logf =="
    & java "-Dfile.encoding=UTF-8" -cp $cp $cls 2>&1 | Out-File -Encoding utf8 $logf
    if ($LASTEXITCODE -ne 0) { Write-Warning "$k 退出码 $LASTEXITCODE" }
}
Write-Host "== 完成, 日志目录: $logs =="
