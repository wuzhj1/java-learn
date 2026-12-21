# JVM 由浅入深学习指南（基于 Oracle JVMS 25 / HotSpot JDK 25 官方文档）

> 参考来源：Oracle《Java Virtual Machine Specification》Java SE 25（<https://docs.oracle.com/javase/specs/jvms/se25/html/index.html>）、Oracle《Java Language Specification》Java SE 25 第 17 章（<https://docs.oracle.com/javase/specs/jls/se25/html/jls-17.html>）、Oracle《HotSpot Virtual Machine Garbage Collection Tuning Guide》25（<https://docs.oracle.com/en/java/javase/25/gctuning/index.html>）、Oracle《HotSpot Virtual Machine Guide》25（<https://docs.oracle.com/en/java/javase/25/vm/index.html>）、Oracle《Java Troubleshooting Guide》25（<https://docs.oracle.com/en/java/javase/25/troubleshoot/index.html>）、Oracle JDK 25 工具规范（<https://docs.oracle.com/en/java/javase/25/docs/specs/man/index.html>）与 OpenJDK JEP 索引（<https://openjdk.org/jeps/0>）；写作时通过 Context7（`/websites/oracle_javase_specs`）核对了 JVMS 的章节组织。
> 定位：从“能编译运行一个 `Hello.java`、会用 `java -version`”到“能读懂 class 文件与字节码、说清运行时数据区与对象布局、理解类加载与 JIT、掌握 G1/ZGC 的取舍、会用 `jcmd`/`jstat`/`jstack`/`jfr` 排查线上故障、能解释 JMM 的 happens-before”的渐进式学习路线。
> 风格约定：每章先给**结论要点**，再给**可运行的命令/参数/Java 示例与实测输出**，最后给**自检清单**；命令以 Windows PowerShell 7 为主、附 Linux/macOS 等价写法；默认基准为 **JDK 25 LTS（HotSpot，G1 为默认 GC，ZGC 为分代实现）**，涉及 JDK 21/26/27 的差异会单独标注。
> 说明：本文中的 `javap`、`jcmd`、`jstat`、`jfr` 输出，以及 `jvm-lab` 里的 OOM、死锁、CPU 飙高、G1 vs ZGC 对比数据，均来自**本机实测**（Windows 11 + OpenJDK 25.0.2 / JBR 25.0.5，实测目录 `C:\Users\wzj00\AppData\Local\Temp\opencode\jvmguide` 与 `jvm-lab/logs`）；少数本机没有的组件（如 `jconsole`、`jshell`、`jlink`、`jdeps`、容器内运行、DTrace）仅按官方规范描述，**未在本机实测**，文中会逐处注明。

## 目录

| 阶段 | 章节 | 你会学到 |
|---|---|---|
| 入门 | [第 0 章 版本与学习路线](#第-0-章-版本与学习路线) | JVM/JVMS/HotSpot 的关系、JDK 21/25/26/27 关键 JEP、6 周学习地图、术语表 |
| 入门 | [第 1 章 JVM 快速上手](#第-1-章-jvm-快速上手) | JDK 安装、编译运行、第一次诊断会话（`jcmd`/`jstat`/`jstack`/`jfr`）、`jvm-lab` 实验台 |
| 基础 | [第 2 章 运行时数据区与对象布局](#第-2-章-运行时数据区与对象布局) | JVMS 2.5 六大区域、栈帧、堆与元空间、对象头与指针压缩、TLAB、四类 OOM 全景 |
| 核心 | [第 3 章 Class 文件与类加载](#第-3-章-class-文件与类加载) | class 文件结构、常量池、`javap` 解读、加载/链接/初始化、双亲委派、类卸载、CDS/AOT |
| 核心 | [第 4 章 字节码与执行引擎](#第-4-章-字节码与执行引擎) | 指令分类、操作数栈、`invokedynamic`、解释器与 C1/C2 分层编译、内联与去优化、AOT |
| 核心 | [第 5 章 垃圾回收基础](#第-5-章-垃圾回收基础) | 可达性分析、GC Roots、分代假说、标记/复制/整理、对象晋升路径、停顿类型、引用类型 |
| 进阶 | [第 6 章 HotSpot 收集器与调优](#第-6-章-hotspot-收集器与调优) | Serial/Parallel/G1/ZGC/Shenandoah 取舍、G1 区域与并发周期、ZGC 染色指针、GC 日志、调优方法论 |
| 进阶 | [第 7 章 性能监控与故障诊断](#第-7-章-性能监控与故障诊断) | JDK 自带工具矩阵、JFR 录制与视图、三类 OOM 分叉、死锁/CPU 飙高/泄漏排查、`hs_err`、容器注意点 |
| 进阶 | [第 8 章 并发与 Java 内存模型](#第-8-章-并发与-java-内存模型) | JMM 抽象、happens-before、`volatile` 屏障、`synchronized` 与锁优化、`final` 语义、虚拟线程 |
| 实战 | [第 9 章 实战练习与面试题](#第-9-章-实战练习与面试题) | 6 个 `jvm-lab` 实验与扩展练习、综合排障演练、20 道高频面试题 |
| 附录 | [第 10 章 官方文档索引](#第-10-章-官方文档索引) | JVMS/JLS/GC Tuning/VM Guide/Troubleshooting/工具规范/JEP 的直达链接 |

---

## 第 0 章 版本与学习路线

### 0.1 为什么以 JDK 25 LTS 为基准

- **JDK 25 是当前 LTS**（2025-09-16 GA，JSR 400），也是继 JDK 21 LTS（2023-09-19）之后下一个长期支持版本；下一个 LTS 是 JDK 29（预计 2027-09）。生产环境新项目应以 **JDK 25** 为默认选项，老项目从 8/11/17 迁移时也应把 21 或 25 作为目标。
- **文档版本对应**：Oracle 为每个 JDK 版本单独发布规范，本文所有规范链接都指向 `se25` / `25` 路径：
  - JVMS 25：<https://docs.oracle.com/javase/specs/jvms/se25/html/index.html>
  - JLS 25：<https://docs.oracle.com/javase/specs/jls/se25/html/index.html>
  - GC Tuning Guide 25：<https://docs.oracle.com/en/java/javase/25/gctuning/index.html>
  - VM Guide 25：<https://docs.oracle.com/en/java/javase/25/vm/index.html>
  - Troubleshooting Guide 25：<https://docs.oracle.com/en/java/javase/25/troubleshoot/index.html>
  - JDK 25 工具规范：<https://docs.oracle.com/en/java/javase/25/docs/specs/man/index.html>
- **JDK 25 在 JVM 层面有几个值得专门关注的里程碑**：
  1. **Compact Object Headers 产品化**（JEP 519，JDK 24 以 JEP 450 实验性引入）：对象头从 96/128 bit 降到 64 bit，本机 `PrintFlagsFinal` 显示 `UseCompactObjectHeaders=false`（JDK 25 默认关闭，需 `-XX:+UseCompactObjectHeaders` 开启；JDK 27 起默认启用，见 JEP 534）。
  2. **AOT 进入命令行工效学阶段**（JEP 514 AOT Command-Line Ergonomics、JEP 515 AOT Method Profiling）：`-XX:AOTConfiguration`、`-XX:AOTCacheOutput`、`-XX:AOTMode` 等参数进入 `java` 工具规范，`jcmd` 也新增了 `AOTConfiguration`/`AOTCacheOutput`/`AOTMode` 等命令。
  3. **分代 ZGC 成为唯一 ZGC 形态**：JEP 439 在 JDK 21 引入分代 ZGC，JEP 474 在 JDK 23 让分代成为默认，JEP 490 在 JDK 24 移除单代 ZGC；JDK 25 的 GC 日志会带 `Y:`/`O:` 前缀。
  4. **JFR 能力增强**：JEP 509（CPU-Time Profiling）、JEP 518（Cooperative Sampling）、JEP 520（Method Timing & Tracing）。
  5. **虚拟线程成熟**：JEP 444 在 JDK 21 正式发布，JEP 491 在 JDK 24 让 `synchronized` 不再钉住（pin）虚拟线程。

### 0.2 JVM、JVMS 与 HotSpot 的关系

很多初学者把三者混为一谈，先把概念拆开：

| 名词 | 是什么 | 类比 | 本文学到哪 |
|---|---|---|---|
| **JVM（Java Virtual Machine）** | 执行 Java 字节码的抽象计算机；一种**规范**定义的执行模型 | 一份“CPU 指令集手册” | 第 2、4 章讲规范里的运行时数据区与指令集 |
| **JVMS** | 《Java Virtual Machine Specification》，JVMS 第 2 章定义运行时数据区、第 4 章定义 class 文件、第 5 章定义加载链接初始化、第 6 章定义指令集 | 手册本身 | 第 2、3、4 章逐条对照原文 |
| **HotSpot** | OpenJDK/Oracle JDK 的默认 JVM **实现**，用 C++ 写成，包含解释器、C1/C2 JIT、G1/ZGC/Parallel/Serial 等收集器 | 手册的一种具体芯片实现 | 第 6、7 章讲它的收集器与诊断工具 |
| **JLS** | 《Java Language Specification》，Java 语言规范；第 17 章定义线程与 Java 内存模型（JMM） | 编程语言语法手册 | 第 8 章 |
| **JEP** | JDK Enhancement Proposal，JDK 特性提案，每个新特性都有编号与状态（Draft/Submitted/Targeted/Integrated/Closed） | 特性变更日志 | 0.3 节与第 10 章 |

需要知道的其他 JVM 实现（本文不展开）：

- **OpenJ9**（IBM/Eclipse）：低内存占用、快速启动，常用于云原生场景。
- **GraalVM**：HotSpot 之上增加了 Graal JIT 与 Native Image（原生镜像，AOT 编译成可执行文件，不运行在传统 JVM 上）。
- **Android ART**：执行 DEX 字节码，不是 JVM，但同样有 GC 与 JIT/AOT。

> JVMS 第 1 章原文强调：JVM 规范不规定实现细节（如 GC 算法、JIT 是否存在、对象在内存中的具体布局），只规定**可观察行为**；这也是第 2.13 节“Public Design, Private Implementation”的含义。所以“HotSpot 怎么做”和“JVMS 怎么写”要分开记。

### 0.3 JDK 21 / 25 / 26 / 27 与 JEP 速览

下面只列与 JVM、GC、并发、诊断、类文件相关的 JEP（状态以编写时 OpenJDK 项目页为准）：

| JDK | 发布日期 | 与 JVM 相关的关键 JEP |
|---|---|---|
| **21 LTS** | 2023-09-19 | 439 分代 ZGC（实验性）、444 虚拟线程（正式）、431 顺序集合（语言库）、441 模式匹配 switch；GC 默认仍为 G1 |
| **22** | 2024-03-19 | 423 G1 Region Pinning（减少 JNI 临界区导致的停顿）、454 FFM API（正式） |
| **23** | 2024-09-17 | 474 分代 ZGC 成为默认、471 弃用 `sun.misc.Unsafe` 内存访问方法（JDK 24 由 498 警告） |
| **24** | 2025-03-18 | 490 移除单代 ZGC、450 Compact Object Headers（实验性）、475 G1 Late Barrier Expansion、483 AOT Class Loading & Linking、484 Class-File API（正式）、491 虚拟线程不再被 `synchronized` 钉住、498 `Unsafe` 内存访问警告、472 准备限制 JNI、486 永久禁用 Security Manager、479 移除 Windows 32 位 |
| **25 LTS** | 2025-09-16 | 503 移除 32 位 x86、505 结构化并发（正式）、506 Scoped Values（正式）、512 紧凑源文件与实例 main、513 灵活构造器体、514 AOT 命令行工效学、515 AOT 方法剖析、518 JFR 协作采样、519 Compact Object Headers（产品化）、520 JFR 方法计时与追踪、521 分代 Shenandoah（产品化）、509 JFR CPU-Time Profiling、508 Vector API（第 10 轮孵化）、507 模式匹配中的原始类型（预览） |
| **26** | 2026-03-17 | 500 准备让 `final` 真正 final、504 移除 Applet API、516 任意 GC 下的 AOT 对象缓存、522 G1 通过减少同步提升吞吐、517 HTTP/3；另有若干预览/孵化（524/525/526/529/530） |
| **27** | 2026-09-15 | 523 G1 成为所有环境默认 GC（含低配机器）、527 后量子混合密钥交换、531 Lazy Constants、532 原始类型模式匹配、533 结构化并发、534 Compact Object Headers 默认启用、536 JFR 进程内数据脱敏、537 Vector API、538 PEM |

几点解读：

- **GC 默认值在变**：JDK 25 及以前，服务器级机器（≥2 处理器且物理内存 ≥1792 MB）默认 G1，其他环境默认 Serial；JEP 523 在 JDK 27 让 G1 成为所有环境的默认。
- **对象头在变**：JDK 25 要手动开 `-XX:+UseCompactObjectHeaders`，JDK 27 默认开启（JEP 534）。
- **AOT 在回归**：JDK 17 移除了实验性 AOT/JIT（JEP 410），JDK 24/25 以“AOT 类加载与链接 + AOT 缓存 + 方法剖析”的方式重新引入，并计划在 JDK 28 加入 AOT 代码编译（JEP 544）。
- **不要死记 JEP 编号**：面试更常问“这个特性解决什么问题、代价是什么”，例如“为什么废弃偏向锁”（JEP 374，维护成本高于收益）、“为什么用分代 ZGC”（年轻代回收频率高、停顿更短）。

### 0.4 学习路线（建议 6 周）

| 周 | 主题 | 对应章节 | 交付物 |
|---|---|---|---|
| 第 1 周 | 跑起来 + 会用自带工具 | 第 0、1 章 | 本机跑通 `jvm-lab` 全部 demo，保存 `jcmd`/`jstat`/`jstack`/`jfr` 输出各一份 |
| 第 2 周 | 内存区域与对象布局 | 第 2 章 | 手绘运行时数据区图；用 `javap -v` 和 `jcmd GC.class_histogram` 观察一个类的对象数量 |
| 第 3 周 | class 文件与类加载 | 第 3 章 | 写一个自定义 `ClassLoader`，复现 `MetaspaceOomDemo`，用 `jcmd VM.classloaders` 观察 |
| 第 4 周 | 字节码与 JIT | 第 4 章 | 编译一段含 `synchronized`、lambda、`try/finally` 的代码并用 `javap -c -p` 逐条解释；用 `jcmd Compiler.*` 观察编译 |
| 第 5 周 | GC 与调优 | 第 5、6 章 | 复跑 `scripts/gc-compare.ps1`，对比 G1 与 ZGC 的停顿分布；写一页调优结论 |
| 第 6 周 | 诊断与并发 | 第 7、8 章 | 用 `jstack`/`jcmd Thread.print` 定位 `DeadlockDemo` 与 `CpuHighDemo`；用 JFR 录制一次 `jvm-lab` 运行并解读 `gc-pauses` 视图 |

### 0.5 术语表

| 术语 | 含义 |
|---|---|
| Bytecode（字节码） | JVM 指令集中的指令，每个指令通常 1 字节操作码 + 若干操作数，存放在 class 文件的 `Code` 属性中 |
| Class file（class 文件） | 平台无关的二进制格式，包含魔数、版本号、常量池、字段、方法、属性等 |
| ClassLoader（类加载器） | 负责把 class 文件字节流加载为 JVM 内 `Class` 对象的组件 |
| 运行时数据区 | JVMS 2.5 定义的六个区域：PC 寄存器、JVM 栈、堆、方法区、运行时常量池、本地方法栈 |
| 栈帧（Frame） | 方法调用时创建的栈帧，包含局部变量表、操作数栈、动态链接、方法返回地址 |
| TLAB | Thread Local Allocation Buffer，线程私有的堆分配缓冲区，避免分配对象时频繁加锁 |
| 元空间（Metaspace） | HotSpot 在 JDK 8 起存放类元数据的本地内存区域，取代永久代 |
| GC Roots | 可达性分析的起点：栈帧局部变量、静态字段、常量、JNI 引用、同步锁对象等 |
| STW（Stop-The-World） | 垃圾回收时暂停所有应用线程的阶段 |
| G1 / ZGC / Shenandoah | HotSpot 的低停顿收集器；G1 为 JDK 25 服务器默认，ZGC 为并发分代收集器 |
| JIT（C1/C2） | 即时编译器；C1 编译快、优化少，C2 编译慢、优化多；分层编译先 C1 后 C2 |
| JFR（JDK Flight Recorder） | 内置于 HotSpot 的低开销事件记录框架，用 `jfr` 工具解析 `.jfr` 文件 |
| JMM（Java Memory Model） | JLS 第 17 章定义的线程与内存交互规则，核心是 happens-before |
| happens-before | 两个操作之间的偏序关系：若 A happens-before B，则 A 的结果对 B 可见 |
| safepoint（安全点） | 线程可以安全暂停的位置，JVM 在安全点执行 STW 操作（GC、偏向锁撤销、某些 JIT 操作） |
| NMT（Native Memory Tracking） | HotSpot 的本地内存跟踪功能，默认关闭，`-XX:NativeMemoryTracking=summary` 开启 |

### 0.6 自检清单

- [ ] 能说出 JVM、JVMS、HotSpot、JLS 四者的区别
- [ ] 知道 JDK 25 是 LTS，能说出 3 个与 JVM 相关的 JDK 25 JEP
- [ ] 知道 JDK 25 默认 GC 是 G1（服务器级机器），ZGC 是分代实现
- [ ] 能说出至少 6 个 JVM 术语（栈帧、TLAB、元空间、STW、safepoint、happens-before）
- [ ] 已规划好 6 周学习路线，并知道每周的交付物

---

## 第 1 章 JVM 快速上手

### 1.1 结论要点

- 学 JVM 最快的路径不是背图，而是**先把程序跑起来、再用 JDK 自带工具观察它**：`java` 负责启动 JVM，`javac` 生成 class 文件，`javap` 反汇编，`jcmd`/`jstat`/`jstack`/`jmap`/`jfr` 负责运行时观测。
- 你**不需要**安装任何第三方软件：JDK 自带一整套诊断工具（见第 7 章），`jvm-lab` 的 6 个 demo 也全部只用 JDK 自带 API。
- 第一次会话的目标：跑通 `Hello.java` → 用 `javap -v` 看 class 文件 → 启动一个常驻进程 → 用 `jcmd`/`jstat`/`jstack`/`jfr` 各拿一份输出。
- 记住两个最常用的参数入口：`java -XX:+PrintFlagsFinal -version`（看所有参数的最终默认值）和 `jcmd <pid> VM.flags`（看运行中进程的参数）。

### 1.2 环境准备与版本确认

本文实测环境：

| 组件 | 版本 | 路径 |
|---|---|---|
| 命令行 JDK | OpenJDK 25.0.2+10-69 | `D:\soft\.jdks\openjdk-25.0.2\bin`（PATH 上的 `java`/`javac`/`javap`/`jcmd`/`jstat`/`jmap`/`jstack`/`jfr`） |
| IntelliJ IDEA 自带 JBR | OpenJDK 25.0.5.1 | `C:\Program Files\JetBrains\IntelliJ IDEA 2026.3\jbr`（`jvm-lab` 脚本优先使用） |
| 备选 | Amazon Corretto 17.0.21.1 | `%USERPROFILE%\.jdks\corretto-17.0.21.1`（仅用于验证旧版本兼容性） |

```powershell
# 查看版本（PowerShell 7）
java -version
javac -version

# 查看 JVM 的全部最终参数（-XX:+PrintFlagsFinal 是排查“默认值到底是什么”的权威入口）
java -XX:+PrintFlagsFinal -version | Select-String -Pattern 'UseG1GC|UseZGC|UseCompactObjectHeaders|MaxHeapSize|InitialHeapSize|MaxMetaspaceSize|MetaspaceSize|MaxDirectMemorySize|MaxGCPauseMillis|GCTimeRatio|UseTLAB|TieredCompilation'
```

本机 JDK 25 的部分输出（已实测，`=` 表示默认值，`:=` 表示被命令行或 ergonomics 覆盖）：

```text
   size_t MaxHeapSize                              = 4125097984  {product} {ergonomic}
   size_t InitialHeapSize                          =  257949696  {product} {ergonomic}
   size_t MaxMetaspaceSize                         = 18446744073709551615 {product} {default}
   size_t MetaspaceSize                            =   22020096  {product} {default}
   size_t MaxDirectMemorySize                      =          0  {product} {default}
   size_t ReservedCodeCacheSize                    =  251723776  {product} {default}
     bool UseG1GC                                  =       true  {product} {ergonomic}
     bool UseZGC                                   =      false  {product} {default}
     bool UseCompactObjectHeaders                  =      false  {product} {default}
     bool UseTLAB                                  =       true  {product} {default}
     bool TieredCompilation                        =       true  {product} {default}
   size_t MaxGCPauseMillis                         =        200  {product} {default}
   size_t GCTimeRatio                              =         12  {product} {default}
```

解读：

- `MaxHeapSize ≈ 4.1 GB` 是物理内存的 1/4，`InitialHeapSize ≈ 258 MB` 是物理内存的 1/64，对应 GC Tuning Guide 第 2 章 Ergonomics 的默认值。
- `MaxMetaspaceSize = 18446744073709551615`（即 `Long.MAX_VALUE`）表示默认**无上限**，只受本机内存限制。
- `MaxDirectMemorySize = 0` 表示未单独设置，默认上限等于 `-Xmx`；`ReservedCodeCacheSize ≈ 240 MB` 是 JIT 代码缓存上限。
- `UseG1GC = true` 说明本机是服务器级配置，ergonomics 自动选择了 G1；`UseCompactObjectHeaders = false` 说明 JDK 25 默认关闭紧凑对象头。

> Linux/macOS 上把 `Select-String -Pattern ...` 换成 `grep -E '...'` 即可；`java -XX:+PrintFlagsFinal -version` 是跨平台一致的。

### 1.3 第一个 JVM 程序

```java
// Hello.java（可以放在任意目录）
public class Hello {
    public static void main(String[] args) {
        System.out.println("Hello, JVM!");
    }
}
```

```powershell
# 编译：生成 Hello.class
javac Hello.java
# 运行：启动一个 JVM 进程，执行 Hello.main
java Hello
```

输出：

```text
Hello, JVM!
```

这条链路里发生了：`javac` 把源码编译成 **class 文件**（第 3 章）→ `java` 启动 HotSpot（第 2 章）→ 类加载器加载 `Hello` 并初始化 → 解释器/C1/C2 执行 `main` 的字节码（第 4 章）→ 进程结束时 JVM 回收内存。

JDK 25 还支持 JEP 512 的**紧凑源文件与实例 main**，可以省掉类声明直接运行：

```java
// HelloSimple.java：JDK 25 起可按“紧凑源文件 + 实例 main”运行（本节示例未在本机实测）
void main() {
    System.out.println("Hello, compact source!");
}
```

```powershell
java HelloSimple.java
```

> 注意：`java Hello.java`（源码启动模式）在 JDK 11 起就已支持，JDK 25 的 JEP 512 进一步允许省略 `class` 声明和 `String[] args`（该紧凑写法本文未在本机实测，以 JEP 512 与 `java` 工具规范为准）。入门示例仍推荐写完整的 `class`，便于后续用 `javap` 观察。

### 1.4 第一次诊断会话（全部使用 JDK 自带工具）

#### 1.4.1 看 class 文件：`javap`

```powershell
# -c 反汇编字节码，-p 包含私有成员，-v 输出完整 class 文件结构（含常量池）
javap -c -p Hello.class
javap -v Hello.class
```

实测 `Add.java`（含 `add(int,int)` 和 `main`）的 `javap -c -p Add.class` 输出：

```text
Compiled from "Add.java"
public class Add {
  public Add();
    Code:
       0: aload_0
       1: invokespecial #1                  // Method java/lang/Object."<init>":()V
       4: return

  public static int add(int, int);
    Code:
       0: iload_0
       1: iload_1
       2: iadd
       3: ireturn

  public static void main(java.lang.String[]);
    Code:
       0: getstatic     #7                  // Field java/lang/System.out:Ljava/io/PrintStream;
       3: iconst_1
       4: iconst_2
       5: invokestatic  #13                 // Method add:(II)I
       8: invokevirtual #19                 // Method java/io/PrintStream.println:(I)V
      11: return
}
```

`javap -v Add.class` 开头几行：

```text
  minor version: 0
  major version: 69
  flags: (0x0021) ACC_PUBLIC, ACC_SUPER
  this_class: #14                         // Add
  super_class: #2                         // java/lang/Object
  interfaces: 0, fields: 0, methods: 3, attributes: 1
```

- `major version: 69` 对应 JDK 25（class 文件版本 = JDK 主版本 + 44，JDK 8 = 52，JDK 17 = 61，JDK 21 = 65）。`javac --release 17` 可以生成 61 版本的 class 文件。
- `ACC_PUBLIC, ACC_SUPER` 是所有普通类默认带的标志；`ACC_SUPER` 影响 `invokespecial` 的调用语义（第 4 章）。
- 常量池、方法表、`Code` 属性的完整结构见第 3 章。

#### 1.4.2 启动一个常驻进程

为了观察运行时状态，先启动一个简单的常驻程序：

```java
// Pid.java：每 500ms 打印一次 pid，便于 jcmd/jstat/jstack 附着
public class Pid {
    public static void main(String[] args) throws Exception {
        long pid = ProcessHandle.current().pid();
        System.out.println("pid=" + pid);
        long deadline = System.nanoTime() + 60_000_000_000L;
        while (System.nanoTime() < deadline) {
            Thread.sleep(500);
        }
    }
}
```

```powershell
javac -d out Pid.java
java -Xms64m -Xmx64m -XX:+UseG1GC -XX:StartFlightRecording=filename=rec.jfr,settings=profile,duration=10s -cp out Pid
```

另开一个终端，用 `jps` 或任务管理器找到 pid，然后依次执行：

```powershell
jcmd <pid> VM.version
jcmd <pid> VM.flags
jcmd <pid> GC.heap_info
jstat -gcutil <pid> 1000 2
jstack <pid> > stack.txt
jcmd <pid> Thread.print
```

本机实测输出（进程以 `-Xms64m -Xmx64m -XX:+UseG1GC` 启动）：

```text
# jcmd <pid> VM.flags（节选，只列与堆和 GC 相关的行）
-XX:MaxNewSize=39845888 -XX:SoftMaxHeapSize=67108864 -XX:G1HeapRegionSize=1048576
-XX:InitialHeapSize=67108864 -XX:MaxHeapSize=67108864 -XX:+UseG1GC
-XX:+UseCompressedOops -XX:+SegmentedCodeCache -XX:+FlightRecorder ...

# jcmd <pid> GC.heap_info
 garbage-first heap   total reserved 65536K, committed 65536K, used 65130K [0x00000000fc000000, 0x0000000100000000)
  region size 1024K, 0 young (0K), 0 survivors (0K)

# jstat -gcutil <pid> 1000 2（每秒采样一次，共两次；表头为各列含义）
  S0     S1     E      O      M     CCS    YGC     YGCT    FGC    FGCT     CGC    CGCT       GCT
  0.00  99.00   0.00   0.00  92.55  91.88      0     0.000     0     0.000     0     0.000     0.000
  0.00  99.00   0.00   0.00  92.55  91.88      0     0.000     0     0.000     0     0.000     0.000
```

- `region size 1024K`：G1 的堆区域大小是 64 MB 堆下的自适应结果（堆越小 region 越小，`G1HeapRegionSize=1048576`）。
- `M=92.55`、`CCS=91.88`：类元空间与压缩类指针空间的使用率，启动阶段已占用大部分。
- `YGC=0`：程序太“安静”，还没触发年轻代 GC；后续用分配负载的 demo 才能看到 GC 计数增长。

#### 1.4.3 JFR：录制并查看

上面的启动命令带了 `-XX:StartFlightRecording=filename=rec.jfr,settings=profile,duration=10s`，10 秒后会在当前目录生成 `rec.jfr`。用 `jfr` 工具查看：

```powershell
jfr summary rec.jfr
jfr view gc-pauses rec.jfr
jfr view gc-configuration rec.jfr
```

`jfr summary` 会列出事件类型、事件数量、大小、起止时间；`jfr view gc-pauses` 会输出每次 GC 停顿的起止时间与持续时间。本机实测录制正常生成 `rec.jfr`，`jfr view gc-pauses` 可读取该文件并输出表格；无 GC 发生时表格为空。JFR 的完整用法见第 7 章。

#### 1.4.4 常用工具速查

| 工具 | 用途 | 典型命令 |
|---|---|---|
| `jps` | 列出本机 JVM 进程 | `jps -l`、`jps -v` |
| `jcmd` | 诊断命令总入口（推荐优先使用） | `jcmd <pid> VM.info`、`jcmd <pid> GC.heap_info`、`jcmd <pid> Thread.print` |
| `jstat` | 周期性查看 GC/类加载/JIT 统计 | `jstat -gcutil <pid> 1000`、`jstat -gc <pid> 1000` |
| `jstack` | 打印线程栈（含锁信息） | `jstack -l <pid>` |
| `jmap` | 堆直方图与堆转储（新版本推荐用 `jcmd GC.class_histogram`/`GC.heap_dump`） | `jmap -histo <pid>`、`jmap -dump:live,format=b,file=heap.hprof <pid>` |
| `jinfo` | 查看/动态修改 JVM 参数（部分可写） | `jinfo -flags <pid>`、`jinfo -flag UseG1GC <pid>` |
| `jfr` | 解析 JFR 文件 | `jfr summary rec.jfr`、`jfr view gc-pauses rec.jfr` |
| `javap` | 反汇编 class 文件 | `javap -c -p -v Foo.class` |
| `jhsdb` | 附加到进程或 core dump 的服务性代理（需同用户、足够权限） | `jhsdb jmap --heap --pid <pid>` |

> 本机 JBR 25 的 `bin` 目录里没有 `jconsole`、`jshell`、`jlink`、`jdeps`、`jpackage` 等工具（JBR 是精简运行时），做实验时请用完整 JDK（如 `D:\soft\.jdks\openjdk-25.0.2\bin`）。`jstatd` 在 JDK 25 工具规范中仍列有，但本机未安装，本文不使用。

### 1.5 `jvm-lab` 实验台

仓库里的 `jvm-lab` 是一个零依赖的 JVM 故障复现实验台，6 个 demo 覆盖堆 OOM、元空间 OOM、直接内存 OOM、死锁、CPU 飙高、G1/ZGC 对比：

```text
jvm-lab/
├─ src/
│  ├─ HeapOomDemo.java          堆 OOM（强引用 1 MB 数组直到耗尽）
│  ├─ MetaspaceOomDemo.java     元空间 OOM（不断新建 ClassLoader 定义 MetaPayload）
│  ├─ DirectMemoryOomDemo.java  直接内存 OOM（allocateDirect 不释放）
│  ├─ DeadlockDemo.java         线程死锁（两个线程反序获取 LOCK_A/LOCK_B）
│  ├─ CpuHighDemo.java          CPU 飙高（cpu-burner 忙等线程）
│  └─ GcComparisonDemo.java     G1 / ZGC 对比负载（短命对象 + 少量长命对象）
├─ scripts/
│  ├─ run-demo.ps1              编译 + 跑故障 demo（-Demo heap|metaspace|direct|deadlock|cpu|all）
│  └─ gc-compare.ps1            同负载跑 G1 / ZGC 并统计停顿（-Seconds 默认 10）
├─ logs/                        运行日志、jstack、hprof、GC 日志
└─ docs/
   ├─ W1-analysis-report.md     实验报告（实测数据与归因）
   ├─ jvm-params-cheatsheet.md  JVM 参数速查表
   └─ jvm-learning-guide.md     本文档
```

快速开始（在 `jvm-lab` 目录下执行）：

```powershell
# 首次运行前，若脚本找不到 JDK，可显式指定
$env:JAVA_HOME = "C:\Program Files\JetBrains\IntelliJ IDEA 2026.3\jbr"

# 全部故障 demo（每个 demo 都会在 logs/ 下留下日志或 hprof）
.\scripts\run-demo.ps1 -Demo all

# 单独运行
.\scripts\run-demo.ps1 -Demo heap
.\scripts\run-demo.ps1 -Demo metaspace
.\scripts\run-demo.ps1 -Demo direct
.\scripts\run-demo.ps1 -Demo deadlock
.\scripts\run-demo.ps1 -Demo cpu

# G1 vs ZGC 对比（默认 10 秒）
.\scripts\gc-compare.ps1 -Seconds 8
```

脚本解析 JDK 的顺序是：`$env:JAVA_HOME` → IDEA 自带 JBR → `corretto-17` → `corretto-21`，找不到就抛错。实测运行结果与归因见第 7 章与 `docs/W1-analysis-report.md`。

### 1.6 常见入门困惑

| 现象 | 原因 | 处理 |
|---|---|---|
| `java Hello` 报 `Could not find or load main class` | 当前目录不对，或 class 文件不在 classpath 下 | 确认 `Hello.class` 存在；或用 `-cp .` 显式指定 |
| `javac` 报 `class file has wrong version 69.0, should be 65.0` | 用 JDK 25 编译、用 JDK 21 运行 | 统一 JDK，或 `javac --release 21` |
| `jcmd <pid> VM.flags` 报 `AttachNotSupportedException: 拒绝访问` | 启动参数写错（例如 `-cp` 没传对导致进程立即退出），或权限/用户不一致 | 检查进程是否存活、是否同一用户；用 `jps -l` 确认 pid |
| `jcmd` 列出的命令和文档不一致 | 不同 JDK 版本/发行版支持的 `jcmd` 命令不同 | 用 `jcmd <pid> help` 查看当前 JVM 实际支持的命令 |
| 中文输出乱码 | Windows 控制台代码页不是 UTF-8 | 运行加 `-Dfile.encoding=UTF-8`，或 `chcp 65001` |

### 1.7 自检清单

- [ ] 能在本机执行 `java -version`、`javac -version`，并知道所用 JDK 的主版本
- [ ] 能用 `java -XX:+PrintFlagsFinal -version` 找到 `MaxHeapSize`、`UseG1GC`、`MaxMetaspaceSize` 的默认值
- [ ] 能编译运行一个 `Hello.java`，并用 `javap -c -p` 看懂 `main` 的 6 条字节码
- [ ] 能启动一个常驻进程，并分别用 `jcmd`、`jstat`、`jstack`、`jfr` 拿到一份输出
- [ ] 已跑通 `jvm-lab` 的 `run-demo.ps1 -Demo all`，知道日志与 hprof 的位置
- [ ] 知道本机缺少哪些 JDK 工具（`jconsole`/`jshell`/`jlink`/`jdeps` 等）以及该去哪里找完整 JDK

---

## 第 2 章 运行时数据区与对象布局

### 2.1 结论要点

- JVMS 2.5 规定 JVM 管理 **六个运行时数据区**：PC 寄存器、JVM 栈、堆、方法区、运行时常量池、本地方法栈。前两者（PC 寄存器、JVM 栈）以及本地方法栈是**线程私有**的，堆与方法区是**所有线程共享**的。
- **JVM 栈**以**栈帧**为单位，方法调用即压栈、返回即弹栈；栈帧包含局部变量表、操作数栈、动态链接和方法返回地址。
- **堆**是所有类实例和数组的分配地，由 GC 管理；**方法区**在 HotSpot 中的实现经历过永久代（PermGen）→ 元空间（Metaspace，JDK 8 起，本地内存）的演变。
- **运行时常量池**是 class 文件常量池的运行期表示，位于方法区；`String.intern()` 的字符串常量池是另一回事（在堆中），不要混淆。
- 对象在 HotSpot 中的布局 = **对象头 + 实例数据 + 对齐填充**；JDK 25 默认开启压缩指针（`UseCompressedOops`/`UseCompressedClassPointers`），紧凑对象头（`UseCompactObjectHeaders`）默认关闭。
- 对象分配走 **TLAB**（线程本地分配缓冲），绝大多数对象在 Eden 区分配，大对象可能直接进入老年代或 G1 的 Humongous Region。

### 2.2 六大运行时数据区总览（JVMS 2.5）

| 区域 | 线程共享性 | 存什么 | 生命周期 | HotSpot 实现/参数 | 溢出 |
|---|---|---|---|---|---|
| PC 寄存器（Program Counter Register） | 线程私有 | 当前线程正在执行的 JVM 指令地址 | 随线程创建/销毁 | 每个 Java 线程一个 | 不会溢出 |
| JVM 栈（JVM Stack） | 线程私有 | 栈帧（局部变量表、操作数栈、动态链接、返回地址） | 随线程创建/销毁 | `-Xss` 设单线程栈大小，默认约 1 MB | `StackOverflowError`、`OutOfMemoryError: unable to create native thread` |
| 堆（Heap） | 所有线程共享 | 对象实例、数组 | JVM 启动时创建，进程退出销毁 | `-Xms`/`-Xmx`，G1/ZGC/Parallel/Serial 划分 | `OutOfMemoryError: Java heap space` |
| 方法区（Method Area） | 所有线程共享 | 类元数据、方法字节码、运行时常量池、静态变量 | JVM 启动时创建 | JDK 8+ 为元空间（本地内存）：`-XX:MetaspaceSize`/`-XX:MaxMetaspaceSize` | `OutOfMemoryError: Metaspace` |
| 运行时常量池（Run-Time Constant Pool） | 所有线程共享 | 字面量与符号引用解析后的常量 | 类加载时创建 | 位于方法区（元空间）内 | 通常随方法区 OOM |
| 本地方法栈（Native Method Stack） | 线程私有 | native 方法调用帧 | 随线程创建/销毁 | HotSpot 中与 JVM 栈合并实现 | `StackOverflowError` |

JVMS 2.5 对几个区域的原文要点（意译，便于对照规范）：

- **2.5.1 PC 寄存器**：JVM 可以同时支持多个执行线程，每个线程有自己的 PC 寄存器；任何时刻，每个线程都在执行单个方法的代码，PC 寄存器指向该方法当前正在执行的指令。若执行的是 native 方法，PC 寄存器值未定义。
- **2.5.2 JVM 栈**：每个线程私有，与线程同时创建；它保存栈帧。与 C 栈类似，但 JVM 栈存放的是局部变量与部分计算结果，参与方法调用与返回。栈帧可以被分配在堆上，JVM 栈的内存不必连续。
- **2.5.3 堆**：所有线程共享，所有类实例和数组都在这里分配；JVM 启动时创建；由 GC 回收；对象从不被显式释放。规范不假定使用哪种 GC 算法。
- **2.5.4 方法区**：所有线程共享，存放每个类的结构信息（运行时常量池、字段与方法数据、方法字节码、构造器与初始化方法的字节码）。
- **2.5.5 运行时常量池**：每个类或接口在加载时创建，包含 class 文件常量池中的各种常量（数值字面量、字符串字面量、符号引用）；JVM 规范对它的格式没有硬性要求，但要求能在解析符号引用时查到对应实体。
- **2.5.6 本地方法栈**：支持 native 方法（用 Java 以外的语言编写的方法）的执行。

> 记忆口诀：**“两栈一寄存器私有，一堆一区常量池共享”**。HotSpot 中本地方法栈与 JVM 栈合二为一，所以实际排查时看到的栈溢出统一是 `StackOverflowError`。

### 2.3 栈帧结构（JVMS 2.6）

每个栈帧包含四部分：

| 组成部分 | 作用 | 对应字节码/示例 |
|---|---|---|
| 局部变量表（Local Variables） | 保存方法参数与局部变量，以变量槽（slot）为单位，`long`/`double` 占两个槽；实例方法的第 0 个槽是 `this` | `iload_0`、`aload_0`、`istore_2` |
| 操作数栈（Operand Stack） | 字节码指令的工作区，压入/弹出操作数；栈深度在编译期确定（`Code` 属性的 `max_stack`） | `iconst_1`、`iadd`、`ireturn` |
| 动态链接（Dynamic Linking） | 指向运行时常量池中该方法所属类的方法引用，用于解析符号引用 | `invokevirtual` 等调用指令 |
| 方法返回地址 | 正常返回时调用者的下一条指令；异常退出时由异常表决定 | `return`、`athrow`、`try/catch` |

结合第 1 章实测的 `Add.add` 字节码逐条解释：

```text
public static int add(int, int);
  Code:
     0: iload_0        // 把局部变量槽 0（第 1 个参数 a）压入操作数栈
     1: iload_1        // 把局部变量槽 1（第 2 个参数 b）压入操作数栈
     2: iadd           // 弹出栈顶两个 int，相加，结果压栈
     3: ireturn        // 弹出 int 结果，返回给调用者
```

- 静态方法没有 `this`，所以参数从槽 0 开始；实例方法槽 0 是 `this`，参数从槽 1 开始。
- 栈帧的**局部变量表大小**与**操作数栈最大深度**都是编译期常量，写在 class 文件的 `Code` 属性里（`javap -v` 可见 `stack=2, locals=2` 之类的信息）。

### 2.4 堆的分代与 HotSpot 内存布局

HotSpot 把堆按对象年龄分为**年轻代**（Young Generation，含 Eden 与两个 Survivor 区）和**老年代**（Old Generation），这一划分是 **分代假说**（第 5 章）的工程落地：

```text
HotSpot 堆（以 G1 为例，JDK 25 默认收集器）：
+------------------------------------------------------------------+
| 堆 = 一组大小相等的 region（1 MB ~ 32 MB，2 的幂）                 |
| 每个 region 动态充当 Eden / Survivor / Old / Humongous 角色       |
|   - Humongous：对象大小 >= region 一半时，占用一个或多个连续 region |
|   - G1 根据停顿目标自适应调整年轻代 region 数量                    |
+------------------------------------------------------------------+
元空间（本地内存，不在堆内）：
+------------------------------------------------------------------+
| Class Metadata（类元数据） | 压缩类指针空间（Compressed Class Space）|
| 默认上限无上限（受本地内存约束），CompressedClassSpaceSize 默认 1 GB |
+------------------------------------------------------------------+
```

不同收集器下的堆布局差异（第 6 章展开）：

| 收集器 | 年轻代 | 老年代 | 区域化 | 默认场景 |
|---|---|---|---|---|
| Serial / Parallel | Eden + 2 Survivor，连续内存 | 连续内存 | 否 | 小内存、单核或批处理 |
| G1 | 逻辑上分代，物理上 region 动态分配 | 同左 | 是（region） | 服务器级机器默认（≥2 处理器且物理内存 ≥1792 MB） |
| ZGC | 分代（JDK 21+ 实验，JDK 23+ 默认），逻辑分代 | 同左 | 是（region/page） | 超大堆、极低停顿要求 |
| Shenandoah | 分代（JDK 25 产品化，JEP 521） | 同左 | 是 | 低停顿，非默认 |

### 2.5 方法区、元空间与常量池

**演进历史**：

- JDK 7 及以前：方法区由**永久代**（PermGen）实现，位于堆内（`-XX:MaxPermSize`），容易因类太多抛 `OutOfMemoryError: PermGen space`。
- JDK 8：永久代被移除（JEP 122），类元数据移到**元空间**（Metaspace），使用本地内存；静态变量与字符串常量池移入堆。
- JDK 16：**Elastic Metaspace**（JEP 387）改进元空间内存分配与归还，减少碎片与浪费。

**元空间的关键点**（GC Tuning Guide 第 10 章 Other Considerations）：

- 类元数据（每个类的方法字节码、字段/方法描述、常量池等）在**本地内存**中分配，不受 `-Xmx` 限制。
- 默认**没有上限**（`MaxMetaspaceSize=18446744073709551615`）；一旦泄漏（如动态生成大量类、频繁定义 `ClassLoader`），会耗尽本机内存，因此生产环境建议显式设置 `-XX:MaxMetaspaceSize`。
- 元空间内存按 **chunk** 分配，chunk 绑定到 `ClassLoader`；类卸载后，对应 ClassLoader 的 chunk 被回收。
- `-XX:MetaspaceSize`（本机默认约 21 MB）是**触发第一次 Metaspace GC 的高水位初始值**，不是初始容量；高水位之后会根据 `-XX:MaxMetaspaceFreeRatio` 与 `-XX:MinMetaspaceFreeRatio` 自适应调整。
- `-XX:CompressedClassSpaceSize` 默认 1 GB，用于存放压缩后的类指针（配合 `-XX:+UseCompressedClassPointers`，默认开启）。
- 排查元空间：`jcmd <pid> VM.metaspace`、`jstat -gc <pid>` 的 `MC/MU` 列、`jcmd <pid> GC.class_histogram`（看类实例）与 `jcmd <pid> VM.classloader_stats`（看类加载器）。

**运行时常量池 vs 字符串常量池**：

| 对比项 | 运行时常量池（Run-Time Constant Pool） | 字符串常量池（String Table / String Pool） |
|---|---|---|
| 位置 | 方法区（元空间）内，每个类/接口一份 | 堆内（JDK 7 起从永久代移入堆） |
| 内容 | class 文件常量池中的字面量与符号引用，解析后为直接引用 | 字符串字面量与 `String.intern()` 的结果 |
| 查看工具 | `javap -v`（class 文件常量池） | `jcmd <pid> VM.stringtable`、`jcmd <pid> GC.class_histogram` 中 `java.lang.String` 数量 |
| 触发 OOM | 类太多导致元空间 OOM | 大量不同字符串 intern 导致堆 OOM |

### 2.6 对象布局与指针压缩

HotSpot 中一个对象的布局（默认开启压缩指针，64 位 JVM）：

```text
+----------------------+---------------------+--------------------+------------------+
|     Mark Word        |  Klass Pointer      |    实例数据        |   对齐填充       |
|   8 字节（64 bit）   |  4 字节（压缩指针） |   字段按声明排列   | 补齐到 8 字节倍数 |
+----------------------+---------------------+--------------------+------------------+
对象头 = Mark Word + Klass Pointer = 12 字节（压缩指针开启时）
       = Mark Word + Klass Pointer = 16 字节（压缩指针关闭时）
```

- **Mark Word**：存放对象的哈希码、GC 分代年龄、锁标志位（无锁/偏向锁/轻量级锁/重量级锁）、以及 GC 标记信息。JDK 15 起偏向锁被废弃（JEP 374），锁状态简化；JDK 25 中 `UseCompactObjectHeaders` 默认关闭，开启后对象头从 96/128 bit 压缩到 **64 bit**（Mark Word 与 Klass 信息合并存储），需要满足“已加载类不超过 400 万个”的限制（JEP 450/519 的约束）。
- **Klass Pointer**：指向方法区中的类元数据（`Klass` 结构）。开启压缩指针时是 32 位偏移（`-XX:+UseCompressedClassPointers`），否则是 64 位。
- **实例数据**：字段按 HotSpot 的字段重排规则排列（`long`/`double` 优先，`int`/`float` 其次，`short`/`char` 再次，`byte`/`boolean` 最后，引用字段按压缩后 4 字节），以便减少填充。
- **对齐填充**：HotSpot 默认对象按 **8 字节对齐**（`-XX:ObjectAlignmentInBytes`，默认 8，可设 8/16/32/64），所以对象总大小总是 8 的倍数。

**指针压缩（Compressed OOPs）**：

- 64 位 JVM 上，若开启 `-XX:+UseCompressedOops`（默认开启，堆小于约 32 GB 时），普通对象引用用 32 位表示：`引用值 = 对象地址 >> 3`（因为 8 字节对齐，低 3 位为 0），寻址范围 `2^32 * 8 = 32 GB`。
- 开启 `-XX:+UseCompressedClassPointers`（默认开启），类元数据指针也压缩为 32 位，寻址范围由 `-XX:CompressedClassSpaceSize`（默认 1 GB）限制。
- 堆超过约 32 GB 时压缩指针自动失效（或无法覆盖整个堆），对象引用变成 8 字节，内存占用反而可能增加；所以“堆越大越好”是误区，32 GB 附近是经典分界线（G1 下通常建议不超过 32 GB 或使用 ZGC）。

**对象大小的估算示例**（64 位、压缩指针开启）：

| 类定义 | 布局 | 大小（约） |
|---|---|---|
| `Object`（`new Object()`） | Mark 8 + Klass 4 + 填充 4 | 16 字节 |
| `Integer`（`new Integer(1)`） | 头 12 + `int value` 4 | 16 字节 |
| `long` 包装类 `Long` | 头 12 + `long value` 8 + 填充 4 | 24 字节 |
| `new int[10]` | 头 16（数组头多 4 字节长度，再对齐）+ 数据 40 | 56 字节 |
| `new byte[10]` | 头 16 + 数据 10 + 填充 6 | 32 字节 |

> 数组对象头包含 Mark Word、Klass Pointer 和**数组长度**（4 字节），所以数组对象头是 16 字节（压缩指针下）。`jcmd <pid> GC.class_histogram` 显示的 `Shallow` 与 `Retained` 大小可以用 `jol`（Java Object Layout，第三方工具）验证；本文不引入第三方依赖，只做估算。

### 2.7 对象分配流程与 TLAB

一个 `new` 在 HotSpot 中的典型路径（简化）：

```text
new 指令
  │
  ├─ 1. 类已加载并初始化？否则先走类加载/初始化（第 3 章）
  │
  ├─ 2. 在 TLAB 中分配（线程私有，默认开启 -XX:+UseTLAB）
  │       └─ TLAB 空间不足 → 尝试分配新 TLAB（Eden 区）或退回共享 Eden 分配
  │
  ├─ 3. 大对象判定：G1 中对象 >= region 一半 → 直接进入 Humongous Region
  │       （Serial/Parallel 中大于 PretenureSizeThreshold 直接进老年代）
  │
  ├─ 4. 初始化对象头（Mark Word、Klass Pointer），执行构造器 <init>
  │
  └─ 5. 逃逸分析（C2 JIT）：若对象未逃逸，可栈上分配/标量替换（第 4 章）
```

- **TLAB**（Thread Local Allocation Buffer）：每个线程在 Eden 区预分配一小块内存，分配对象时只需指针碰撞（bump the pointer），不需要原子操作或加锁；这是 JVM 分配对象“几乎和 C 的 malloc 一样快”的关键。
- 相关参数：`-XX:+UseTLAB`（默认开）、`-XX:TLABSize`（一般不用手动设）、`-XX:TLABWasteTargetPercent`、`-XX:+ResizeTLAB`。
- 本机 `PrintFlagsFinal` 确认：`UseTLAB=true`、`UseCompressedOops=true`、`UseCompressedClassPointers=true`、`UseCompactObjectHeaders=false`。

### 2.8 四类内存溢出全景

| 类型 | 异常文本 | 发生区域 | 典型原因 | 定位手段 | 本文实测 |
|---|---|---|---|---|---|
| 堆 OOM | `java.lang.OutOfMemoryError: Java heap space` | 堆 | 对象强引用未释放、缓存无上限、一次加载超大数组 | `jstat -gc` 看 OU 持续增长；`jcmd GC.heap_dump` + MAT 看 Dominator Tree | `HeapOomDemo`：64 MB 堆，第 30 MB 抛 OOM，hprof 约 39 MB |
| 元空间 OOM | `java.lang.OutOfMemoryError: Metaspace` | 元空间（本地内存） | 动态生成类（CGLIB/反射代理/脚本引擎）、ClassLoader 泄漏 | `jcmd VM.metaspace`、`jstat -gc` 看 MC/MU 增长而堆平稳 | `MetaspaceOomDemo`：`-XX:MaxMetaspaceSize=48m`，第 8028 个类抛 OOM，hprof 约 22 MB |
| 直接内存 OOM | `java.lang.OutOfMemoryError: Cannot reserve 1048576 bytes of direct buffer memory (allocated: 33554432, limit: 33554432)` | 堆外（DirectByteBuffer） | NIO/Netty 使用 `allocateDirect` 未释放、`-XX:MaxDirectMemorySize` 太小 | 异常文本直接指向 direct buffer；`jcmd VM.native_memory`（需开启 NMT） | `DirectMemoryOomDemo`：`-Xmx64m -XX:MaxDirectMemorySize=32m`，第 32 MB 抛 OOM，堆仅用 3–5 MB |
| 线程栈溢出 | `java.lang.StackOverflowError` 或 `OutOfMemoryError: unable to create native thread` | JVM 栈/本地内存 | 无限递归、栈帧过大、线程数过多 | `jstack` 看栈顶重复帧；`ulimit`/`-Xss` 评估 | 未在 `jvm-lab` 中单独设 demo，可用无限递归复现 |

`jvm-lab` 的三份 OOM 实测日志（来自 `docs/W1-analysis-report.md`）：

```text
# HeapOomDemo（-Xms64m -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs/heap.hprof）
allocated=8 MB, heapUsed=19 MB
allocated=16 MB, heapUsed=35 MB
allocated=24 MB, heapUsed=51 MB
[HeapOomDemo] 在第 30 MB 处 OOM: java.lang.OutOfMemoryError: Java heap space

# MetaspaceOomDemo（-XX:MaxMetaspaceSize=48m ...）
loaded 500 classes, metaspaceUsed=... KB
...
[MetaspaceOomDemo] 在第 8028 个类处 OOM: java.lang.OutOfMemoryError: Metaspace

# DirectMemoryOomDemo（-Xmx64m -XX:MaxDirectMemorySize=32m）
direct allocated=8 MB, heapUsed=...
...
[DirectMemoryOomDemo] 在第 32 MB 处 OOM: java.lang.OutOfMemoryError: Cannot reserve 1048576 bytes of direct buffer memory (allocated: 33554432, limit: 33554432)
```

> 三类 OOM 的**分叉口诀**：先看异常文本（`Java heap space` / `Metaspace` / `direct buffer memory`），再看 `jstat -gc` 的堆使用率与元空间使用率；不要只盯着 `top` 里的 RSS。

### 2.9 自检清单

- [ ] 能默画 JVMS 2.5 的六大运行时数据区，并标出哪些线程私有、哪些共享
- [ ] 能说出栈帧的四个组成部分，并解释 `Add.add` 的 4 条字节码分别操作了局部变量表还是操作数栈
- [ ] 知道 JDK 8 起方法区由元空间实现、元空间默认无上限、`MetaspaceSize` 不是初始容量
- [ ] 能区分运行时常量池与字符串常量池的位置与查看工具
- [ ] 能画出 HotSpot 对象头（Mark Word + Klass Pointer）、说出压缩指针的寻址范围约 32 GB
- [ ] 能说出 TLAB 的作用与三个相关参数
- [ ] 能凭异常文本和 `jstat -gc` 区分堆 OOM、元空间 OOM、直接内存 OOM

---

## 第 3 章 Class 文件与类加载

### 3.1 结论要点

- class 文件是 JVM 的“可执行文件”：**魔数 `0xCAFEBABE` + 版本号 + 常量池 + 访问标志 + 类/父类/接口 + 字段表 + 方法表 + 属性表**（JVMS 第 4 章）。
- 版本号是 JVM 兼容性的硬约束：**major version 69 = JDK 25**，高版本编译的 class 不能被低版本 JVM 加载（`UnsupportedClassVersionError`）。
- 常量池是 class 文件的核心：**17 种常量类型**（tag 1~20，其中 2 与 13 未使用），承载类名、字段/方法引用、字符串字面量、动态调用点等；`javap -v` 能把它们全部打出来。
- 类的生命周期：**加载（Loading）→ 验证（Verification）→ 准备（Preparation）→ 解析（Resolution）→ 初始化（Initialization）→ 使用 → 卸载**（JVMS 第 5 章）；解析可以在初始化前惰性进行。
- 类加载器层次：**Bootstrap → Platform → System（Application）→ 自定义 ClassLoader**；JDK 9 起平台类加载器取代扩展类加载器，**双亲委派**依然是默认委派模型。
- 类卸载的条件：该类的 ClassLoader 可被 GC 回收、无存活实例、无对 `Class` 对象的引用；频繁创建 ClassLoader 是元空间泄漏的常见原因。

### 3.2 class 文件结构（JVMS 4.1）

```text
ClassFile {
    u4             magic;               // 0xCAFEBABE
    u2             minor_version;       // 次版本号
    u2             major_version;       // 主版本号（JDK 25 = 69）
    u2             constant_pool_count; // 常量池计数（索引 1..count-1）
    cp_info        constant_pool[constant_pool_count-1];
    u2             access_flags;        // ACC_PUBLIC / ACC_FINAL / ACC_SUPER / ACC_INTERFACE ...
    u2             this_class;          // 指向 CONSTANT_Class
    u2             super_class;         // 指向 CONSTANT_Class（Object 为 0）
    u2             interfaces_count;
    u2             interfaces[interfaces_count];
    u2             fields_count;
    field_info     fields[fields_count];
    u2             methods_count;
    method_info    methods[methods_count];
    u2             attributes_count;
    attribute_info attributes[attributes_count];
}
```

第 1 章实测的 `Add.class`（`javap -v` 头部）对应关系：

| class 文件字段 | 实测值 | 说明 |
|---|---|---|
| `magic` | `0xCAFEBABE`（`javap -v` 不直接显示，十六进制查看文件前 4 字节可见） | 固定的魔数，JVM 据此识别 class 文件 |
| `minor_version` | `0` | 次版本号 |
| `major_version` | `69` | JDK 25；`javac --release 17` 生成 61 |
| `access_flags` | `0x0021` = `ACC_PUBLIC` + `ACC_SUPER` | 普通 public 类的默认标志 |
| `this_class` | `#14 // Add` | 常量池索引 |
| `super_class` | `#2 // java/lang/Object` | 常量池索引 |
| `interfaces/fields/methods/attributes` | `0, 0, 3, 1` | 3 个方法：`<init>`、`add`、`main`；1 个属性：`SourceFile` |

**方法表**：每个 `method_info` 包含访问标志、名称索引、描述符索引和属性表。方法体放在 **`Code` 属性**里，包含 `max_stack`、`max_locals`、字节码数组、异常表、以及 `LineNumberTable`、`LocalVariableTable`、`StackMapTable` 等子属性。`javap -v` 的 `Code:` 部分展示的就是这些内容。

### 3.3 常量池与 `javap -v`

常量池的 17 种类型（JVMS Table 4.4-A）：

| tag | 常量类型 | 用途 | 出现版本 |
|---|---|---|---|
| 1 | `CONSTANT_Utf8_info` | UTF-8 字符串（类名、方法名、描述符、字符串字面量） | 1.0.2 |
| 3 | `CONSTANT_Integer_info` | int 常量 | 1.0.2 |
| 4 | `CONSTANT_Float_info` | float 常量 | 1.0.2 |
| 5 | `CONSTANT_Long_info` | long 常量（占两个常量池索引） | 1.0.2 |
| 6 | `CONSTANT_Double_info` | double 常量（占两个常量池索引） | 1.0.2 |
| 7 | `CONSTANT_Class_info` | 类或接口的符号引用 | 1.0.2 |
| 8 | `CONSTANT_String_info` | 字符串字面量 | 1.0.2 |
| 9 | `CONSTANT_Fieldref_info` | 字段引用 | 1.0.2 |
| 10 | `CONSTANT_Methodref_info` | 类方法引用 | 1.0.2 |
| 11 | `CONSTANT_InterfaceMethodref_info` | 接口方法引用 | 1.0.2 |
| 12 | `CONSTANT_NameAndType_info` | 名称 + 描述符 | 1.0.2 |
| 15 | `CONSTANT_MethodHandle_info` | 方法句柄（`invokedynamic` 用） | 7 |
| 16 | `CONSTANT_MethodType_info` | 方法类型 | 7 |
| 17 | `CONSTANT_Dynamic_info` | 动态计算常量（JEP 309） | 11 |
| 18 | `CONSTANT_InvokeDynamic_info` | 动态调用点（lambda、字符串拼接） | 7 |
| 19 | `CONSTANT_Module_info` | 模块（JPMS） | 9 |
| 20 | `CONSTANT_Package_info` | 包（JPMS） | 9 |

> 注意：tag 2（`CONSTANT_Unicode`）与 13、14 在规范中未使用；Long/Double 占两个索引，所以常量池计数会“跳号”。规范还规定：每个 tag 必须在对应的 class 文件版本或更早版本中首次定义（JVMS Table 4.4-B），这是 class 文件版本校验的一部分。

`javap -v Add.class` 常量池节选（实测）：

```text
Constant pool:
   #1 = Methodref          #2.#3          // java/lang/Object."<init>":()V
   #2 = Class              #4             // java/lang/Object
   #3 = NameAndType        #5:#6          // "<init>":()V
   #4 = Utf8               java/lang/Object
   #5 = Utf8               <init>
   #6 = Utf8               ()V
   #7 = Fieldref           #8.#9          // java/lang/System.out:Ljava/io/PrintStream;
   #8 = Class              #10            // java/lang/System
   #9 = NameAndType        #11:#12        // out:Ljava/io/PrintStream;
  #10 = Utf8               java/lang/System
  #11 = Utf8               out
  #12 = Utf8               Ljava/io/PrintStream;
  #13 = Methodref          #14.#15        // Add.add:(II)I
  #14 = Class              #16            // Add
  #15 = NameAndType        #17:#18        // add:(II)I
  #16 = Utf8               Add
  #17 = Utf8               add
  #18 = Utf8               (II)I
  #19 = Methodref          #20.#21        // java/io/PrintStream.println:(I)V
```

怎么读：

- `#1 Methodref #2.#3`：`#2` 是类 `java/lang/Object`，`#3` 是 NameAndType `"<init>":()V`，合起来就是“`Object` 的无参构造器”。
- `#7 Fieldref #8.#9`：`System.out`，类型 `Ljava/io/PrintStream;`。
- 描述符（JVMS 4.3）：`I` = int、`V` = void、`Ljava/io/PrintStream;` = 对象类型、`[I` = int 数组；方法描述符 `(II)I` 表示两个 int 参数返回 int。
- 字节码里的 `#13`、`#19` 等操作数就是常量池索引，`invokestatic #13` 即调用 `Add.add:(II)I`。

### 3.4 类的生命周期：加载、链接、初始化（JVMS 第 5 章）

```text
加载 Loading
  ├─ 通过类名获取二进制字节流（class 文件、网络、动态生成…）
  ├─ 转为方法区的运行时数据结构（元空间中的 Klass）
  └─ 在堆中生成 java.lang.Class 对象，作为访问入口
        │
链接 Linking
  ├─ 验证 Verification：文件格式、元数据、字节码、符号引用验证（保证不会危害 JVM）
  ├─ 准备 Preparation：为 static 字段分配内存并设零值（final 常量在此赋初值）
  └─ 解析 Resolution：把符号引用替换为直接引用（可在初始化后惰性进行）
        │
初始化 Initialization
  └─ 执行 <clinit>() 方法：static 字段赋值 + static 初始化块，按源码顺序合并
        │
使用 → 卸载（ClassLoader 被回收时）
```

**初始化的触发时机**（JVMS 5.5，有且仅有这些情况会触发初始化）：

1. 执行 `new`、`getstatic`、`putstatic`、`invokestatic` 指令时（访问的类未初始化）；
2. 调用 `java.lang.reflect` 的方法反射调用类时；
3. 初始化一个类的子类时（先初始化父类）；
4. 作为 JVM 启动时的主类（`java Hello` 的 `Hello`）；
5. `MethodHandle` 解析到该类时；
6. JDK 动态语言支持相关（`invokedynamic` 的引导方法解析）。

不会触发初始化的情况：通过子类引用父类的静态字段（只初始化父类）、定义类数组（`new Foo[10]`）、访问 `static final` 编译期常量（常量折叠进调用方常量池）。

**`<clinit>` 的线程安全**：JVM 保证一个类的 `<clinit>` 在多线程下只被执行一次，其他线程阻塞等待；如果 `<clinit>` 抛异常，类会被标记为错误状态，后续访问抛 `NoClassDefFoundError`。这是“静态内部类实现单例”和“静态初始化死锁”的根源。

**一个经典例子**：

```java
public class InitOrder {
    static { System.out.println("InitOrder 静态块"); }
    public static void main(String[] args) {
        System.out.println("main 开始");
        System.out.println(Child.PARENT_VALUE); // 只触发 Parent 初始化
    }
}
class Parent {
    static final int CONST = 1;
    static int PARENT_VALUE = 10;
    static { System.out.println("Parent 静态块"); }
}
class Child extends Parent {
    static { System.out.println("Child 静态块"); }
}
```

输出：`InitOrder 静态块` → `main 开始` → `Parent 静态块` → `10`；`Child` 不会被初始化（访问的是父类静态字段）。

### 3.5 类加载器与双亲委派

| 类加载器 | 实现 | 加载路径 | 说明 |
|---|---|---|---|
| Bootstrap ClassLoader | C++ 实现，JVM 内部 | `java.base` 等核心模块（`<JAVA_HOME>/lib/modules`） | `getClassLoader()` 返回 `null`；加载 `Object`、`String` 等 |
| Platform ClassLoader | `jdk.internal.loader.ClassLoaders$PlatformClassLoader` | 平台类库模块 | JDK 9 起取代扩展类加载器（Extension ClassLoader） |
| System / Application ClassLoader | `jdk.internal.loader.ClassLoaders$AppClassLoader` | `-classpath` / 模块路径 | 默认的 `ClassLoader.getSystemClassLoader()` |
| 自定义 ClassLoader | 继承 `ClassLoader`，重写 `findClass` | 自定义（网络、加密 class、热部署） | `MetaspaceOomDemo` 的 `ByteArrayLoader` 即此类 |

**双亲委派模型（Parents Delegation Model）**：

```text
loadClass(name)：
  1. 已加载？→ 直接返回
  2. 父加载器存在？→ 委派给父加载器 loadClass
  3. 父加载器加载失败（ClassNotFoundException）→ 自己 findClass 加载
```

- 好处：**避免核心类被篡改**（自己写一个 `java.lang.String` 不会被加载，因为 Bootstrap 先加载了核心库的 `String`），保证类在 JVM 中的唯一性（同一个类由不同加载器加载会得到不同的 `Class` 对象）。
- **打破双亲委派的场景**：
  - **SPI**（JDBC、JNDI）：核心库接口由 Bootstrap 加载，实现类在 classpath 上，需要**线程上下文类加载器**（`Thread.currentThread().getContextClassLoader()`）反向委派。
  - **Tomcat 等容器**：每个 Web 应用一个 `WebappClassLoader`，优先自己加载（`WebappClassLoaderBase` 的 `filter`/`delegate` 配置），实现应用隔离与热部署。
  - **OSGi**：网状委派，按模块依赖加载。
  - **JDK 9+ 模块化**：类加载器与模块绑定，`ClassLoader.getPlatformClassLoader()` 取代 `ExtClassLoader`。

**类卸载的三个条件**（三者同时满足）：
1. 该类的所有实例都已被 GC 回收；
2. 加载该类的 `ClassLoader` 已被 GC 回收；
3. 该类对应的 `java.lang.Class` 对象没有任何引用（包括反射、JNI、`ClassLoader` 的缓存）。

这也是 `MetaspaceOomDemo` 不断 `new ByteArrayLoader` 并保留在 `LOADERS` 列表里导致元空间 OOM 的原因：ClassLoader 不可回收 → 类不可卸载 → 元空间 chunk 不释放。

### 3.6 类加载的观测与 CDS/AOT

**观测类加载的命令**：

```powershell
jcmd <pid> VM.classloaders          # 类加载器层次树与加载的类数量（实测支持）
jcmd <pid> VM.classloader_stats     # 各加载器统计（加载/卸载类数量）
jcmd <pid> VM.classes              # 已加载类列表（按类加载器分组）
jcmd <pid> VM.class_hierarchy       # 类继承层次
jstat -class <pid> 1000             # Loaded/Bytes/Unloaded/Bytes/Time
jcmd <pid> GC.class_histogram       # 各类的实例数、浅堆/保留堆（需先 GC）
```

本机 JDK 25 实测 `jcmd <pid> help` 中与类加载相关的命令均存在（`VM.classloaders`、`VM.classloader_stats`、`VM.classes`、`VM.class_hierarchy`、`VM.metaspace`、`VM.cds`）。

**CDS（Class Data Sharing，类数据共享）**：

- JDK 12 起，JDK 默认自带预打包的 CDS 归档（`<JAVA_HOME>/lib/server/classes.jsa`）并**默认启用**（`-Xshare:auto`）；`-Xshare:off` 关闭，`-Xshare:dump` 重新生成。
- 作用：多个 JVM 进程共享已加载类的元数据，减少启动时间与内存占用（尤其适合容器中多个 JVM 实例）。
- CDS 支持 G1、ZGC、Serial、Parallel（GC Tuning Guide 第 4 章）；查看状态：`jcmd <pid> VM.cds`。

**AOT（Ahead-of-Time）在 JDK 25 的形态**：

- JDK 24 的 JEP 483（AOT Class Loading & Linking）与 JDK 25 的 JEP 514（AOT Command-Line Ergonomics）、JEP 515（AOT Method Profiling）把 AOT 带回主线：
  - 训练运行：`java -XX:AOTConfiguration=aot.conf -XX:AOTCacheOutput=aot.cache ...`（具体参数以 `java` 工具规范和 JEP 514 为准）；
  - 生产运行：`-XX:AOTCache=aot.cache`、`-XX:AOTMode=auto|on|off`；
  - `jcmd` 侧有 `AOTConfiguration`、`AOTCacheOutput`、`AOTMode`、`AOT.end_recording` 等命令（本机 `jcmd <pid> help` 实测列出）。
- 与 GraalVM Native Image 的区别：JDK 的 AOT 缓存仍运行在 HotSpot 上，缓存的是**类加载与链接结果**（JDK 28 计划加入 AOT 代码编译 JEP 544），不是生成独立可执行文件。本节命令仅按规范列出，**未在本机实测**。

### 3.7 自检清单

- [ ] 能默写 class 文件的顶层结构（magic → attributes）
- [ ] 知道 JDK 25 的 major version 是 69，知道 `javac --release` 的作用
- [ ] 能看懂 `javap -v` 输出中的 `Methodref`/`Fieldref`/`NameAndType`/`Utf8` 以及方法描述符 `(II)I`
- [ ] 能说出类生命周期的五个阶段及各自做什么，知道初始化触发的 6 种时机
- [ ] 能解释双亲委派的过程与好处，能说出至少两种打破双亲委派的场景
- [ ] 能说出类卸载的三个条件，并能解释 `MetaspaceOomDemo` 为什么元空间耗尽
- [ ] 知道 CDS 默认开启、`-Xshare:off` 关闭，知道 JDK 25 的 AOT 与 GraalVM Native Image 的区别

---

## 第 4 章 字节码与执行引擎

### 4.1 结论要点

- JVM 指令集是**基于栈**的：大多数指令从操作数栈弹出操作数、把结果压回栈，指令编码为 1 字节操作码 + 操作数（JVMS 第 6、7 章）。
- 指令按功能分为：加载/存储、算术、类型转换、对象创建与访问、操作数栈管理、控制转移、方法调用与返回、异常处理、同步、杂项。
- `invokedynamic` 是 JDK 7 引入的动态调用指令，**lambda 表达式、字符串拼接（`+`）、`record` 的 `equals/hashCode/toString`** 都编译为 `invokedynamic` + `BootstrapMethods`。
- HotSpot 执行引擎是**解释器 + 分层编译（Tiered Compilation）**：方法先由解释器执行，热点方法经 C1 编译（带 profiling），更热的方法由 C2 编译（激进优化）；`-XX:+TieredCompilation` 默认开启。
- JIT 的核心优化包括：**内联、逃逸分析、标量替换、循环优化、去虚拟化、常量折叠**；优化基于“假设”，假设不成立时触发**去优化（deoptimization）**回退到解释器。
- AOT（JDK 24/25 的 AOT 缓存与 JDK 28 规划的 AOT 代码编译）与 JIT 不是替代关系：AOT 解决启动与预热，JIT 解决峰值性能。

### 4.2 指令集分类速览（JVMS 2.11 / 6.5）

| 类别 | 代表指令 | 说明 |
|---|---|---|
| 加载与存储 | `iload`、`aload`、`istore`、`iconst_1`、`bipush`、`ldc`、`getstatic`、`putfield` | 在局部变量表、操作数栈、常量池、对象字段之间搬运数据；`iload_0`~`iload_3` 是带下标的短指令 |
| 算术 | `iadd`、`isub`、`imul`、`idiv`、`irem`、`ineg`、`ishl`、`iand`、`ior`、`ixor`、`ladd`、`fadd`、`dadd` | 按类型前缀分：`i` int、`l` long、`f` float、`d` double、`b/c/s` byte/char/short |
| 类型转换 | `i2l`、`i2f`、`i2d`、`l2i`、`d2i`、`i2b`、`i2c`、`i2s` | 窄化可能丢失精度；`int` 到 `byte`/`char`/`short` 需要显式截断 |
| 对象创建与访问 | `new`、`newarray`、`anewarray`、`multianewarray`、`getfield`、`putfield`、`getstatic`、`putstatic`、`checkcast`、`instanceof` | `new` 只分配对象并压入引用，构造器由随后的 `invokespecial <init>` 调用 |
| 操作数栈管理 | `pop`、`pop2`、`dup`、`dup_x1`、`swap` | `dup` 常见于 `new` 后（一个引用调构造器，一个留作返回值）和 `synchronized` |
| 控制转移 | `ifeq`、`ifne`、`if_icmplt`、`goto`、`tableswitch`、`lookupswitch`、`jsr/ret`（已废弃） | 条件分支、循环、`switch` |
| 方法调用与返回 | `invokevirtual`、`invokespecial`、`invokestatic`、`invokeinterface`、`invokedynamic`、`return`、`ireturn`、`areturn` | 见 4.3 |
| 异常处理 | `athrow`、异常表（`Exception table`） | `try/catch/finally` 编译为异常表 + 代码复制 |
| 同步 | `monitorenter`、`monitorexit` | `synchronized` 的实现；`monitorexit` 在正常路径与异常路径各出现一次 |
| 杂项 | `nop`、`wide`、`ifnull`、`ifnonnull`、`arraylength`、`athrow` | `wide` 用于局部变量索引超过 255 时扩展操作数宽度 |

### 4.3 五条 `invoke*` 指令的区别

| 指令 | 调用目标 | 是否虚分派 | 典型场景 |
|---|---|---|---|
| `invokestatic` | 静态方法 | 否，编译期确定 | `Add.add(1, 2)`、工具类方法 |
| `invokespecial` | 实例初始化方法 `<init>`、私有方法、`super` 方法 | 否 | `new` 后的 `<init>`、`super.toString()` |
| `invokevirtual` | 普通实例方法 | 是，按运行时类型分派 | `System.out.println`、`obj.method()` |
| `invokeinterface` | 接口方法 | 是，按运行时类型分派 | `List.add`、`IntBinaryOperator.applyAsInt` |
| `invokedynamic` | 引导方法（Bootstrap Method）解析出的 `CallSite` | 调用点由 `CallSite` 决定 | lambda、字符串拼接、record 方法 |

**`invokedynamic` 与 `BootstrapMethods`**：`invokedynamic` 指令的第二个操作数是常量池中 `CONSTANT_InvokeDynamic` 的索引，里面指向一个**引导方法**；第一次执行时 JVM 调用引导方法，返回一个 `CallSite`（包含 `MethodHandle` 目标），之后每次执行直接调用该目标（可被 JIT 内联）。这就是 lambda 在运行时“无额外类、只有 `invokedynamic`”的原因。

### 4.4 实测字节码案例（`javap -c -p`）

以下输出全部来自本机 JDK 25 对 `BytecodeSamples.java` 的 `javap -c -p` 实测，覆盖最常见的语言特性。

#### 4.4.1 `i++` 与 `++i`

```text
static int postIncrement(int);
  Code:
     0: iload_0        // 先取 i
     1: iinc          0, 1   // 再对局部变量槽 0 加 1
     4: ireturn        // 返回旧值

static int preIncrement(int);
  Code:
     0: iinc          0, 1   // 先加 1
     3: iload_0        // 再取值
     4: ireturn        // 返回新值
```

- `iinc` 直接修改局部变量槽，不经过操作数栈；`i++` 与 `++i` 的区别就是 `iload` 和 `iinc` 的先后顺序。

#### 4.4.2 字符串拼接

```text
static java.lang.String concat(java.lang.String, int);
  Code:
     0: aload_0
     1: iload_1
     2: invokedynamic #7,  0              // InvokeDynamic #0:makeConcatWithConstants:(Ljava/lang/String;I)Ljava/lang/String;
     7: areturn
```

`javap -v` 的 `BootstrapMethods` 中对应项：

```text
BootstrapMethods:
  0: #85 REF_invokeStatic java/lang/invoke/StringConcatFactory.makeConcatWithConstants:(...)
    Method arguments:
      #79 \u0001\u0001
```

- JDK 9 起（JEP 280），`+` 字符串拼接不再编译为 `StringBuilder.append` 链，而是 `invokedynamic makeConcatWithConstants`，由 `StringConcatFactory` 在运行时生成最优的拼接方法。JDK 25 中 `String` 内部使用 Compact Strings（JDK 9，JEP 254），拉丁字符用 `byte[]` + `LATIN1` 编码节省内存。

#### 4.4.3 lambda 表达式

```text
static int lambda(int, int);
  Code:
     0: invokedynamic #11,  0             // InvokeDynamic #1:applyAsInt:()Ljava/util/function/IntBinaryOperator;
     5: astore_2
     6: aload_2
     7: iload_0
     8: iload_1
     9: invokeinterface #15,  3           // InterfaceMethod java/util/function/IntBinaryOperator.applyAsInt:(II)I
    14: ireturn

private static int lambda$lambda$0(int, int);
  Code:
     0: iload_0
     1: iload_1
     2: iadd
     3: ireturn
```

`BootstrapMethods` 对应项：

```text
  1: #91 REF_invokeStatic java/lang/invoke/LambdaMetafactory.metafactory:(...)
    Method arguments:
      #81 (II)I
      #82 REF_invokeStatic BytecodeSamples.lambda$lambda$0:(II)I
      #81 (II)I
```

- lambda 体被编译为一个私有静态方法 `lambda$lambda$0`（无捕获时）；`invokedynamic` 通过 `LambdaMetafactory.metafactory` 生成函数接口实例；接口调用是 `invokeinterface`。JIT 在运行时通常能把 `LambdaMetafactory` 生成的类内联掉，使 lambda 调用接近直接调用。

#### 4.4.4 `synchronized` 代码块

```text
static int sync(java.lang.Object, int);
  Code:
     0: aload_0
     1: dup
     2: astore_2
     3: monitorenter
     4: iload_1
     5: iconst_1
     6: iadd
     7: aload_2
     8: monitorexit
     9: ireturn
    10: astore_3
    11: aload_2
    12: monitorexit
    13: aload_3
    14: athrow
  Exception table:
     from    to  target type
         4     9    10   any
        10    13    10   any
```

- `monitorenter`/`monitorexit` 必须成对；为了保证异常时也能释放锁，编译器生成了**第二个 `monitorexit`**（异常路径），异常表用 `any` 捕获所有异常（即 `finally` 语义），重新抛出 `athrow`。
- `synchronized` 方法则不用 `monitorenter`，而是用方法访问标志 `ACC_SYNCHRONIZED` 隐式加锁。
- 锁的底层实现（对象头 Mark Word、轻量级锁、重量级锁、锁膨胀）见第 8 章。

#### 4.4.5 `try/catch/finally`

```text
static int finallyDemo(int);
  Code:
     0: bipush        10
     2: iload_0
     3: idiv
     4: istore_1
     5: getstatic     #20   // System.out
     8: ldc           #26   // String done
    10: invokevirtual #28   // println
    13: iload_1
    14: ireturn
    15: astore_1
    16: iconst_m1
    17: istore_2
    18: getstatic     #20
    21: ldc           #26
    23: invokevirtual #28
    26: iload_2
    27: ireturn
    28: astore_3
    29: getstatic     #20
    32: ldc           #26
    34: invokevirtual #28
    37: aload_3
    38: athrow
  Exception table:
     from    to  target type
         0     5    15   Class java/lang/ArithmeticException
         0     5    28   any
        15    18    28   any
```

- 正常路径（0~14）：除法的结果存到槽 1，执行 `finally`（`println("done")`），返回槽 1。
- `ArithmeticException` 路径（15~27）：把 `-1` 存到槽 2，执行 `finally`，返回槽 2。
- 其他异常路径（28~38）：执行 `finally`，再用 `athrow` 抛出原异常。
- **`finally` 的代码被复制了三份**（正常、catch、未捕获异常）；如果 `finally` 中有 `return`，会覆盖 try/catch 的返回值（编译期会有警告，但语义如此）。

#### 4.4.6 record 类

`javap -p 'BytecodeSamples$Point.class'`（实测）：

```text
final class BytecodeSamples$Point extends java.lang.Record {
  private final int x;
  private final int y;
  BytecodeSamples$Point(int, int);
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public int x();
  public int y();
}
```

- `record` 编译为 `final` 类、继承 `java.lang.Record`，字段为 `private final`，访问器为普通方法；`equals`/`hashCode`/`toString` 由编译器生成，内部通过 `invokedynamic`（`ObjectMethods.bootstrap`）实现。

### 4.5 执行引擎：解释器与分层编译

```text
            ┌──────────────┐
 字节码 ──▶ │  解释器      │  逐条执行，启动快，执行慢
            └──────┬───────┘
                   │ 方法调用计数 + 回边计数达到阈值
                   ▼
            ┌──────────────┐
            │ C1 编译器    │  编译快，带 profiling（Level 3），优化少
            └──────┬───────┘
                   │ 更热（C1 编译后的方法继续计数）
                   ▼
            ┌──────────────┐
            │ C2 编译器    │  编译慢，激进优化（Level 4），峰值性能高
            └──────────────┘
  去优化（deoptimization）：C2 的假设不成立时，回退到解释器/C1 代码
```

- **热点探测**：HotSpot 用两个计数器——方法调用计数器（`-XX:CompileThreshold`，Tiered 模式下由 `Tier3/Tier4` 阈值控制）和回边计数器（循环迭代，触发 OSR 栈上替换）。`-XX:+PrintCompilation`（或 `-XX:+PrintCompilation` 配合 `-Xlog:jit+compilation=debug`）可观察编译过程。
- **分层级别**（`-XX:TieredStopAtLevel`）：
  - Level 0：解释器；
  - Level 1：C1 无 profiling（简单方法，快速编译）；
  - Level 2：C1 有限 profiling；
  - Level 3：C1 完整 profiling；
  - Level 4：C2 优化编译。
- **JIT 的关键优化**：
  - **方法内联**：把被调用的小方法体直接展开到调用点（最重要，消除调用开销并为其他优化创造条件；`-XX:MaxInlineSize`、`-XX:FreqInlineSize` 控制）。
  - **逃逸分析（Escape Analysis）**：对象没有逃出方法/线程时，可做**标量替换**（拆成局部变量）或栈上分配，避免堆分配与 GC 压力。
  - **去虚拟化（devirtualization）**：基于类层次分析（CHA）或 profiling 把虚调用变成直接调用。
  - **循环优化**：循环展开、循环不变量外提、范围检查消除。
  - **常量折叠与传播**、**空值检查消除**、**锁消除（Lock Elision）**（不逃逸的锁对象可去掉同步）。
- **去优化**：C2 优化基于“类层次未变、分支走向稳定、类型单调”等假设；一旦加载了新子类、`uncommon trap` 触发，JIT 会去优化回退到解释器。`jfr view deoptimization`、`jcmd Compiler.*` 可观察。
- **代码缓存（Code Cache）**：JIT 生成的机器码存放在代码缓存（`ReservedCodeCacheSize` 默认约 240 MB，分段：`SegmentedCodeCache`）。缓存满时 JIT 停止编译（`CodeCache is full. Compiler has been disabled.`），性能会明显下降，需关注 `jcmd Compiler.codecache`。
- **编译相关 `jcmd` 命令**（实测存在）：`Compiler.codecache`、`Compiler.codelist`、`Compiler.memory`、`Compiler.queue`、`Compiler.perfmap`、`Compiler.CodeHeap_Analytics`、`Compiler.directives_print`。

### 4.6 AOT 与 JIT 的关系（JDK 25）

| 维度 | JIT（C1/C2） | JDK 25 AOT 缓存（JEP 483/514/515） | GraalVM Native Image |
|---|---|---|---|
| 产物 | 运行时生成的机器码（代码缓存） | 类加载/链接结果缓存文件（AOT cache） | 独立原生可执行文件 |
| 解决的问题 | 峰值性能 | 启动时间、预热成本 | 启动时间、内存占用（不运行 HotSpot） |
| 运行时 | HotSpot | HotSpot | Substrate VM（非 HotSpot） |
| 成熟度 | 默认开启，生产验证多年 | JDK 24/25 新增，需显式配置（`-XX:AOTConfiguration`/`-XX:AOTCache`） | 第三方发行版特性，Spring Boot 等已支持 |

- 记忆要点：**JIT 是“边跑边优化”，AOT 缓存是“提前把类加载与链接结果算好”**；两者可以同时使用。

### 4.7 自检清单

- [ ] 能说出 JVM 指令集基于栈，能区分 `iload`/`aload`/`istore`/`iconst`/`bipush`/`ldc`
- [ ] 能说出五条 `invoke*` 指令的适用场景，解释 `invokedynamic` 如何支撑 lambda 与字符串拼接
- [ ] 能解释 `i++` 与 `++i` 的字节码差异
- [ ] 能解释 `synchronized` 代码块为什么有两个 `monitorexit`
- [ ] 能解释 `try/catch/finally` 的异常表结构与 `finally` 代码复制
- [ ] 能画出解释器 → C1 → C2 的分层编译路径，说出至少 4 个 JIT 优化
- [ ] 知道代码缓存的作用与 `jcmd Compiler.codecache`，知道 AOT 缓存与 JIT、Native Image 的区别

---

## 第 5 章 垃圾回收基础

### 5.1 结论要点

- GC 要解决三件事：**哪些内存要回收（可达性分析）**、**什么时候回收（分配失败/阈值触发）**、**怎么回收（标记-清除、复制、标记-整理、并发/分代）**。
- HotSpot 用**可达性分析（Tracing）**而非引用计数：从 **GC Roots** 出发，能走到的对象存活，走不到的可回收。
- **分代假说**是几乎所有收集器的基础：绝大多数对象朝生夕灭；熬过越多次 GC 的对象越难死；跨代引用相对较少（用记忆集/卡表处理）。
- 对象的一生：`new` → TLAB/Eden → Young GC → Survivor（年龄+1）→ 年龄达到阈值（`MaxTenuringThreshold`，默认 15）或**动态年龄判定** → 晋升老年代 → 老年代满触发并发标记/Mixed GC/Full GC。
- 引用类型四种：**强、软、弱、虚**，强度递减；软引用在内存不足时回收（由 `-XX:SoftRefLRUPolicyMSPerMB` 控制，默认 1000），弱引用在下次 GC 必回收，虚引用只用于回收通知。
- 判断 GC 是否正常：先问三个问题——**哪一种 GC？停顿多长？GC 后堆降到多少？**

### 5.2 可达性分析与 GC Roots

```text
GC Roots（根集合）
  ├─ JVM 栈帧局部变量表中引用的对象
  ├─ 方法区（元空间）中类静态字段（static）引用的对象
  ├─ 方法区中常量（final static）引用的对象
  ├─ 本地方法栈中 JNI 引用的对象
  ├─ 同步锁（synchronized）持有的对象
  ├─ JVM 内部引用（系统类加载器、基本类型的 Class 对象、常驻异常对象等）
  └─ 正在被 GC 使用的对象（如 TLAB 中的对象）
        │
        ▼
  从 GC Roots 做可达性分析（三色标记：白/灰/黑）
        │
        ├─ 可达 → 存活（黑/灰）
        └─ 不可达 → 可回收（白）
```

为什么不用引用计数：循环引用（A 引用 B，B 引用 A）计数永不为 0，无法回收；引用计数还有并发修改与额外空间开销。Python 用引用计数 + 循环检测，JVM 直接用可达性分析。

**三色标记与并发问题**（理解 CMS/G1/ZGC 并发标记的基础）：

- **白色**：尚未被访问（分析结束后仍为白色 → 可回收）；**灰色**：已访问但它的引用字段还未扫描完；**黑色**：自身与所有引用字段都扫描完。
- 并发标记时应用线程在改引用，若处理不当会出现“黑色对象引用了白色对象，而白色对象被漏标”的情况，导致**对象消失**（错误回收存活对象）。两种解决方案：
  - **增量更新（Incremental Update）**：黑色对象新引用白色对象时，把黑色对象重新变灰（CMS 用）。
  - **原始快照（Snapshot-At-The-Beginning, SATB）**：删除引用时，把即将被删除的引用记录下来，按标记开始时的快照处理（G1、Shenandoah 用）。
  - 工程上用**写屏障（write barrier）**记录这些变化；读屏障（read barrier）是 ZGC 的做法。

### 5.3 分代假说与堆的回收模型

| 假说 | 内容 | 对应的设计 |
|---|---|---|
| 弱分代假说 | 绝大多数对象都是朝生夕灭的 | 年轻代用 Eden + 两个 Survivor 的复制算法，回收快、代价低 |
| 强分代假说 | 熬过越多次 GC 的对象越难死 | 老年代用标记-整理/标记-清除，回收频率低 |
| 跨代引用假说 | 跨代引用相比同代引用只占极少数 | 用**记忆集（Remembered Set）/卡表（Card Table）**记录老年代→年轻代的引用，Young GC 不必扫描整个老年代 |

**跨代引用**：老年代对象引用年轻代对象时，为了在 Young GC 时能把这些年轻代对象当作根，G1 用 **记忆集（Remembered Set）**记录每个 Region 中被哪些 Region 引用；HotSpot 其他收集器用**卡表（Card Table）**（512 字节一张卡）。写屏障负责在引用变化时更新卡表。GC 日志里 G1 的 `GC Remarks`、`Rebuild Remembered Sets`、`Clear CT` 等阶段都与它有关。

**对象晋升路径**（W1 报告 8.1 节）：

```text
new → 逃逸分析（可栈上分配）→ TLAB 内分配 → Eden
   → Eden 满触发 Young GC → 存活对象复制到 Survivor（年龄+1）
   → 年龄达到阈值（默认 15）或动态年龄判定 → 晋升老年代
   → 老年代占用达到阈值（G1 的 IHOP）→ 并发标记 → Mixed GC 回收部分老年代 Region
   → 仍不足 / 晋升失败 / to-space exhausted / 元空间不足 → Full GC
```

三个容易漏的点：

- **大对象**：G1 中对象大小 ≥ Region 一半（`G1HeapRegionSize` 一半）时直接分配为 **Humongous Region**（可占多个连续 Region），可能提前触发并发标记甚至 Full GC；Serial/Parallel 中超过 `-XX:PretenureSizeThreshold` 的对象直接进入老年代。
- **动态年龄判定**：Survivor 区中同龄对象的总大小超过 Survivor 空间一半时，年龄 ≥ 该年龄的对象直接晋升老年代，不必等到 `MaxTenuringThreshold`（默认 15）。
- **TLAB**：每个线程在 Eden 内有一块私有分配缓冲，避免分配时全局竞争；TLAB 用完才走 CAS 慢路径或重新申请 TLAB。

**对象分配与回收相关参数速查**：

| 参数 | 默认值（本机 JDK 25） | 作用 |
|---|---|---|
| `-XX:MaxTenuringThreshold` | `15` | 晋升老年代的最大年龄阈值（G1 下自适应） |
| `-XX:TargetSurvivorRatio` | `50` | Survivor 目标使用率，动态年龄判定的依据 |
| `-XX:PretenureSizeThreshold` | `0`（不生效） | 大于此值的对象直接进入老年代（Serial/Parallel 生效） |
| `-XX:+UseTLAB` | `true` | 开启线程本地分配缓冲 |
| `-XX:TLABSize` | `0`（自动） | TLAB 初始大小 |
| `-XX:MaxGCPauseMillis` | `200` | GC 停顿时间软目标（G1/ZGC 使用） |
| `-XX:GCTimeRatio` | `12` | GC 时间占总时间目标 1/(1+12) ≈ 7.7%（Parallel 等使用） |
| `-XX:MinHeapFreeRatio` / `-XX:MaxHeapFreeRatio` | `40` / `70` | 堆空闲比例下限/上限，控制堆缩容/扩容 |

### 5.4 收集算法

| 算法 | 做法 | 优点 | 缺点 | 使用者 |
|---|---|---|---|---|
| 标记-清除（Mark-Sweep） | 标记存活对象，清除其余 | 实现简单、不移动对象 | 内存碎片；分配需空闲列表 | CMS（已移除，JEP 363） |
| 标记-复制（Mark-Copy） | 存活对象复制到另一块空间 | 无碎片、分配用指针碰撞 | 需要额外空间（复制算法浪费一半） | 年轻代（Eden + Survivor） |
| 标记-整理（Mark-Compact） | 标记后把存活对象向一端移动 | 无碎片、不浪费空间 | 移动对象有开销，需暂停 | 老年代（Serial Old、Parallel Old） |
| 分代收集（Generational） | 按代采用不同算法 | 兼顾吞吐与停顿 | 需要记忆集维护跨代引用 | G1、ZGC、Shenandoah、Parallel、Serial |

> G1 和 ZGC 虽然逻辑上分代，但物理上都是**区域化（region-based）**的：年轻代 GC 用“复制/疏散（evacuation）”，老年代用“并发标记 + 疏散/重定位”，不是传统意义的“老年代整理”。

### 5.5 GC 的停顿类型与触发时机

| 停顿类型 | 说明 | 日志关键字（G1） |
|---|---|---|
| **Minor GC / Young GC** | 只回收年轻代，STW，通常最快 | `Pause Young (Normal)`、`Pause Young (Concurrent Start)` |
| **Major GC** | 回收老年代（通常伴随年轻代） | G1 中一般体现为 `Mixed` |
| **Mixed GC** | G1 回收年轻代 + 部分老年代 Region | `Pause Young (Mixed)` |
| **Full GC** | 整个堆 + 方法区的 STW 回收，最慢，应尽量避免 | `Pause Full (G1 Compaction Pause)`、`Pause Full (System.gc())` |
| **并发阶段** | 与应用线程并行执行，不 STW（但占 CPU） | `Concurrent Mark Cycle`、`Concurrent Cleanup`、ZGC 的并发标记/重定位 |

**GC 什么时候触发**（W1 报告 8.2 节）：

| 触发条件 | 结果 |
|---|---|
| Eden 用完 | Young GC（G1 是 Evacuation Pause，STW） |
| 老年代占用超过 IHOP（G1 自适应，默认约 45%） | 启动并发标记周期，随后 Mixed GC |
| 晋升失败 / to-space exhausted / Humongous 分配失败 | Full GC（尽量别发生） |
| Metaspace 达到 `MaxMetaspaceSize` | 先尝试 GC 卸载类，仍不足则 `OutOfMemoryError: Metaspace` |
| 显式 `System.gc()` | 默认 Full GC（可用 `-XX:+ExplicitGCInvokesConcurrent` 让 G1 并发处理） |
| G1 周期性 GC（`-XX:G1PeriodicGCInterval`，默认 0 不开启） | 空闲时归还堆内存 |

**读懂 GC 日志的三个问题**：

1. **是哪一种 GC？** `Pause Young` / `Pause Young (Mixed)` / `Pause Full` / 并发周期。
2. **停顿多长？** `[Times: user=... sys=... real=...]` 中的 `real` 是墙钟停顿时间；G1 还会打印 `Pause Young (Normal) (G1 Evacuation Pause) 12M->3M(64M) 1.234ms`。
3. **GC 后堆降到哪里？** `12M->3M(64M)` 表示 GC 前 12 MB、GC 后 3 MB、总容量 64 MB；如果每次 Full GC 后老年代仍很高，疑似泄漏；如果回收后很低但很快又满，是分配速率高或晋升过快，不是泄漏。

**开启 GC 日志**（JDK 9+ 统一日志框架 `-Xlog`）：

```powershell
# 打印 GC 日志到文件，带时间戳与级别
java -Xms256m -Xmx256m -XX:+UseG1GC -Xlog:gc*:file=logs/g1.log:time,uptime,level,tags -cp out GcComparisonDemo 8

# 只看 GC 停顿
java -Xms256m -Xmx256m -XX:+UseG1GC -Xlog:gc:file=logs/gc-simple.log -cp out GcComparisonDemo 8

# 查看可用 tag 与帮助
java -Xlog:help
```

> 老写法 `-XX:+PrintGCDetails -Xloggc:gc.log` 在 JDK 9 起已被 `-Xlog` 取代（旧参数仍被接受并映射），新代码一律用 `-Xlog`。

### 5.6 引用类型

| 引用类型 | 类 | 回收时机 | 典型用途 |
|---|---|---|---|
| 强引用 | `Object o = new Object()` | 只要可达就不回收 | 普通对象引用 |
| 软引用 | `java.lang.ref.SoftReference` | 内存不足时回收（GC 后仍不足才回收） | 内存敏感的缓存（图片缓存） |
| 弱引用 | `java.lang.ref.WeakReference` | 下一次 GC 必回收 | `ThreadLocalMap` 的 key、`WeakHashMap`、规范化映射 |
| 虚引用 | `java.lang.ref.PhantomReference` | 对象被回收时收到通知（必须配合 `ReferenceQueue`） | 堆外内存清理（`DirectByteBuffer` 的 Cleaner）、资源回收跟踪 |

- **软引用**的回收时机由 `-XX:SoftRefLRUPolicyMSPerMB`（本机默认 1000，单位毫秒）控制：每 MB 空闲堆保留软引用对象约 1 秒（基于最近使用时间 LRU 策略）。
- **弱引用**在 GC 时直接清除引用对象；`WeakHashMap` 的 key 被回收后条目自动失效，但 value 若是强引用仍可能造成内存滞留（需要用 `ReferenceQueue` 清理）。
- **`ThreadLocal` 内存泄漏**：`ThreadLocalMap` 的 Entry 的 key 是 `ThreadLocal` 的弱引用，value 是强引用；线程池中线程长期存活时，key 被回收后 value 无法被访问却仍被 Entry 强引用，形成泄漏。正确做法是 `try { ... } finally { threadLocal.remove(); }`。
- **`finalize()`**：JDK 18 起被弃用（JEP 421），不要依赖它做资源释放；用 `try-with-resources`、`Cleaner`（`java.lang.ref.Cleaner`）替代。

### 5.7 一个可视化例子：对象从 Eden 到老年代

```java
import java.util.ArrayList;
import java.util.List;

public class PromotionDemo {
    public static void main(String[] args) {
        List<byte[]> longLived = new ArrayList<>();
        for (int round = 0; round < 20; round++) {
            // 每轮 8 MB 短命对象，迅速填满 Eden 触发 Young GC
            for (int i = 0; i < 8 * 1024; i++) {
                byte[] garbage = new byte[1024];
            }
            // 每 4 轮保留一个 512 KB 对象，让它熬过多次 Young GC 并晋升
            if (round % 4 == 0) {
                longLived.add(new byte[512 * 1024]);
            }
        }
        System.out.println("longLived=" + longLived.size());
    }
}
```

运行并观察（`-Xlog:gc` 观察每次 Young GC 后的堆变化，`jcmd <pid> GC.heap_info` 观察 region 分布；本节示例为教学代码，**未在本机单独运行**，可按第 1 章方法自行实测）：

```powershell
javac -d out PromotionDemo.java
java -Xms64m -Xmx64m -XX:+UseG1GC -Xlog:gc -cp out PromotionDemo
```

预期现象：多行 `Pause Young (Normal) (G1 Evacuation Pause)`，每行形如 `64M->8M(64M)`；`longLived` 的对象在几轮后进入老年代，触发并发标记后出现 `Pause Young (Mixed)`。

### 5.8 自检清单

- [ ] 能说出可达性分析与引用计数的区别，能列出至少 5 种 GC Roots
- [ ] 能解释三色标记与“对象消失”问题，以及增量更新与 SATB 的区别
- [ ] 能说出三条分代假说，以及记忆集/卡表解决什么问题
- [ ] 能画出对象从 `new` 到 Full GC 的完整路径，并说出大对象、动态年龄判定、TLAB 三个细节
- [ ] 能区分 Young GC、Mixed GC、Full GC 与并发阶段，知道各自触发条件
- [ ] 能用“哪一种 GC？停顿多长？GC 后堆降到多少？”三问法读一行 GC 日志
- [ ] 能说出四种引用类型的回收时机与典型用途，能解释 `ThreadLocal` 泄漏的原因

---

## 第 6 章 HotSpot 收集器与调优

### 6.1 结论要点

- HotSpot 提供四种**分代收集器**与一种非分代历史收集器（CMS 已在 JDK 14 移除，JEP 363）：**Serial、Parallel、G1、ZGC**，以及低停顿的 **Shenandoah**（JDK 25 产品化为分代，JEP 521）。
- **默认选择规则**（GC Tuning Guide 第 2 章 Ergonomics）：服务器级机器（**≥2 个处理器且物理内存 ≥1792 MB**）默认 **G1**，否则默认 **Serial**；JDK 27 起 JEP 523 让 G1 成为所有环境的默认。
- **G1**（Garbage-First）是 JDK 25 服务器默认：面向多处理器、大内存（可达数十 GB），在少量配置下以高概率满足停顿时间目标（`-XX:MaxGCPauseMillis`，默认 200 ms）并保持较高吞吐。
- **ZGC** 是并发、分代、基于区域（region）的低停顿收集器：JDK 21 引入分代（JEP 439），JDK 23 成为默认 ZGC（JEP 474），JDK 24 移除单代 ZGC（JEP 490）；JDK 25 用 `-XX:+UseZGC` 启用即为分代 ZGC。
- **调优不是先调参数，而是先定目标**：先确认延迟目标（停顿）、吞吐目标（GC 时间占比）、内存占用三者中哪个优先，再选收集器、设堆大小、设停顿目标；调参后用同一负载压测对比。
- **实测结论**（`jvm-lab` 8 秒、256 MB 堆、同一负载）：G1 总停顿 732.99 ms、最大 3.90 ms、完成约 46 GB 分配；分代 ZGC 总停顿 32.33 ms、最大 0.06 ms、完成约 40 GB 分配——**ZGC 用一部分吞吐与 CPU 换极低停顿**。

### 6.2 收集器全景与取舍

| 收集器 | 启用参数 | 分代 | 并发 | 停顿特点 | 适用场景 | JDK 25 状态 |
|---|---|---|---|---|---|---|
| Serial | `-XX:+UseSerialGC` | 是 | 否（全程 STW） | 单线程，停顿较长 | 小内存（< 100 MB）、单核、容器小堆、客户端应用 | 可用；非服务器默认 |
| Parallel | `-XX:+UseParallelGC` | 是 | 否（多线程并行 STW） | 吞吐优先，停顿较长 | 批处理、离线计算、吞吐优先且可接受停顿 | 可用（JDK 8 默认） |
| G1 | `-XX:+UseG1GC` | 逻辑分代（Region） | 是（并发标记） | 可设停顿目标，通常几十 ms | 常规 Web 服务、大堆、低延迟与吞吐兼顾 | **服务器默认** |
| ZGC | `-XX:+UseZGC` | 是（JDK 23+ 分代） | 是（并发标记/重定位/转移） | 极低（< 1 ms 级别），与堆大小无关 | 超大堆（几十 GB~TB）、P99 延迟敏感、CPU 有余量 | 可用，非默认 |
| Shenandoah | `-XX:+UseShenandoahGC` | 是（JDK 25 分代产品化） | 是（并发疏散） | 低停顿 | 低延迟场景 | 可用（非 Oracle JDK 构建或 OpenJDK 构建支持） |
| CMS | `-XX:+UseConcMarkSweepGC` | 是 | 是 | 低停顿但碎片化 | 已移除 | **JDK 14 移除**（JEP 363），JDK 15 起参数报错 |

> 本机实测 `PrintFlagsFinal`：`UseG1GC=true`、`UseZGC=false`；`-XX:+UseZGC` 与 `-XX:+UseG1GC` 不能同时指定，否则启动报 `Conflicting collector combinations in option list`。

### 6.3 G1：Garbage-First

#### 6.3.1 核心概念

- **Region**：G1 把堆划分为大小相等的 Region（`-XX:G1HeapRegionSize`，1 MB~32 MB，2 的幂，默认约 2048 个 Region 自适应；本机 64 MB 堆下实测 `G1HeapRegionSize=1048576` 即 1 MB）。每个 Region 动态充当 Eden、Survivor、Old 或 **Humongous** 角色。
- **Humongous Region**：对象大小 ≥ Region 一半时，分配为一个或多个连续 Region；这是大数组/大字符串可能引发提前 GC 的原因。
- **停顿目标**：`-XX:MaxGCPauseMillis`（默认 200 ms）是**软目标**，G1 据此计算每次 Young GC 收集多少个 Region、每次 Mixed GC 选择哪些老年代 Region（优先回收垃圾最多的 Region，“Garbage-First”由此得名）。
- **并发标记周期**：当老年代占用达到 **IHOP**（Initiating Heap Occupancy Percent）时启动并发标记（不 STW，与应用线程并发），之后进入 **Mixed GC** 阶段，回收年轻代 + 部分老年代 Region。
- **IHOP 自适应**：`-XX:+G1UseAdaptiveIHOP`（本机默认 `true`）让 G1 根据历史标记周期自适应调整 IHOP 阈值，通常不必手动设置 `-XX:InitiatingHeapOccupancyPercent`。
- **记忆集（Remembered Set）**：每个 Region 记录“谁引用了我”，Young GC 时只扫描有跨 Region 引用的对象，避免扫描整个老年代；记忆集由写屏障维护，G1 用 `-XX:G1RSetUpdatingPauseTimePercent`、`-XX:G1HeapWastePercent` 等参数控制其开销与回收阈值。

#### 6.3.2 G1 的 GC 周期

```text
            ┌──────────────────────── 并发标记周期 ─────────────────────────┐
Young GC ──▶│ 初始标记(STW) → 并发标记 → 最终标记(STW) → 清理(STW/并发)     │──▶ Mixed GC（若干次）──▶ 回到 Young GC
（Eden满）   └──────────────────────────────────────────────────────────────┘
    ▲                              ▲
    │                              └─ 老年代占用达到 IHOP 触发
    └─ 每次 Young GC 只回收年轻代 Region（STW）
```

- **Young-Only 阶段**：只发生 Young GC，Eden 满触发，存活对象复制到 Survivor 或晋升老年代。
- **Space-Reclamation 阶段**：并发标记完成后进入 Mixed GC，每次回收年轻代 + 部分老年代 Region，直到老年代垃圾比例低于 `G1HeapWastePercent`（默认 5%）后回到 Young-Only。
- **停顿类型与日志关键字**：`Pause Young (Normal) (G1 Evacuation Pause)`、`Pause Young (Concurrent Start)`、`Pause Remark`、`Pause Cleanup`、`Pause Young (Mixed) (G1 Evacuation Pause)`、`Pause Full (G1 Compaction Pause)`。
- **Evacuation Failure（晋升失败）**：GC 时目标 Region 不足导致疏散失败，G1 会退化为 Full GC 或就地压缩；日志出现 `Evacuation Failure`、`to-space exhausted` 时应增大堆或降低 `MaxGCPauseMillis` 的激进程度（或增大 `G1ReservePercent`，默认 10）。

#### 6.3.3 G1 常用参数

| 参数 | 默认值 | 作用 | 调优建议 |
|---|---|---|---|
| `-XX:MaxGCPauseMillis` | `200` | 停顿时间软目标 | 先设业务可接受值（如 100~200 ms），观察实际停顿；设得过小会导致 Young GC 频繁、晋升失败 |
| `-XX:G1HeapRegionSize` | 自动（约 2048 个 Region） | Region 大小 | 一般不动；大堆可适当增大以减少 Humongous |
| `-XX:InitiatingHeapOccupancyPercent` | 自适应（`G1UseAdaptiveIHOP=true`） | 触发并发标记的老年代占用阈值 | 默认不手动设；若并发标记启动太晚导致 Full GC，可适当调低（如 35~40） |
| `-XX:G1ReservePercent` | `10` | 保留给晋升的堆比例 | 出现 Evacuation Failure 时增大到 15~20 |
| `-XX:G1HeapWastePercent` | `5` | Mixed GC 停止的垃圾占比阈值 | 一般不动 |
| `-XX:G1MixedGCLiveThresholdPercent` | `85` | 老年代 Region 存活率高于此值不参与 Mixed GC | 一般不动 |
| `-XX:G1NewSizePercent` / `-XX:G1MaxNewSizePercent` | `5` / `60` | 年轻代占堆比例下限/上限 | 一般不动 |
| `-XX:G1PeriodicGCInterval` | `0`（关闭） | 空闲时周期性 GC 归还内存 | 容器/弹性伸缩场景可设（如 300000 ms） |
| `-XX:+G1UseAdaptiveIHOP` | `true` | 自适应 IHOP | 保持默认 |
| `-XX:ParallelGCThreads` | 按 CPU 数计算（本机 13） | 并行 GC 线程数 | 容器内注意 CPU 限制（见 6.6） |
| `-XX:ConcGCThreads` | 约为并行线程的 1/4（本机 3） | 并发标记线程数 | 一般不动 |

> 参数默认值来自本机 JDK 25 `PrintFlagsFinal` 实测；不同 JDK 版本默认值可能变化，以 `java -XX:+PrintFlagsFinal -version` 为准。

### 6.4 ZGC：分代、并发、低停顿

#### 6.4.1 原理要点

- **染色指针（Colored Pointers）**：ZGC 把标记/重定位等元数据编码在对象引用的指针位中（需要 64 位指针，所以 ZGC 不支持压缩指针，堆内存占用相对高一些）；配合**读屏障**在访问对象时修正指针，实现并发标记与并发重定位。
- **区域（Region/Page）**：ZGC 的堆也是区域化，分小、中、大页（Small/Medium/Large），支持动态大小；对象按大小分页分配，没有传统“大对象直接 OOM”的问题。
- **并发阶段**：并发标记、并发预备重定位、并发重定位、并发重映射等；STW 阶段只有极短的根扫描/初始标记/最终标记（`Pause Mark Start`、`Pause Mark End`、`Pause Relocate Start` 等），所以停顿与堆大小、存活对象数量基本无关。
- **分代 ZGC**：JDK 21 引入（JEP 439，实验性），JDK 23 默认（JEP 474），JDK 24 移除单代（JEP 490）；分代 ZGC 把堆分为年轻代与老年代，年轻代回收更频繁、停顿更短，GC 日志带 `Y:` / `O:` 前缀。JDK 25 的 ZGC 就是分代 ZGC。
- **代价**：并发线程占用 CPU（本机实测 ZGC 完成分配轮数比 G1 少约 13%，见 6.6 节）；堆内存占用通常高于 G1（染色指针 + 区域对齐）；吞吐可能略低于 G1。

#### 6.4.2 ZGC 启用与常用参数

```powershell
# 启用分代 ZGC（JDK 25）
java -Xms256m -Xmx256m -XX:+UseZGC -Xlog:gc -cp out GcComparisonDemo 8

# 查看 ZGC 可用参数（-XX:+PrintFlagsFinal 过滤 Z）
java -XX:+PrintFlagsFinal -version | Select-String -Pattern 'ZGC|ZGenerational|UseZGC'
```

| 参数 | 说明 |
|---|---|
| `-XX:+UseZGC` | 启用 ZGC（JDK 25 为分代 ZGC） |
| `-XX:ZCollectionInterval` | 强制 GC 的最小间隔（秒），默认 0 不强制 |
| `-XX:ZUncommitDelay` | 堆内存归还给操作系统的延迟（秒，默认 300） |
| `-XX:SoftMaxHeapSize` | 软上限，ZGC 尽量在此之下工作 |
| `-XX:+ZProactive` | 主动 GC（空闲时提前回收），默认开启（以 JDK 25 `java` 工具规范和 `PrintFlagsFinal` 为准） |

> ZGC 参数在不同 JDK 版本有调整（如单代时代的 `ZGenerational` 选项在 JDK 24 移除单代后不再需要）；以 `java -XX:+PrintFlagsFinal -version | Select-String ZGC` 的实际输出为准。JDK 28 计划进一步引入 ZGC 启动与自适应堆（JEP 545/546）。

### 6.5 其他收集器速览

- **Serial**：单线程，年轻代复制、老年代标记-整理；`-XX:+UseSerialGC`。停顿最长但内存占用最小、实现最简单，适合小堆与客户端；`-XX:MaxGCPauseMillis` 不适用。
- **Parallel**：多线程并行执行年轻代/老年代回收，吞吐最高（GC 总时间占比低），但停顿时间不可控（一次 Full GC 可能数秒）；`-XX:+UseParallelGC`、`-XX:ParallelGCThreads`、`-XX:GCTimeRatio`（GC 时间目标占比 1/(1+n)，GC Tuning Guide 第 6 章；注意该参数默认值随收集器不同而不同：本机 JDK 25 在 G1 下实测 `GCTimeRatio=12`，在 ZGC 下实测 `GCTimeRatio=99`，以实际收集器下的 `PrintFlagsFinal` 为准）。适合批处理、离线计算。
- **Shenandoah**：与 ZGC 同属低停顿并发收集器，用 Brooks 转发指针/读屏障实现并发疏散；JDK 25 分代 Shenandoah 产品化（JEP 521），计划 JDK 28 默认分代（JEP 535）。非 Oracle JDK 构建支持更完整。
- **Epsilon**：无操作 GC（No-Op，JEP 318），只分配不回收，用于性能测试、短生命周期任务；`-XX:+UseEpsilonGC`。不可用于生产常驻服务。

### 6.6 实测：G1 vs 分代 ZGC（同负载 8 秒）

测试条件：`GcComparisonDemo 8`，`-Xms256m -Xmx256m`，每轮分配 4 MB 短命对象，周期性保留少量长命对象；数据来自 `jvm-lab/docs/W1-analysis-report.md` 第 7 节（脚本 `scripts/gc-compare.ps1`）：

| 收集器 | GC 周期数 | 停顿次数 | 总停顿(ms) | 最大停顿(ms) | Full GC | 完成轮数 | 约分配量 |
|---|---|---|---|---|---|---|---|
| G1 | 336 | 337 | 732.99 | 3.90 | 0 | 11 562 | 约 46 GB |
| ZGC（分代） | 481 | 1553 | 32.33 | 0.06 | 0 | 10 082 | 约 40 GB |

怎么读这组数据：

- **G1**：约 336 次 Young GC，单次 1~4 ms，8 秒累计停顿约 733 ms，占墙钟时间约 9%——这是人为放大分配压力的极端值，不代表业务。
- **ZGC**：周期更多、每次停顿更碎，但总停顿只有 32 ms、最大 0.06 ms，延迟优势明显。
- **代价**：同一时间内 G1 完成 11 562 轮（约 46 GB）分配，ZGC 完成 10 082 轮（约 40 GB）；ZGC 的并发标记/移动线程在抢 CPU。即 **ZGC 换低延迟，牺牲一部分吞吐与 CPU**。
- 本机 JDK 25 默认分代 ZGC，日志带 `Y:` / `O:` 前缀；不要拿 JDK 17 的单代 ZGC 数据直接对比。

**选型口径**（W1 报告）：

| 场景 | 建议 |
|---|---|
| 常规 Web 服务，堆 ≤ 8 GB，停顿几十 ms 可接受 | G1（默认，调 `MaxGCPauseMillis`） |
| 堆很大（几十 GB）、P99 敏感、CPU 有余量 | ZGC |
| 吞吐优先、可接受较长停顿 | Parallel GC |
| 容器内小堆、启动快 | Serial GC（单核或小内存场景） |

### 6.7 调优方法论

**第一步：明确目标与基线**。先用默认参数跑真实负载，采集：GC 日志（`-Xlog:gc*`）、JFR（`gc-pauses`、`gc-configuration`、`gc-cpu-time`）、`jstat -gcutil`；记录平均/最大停顿、GC 时间占比、Full GC 次数、堆使用峰值。

**第二步：判断问题类型**。

| 症状 | 常见原因 | 处理方向 |
|---|---|---|
| Young GC 非常频繁但每次回收后占用很低 | 年轻代偏小或分配速率过高 | 增大堆/年轻代；减少短命对象分配；检查是否大对象过多 |
| Full GC 频繁且每次回收后老年代仍很高 | 内存泄漏（强引用未释放）或堆太小 | 抓 hprof 用 MAT 分析支配树；确认真实内存需求后再调堆 |
| Full GC 频繁但回收后老年代很低 | 分配速率过高、晋升过快、Humongous 过多、IHOP 太晚 | 增大堆/年轻代；检查大数组；适当调低 IHOP 或增大 `G1ReservePercent` |
| 停顿偶尔很长（> 1 s） | Full GC、Humongous 分配、大对象疏散、元空间 GC | 看 GC 日志定位具体阶段；减少大对象；调 `MaxGCPauseMillis` 或换 ZGC |
| 吞吐下降但 GC 停顿不长 | 并发线程抢 CPU、容器 CPU 限额、GC 线程过多 | 限制 `ParallelGCThreads`/`ConcGCThreads`；容器内用 `-XX:ActiveProcessorCount` 或 `MaxRAMPercentage` |
| 堆外内存持续增长 | 直接内存、Metaspace、线程栈、JNI、代码缓存 | NMT（`-XX:NativeMemoryTracking=summary` + `jcmd VM.native_memory`） |

**第三步：有节制地调参**。每次只改 1~2 个参数，保持负载一致，对比至少 3 个指标（停顿、吞吐、CPU/内存占用）。

**第四步：常见容器化参数**（GC Tuning Guide 第 10 章、`java` 工具规范）：

```powershell
# 容器内让 JVM 按容器限制计算堆与 CPU（JDK 10+ 默认开启 UseContainerSupport）
java -XX:MaxRAMPercentage=70.0 -XX:InitialRAMPercentage=70.0 -XX:MaxMetaspaceSize=256m -XX:MaxDirectMemorySize=256m -jar app.jar

# 显式覆盖 JVM 用于计算 GC/ForkJoinPool 线程数的 CPU 数（即使 UseContainerSupport 关闭也生效）
java -XX:ActiveProcessorCount=4 -jar app.jar

# 常见组合：固定堆、固定元空间与直接内存上限、OOM 自动 dump、GC 日志
java -Xms4g -Xmx4g -XX:MaxMetaspaceSize=512m -XX:MaxDirectMemorySize=512m \
     -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/var/log/app/heap.hprof \
     -Xlog:gc*:file=/var/log/app/gc.log:time,uptime,level,tags:filecount=5,filesize=50m \
     -jar app.jar
```

- `-Xms` 与 `-Xmx` 生产建议设为相同值，避免运行期堆扩缩带来的停顿与抖动；`-XX:+AlwaysPreTouch` 可在启动时预触碰堆内存页（启动变慢，但避免运行时缺页停顿）。
- `-XX:SoftRefLRUPolicyMSPerMB` 默认 1000；对软引用缓存敏感的应用可调小（更快回收）或调大（保留更久）。
- 堆大小与压缩指针：`-Xmx` 超过约 32 GB 时压缩指针失效（对象引用变 8 字节），可能反而更耗内存；若确需大堆，考虑 ZGC（不使用压缩指针但停顿极低）或评估对象布局影响。

### 6.8 自检清单

- [ ] 能说出 Serial、Parallel、G1、ZGC、Shenandoah 各自的适用场景与关键参数
- [ ] 能说出服务器级机器的判定条件（≥2 处理器且物理内存 ≥1792 MB）与 JDK 25 的默认收集器
- [ ] 能画出 G1 的 Region 布局与 Young GC → 并发标记 → Mixed GC 的周期
- [ ] 能解释 IHOP、Evacuation Failure、Humongous Region 的含义与应对方式
- [ ] 能说出 ZGC 的染色指针、读屏障与分代 ZGC 的演进（JEP 439/474/490）
- [ ] 能引用本机实测数据说明 G1 与 ZGC 的停顿/吞吐/CPU 取舍
- [ ] 能按“定目标 → 采基线 → 判断问题类型 → 小步调参 → 压测对比”的方法调优，并写出容器化推荐参数

---

## 第 7 章 性能监控与故障诊断

### 7.1 结论要点

- **优先用 JDK 自带工具**：`jcmd` 是命令总入口（推荐优先于 `jmap`/`jinfo`/`jstack`），`jstat` 看趋势，`jstack` 看线程栈，`jfr` 做低开销录制，`jhsdb` 做进程外/核心转储分析；第三方工具（Arthas、async-profiler、MAT、VisualVM）是补充而非必需。
- **三类 OOM 先分叉**：异常文本 + `jstat -gc` 堆/元空间使用率；堆 OOM 抓 hprof 看支配树，元空间 OOM 看 `VM.metaspace` 与类加载器，直接内存 OOM 看 `VM.native_memory` 与异常文本。
- **死锁与 CPU 飙高**用 `jstack -l` / `jcmd Thread.print` 就能定位；CPU 飙高还要区分死循环、频繁 GC、锁自旋、正则回溯。
- **JFR（JDK Flight Recorder）** 是生产可用的低开销诊断框架：`-XX:StartFlightRecording=...` 启动录制，`jcmd JFR.start/JFR.dump` 运行时控制，`jfr summary/view/print` 离线分析；JDK 25 新增 CPU-Time Profiling（JEP 509）、Cooperative Sampling（JEP 518）、Method Timing & Tracing（JEP 520）。
- **崩溃先看 `hs_err_pid<pid>.log`**：HotSpot 致命错误时自动生成，包含版本、命令行、线程栈、寄存器、内存映射、GC 信息。
- **容器内**注意 `UseContainerSupport`（默认开启）、`MaxRAMPercentage`、`ActiveProcessorCount`、`MaxDirectMemorySize`、`MaxMetaspaceSize` 的显式设置；NMT 是排查堆外内存的首选。

### 7.2 JDK 工具矩阵

| 工具 | 解决什么问题 | 常用命令（本机 JDK 25 实测/规范列出） | 是否本机实测 |
|---|---|---|---|
| `jps` | 找 Java 进程 pid | `jps -l`、`jps -v` | 是 |
| `jcmd` | 诊断命令总入口 | `jcmd <pid> help`、`jcmd <pid> VM.info`、`GC.heap_info`、`GC.class_histogram`、`GC.heap_dump`、`Thread.print`、`VM.flags`、`VM.metaspace`、`VM.classloaders`、`Compiler.codecache` | 是 |
| `jstat` | GC/类加载/JIT 统计趋势 | `jstat -gcutil <pid> 1000`、`jstat -gc <pid> 1000`、`jstat -class <pid> 1000`、`jstat -compiler <pid>` | 是 |
| `jstack` | 线程栈与锁 | `jstack -l <pid>` | 是 |
| `jmap` | 堆直方图、堆转储 | `jmap -histo <pid>`、`jmap -dump:live,format=b,file=heap.hprof <pid>` | 是（`jvm-lab` 日志使用） |
| `jinfo` | 查看/动态修改参数 | `jinfo -flags <pid>`、`jinfo -flag UseG1GC <pid>` | 工具存在，未单独演示 |
| `jfr` | 解析/查看 JFR 文件 | `jfr summary rec.jfr`、`jfr view gc-pauses rec.jfr`、`jfr print --events ... rec.jfr` | 是 |
| `javap` | 反汇编 class | `javap -c -p -v Foo.class` | 是 |
| `jhsdb` | 附加进程或 core dump | `jhsdb jmap --heap --pid <pid>`、`jhsdb jstack --pid <pid>` | 工具存在，未演示 |
| `jconsole` | GUI 监控（JMX） | `jconsole <pid>` | **本机 JBR 无此工具**，未实测 |
| `jshell` / `jlink` / `jdeps` / `jpackage` | 交互式 REPL / 自定义运行时 / 依赖分析 / 打包 | 见工具规范 | **本机 JBR 无这些工具**，未实测 |

> `jcmd <pid> help` 列出的命令在不同 JDK 版本/发行版间有差异（本机 JBR 25 实测支持 `VM.version`、`VM.info`、`VM.flags`、`VM.command_line`、`VM.system_properties`、`VM.uptime`、`VM.dynlibs`、`VM.events`、`VM.log`、`VM.metaspace`、`VM.native_memory`、`VM.set_flag`、`VM.stringtable`、`VM.symboltable`、`VM.systemdictionary`、`VM.class_hierarchy`、`VM.classes`、`VM.classloaders`、`VM.classloader_stats`、`VM.cds`、`GC.heap_info`、`GC.heap_dump`、`GC.class_histogram`、`GC.run`、`GC.finalizer_info`、`GC.run_finalization`、`System.gc`、`System.runFinalization`、`System.map`、`System.dump_map`、`System.native_heap_info`、`System.trim_native_heap`、`Thread.print`、`Thread.dump_to_file`、`Thread.vthread_scheduler`、`Thread.vthread_pollers`、`Compiler.codecache`、`Compiler.codelist`、`Compiler.memory`、`Compiler.queue`、`Compiler.perfmap`、`Compiler.CodeHeap_Analytics`、`Compiler.directives_add/clear/print/remove`、`JFR.start/stop/dump/check/configure/view`、`JVMTI.agent_load/data_dump`、`ManagementAgent.start/start_local/status/stop`、`AOT.end_recording`、`AOTConfiguration`、`AOTCacheOutput`、`AOTMode`）。

### 7.3 `jstat`：趋势观察

`jstat -gcutil <pid> 1000` 的列含义：

| 列 | 含义 | 看什么 |
|---|---|---|
| `S0` / `S1` | Survivor 0/1 使用率 | 两个 Survivor 一般一个接近 100%、一个接近 0（复制算法） |
| `E` | Eden 使用率 | 增长快说明分配速率高 |
| `O` | 老年代使用率 | 持续上升且 Full GC 后不降 → 疑似泄漏 |
| `M` | 元空间使用率（Metaspace） | 持续上升 → 类加载/卸载异常 |
| `CCS` | 压缩类空间使用率 | 接近 100% 且 `CompressedClassSpaceSize` 不够时调大 |
| `YGC` / `YGCT` | Young GC 次数/耗时（秒） | 频率与平均停顿 = YGCT/YGC |
| `FGC` / `FGCT` | Full GC 次数/耗时（秒） | **生产应接近 0**；频繁 Full GC 是重点排查对象 |
| `CGC` / `CGCT` | 并发 GC 次数/耗时（G1 并发周期等） | 并发周期是否频繁 |
| `GCT` | GC 总耗时（秒） | 占进程运行时间的比例 |

`jstat -gc <pid> 1000` 给出的是各区域的容量（C）与使用量（U）：`S0C/S1C/S0U/S1U/EC/EU/OC/OU/MC/MU/CCSC/CCSU/YGC/YGCT/FGC/FGCT/GCT`。其他选项：`-class`（类加载统计）、`-compiler`（JIT 编译统计）、`-gccause`（附加上一次 GC 原因）、`-gcnew`/`-gcold`/`-gcmetacapacity`/`-gccapacity`；通用选项 `-t`（时间戳）、`-h n`（每 n 行重复表头）。

> `jstat` 在工具规范中标注为 experimental/unsupported（实验性、不保证跨版本兼容），但多年来一直是线上观察 GC 趋势的首选轻量工具。

### 7.4 `jcmd`：诊断命令总入口

```powershell
# 查看某进程支持的全部命令
jcmd <pid> help

# 基本信息
jcmd <pid> VM.version
jcmd <pid> VM.info            # 完整 VM 信息（版本、CPU、内存、GC、线程数等）
jcmd <pid> VM.flags
jcmd <pid> VM.command_line
jcmd <pid> VM.uptime
jcmd <pid> VM.system_properties

# 堆与 GC
jcmd <pid> GC.heap_info       # G1/ZGC 下显示 region 分布（实测）
jcmd <pid> GC.class_histogram # 类实例数、浅堆、保留堆（会先触发一次 Full GC）
jcmd <pid> GC.heap_dump <path># 生成 hprof（等同 jmap -dump）
jcmd <pid> GC.run             # 触发一次 System.gc()

# 元空间与类加载
jcmd <pid> VM.metaspace
jcmd <pid> VM.classloaders
jcmd <pid> VM.classloader_stats
jcmd <pid> VM.classes

# 线程
jcmd <pid> Thread.print       # 等同 jstack
jcmd <pid> Thread.dump_to_file -format=json <path>  # JSON 格式线程转储（适合大线程数）
jcmd <pid> Thread.vthread_scheduler # 虚拟线程调度器状态（JDK 21+）

# JIT
jcmd <pid> Compiler.codecache
jcmd <pid> Compiler.codelist
jcmd <pid> Compiler.queue

# JFR
jcmd <pid> JFR.start name=myrec settings=profile duration=60s filename=rec.jfr
jcmd <pid> JFR.dump name=myrec filename=partial.jfr
jcmd <pid> JFR.stop name=myrec
jcmd <pid> JFR.check

# 原生内存（需启动时加 -XX:NativeMemoryTracking=summary 或 detail）
jcmd <pid> VM.native_memory summary
jcmd <pid> VM.native_memory detail
jcmd <pid> VM.native_memory baseline    # 建立基线，之后用 summary.diff 对比增量

# 动态设置可写参数（不是所有参数都支持运行时修改）
jcmd <pid> VM.set_flag HeapDumpOnOutOfMemoryError true
```

- `GC.class_histogram` 与 `GC.heap_dump` 会触发 Full GC（或至少是 STW），**生产高峰期慎用**；可加 `-all` 参数跳过 Full GC（`GC.class_histogram -all`，结果包含不可达对象）。
- `GC.heap_dump` 的文件很大（与堆大小相当），注意磁盘空间；`HeapDumpOnOutOfMemoryError` 是更推荐的事前配置。
- `Thread.dump_to_file -format=json` 对线程数上万的进程比 `Thread.print` 更可靠（`Thread.print` 有 4096 个线程的默认上限，具体以 `jcmd help Thread.print` 为准）。

### 7.5 JFR：JDK Flight Recorder

#### 7.5.1 三种录制方式

```powershell
# 方式一：启动参数（录制到文件，可指定 duration）
java -XX:StartFlightRecording=filename=rec.jfr,settings=profile,duration=10s -cp out Pid

# 方式二：运行时用 jcmd 开始/停止/转储（适合线上进程）
jcmd <pid> JFR.start name=myrec settings=profile duration=60s filename=rec.jfr
jcmd <pid> JFR.dump name=myrec filename=partial.jfr
jcmd <pid> JFR.stop name=myrec

# 方式三：JDK 14+ 编程 API（jdk.jfr.Recording），适合在测试框架里嵌入
```

- `settings` 可选 `default`（低开销，适合常开）或 `profile`（更多事件，开销较高）；可用 `jfr configure` 或 `.jfc` 配置文件自定义。
- `jcmd JFR.start` 的 `filename` 在录制结束时写入；`JFR.dump` 可在不停止的情况下导出一份快照。
- 查看可用事件与配置：`jfr metadata`、`jfr configure --help`。

#### 7.5.2 `jfr` 工具的子命令与常用视图

子命令（JDK 25 工具规范）：`jfr print`、`jfr view`、`jfr configure`、`jfr metadata`、`jfr summary`、`jfr scrub`、`jfr assemble`、`jfr disassemble`。

`jfr view` 常用视图（本机 `jfr view --help` 实测列出）：

| 视图 | 看什么 |
|---|---|
| `gc-pauses` | 每次 GC 停顿（开始时间、持续时间、GC 类型） |
| `gc-configuration` | GC 配置：收集器、堆大小、各参数 |
| `gc-cpu-time` | GC 各阶段 CPU 时间 |
| `gc-pause-phases` / `gc-parallel-phases` / `gc-concurrent-phases` | G1 等收集器的阶段分解 |
| `jvm-information` | JVM 版本、参数、CPU、内存 |
| `compiler-statistics` / `compiler-configuration` / `longest-compilations` | JIT 编译统计与耗时 |
| `deoptimization` | 去优化事件 |
| `safepoints` | 安全点停顿 |
| `native-memory-committed` / `native-memory-reserved` | 原生内存趋势 |
| `class-modifications` | 类加载/卸载相关事件 |
| `threads` / `lock-instances` / `contention-by-site`（名称以本机 `jfr view --help` 为准） | 线程与锁竞争 |

```powershell
jfr summary rec.jfr
jfr view gc-pauses rec.jfr
jfr view gc-configuration rec.jfr
jfr view jvm-information rec.jfr
jfr print --events jdk.GarbageCollection rec.jfr
jfr view --width 160 --truncate end gc-pauses rec.jfr
```

> `jfr view` 的参数：`[--verbose] [--width <n>] [--truncate beginning|end] [--cell-height <n>] <view> <file>`；`jfr print` 支持 `--json`/`--xml` 输出，便于脚本处理。

#### 7.5.3 JDK 25 的 JFR 新特性

- **JEP 509 JFR CPU-Time Profiling**（JDK 25，实验性）：按 CPU 时间采样，而不是墙钟时间，能更准确找出真正消耗 CPU 的方法（需要操作系统支持，Linux 上利用 `timer_create` 等）。
- **JEP 518 JFR Cooperative Sampling**（JDK 25）：更安全的异步采样方式，减少采样时进入安全点带来的偏差与开销。
- **JEP 520 JFR Method Timing & Tracing**（JDK 25）：无需修改代码或使用 agent，即可对指定方法做计时与追踪。
- **JEP 536 JFR In-Process Data Redaction**（JDK 27）：进程内对敏感数据脱敏，录制时避免泄露密码等。
- 本机 JDK 25 实测 `jfr` 工具存在，`jfr summary`、`jfr view gc-pauses` 可用；JEP 509/518/520 的专用事件/参数未在本机逐项验证。

### 7.6 三类 OOM 的定位流程（`jvm-lab` 实测）

#### 7.6.1 堆 OOM：`java.lang.OutOfMemoryError: Java heap space`

复现命令：

```powershell
java -Xms64m -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs/heap.hprof -cp out HeapOomDemo
```

实测证据（`jvm-lab/docs/W1-analysis-report.md` 第 2 节）：

- 分配节奏：`allocated=8/16/24 MB` 时 `heapUsed` 依次为 19/35/51 MB，已贴近 64 MB 上限；
- 第 30 MB 处抛出 `java.lang.OutOfMemoryError: Java heap space`；
- 自动生成 `heap.hprof`（约 39 MB）。
- **易错点**：`-Xmx64m` 下实际只能容纳约 30 个 1 MB 数组，因为还有类元数据、线程栈、GC 自身结构等开销；OOM 不等于“正好用满 Xmx”。

定位步骤：

1. 异常文本直接指向堆；
2. `jstat -gc <pid> 1000` 看到 OU（老年代使用量）持续上升、Full GC 后也降不下来；
3. MAT 打开 hprof，Dominator Tree 里 `HeapOomDemo.main` 的 `ArrayList` → `byte[]` 占 retained 的绝大部分，说明是**强引用未释放**，不是内存不够；
4. 修复后复跑，确认 OOM 消失或内存曲线平稳。

#### 7.6.2 元空间 OOM：`java.lang.OutOfMemoryError: Metaspace`

复现命令：

```powershell
java -XX:MaxMetaspaceSize=48m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs/metaspace.hprof -cp out MetaspaceOomDemo
```

实测证据（W1 报告第 3 节、`logs/metaspace-oom.log`）：

- 每 500 个类打印一次，`metaspaceUsed` 从 2.3 MB 稳定涨到 28 MB；
- 定义第 **8028** 个类时抛出 `java.lang.OutOfMemoryError: Metaspace`；
- 同一次故障生成的堆 dump 只有约 **22 MB**（`logs/metaspace.hprof` 实测 19 340 807 字节），远小于堆上限，说明**问题不在堆**。

定位步骤：

1. 异常文本是 `Metaspace`，先排除堆；
2. `jstat -gc` 的 MC/MU 持续上涨、堆的 OU 平稳，即可确认；
3. 常见根因：动态生成类（CGLIB/ASM/JSON 序列化器/热部署）、自定义 ClassLoader 未释放、反射滥用；
4. `jcmd <pid> VM.metaspace`、`VM.classloader_stats`、`VM.classloaders` 定位是谁在加载类；`VM.classes` 看加载了哪些类。
5. 本 demo 用 `ByteArrayLoader` 反复 `defineClass` 同名类，并把这些 loader 放进静态 List，制造无法卸载的类——对应第 3.5 节类卸载三条件。

#### 7.6.3 直接内存 OOM：`Cannot reserve ... bytes of direct buffer memory`

复现命令：

```powershell
java -Xmx64m -XX:MaxDirectMemorySize=32m -cp out DirectMemoryOomDemo
```

实测证据（W1 报告第 4 节）：

- 堆使用一直只有 3–5 MB；
- 第 32 MB 处抛出 `OutOfMemoryError: Cannot reserve 1048576 bytes of direct buffer memory (allocated: 33554432, limit: 33554432)`。

定位步骤：

1. 报错包含 `direct buffer memory`，且堆很空 → 直接内存；
2. `jmap -histo` 看不到大对象，`jcmd <pid> VM.native_memory summary`（需 `-XX:NativeMemoryTracking=summary` 启动）可看到 `Other`/`Internal` 或 `Class` 以外的区域增长；
3. 常见根因：Netty `ByteBuf` 未 release、NIO 大缓冲、`allocateDirect` 后强引用不释放；
4. 机制：`ByteBuffer.allocateDirect` 申请的是本地内存，受 `-XX:MaxDirectMemorySize` 限制；JDK 8 以后默认上限等于 `-Xmx`，所以不显式设置时，可能先把物理内存吃光才报错；Netty 服务务必显式设置 `-XX:MaxDirectMemorySize`。

### 7.7 死锁、CPU 飙高与内存泄漏

#### 7.7.1 死锁

实测证据（W1 报告第 5 节，`DeadlockDemo` 输出）：

```text
Found 2 deadlock(s)
"worker-A" ... BLOCKED on java.lang.Object@43e7ace1 owned by "worker-B"
    - locked java.lang.Object@4e745401
"worker-B" ... BLOCKED on java.lang.Object@4e745401 owned by "worker-A"
    - locked java.lang.Object@43e7ace1
```

- 两个线程都是 `BLOCKED`，且各自持有一把锁、等另一把锁，形成环；
- `jstack -l <pid>` 会输出 `Found one Java-level deadlock`（JDK 内置的死锁检测只针对 `synchronized` 的监视器锁；`ReentrantLock` 等 `java.util.concurrent` 锁需用 `ThreadMXBean.findDeadlockedThreads()` 或 `jstack` 的 `ownable synchronizers` 部分分析）；
- `DeadlockDemo` 本身用 `ThreadMXBean.findDeadlockedThreads()` 在 1 秒后检测并打印，所以不 attach 也能看到结果；
- Arthas 等价命令：`thread -b`（直接给出阻塞源头）。
- **修复原则**：全局统一加锁顺序；或用 `tryLock(timeout)` 打破无限等待；不要在同一临界区里回调外部代码。

#### 7.7.2 CPU 飙高

实测证据（W1 报告第 6 节，`CpuHighDemo` 的 jstack）：

```text
"cpu-burner" #35 ... cpu=4218.75ms elapsed=4.23s ... runnable
  java.lang.Thread.State: RUNNABLE
    at CpuHighDemo.burn(CpuHighDemo.java:30)
```

- 4.23 秒内累计 CPU 4218 ms，约等于**单核 100%**；
- 线程状态 RUNNABLE，栈顶停在纯计算循环。

定位步骤（Linux/Windows 通用思路）：

1. 先定位进程：`top` / 任务管理器 / `Get-Process java`；
2. 再定位线程：Linux 用 `top -Hp <pid>` 找高 CPU 线程的十进制 tid 并转十六进制 `printf '%x\n' <tid>`，在 `jstack <pid>` 输出里搜索 `nid=0x...`；Windows 上 `jstack <pid>` 输出已带 `cpu=...ms` 字段，直接看 CPU 时间最高的线程；Arthas 用 `thread -n 3`；
3. 最后看栈顶方法，区分死循环、正则回溯、频繁 GC（`jstat -gcutil` 看 GC 时间占比）、锁自旋（栈顶在锁相关方法）、JIT 编译线程（`CompilerThread`）；
4. 如果多个线程栈顶都在同一方法，可能是热点方法或锁竞争；结合 JFR（`jfr view hot-methods`/CPU 采样）确认。

#### 7.7.3 内存泄漏排查（通用 5 步）

1. **确认趋势**：`jstat -gcutil <pid> 1000` 观察老年代 O 使用率在 Full GC 后是否仍逐步上升；`jcmd GC.heap_info` 看 region 分布；
2. **区分区域**：堆（O 高）、元空间（M 高）、直接内存（堆低但 RSS 高，NMT 看 `Other`/`Internal`）；
3. **抓取快照**：`jcmd GC.heap_dump <file>` 或 `jmap -dump:live,format=b,file=heap.hprof <pid>`（注意 STW 与磁盘）；必要时在不同时间点抓两份做 diff；
4. **分析支配树**：MAT 打开 hprof，看 Dominator Tree / Leak Suspects / Histogram，找 retained 最大的对象及其 GC Root 引用链；
5. **修复与验证**：解除强引用（缓存加容量/过期、`ThreadLocal.remove()`、关闭资源、`WeakReference`），复测内存曲线与 GC 次数。

**常见泄漏模式**：

| 模式 | 典型场景 | 修复 |
|---|---|---|
| 静态集合无限增长 | `static Map/List` 缓存不清理 | 有界缓存（Caffeine/Guava Cache 带过期与容量） |
| `ThreadLocal` 未 remove | 线程池复用线程 | `try/finally` 中 `remove()` |
| 监听器/回调未注销 | 事件总线、`Thread` 引用 | 显式注销，或用弱引用 |
| `ClassLoader` 泄漏 | 热部署、动态代理 | 释放 ClassLoader 引用；限制元空间 |
| 连接/流未关闭 | JDBC、文件、Socket | `try-with-resources` |
| `equals/hashCode` 不一致 | 对象放入 `HashSet`/`HashMap` 后无法删除 | 正确实现 `equals`/`hashCode` |
| 大对象/大数组缓存 | 一次查询加载全表 | 分页/流式处理 |

### 7.8 崩溃与致命错误：`hs_err_pid<pid>.log`

HotSpot 遇到无法恢复的致命错误（如 SIGSEGV）时，会在工作目录生成 `hs_err_pid<pid>.log`（VM Guide 第 11 章 Fatal Error Reporting）。关键字段：

```text
# A fatal error has been detected by the Java Runtime Environment:
#  SIGSEGV (0xb) at pc=0x0000..., pid=12345, tid=...
# JRE version: OpenJDK Runtime Environment (25.0.2+10) (build 25.0.2+10-69)
# Java VM: OpenJDK 64-Bit Server VM (25.0.2+10-69, mixed mode, sharing)
# Problematic frame:
# J 1234 c1 com.example.Foo.bar()V (12 bytes) @ 0x... [0x...+0x...]
# Core dump will be written. Default location: ...
...
---------------  T H R E A D  ---------------
Current thread (0x...) : JavaThread "main" ...
---------------  H E A P  ---------------
garbage-first heap total reserved ..., used ...
```

- **Problematic frame** 的 `J` 表示 JIT 编译代码，`j` 表示解释器，`V` 表示 VM 代码，`C` 表示 native 代码；`J ... c1/c2 ...` 说明崩溃在 JIT 生成代码里，可能是 JIT 缺陷，也可能是 JNI/Unsafe 破坏内存。
- 先看版本是否与已知问题匹配、是否使用了 `-XX:+UnlockDiagnosticVMOptions` 等实验参数、是否加载了 native 库（`Dynamic libraries` 段）。
- 可用 `jhsdb` 分析 core dump（`jhsdb jmap --heap --core core.1234 --exe java`），或用 `-XX:+CreateCoredumpOnCrash` 控制是否生成 core。
- 本机未实际制造崩溃，`hs_err` 文件未在本机生成；字段按 VM Guide 第 11 章与 HotSpot 输出格式说明。

### 7.9 容器与云原生注意点

- **UseContainerSupport**：JDK 10 起默认开启（JEP 191 的前身工作），JVM 会读取 cgroup 的内存/CPU 限制来计算默认堆大小、GC 线程数、`ForkJoinPool` 并行度。
- **堆**：默认最大堆为容器内存的 1/4；用 `-XX:MaxRAMPercentage=70.0` 调整为容器限制的 70%；`-Xmx` 显式设置时以 `-Xmx` 为准（两者取小）。
- **堆外**：容器内存限制 = 堆 + 元空间 + 直接内存 + 线程栈 + 代码缓存 + JVM 自身开销 + native 库；堆设太满（如 90%）容易触发容器 OOMKilled（退出码 137），而 JVM 来不及抛 `OutOfMemoryError`。建议堆占容器限制 60%~75%，并显式设 `MaxMetaspaceSize`、`MaxDirectMemorySize`。
- **CPU**：`-XX:ActiveProcessorCount=N` 覆盖 JVM 使用的 CPU 数（即使 `UseContainerSupport` 关闭也生效）；GC 线程数、JIT 线程数、`ForkJoinPool.commonPool` 并行度都受它影响。
- **JFR 与诊断**：容器内用 `jcmd <pid> JFR.start` 录制；注意容器文件系统大小，`JFR.dump` 文件可能较大。
- **本机未在容器内实测**，以上按 GC Tuning Guide 第 10 章与 `java` 工具规范整理。

### 7.10 NMT（Native Memory Tracking）

- 默认关闭；启动时加 `-XX:NativeMemoryTracking=summary`（或 `detail`，开销更高）开启；之后 `jcmd <pid> VM.native_memory summary` 查看。
- 输出按区域分类：`Java Heap`、`Class`（元空间）、`Thread`（线程栈）、`Code`（代码缓存）、`GC`、`Compiler`、`Internal`、`Other`、`Symbol`、`Native Memory Tracking` 自身开销、`Arena Chunk` 等；每个分类显示 reserved 与 committed。
- 常用技巧：`jcmd <pid> VM.native_memory baseline` 建立基线，运行一段时间后 `jcmd <pid> VM.native_memory summary.diff` 看增量，定位堆外增长来源。
- NMT 的 `summary` 模式对性能影响较小（官方建议生产也可用），`detail` 模式开销较大，仅短期排查使用。
- 注意：NMT 只能跟踪 JVM 自身通过 `os::malloc` 等分配的内存，**不跟踪** JNI/native 库直接 `malloc` 的内存；这部分需要 `pmap`/`jcmd System.native_heap_info`（glibc malloc 信息，Linux）或 `System.map`/`System.dump_map`（`jcmd` 实测存在）分析。

### 7.11 自检清单

- [ ] 能列出 JDK 自带诊断工具及其适用场景（`jcmd`/`jstat`/`jstack`/`jmap`/`jinfo`/`jfr`/`jhsdb`/`javap`）
- [ ] 能读懂 `jstat -gcutil` 每一列的含义，并说出 Full GC 频繁时的排查顺序
- [ ] 能说出 `jcmd` 至少 8 个常用子命令，知道哪些会触发 STW
- [ ] 会用 `-XX:StartFlightRecording` 与 `jcmd JFR.start/dump/stop` 录制，会用 `jfr summary`/`jfr view gc-pauses` 分析
- [ ] 能按“异常文本 + `jstat -gc`”分叉三类 OOM，并复述各自的定位步骤
- [ ] 能用 `jstack -l` 定位 `synchronized` 死锁，能按“进程 → 线程 → 栈顶”定位 CPU 飙高
- [ ] 能说出 `hs_err_pid.log` 的关键字段与 `Problematic frame` 中 `J/j/V/C` 的含义
- [ ] 能说出容器内堆/元空间/直接内存/CPU 的限制方式与 OOMKilled 的成因

---

## 第 8 章 并发与 Java 内存模型

### 8.1 结论要点

- **JMM（Java Memory Model）** 定义在 JLS 第 17 章（Java SE 25，<https://docs.oracle.com/javase/specs/jls/se25/html/jls-17.html>）：它不规定硬件如何实现，而是规定**多线程程序的合法执行结果**——通过“每次读所观察到的写是否合法”来判定执行是否合法，只要所有执行结果可预测，实现可以生成任意代码。
- JMM 的核心是 **happens-before 偏序关系**：若 A happens-before B，则 A 的结果对 B 可见，且 A 在 B 之前发生。它是判断“这段并发代码有没有数据竞争、需不需要同步”的唯一标准。
- **`volatile`** 保证**可见性**与**禁止特定重排序**，**不保证原子性**（`i++` 仍不是原子的）；其内存语义通过内存屏障实现：写前 StoreStore、写后 StoreLoad；读后 LoadLoad、LoadStore。
- **`synchronized`** 通过监视器锁保证互斥与可见性（解锁 happens-before 后续加锁）；HotSpot 的实现经历偏向锁（JDK 15 废弃，JEP 374）→ 轻量级锁（CAS）→ 重量级锁（互斥量）的锁膨胀过程。
- **`final` 字段语义**（JLS 17.5）：正确构造的对象（构造器中没有把 `this` 逸出），其他线程看到该对象引用时一定能看到 `final` 字段的正确值。
- **`long`/`double` 的非原子性**（JLS 17.7）：JVM 允许对非 `volatile` 的 64 位 `long`/`double` 的读写拆成两个 32 位操作；`volatile` 的 `long`/`double` 则保证原子性。**字撕裂（Word Tearing）**（JLS 17.6）：不同线程写同一对象的相邻字节字段不会互相破坏，实现可以自由选择更新粒度。
- **虚拟线程**（JEP 444，JDK 21 正式）是轻量级线程，由 JVM 调度到少量平台线程（carrier thread）上；JDK 24 的 JEP 491 让 `synchronized` 不再钉住虚拟线程；适合 IO 密集型高并发，不适合 CPU 密集型。

### 8.2 JMM 抽象与关键概念（JLS 17.4）

| 概念 | 定义 | 说明 |
|---|---|---|
| 共享变量（Shared Variables） | 所有线程都能访问的变量：堆中的实例字段、静态字段、数组元素 | 局部变量、方法参数、异常对象等线程私有的变量不受 JMM 约束 |
| 动作（Actions） | 线程执行的操作：读/写变量、加锁/解锁、启动/检测线程终止、外部动作 | 每个动作是原子的（除 `long`/`double` 非原子访问外） |
| 程序顺序（Program Order） | 单线程内按代码顺序的偏序 | 编译器可重排，但不能破坏单线程可观察结果（as-if-serial） |
| 同步顺序（Synchronization Order） | 所有同步动作（`volatile` 读写、锁、线程启动/加入、`final` 字段等）的总顺序 | 与程序顺序一致 |
| **happens-before** | 跨线程的偏序关系 | 若 A hb B：A 的结果对 B 可见，A 在 B 之前 |
| 合法执行（Well-Formed Execution） | 每个读都能看到某个写，且满足 happens-before 等约束 | 合法执行的结果就是程序允许的结果；合法但非预期的结果叫**数据竞争（data race）** |
| 可观察行为与非终止执行（17.4.9） | 非终止的执行也可能合法 | 这解释了为什么“不加同步的忙等循环”可能永远看不到另一个线程的写 |

**happens-before 的建立规则**（JLS 17.4.5，记住这几条就够用）：

1. **程序顺序规则**：同一线程内，前面的动作 happens-before 后面的动作。
2. **监视器锁规则**：对一个锁的解锁 happens-before 后续对同一把锁的加锁。
3. **`volatile` 规则**：对 `volatile` 变量的写 happens-before 后续对同一变量的读。
4. **线程启动规则**：`Thread.start()` happens-before 新线程中的任何动作。
5. **线程终止规则**：线程中的所有动作 happens-before 其他线程从该线程的 `join()` 成功返回（或 `isAlive()` 返回 false）。
6. **中断规则**：`interrupt()` 调用 happens-before 被中断线程检测到中断（`InterruptedException` 或 `isInterrupted()`/`interrupted()`）。
7. **对象终结规则**：构造器结束 happens-before `finalize()` 开始（`finalize` 已弃用）。
8. **传递性**：A hb B 且 B hb C，则 A hb C。

**“重排序”与“可见性”的三种来源**：

| 来源 | 例子 | 后果 |
|---|---|---|
| 编译器重排序 | JIT 把循环中的 `volatile` 读提到循环外、把不相关赋值重排 | 单线程语义不变，但跨线程可见性变化 |
| 指令级并行重排序 | CPU 乱序执行、写缓冲（store buffer）延迟写入 | 其他线程可能先看到后面的写 |
| 内存系统重排序 | 缓存一致性协议之外的多级缓存、NUMA | 同上 |

JMM 不直接约束这些硬件细节，而是通过 happens-before 告诉开发者“哪里需要同步”，由 JVM 在需要的地方插入内存屏障（`LoadLoad`、`StoreStore`、`LoadStore`、`StoreLoad`）。

### 8.3 `volatile` 的语义与屏障

```java
public class VolatileDemo {
    private static volatile boolean flag = false;
    private static int data = 0;

    public static void main(String[] args) throws Exception {
        Thread reader = new Thread(() -> {
            while (!flag) { /* 自旋等待 */ }
            System.out.println("data=" + data);   // 一定能看到 42
        });
        reader.start();
        Thread.sleep(100);
        data = 42;          // 普通写
        flag = true;        // volatile 写：之前的写（data=42）对后续 volatile 读可见
        reader.join();
    }
}
```

- 若 `flag` 不加 `volatile`，`reader` 线程可能永远读不到 `true`（JIT 可能把 `flag` 缓存在寄存器里，循环变成死循环），或者读到 `true` 但 `data` 仍为 0（重排序/可见性）。这就是 W1 报告 8.4 节说的“不加 volatile 读不到最新值”。
- **屏障位置**（HotSpot 实现，`OrderAccess`）：
  - `volatile` 写：前面插 **StoreStore**（保证前面的普通写先于 volatile 写刷出），后面插 **StoreLoad**（保证 volatile 写不被重排到后面的读写之后，且强制刷出写缓冲）。
  - `volatile` 读：后面插 **LoadLoad**（保证 volatile 读之后的普通读不会被重排到它之前）和 **LoadStore**（保证 volatile 读之后的写不会被重排到它之前）。
  - `StoreLoad` 是四种屏障中开销最大的（x86 上对应 `lock addl`/`mfence` 类指令），所以“每个字段都加 volatile”可能显著降低性能。
- **`volatile` 不保证原子性**：`volatile int count; count++;` 仍是“读-改-写”三步，多线程下会丢失更新；需要 `AtomicInteger`、`synchronized` 或 `LongAdder`。
- **双重检查锁单例**必须给实例字段加 `volatile`，否则可能拿到“构造未完成”的对象（JLS 17.5 与 17.4 的组合问题）：

```java
public class Singleton {
    private static volatile Singleton instance;   // volatile 不可省
    public static Singleton getInstance() {
        if (instance == null) {
            synchronized (Singleton.class) {
                if (instance == null) {
                    instance = new Singleton();    // 分配内存 → 初始化 → 赋值给 instance，可能重排
                }
            }
        }
        return instance;
    }
}
```

- `volatile` 的典型用法：状态标志位（`boolean running`）、一次性发布（上面的 `flag`）、配合 CAS 的读（`AtomicInteger` 内部 `value` 就是 `volatile`）、DCL 单例。

### 8.4 `synchronized` 与锁优化

**字节码层面**：同步代码块是 `monitorenter`/`monitorexit`（含异常路径的第二个 `monitorexit`，见 4.4.4 节实测）；同步方法是方法标志 `ACC_SYNCHRONIZED`。

**JMM 层面**：解锁 happens-before 后续加锁；`wait()`/`notify()` 也建立 happens-before（`notify` 前的写对 `wait` 返回后的读可见），且 `wait`/`notify` 必须在同步块内调用。

**HotSpot 锁状态与膨胀**（对象头 Mark Word）：

```text
无锁（无标志） ──CAS──▶ 轻量级锁（栈帧中锁记录 Lock Record，Mark Word 指向它）
                              │ 自旋竞争/膨胀条件
                              ▼
                        重量级锁（ObjectMonitor，互斥量，线程阻塞/唤醒，内核态）
（偏向锁：JDK 15 起被废弃并默认禁用，见 JEP 374；后续版本已移除相关参数）
```

- **轻量级锁**：适合竞争不激烈的场景，线程在栈帧中建立 Lock Record，用 CAS 把对象头的 Mark Word 替换为指向 Lock Record 的指针；解锁时用 CAS 恢复。失败时自旋，自旋失败则膨胀为重量级锁。
- **重量级锁**：基于 `ObjectMonitor`（HotSpot C++ 结构，含 `_owner`、`_WaitSet`、`_EntryList`、`_cxq` 等），竞争线程被阻塞（`BLOCKED` 状态），涉及用户态/内核态切换，开销较大。
- **锁优化手段**：
  - **自适应自旋**（Adaptive Spinning）：根据上次自旋成功率决定自旋次数。
  - **锁消除（Lock Elision）**：逃逸分析发现锁对象不会逃逸出线程时，去掉同步（如 `StringBuffer` 局部变量）。
  - **锁粗化（Lock Coarsening）**：把相邻的同一把锁的加锁/解锁合并，减少开销。
  - **逃逸分析**：不仅用于锁消除，也用于标量替换/栈上分配（第 4 章）。
- **`synchronized` vs `ReentrantLock`**：

| 维度 | `synchronized` | `ReentrantLock` |
|---|---|---|
| 实现 | JVM 内置（monitor），JIT 可优化 | JDK 类库（AQS） |
| 释放 | 自动（异常也会释放） | 必须 `finally { unlock(); }` |
| 公平性 | 非公平 | 可选公平/非公平 |
| 可中断/超时 | 不支持 | `lockInterruptibly()`、`tryLock(timeout)` |
| 条件变量 | 一个 `wait/notify` 队列 | 多个 `Condition` |
| 性能 | JDK 6 后优化良好，一般够用 | 复杂场景更灵活 |

### 8.5 `final` 字段语义与 64 位非原子性

- **`final` 字段语义**（JLS 17.5）：对象构造器中对 `final` 字段的写，不会被重排到构造器之外；只要对象引用没有在构造期间逸出（`this` escape），任何线程通过该引用读取 `final` 字段都能看到构造器中的赋值，不需要额外同步。这是不可变对象（`String`、`record`）可以安全共享的基础。
- **`final` 字段的读**：编译器/CPU 不能把 `final` 字段的读重排到对象引用读之前（相当于在构造器结束与引用发布之间建立了屏障）。
- **`long`/`double` 非原子性**（JLS 17.7）：非 `volatile` 的 `long`/`double` 读写可能被拆成两次 32 位操作，多线程可能读到“高 32 位来自新值、低 32 位来自旧值”的撕裂值；`volatile` 修饰后保证原子性。
- **字撕裂（Word Tearing）**（JLS 17.6）：实现可以自由决定更新粒度，但**不允许**一个线程写某字段的字节影响相邻字段——即不同线程写同一对象的不同字节字段不会互相破坏（实现需保证这一点，例如用字节写指令而不是读-改-写整个字）。
- **`Thread.sleep` 与 `Thread.yield`**（JLS 17.3）：`sleep` 不释放锁，`yield` 不释放锁；两者都**没有同步语义**，编译器不必在 `sleep`/`yield` 时刷新寄存器缓存的写或重新从内存读取。

### 8.6 并发工具与虚拟线程

**JDK 并发工具速查**（`java.util.concurrent`，不属于 JVM 规范但常一起问）：

| 工具 | 作用 | 要点 |
|---|---|---|
| `AtomicInteger`/`AtomicLong`/`AtomicReference` | CAS 原子操作 | 基于 `Unsafe`/`VarHandle` 的 `compareAndSet`；高并发计数用 `LongAdder` |
| `LongAdder`/`DoubleAdder` | 分段累加 | 高并发下比 `AtomicLong` 吞吐高，`sum()` 非强一致 |
| `ConcurrentHashMap` | 并发哈希表 | JDK 8+ 用 CAS + `synchronized` 锁桶头节点，不允许 null key/value |
| `CopyOnWriteArrayList` | 写时复制列表 | 读多写少；写操作复制整个数组 |
| `BlockingQueue` 家族 | 阻塞队列 | `ArrayBlockingQueue`、`LinkedBlockingQueue`、`PriorityBlockingQueue`、`SynchronousQueue`、`LinkedTransferQueue` |
| `CountDownLatch` / `CyclicBarrier` / `Semaphore` / `Phaser` | 同步器 | 一次性等待 / 可重用栅栏 / 许可信号量 / 多阶段同步 |
| `CompletableFuture` | 异步编排 | `supplyAsync`/`thenApply`/`thenCompose`/`exceptionally`/`allOf` |
| `ThreadPoolExecutor` | 线程池 | 核心线程数、最大线程数、队列、拒绝策略；避免 `Executors.newFixedThreadPool` 无界队列 OOM |
| `ForkJoinPool` | 分治并行 | `commonPool` 默认并行度 = CPU 数 - 1；受 `ActiveProcessorCount` 影响 |

**虚拟线程（Virtual Threads）**：

- **JEP 444**（JDK 21 正式）：虚拟线程是 `java.lang.Thread` 的实例，由 JVM 调度到少量**平台线程（carrier thread）**上运行；创建成本极低（可创建数百万个），阻塞时自动让出 carrier（`Continuation` 机制），适合高并发 IO。
- **创建方式**：`Thread.ofVirtual().start(runnable)`、`Thread.startVirtualThread(runnable)`、`Executors.newVirtualThreadPerTaskExecutor()`；虚拟线程默认是**守护线程**，不能设置优先级/线程组（部分 API 不适用）。
- **JDK 24 JEP 491**：`synchronized` 不再钉住（pin）虚拟线程（此前在 `synchronized` 块中阻塞会占用 carrier，可能耗尽 carrier 线程池）；JDK 24 起 `synchronized` 与 `ReentrantLock` 对虚拟线程同样友好。
- **JDK 25 JEP 505/506**：结构化并发（Structured Concurrency，正式）与 Scoped Values（正式）为虚拟线程提供结构化生命周期与上下文传递。
- **不要池化虚拟线程**：虚拟线程创建便宜，按任务创建、用完即弃；`ThreadLocal` 在虚拟线程中可用，但大量虚拟线程 + `ThreadLocal` 可能造成内存压力（JEP 444 说明虚拟线程始终支持 thread-local；JDK 25 的 Scoped Values 是更轻量的替代）。
- **适用与不适用**：适合 IO 密集（HTTP 客户端、数据库访问、文件/网络等待）；CPU 密集仍用平台线程池；`synchronized` 钉住问题在 JDK 24 已解决，但 native 方法/JNI 阻塞仍可能钉住 carrier。
- 观测：`jcmd <pid> Thread.vthread_scheduler`、`jcmd <pid> Thread.vthread_pollers` 查看虚拟线程调度器与轮询器状态；`jcmd <pid> Thread.dump_to_file -format=json <path>` 可导出包含虚拟线程的线程转储（本机 JBR 25 的 `jcmd help` 实测存在这三个命令，具体输出以实际版本为准）。本节示例未在本机单独运行。

**一个虚拟线程示例**：

```java
import java.util.concurrent.Executors;

public class VirtualThreadDemo {
    public static void main(String[] args) throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 100_000; i++) {
                int id = i;
                executor.submit(() -> {
                    Thread.sleep(1000);          // 阻塞时让出 carrier 线程
                    return id;
                });
            }
        } // try-with-resources 关闭时等待所有任务完成
        System.out.println("done");
    }
}
```

> 上述代码按 JEP 444 的 `Executors.newVirtualThreadPerTaskExecutor()` API 编写，未在本机运行；`ExecutorService` 在 JDK 19+ 实现了 `AutoCloseable`，`try-with-resources` 关闭时会等待任务结束。

### 8.7 自检清单

- [ ] 能说出 JMM 的定义（合法执行、可观察行为），能区分重排序的三种来源
- [ ] 能默写 happens-before 的至少 6 条规则
- [ ] 能解释 `volatile` 的可见性与禁止重排序语义，能说出四种屏障的位置
- [ ] 知道 `volatile` 不保证原子性，能说出 `i++` 为何不安全
- [ ] 能解释双重检查锁单例为什么需要 `volatile`
- [ ] 能画出 `synchronized` 的锁膨胀路径（无锁 → 轻量级锁 → 重量级锁），能说出至少 3 种锁优化
- [ ] 能说出 `final` 字段语义、`long`/`double` 非原子性与字撕裂
- [ ] 能说出虚拟线程的原理、创建方式、JEP 491 解决的问题与适用场景

---

## 第 9 章 实战练习与面试题

### 9.1 六个 `jvm-lab` 实验（按由浅入深排序）

每个实验都遵循“预期现象 → 观测证据 → 归因 → 修复/结论”的闭环，脚本与日志见 `jvm-lab/`。

| 序号 | 实验 | 命令 | 预期现象 | 关键观测 | 对应章节 |
|---|---|---|---|---|---|
| 1 | CPU 飙高 | `.\scripts\run-demo.ps1 -Demo cpu` | 进程 CPU 接近单核 100% | `jstack` 中 `cpu-burner` 线程 `RUNNABLE`，栈顶 `CpuHighDemo.burn` | 4.5、7.7.2 |
| 2 | 死锁 | `.\scripts\run-demo.ps1 -Demo deadlock` | 程序打印 `Found 2 deadlock(s)`（调度不同也可能为 1） | 两个线程 `BLOCKED`，各自 `locked` 一把锁、等待另一把锁 | 8.4、7.7.1 |
| 3 | 堆 OOM | `.\scripts\run-demo.ps1 -Demo heap` | `OutOfMemoryError: Java heap space` | 第 30 MB 处 OOM；`heap.hprof` 约 39 MB；`ArrayList`→`byte[]` 占 retained 主体 | 2.8、7.6.1 |
| 4 | 元空间 OOM | `.\scripts\run-demo.ps1 -Demo metaspace` | `OutOfMemoryError: Metaspace` | 第 8028 个类 OOM；`metaspaceUsed` 2.3→28 MB；堆 dump 约 22 MB；MC/MU 持续上涨 | 3.5、7.6.2 |
| 5 | 直接内存 OOM | `.\scripts\run-demo.ps1 -Demo direct` | `Cannot reserve ... bytes of direct buffer memory` | 第 32 MB 处 OOM；堆仅 3–5 MB；`jmap -histo` 看不到大对象 | 2.8、7.6.3 |
| 6 | G1 vs ZGC | `.\scripts\gc-compare.ps1 -Seconds 8` | 两种收集器均无 Full GC | G1：337 次停顿、总 732.99 ms、最大 3.90 ms；ZGC：1553 次停顿、总 32.33 ms、最大 0.06 ms；G1 吞吐略高 | 6.6 |

> 说明：`DeadlockDemo` 源码注释写的是 `Found 1 deadlock`，W1 报告实测输出为 `Found 2 deadlock(s)`（`ThreadMXBean.findDeadlockedThreads()` 会返回死锁环上的全部线程；若两个线程在 1 秒检测窗口内尚未形成环，也可能检测不到）。以实际运行输出为准。

### 9.2 动手练习（建议按周完成）

#### 练习 1：画出你的 JVM 内存地图（第 1 周）

- 用 `java -XX:+PrintFlagsFinal -version` 找到本机 `MaxHeapSize`、`InitialHeapSize`、`MetaspaceSize`、`MaxMetaspaceSize`、`ReservedCodeCacheSize`、`ThreadStackSize`。
- 画一张图：堆（Eden/Survivor/Old 或 G1 Region）、元空间、代码缓存、线程栈、直接内存、JVM 自身开销，并标出对应参数与溢出错误。
- 验收：能不看资料讲出每个区域存什么、线程共享还是私有、默认值是多少。

#### 练习 2：用 `javap` 读懂一段代码（第 3~4 周）

编译并反汇编以下代码，逐条解释字节码（提示：`synchronized` 的 `monitorexit` 为什么出现两次、`finally` 为什么被复制）：

```java
public class Practice {
    static int calc(int a, int b) {
        try {
            return a / b;
        } catch (ArithmeticException e) {
            return -1;
        } finally {
            System.out.println("finally");
        }
    }

    static int loopSum(int n) {
        int sum = 0;
        for (int i = 1; i <= n; i++) {
            sum += i;
        }
        return sum;
    }

    static String describe(Object o) {
        return switch (o) {
            case Integer i -> "int:" + i;
            case String s -> "str:" + s;
            default -> "other";
        };
    }
}
```

- 验收：`javap -c -p Practice.class` 的 `loopSum` 能看到 `goto`/`if_icmpgt` 回边；`describe` 能看到 `invokedynamic`（`StringConcatFactory`）与 `instanceof`/`checkcast`/`tableswitch` 或 `lookupswitch`（模式匹配 switch 的编译结果以实际 javap 输出为准）。

#### 练习 3：写一个自定义 ClassLoader（第 3 周）

- 实现一个 `ClassLoader` 子类，重写 `findClass`，从指定目录读取 `.class` 字节并用 `defineClass` 定义；用 `-verbose:class`（或 `jcmd VM.classes`）观察加载过程。
- 进阶：让同一个类被两个不同的 ClassLoader 加载，验证 `a.getClass() != b.getClass()` 且 `a.getClass().getName().equals(b.getClass().getName())`；再在自定义加载器中定义 `java.lang.String` 验证双亲委派会阻止它（抛 `SecurityException: Prohibited package name: java.lang`）。
- 验收：能解释 `loadClass`/`findClass`/`defineClass` 的分工，以及 `MetaspaceOomDemo` 为何元空间耗尽。

#### 练习 4：JIT 与代码缓存观察（第 4 周）

- 运行一个计算密集的循环（例如计算素数个数），加 `-XX:+PrintCompilation`（JDK 25 也可用 `-Xlog:jit+compilation=info`），观察方法从解释器到 C1/C2 的编译日志（`made not entrant`、`made zombie` 等字样）。
- 用 `jcmd <pid> Compiler.codecache` 看代码缓存使用；用 `-XX:ReservedCodeCacheSize=4m` 人为制造 `CodeCache is full` 观察降级现象（只在测试环境做）。
- 验收：能解释 C1/C2 分工、分层编译级别、内联与去优化的触发条件。

#### 练习 5：GC 调优对比（第 5~6 周）

- 用 `GcComparisonDemo` 分别以 `-XX:MaxGCPauseMillis=200`（默认）与 `-XX:MaxGCPauseMillis=20` 运行 `gc-compare.ps1`，对比 Young GC 次数、平均停顿、最大停顿、完成轮数。
- 再用 `-XX:+UseParallelGC` 运行一次，对比吞吐与停顿；用 `-Xlog:gc*:file=logs/g1.log:time,uptime,level,tags` 保存日志并用 `jfr view gc-pauses` 对照。
- 验收：能写出一页结论：哪种收集器/参数组合最适合“低延迟 Web 服务”与“离线批处理”，并说明代价。

#### 练习 6：一次完整的线上故障演练（第 6~7 周）

- 用 `HeapOomDemo` 在 `-Xms128m -Xmx128m` 下运行，在 OOM 前用 `jcmd <pid> GC.heap_info`、`jstat -gcutil <pid> 1000`、`jcmd <pid> Thread.print` 各采样一次；OOM 后用 `jcmd <pid> GC.class_histogram`（如进程仍存活）或 MAT 分析 `heap.hprof`。
- 写出排查报告：时间线、现象、证据（命令输出）、根因、修复方案、验证方式。
- 验收：报告能按“现象 → 证据 → 归因 → 修复 → 验证”讲清楚，且证据全部来自实际命令输出。

### 9.3 综合排障演练：从告警到根因

假设线上告警：“订单服务 P99 延迟从 80 ms 升到 1.2 s，Full GC 次数每分钟 3 次，容器偶尔 OOMKilled”。按以下顺序排查：

1. **确认进程与容器状态**：`kubectl describe pod` 看 OOMKilled（退出码 137）与 limits；`jcmd <pid> VM.info` 看 JVM 版本、参数、CPU 数、堆大小。
2. **看 GC 趋势**：`jstat -gcutil <pid> 1000` 观察 O（老年代）、FGC、FGCT、GCT；若 FGC 持续增长且每次 Full GC 后 O 仍高 → 疑似泄漏；若回收后 O 很低但很快又满 → 分配速率/晋升过快或堆太小。
3. **看 GC 日志与 JFR**：`-Xlog:gc*` 日志定位 Full GC 原因（`System.gc()`、`Evacuation Failure`、`to-space exhausted`、Humongous 分配失败、Metaspace）；JFR `gc-pauses`/`gc-configuration`/`gc-cpu-time` 看停顿分布与 CPU 消耗。
4. **区分堆内/堆外**：`jcmd GC.heap_info`、`VM.metaspace`；RSS 高但堆不高 → 查直接内存、线程栈（线程数 × `-Xss`）、代码缓存、native 库；NMT 确认（`-XX:NativeMemoryTracking=summary`）。
5. **抓快照**：`jcmd GC.heap_dump /tmp/heap.hprof`（注意磁盘与 STW），MAT 看支配树与 Leak Suspects；`jcmd Thread.print` 或 `Thread.dump_to_file -format=json` 看是否有大量 `BLOCKED`/`WAITING` 线程（锁竞争、连接池耗尽、虚拟线程 carrier 不足）。
6. **查 JIT 与代码缓存**：`jcmd Compiler.codecache`、`jfr view compiler-statistics`、`longest-compilations`、`deoptimization`。
7. **修复与验证**：先止血（扩容、回滚、限流、重启），再根治（修泄漏、调堆/收集器/参数、容器内存配额重算），最后压测对比并补监控（GC 停顿、老年代使用率、容器 RSS、Full GC 次数、线程数）。

### 9.4 高频面试题（20 题）

1. **JVM 运行时数据区有哪些？哪些线程私有？** PC 寄存器、JVM 栈、本地方法栈线程私有；堆、方法区、运行时常量池线程共享。HotSpot 中本地方法栈与 JVM 栈合并实现。
2. **堆和栈的区别？** 栈是线程私有的，存栈帧（局部变量表、操作数栈、动态链接、返回地址），随方法调用出入栈，栈深度受 `-Xss` 限制；堆是线程共享的，存对象实例和数组，由 GC 管理，大小由 `-Xms/-Xmx` 控制；栈上也可以有对象引用（指向堆中对象）。
3. **JDK 8 为什么用元空间替代永久代？** 永久代位于堆内、大小难定、容易 `PermGen space` OOM，且与 GC 耦合；元空间使用本地内存、按需分配、默认无上限（建议设 `MaxMetaspaceSize`），由 JEP 122 在 JDK 8 完成。
4. **对象在内存中的布局？** 对象头（Mark Word 8 字节 + Klass Pointer，压缩指针开启时 4 字节）+ 实例数据 + 对齐填充（8 字节对齐）；数组对象头多 4 字节长度。JDK 25 可选 `-XX:+UseCompactObjectHeaders` 把对象头压到 64 bit（默认关闭，JDK 27 默认开启）。
5. **什么是指针压缩？** 64 位 JVM 上开启 `UseCompressedOops` 后，对象引用用 32 位表示（地址右移 3 位，8 字节对齐），寻址范围约 32 GB；类元数据指针用 `UseCompressedClassPointers` 压缩到 `CompressedClassSpaceSize`（默认 1 GB）内。
6. **类加载过程？** 加载（获取字节流、生成 Class 对象与方法区数据结构）→ 验证 → 准备（静态变量零值）→ 解析（符号引用转直接引用，可惰性）→ 初始化（执行 `<clinit>`）；之后使用，ClassLoader 可回收时卸载。
7. **双亲委派模型？如何打破？** 加载类时先委派父加载器，父加载器加载不了才自己加载；好处是避免核心类被篡改、保证类唯一性。打破方式：SPI 用线程上下文类加载器、Tomcat 每个 Web 应用独立加载器优先自己加载、OSGi 网状委派、JDK 9 模块化。
8. **类卸载的条件？** 类的所有实例被回收、加载该类的 ClassLoader 被回收、该类的 Class 对象无任何引用；三者同时满足才会卸载并回收元空间。
9. **`i++` 与 `++i` 的字节码区别？** `i++` 先 `iload` 再 `iinc`（返回旧值），`++i` 先 `iinc` 再 `iload`（返回新值）；`iinc` 直接操作局部变量槽，不经过操作数栈。
10. **`invokedynamic` 是什么？** JDK 7 引入的动态调用指令，通过 `BootstrapMethods` 中的引导方法在首次执行时解析出 `CallSite`（`MethodHandle` 目标）；lambda、字符串拼接、record 方法、`String` 模板等都用它，JIT 可内联目标。
11. **JVM 如何判断对象可以回收？GC Roots 有哪些？** 可达性分析：从 GC Roots 出发不可达的对象可回收；GC Roots 包括栈帧局部变量引用、静态字段引用、常量引用、JNI 引用、同步锁对象、JVM 内部引用等。
12. **分代收集与对象晋升？** 堆分年轻代（Eden + 2 Survivor）和老年代；对象在 Eden 分配，Young GC 后存活进入 Survivor（年龄+1），年龄达 `MaxTenuringThreshold`（默认 15）或触发动态年龄判定时晋升老年代；大对象直接进老年代（G1 为 Humongous Region）。
13. **G1 的特点与回收流程？** 堆划分为等大 Region，逻辑分代、物理动态分配；`MaxGCPauseMillis` 软目标；Eden 满触发 Young GC；老年代达 IHOP 触发并发标记，之后 Mixed GC 回收部分老年代 Region；优先回收垃圾最多的 Region。Full GC 是退化情况，应避免。
14. **ZGC 为什么停顿极低？与 G1 怎么选？** ZGC 用染色指针 + 读屏障实现并发标记与并发重定位，STW 阶段只做根扫描等极短操作，停顿与堆大小基本无关；分代 ZGC（JDK 21 引入、JDK 23 默认、JDK 24 移除单代）进一步提升年轻代回收效率。代价是并发线程占 CPU、堆内存开销略高、吞吐可能略低。常规服务用 G1，超大堆/P99 敏感且 CPU 有余量用 ZGC。
15. **`volatile` 的作用与实现？** 保证可见性（写立即刷新到主存、读从主存读）、禁止重排序（写前 StoreStore、写后 StoreLoad；读后 LoadLoad、LoadStore）；不保证原子性；典型用法是状态标志、DCL 单例。
16. **`synchronized` 的锁升级？** 无锁 → 轻量级锁（CAS + 栈帧 Lock Record）→ 重量级锁（ObjectMonitor，阻塞）；偏向锁在 JDK 15 被废弃（JEP 374）；还有自适应自旋、锁消除、锁粗化等优化。
17. **happens-before 有哪些规则？** 程序顺序、监视器锁（解锁 hb 后续加锁）、volatile（写 hb 后续读）、线程启动（start hb 新线程动作）、线程终止（线程动作 hb join 返回）、中断规则、对象终结规则、传递性。
18. **`final` 字段为什么能安全发布对象？** JLS 17.5：构造器中对 final 字段的写不会被重排到构造器外，只要对象引用不逸出，其他线程看到引用时必然看到 final 字段的正确值；不可变对象（所有字段 final）因此可安全共享。
19. **线上 CPU 100% 怎么排查？** 定位进程 → 定位线程（Linux `top -Hp` + tid 转十六进制在 `jstack` 搜索 `nid`；Windows 看 `jstack` 的 `cpu=` 字段；Arthas `thread -n 3`）→ 看栈顶方法区分死循环、正则回溯、频繁 GC（`jstat -gcutil`）、锁自旋、JIT 编译线程。
20. **Full GC 频繁怎么排查？** `jstat -gcutil` 看 FGC 与老年代回收后占比；回收后仍高 → 抓 hprof 用 MAT 找支配树（泄漏）；回收后低但很快又满 → 分配速率高/晋升过快/大对象/堆太小；检查是否元空间或直接内存被误判；查看 GC 日志的 Full GC 原因（System.gc、Evacuation Failure、Humongous、Metaspace）；最后小步调参并压测对比。

### 9.5 进一步学习建议

- **规范原文**：JVMS 第 2、4、5、6 章是“字典”，不必一次读完；遇到概念（栈帧、常量池、`invokedynamic`、类初始化）时回查对应小节最有效。
- **JEP 跟踪**：关注 `https://openjdk.org/jeps/0`，按状态过滤（Targeted/Integrated）即可看到每个 JDK 版本的 JVM 变更。
- **HotSpot 源码**：从 `src/hotspot/share/gc/g1`、`src/hotspot/share/gc/z`、`src/hotspot/share/runtime`、`src/hotspot/share/interpreter`、`src/hotspot/share/opto`（C2）入手；配合 `-XX:+PrintCompilation`、`-XX:+TraceClassLoading`（诊断参数）观察。
- **工具进阶**：JFR 自定义事件与 `jfr view` 全部视图；`jcmd` 的 `Compiler.directives_*`（Compiler Control）；async-profiler（火焰图）；MAT（支配树、OQL）；Arthas（`dashboard`/`thread`/`heapdump`/`vmtool`）。
- **继续实验**：用容器（Docker）跑一次 `-XX:MaxRAMPercentage` + `OOMKilled` 复现；用 `-XX:NativeMemoryTracking=summary` 跟踪直接内存增长；用 JDK 25 的 AOT 缓存（JEP 514）做一次启动时间对比。

---

## 第 10 章 官方文档索引

以下链接均为 Oracle / OpenJDK 官方文档（JDK 25 主线，已验证可访问）：

| 主题 | 官方页面 |
|---|---|
| JVMS 25 首页（Java Virtual Machine Specification） | <https://docs.oracle.com/javase/specs/jvms/se25/html/index.html> |
| JVMS 第 2 章 运行时数据区与栈帧 | <https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-2.html> |
| JVMS 第 3 章 Compiling for the JVM | <https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-3.html> |
| JVMS 第 4 章 The class File Format | <https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-4.html> |
| JVMS 第 5 章 Loading, Linking, and Initializing | <https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-5.html> |
| JVMS 第 6 章 The Java Virtual Machine Instruction Set | <https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-6.html> |
| JVMS 第 7 章 Opcode Mnemonics | <https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-7.html> |
| JLS 25 首页（Java Language Specification） | <https://docs.oracle.com/javase/specs/jls/se25/html/index.html> |
| JLS 第 17 章 Threads and Locks（JMM） | <https://docs.oracle.com/javase/specs/jls/se25/html/jls-17.html> |
| HotSpot GC Tuning Guide 25 | <https://docs.oracle.com/en/java/javase/25/gctuning/index.html> |
| GC Tuning Guide：Introduction / Ergonomics | <https://docs.oracle.com/en/java/javase/25/gctuning/introduction-guide.html>、<https://docs.oracle.com/en/java/javase/25/gctuning/ergonomics.html> |
| GC Tuning Guide：Available Collectors | <https://docs.oracle.com/en/java/javase/25/gctuning/available-collectors.html> |
| GC Tuning Guide：G1 | <https://docs.oracle.com/en/java/javase/25/gctuning/garbage-first-g1-garbage-collector1.html> |
| GC Tuning Guide：ZGC | <https://docs.oracle.com/en/java/javase/25/gctuning/z-garbage-collector1.html> |
| GC Tuning Guide：Other Considerations | <https://docs.oracle.com/en/java/javase/25/gctuning/other-considerations.html> |
| HotSpot VM Guide 25 | <https://docs.oracle.com/en/java/javase/25/vm/index.html> |
| VM Guide：Overview / Compiler Control / GC / CDS | <https://docs.oracle.com/en/java/javase/25/vm/java-virtual-machine-technology-overview.html>、<https://docs.oracle.com/en/java/javase/25/vm/compiler-control1.html>、<https://docs.oracle.com/en/java/javase/25/vm/garbage-collection-implementation.html>、<https://docs.oracle.com/en/java/javase/25/vm/class-data-sharing.html> |
| VM Guide：Performance Enhancements（Compact Strings、Tiered Compilation、Compressed OOPs、Escape Analysis） | <https://docs.oracle.com/en/java/javase/25/vm/performance-enhancements.html> |
| VM Guide：JVM APIs（JVM Constants API、Class-File API） | <https://docs.oracle.com/en/java/javase/25/vm/java-virtual-machine-apis.html> |
| VM Guide：Non-Java Languages / Signal Chaining / NMT | <https://docs.oracle.com/en/java/javase/25/vm/non-java-languages.html>、<https://docs.oracle.com/en/java/javase/25/vm/signal-chaining.html>、<https://docs.oracle.com/en/java/javase/25/vm/native-memory-tracking.html> |
| VM Guide：Fatal Error Reporting | <https://docs.oracle.com/en/java/javase/25/vm/fatal-error-reporting.html> |
| Java Troubleshooting Guide 25 | <https://docs.oracle.com/en/java/javase/25/troubleshoot/index.html> |
| Troubleshooting Guide：Prepare Java for Troubleshooting | <https://docs.oracle.com/en/java/javase/25/troubleshoot/prepare-java-troubleshooting.html> |
| Troubleshooting Guide：Debug JVM Issues | <https://docs.oracle.com/en/java/javase/25/troubleshoot/debug-jvm-issues.html> |
| JDK 25 工具规范（man pages） | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/index.html> |
| `java` 命令规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html> |
| `javac` 命令规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/javac.html> |
| `javap` 命令规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/javap.html> |
| `jcmd` 命令规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/jcmd.html> |
| `jfr` 命令规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/jfr.html> |
| `jstat` 命令规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/jstat.html> |
| `jstack` / `jmap` / `jinfo` / `jps` / `jhsdb` 命令规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/man/jstack.html>、<https://docs.oracle.com/en/java/javase/25/docs/specs/man/jmap.html>、<https://docs.oracle.com/en/java/javase/25/docs/specs/man/jinfo.html>、<https://docs.oracle.com/en/java/javase/25/docs/specs/man/jps.html>、<https://docs.oracle.com/en/java/javase/25/docs/specs/man/jhsdb.html> |
| JDK 25 文档首页（Guides / API / Specs） | <https://docs.oracle.com/en/java/javase/25/index.html> |
| JDK 25 API 规范 | <https://docs.oracle.com/en/java/javase/25/docs/api/overview-summary.html> |
| JDK Flight Recorder API | <https://docs.oracle.com/en/java/javase/25/jfapi/why-use-jfr-api.html> |
| JNI 规范（Java Native Interface） | <https://docs.oracle.com/en/java/javase/25/specs/jni/index.html> |
| JVMTI 规范（JVM Tool Interface） | <https://docs.oracle.com/en/java/javase/25/specs/jvmti.html> |
| JDWP 规范（Java Debug Wire Protocol） | <https://docs.oracle.com/en/java/javase/25/specs/jdwp/jdwp-spec.html> |
| JAR 文件规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/jar/jar.html> |
| Java 对象序列化规范 | <https://docs.oracle.com/en/java/javase/25/docs/specs/serialization/index.html> |
| OpenJDK JEP 索引（全部 JEP 与状态） | <https://openjdk.org/jeps/0> |
| OpenJDK JDK 25 项目页 | <https://openjdk.org/projects/jdk/25/> |
| OpenJDK JDK 26 项目页 | <https://openjdk.org/projects/jdk/26/> |
| OpenJDK JDK 27 项目页 | <https://openjdk.org/projects/jdk/27/> |
| JEP 439 Generational ZGC | <https://openjdk.org/jeps/439> |
| JEP 444 Virtual Threads | <https://openjdk.org/jeps/444> |
| JEP 474 ZGC: Generational Mode by Default | <https://openjdk.org/jeps/474> |
| JEP 490 Remove the Non-Generational Mode of ZGC | <https://openjdk.org/jeps/490> |
| JEP 491 Synchronize Virtual Threads without Pinning | <https://openjdk.org/jeps/491> |
| JEP 483 Ahead-of-Time Class Loading & Linking | <https://openjdk.org/jeps/483> |
| JEP 484 Class-File API | <https://openjdk.org/jeps/484> |
| JEP 514 Ahead-of-Time Command-Line Ergonomics | <https://openjdk.org/jeps/514> |
| JEP 515 Ahead-of-Time Method Profiling | <https://openjdk.org/jeps/515> |
| JEP 518 JFR Cooperative Sampling | <https://openjdk.org/jeps/518> |
| JEP 519 Compact Object Headers（JDK 25 产品化） | <https://openjdk.org/jeps/519> |
| JEP 520 JFR Method Timing & Tracing | <https://openjdk.org/jeps/520> |
| JEP 521 Generational Shenandoah（JDK 25 产品化） | <https://openjdk.org/jeps/521> |
| JEP 509 JFR CPU-Time Profiling | <https://openjdk.org/jeps/509> |
| JEP 523 G1 GC: Default GC in All Environments（JDK 27） | <https://openjdk.org/jeps/523> |
| JEP 534 Compact Object Headers by Default（JDK 27） | <https://openjdk.org/jeps/534> |
| JEP 450 Compact Object Headers（JDK 24 实验性） | <https://openjdk.org/jeps/450> |
| JEP 374 Deprecate and Disable Biased Locking | <https://openjdk.org/jeps/374> |
| JEP 363 Remove the Concurrent Mark Sweep (CMS) Garbage Collector | <https://openjdk.org/jeps/363> |
| JEP 387 Elastic Metaspace | <https://openjdk.org/jeps/387> |
| JEP 254 Compact Strings | <https://openjdk.org/jeps/254> |
| JEP 280 Indify String Concatenation | <https://openjdk.org/jeps/280> |
| JEP 122 Remove the Permanent Generation | <https://openjdk.org/jeps/122> |
| JEP 421 Deprecate Finalization for Removal | <https://openjdk.org/jeps/421> |
| JEP 318 Epsilon: A No-Op Garbage Collector | <https://openjdk.org/jeps/318> |
| JEP 512 Compact Source Files and Instance Main Methods | <https://openjdk.org/jeps/512> |

> 文档编写说明：本文档依据 Oracle 官方文档（JVMS 25、JLS 25 第 17 章、HotSpot GC Tuning Guide 25、HotSpot VM Guide 25、Java Troubleshooting Guide 25、JDK 25 工具规范）与 OpenJDK JEP 索引整理编写，写作时通过 Context7（`/websites/oracle_javase_specs`）核对了 JVMS 章节组织，并用浏览器核对了上述官方页面的目录与关键章节；参数默认值取自本机 JDK 25（OpenJDK 25.0.2 与 JBR 25.0.5）的 `java -XX:+PrintFlagsFinal -version` 实际输出；`javap`、`jcmd`、`jstat`、`jfr` 输出与 `jvm-lab` 的 OOM/死锁/CPU/G1 vs ZGC 数据均来自**本机实测**（Windows 11，实测临时目录 `C:\Users\wzj00\AppData\Local\Temp\opencode\jvmguide` 与 `jvm-lab/logs`）；`jconsole`/`jshell`/`jlink`/`jdeps`、AOT 缓存命令、JFR JEP 509/518/520 专用事件、容器内运行、DTrace 与 `hs_err` 崩溃文件等内容按官方规范描述，**未在本机实测**，文中已逐处注明。不同 JDK 版本（21/25/26/27）的默认值与特性状态请以对应版本官方页面与 `PrintFlagsFinal` 实际输出为准。与 Redis 学习指南（`redis-lab/docs/redis-learning-guide.md`）、MySQL 学习指南（`mysql-lab/docs/mysql-learning-guide.md`）、Kafka 学习指南（`kafka-lab/docs/kafka-learning-guide.md`）以及 `jvm-lab/docs/W1-analysis-report.md`、`jvm-lab/docs/jvm-params-cheatsheet.md` 配套使用。
