# java-core-lab

> Java 语言核心：集合框架、泛型与擦除、反射与注解、Lambda 与 Stream、并发基础、线程池与锁、原子类与并发集合、CompletableFuture、虚拟线程、IO/NIO、JDK 17/21 新特性。
> 优先级：🟢 必学（时间表现 W1–W4，见 `ROADMAP.md`）。
> 风格：结论要点 → 命令/代码 → 实测输出 → 自检清单 → 官方文档索引（与 `jvm-lab`、`redis-lab`、`mysql-lab`、`kafka-lab` 一致）。

## 状态

- [x] 学习指南 [`docs/java-core-learning-guide.md`](docs/java-core-learning-guide.md)（1356 行，14 章，基于 JLS 25 / JVMS 25 / JDK 25 API / JEP）
- [x] 实验代码与实测输出（10 个 Demo，`src/main/java/corelab/`，输出在 `logs/`）
- [x] 已提交到 GitHub

## 实验清单

源码在 `src/main/java/corelab/`，编译到 `out/`，运行 `java -cp out corelab.<类名>`。

| # | 类 | 主题 | 实测日志 |
|---|---|---|---|
| 1 | `ThreadPoolDemo` | 线程池三条队列规则、`allowCoreThreadTimeOut`、`Executors` 工厂 | `logs/threadpool.out` |
| 2 | `CompletableFutureDemo` | 串行/合并/`allOf`/`anyOf`/自定义池/`orTimeout` | `logs/cf.out` |
| 3 | `ConcurrentCollectionsDemo` | `computeIfAbsent` 原子性、`merge` 并发正确性、`CopyOnWriteArrayList`、`LongAdder` vs `AtomicLong` | `logs/collections.out` |
| 4 | `CollectionsStreamDemo` | 集合参数、`equals`/`hashCode` 契约、Stream 惰性/短路/并行流、`toMap` | `logs/collections-stream.out` |
| 5 | `GenericsReflectionDemo` | 泛型擦除、`getGenericSuperclass`、擦除运行期限制、反射读注解、JDK 动态代理 | `logs/generics.out` |
| 6 | `ModernFeaturesDemo` | `record`/`sealed`/模式匹配 `switch`/`instanceof`/`switch` 表达式/文本块 | `logs/modern.out` |
| 7 | `VirtualThreadDemo` | 虚拟线程 1 万任务、调度器状态 | `logs/virtual-thread.out` |
| 8 | `NioEchoDemo` | 非阻塞 NIO 回显服务器（Selector 多路复用） | `logs/nio-echo.out` |
| 9 | `LockThreadLocalDemo` | `ThreadLocal` 隔离、`synchronized` vs `ReentrantLock`、公平锁、可重入、`tryLock` | `logs/locks.out` |
| 10 | `FileIoDemo` | BIO vs `transferTo` 零拷贝、`ByteBuffer` 状态 | `logs/fileio.out` |

## 目录说明

- `docs/`：学习指南、实测报告
- `src/main/java/corelab/`：实验源码（纯 JDK，无第三方依赖）
- `scripts/`：PowerShell 运行脚本（批量编译与运行）
- `out/`：编译产物（见 `.gitignore`，不入库）
- `logs/`：运行时日志（见 `.gitignore`，不入库）

## 编译与运行

```powershell
$src = "D:\ideaProject\java-learn\java-core-lab\src\main\java"
$out = "D:\ideaProject\java-learn\java-core-lab\out"
Get-ChildItem "$src\corelab\*.java" | ForEach-Object FullName |
  & "D:\soft\.jdks\openjdk-25.0.2\bin\javac.exe" -d $out
& "D:\soft\.jdks\openjdk-25.0.2\bin\java.exe" -cp $out corelab.ThreadPoolDemo
```
