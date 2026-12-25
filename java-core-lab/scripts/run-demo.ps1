<#
.SYNOPSIS
  编译并运行 java-core-lab 的实验。
.DESCRIPTION
  -All           编译全部并逐个运行, 输出写入 logs/<name>.out
  -Demo <name>   只编译并运行指定实验 (如 ThreadPool / NioEcho)
.EXAMPLE
  .\scripts\run-demo.ps1 -Demo ThreadPool
  .\scripts\run-demo.ps1 -All
#>
[CmdletBinding()]
param(
    [ValidateSet('all', 'ThreadPool', 'CompletableFuture', 'ConcurrentCollections',
                 'CollectionsStream', 'GenericsReflection', 'ModernFeatures',
                 'VirtualThread', 'NioEcho', 'LockThreadLocal', 'FileIo')]
    [string]$Demo = 'all'
)

$ErrorActionPreference = 'Stop'
$lab     = Split-Path $PSScriptRoot -Parent
$src     = Join-Path $lab 'src\main\java'
$out     = Join-Path $lab 'out'
$logs    = Join-Path $lab 'logs'
$jdk     = 'D:\soft\.jdks\openjdk-25.0.2\bin'
$javac   = Join-Path $jdk 'javac.exe'
$java    = Join-Path $jdk 'java.exe'

New-Item -ItemType Directory -Force -Path $out | Out-Null
New-Item -ItemType Directory -Force -Path $logs | Out-Null

Write-Host "== 编译 =="
& $javac -encoding UTF-8 -d $out (Get-ChildItem "$src\corelab\*.java").FullName
if ($LASTEXITCODE -ne 0) { throw "编译失败" }

$map = @{
    'ThreadPool'             = 'corelab.ThreadPoolDemo'
    'CompletableFuture'      = 'corelab.CompletableFutureDemo'
    'ConcurrentCollections'  = 'corelab.ConcurrentCollectionsDemo'
    'CollectionsStream'      = 'corelab.CollectionsStreamDemo'
    'GenericsReflection'     = 'corelab.GenericsReflectionDemo'
    'ModernFeatures'         = 'corelab.ModernFeaturesDemo'
    'VirtualThread'          = 'corelab.VirtualThreadDemo'
    'NioEcho'                = 'corelab.NioEchoDemo'
    'LockThreadLocal'        = 'corelab.LockThreadLocalDemo'
    'FileIo'                 = 'corelab.FileIoDemo'
}

$targets = if ($Demo -eq 'all') { $map } else { @{ $Demo = $map[$Demo] } }

foreach ($k in $targets.Keys) {
    $cls   = $targets[$k]
    $logf  = Join-Path $logs "$($cls.Split('.')[-1]).out"
    Write-Host "== 运行 $k -> $logf =="
    & $java -cp $out $cls 2>&1 | Out-File -Encoding utf8 $logf
    if ($LASTEXITCODE -ne 0) { Write-Warning "$k 退出码 $LASTEXITCODE" }
}
Write-Host "== 完成, 日志目录: $logs =="
