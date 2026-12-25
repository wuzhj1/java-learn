# Java 核心（集合 / 泛型 / 并发 / IO / 语言特性）学习指南

> 参考来源：Oracle《Java Language Specification》Java SE 25（<https://docs.oracle.com/javase/specs/jls/se25/html/index.html>）、Oracle《Java Virtual Machine Specification》Java SE 25（<https://docs.oracle.com/javase/specs/jvms/se25/html/index.html>）、Oracle JDK 25 API 规范（<https://docs.oracle.com/en/java/javase/25/docs/api/index.html>，重点 `java.util`、`java.util.concurrent`、`java.nio`、`java.lang.reflect`、`java.lang`、`java.util.stream`）、OpenJDK JEP 索引（<https://openjdk.org/jeps/0>）。写作时通过 Context7（`/websites/oracle_en_java_javase_api` 与 `/websites/oracle_javase_specs`）核对了关键类与方法语义。
> 定位：从“会用集合与 Stream、能写并发代码”到“理解 HashMap 树化与扩容、泛型擦除、线程池队列策略、AQS 与锁、虚拟线程调度、NIO Selector 多路复用、record/sealed/模式匹配”的渐进式学习路线。
> 风格约定：每章先给**结论要点**，再给**可运行的命令/代码与实测输出**，最后给**自检清单**；命令以 Windows PowerShell 7 为主；默认基准为 **JDK 25（HotSpot，本机 OpenJDK 25.0.2 与 JBR 25.0.5.1）**。
> 配套：与 `jvm-lab/docs/jvm-learning-guide.md`（JVM/字节码/JMM）、`mysql-lab`、`redis-lab`、`kafka-lab` 指南配套使用；本文档聚焦 Java 语言与 `java.base` 核心库。

## 目录

| 章 | 主题 | 一句话 |
|---|---|---|
| 第 0 章 | 版本与学习路线 | JDK 17/21/25 关键特性、6 周路线、如何查官方文档 |
| 第 1 章 | 集合框架 | ArrayList/LinkedList/HashMap/HashSet/TreeMap，equals/hashCode，fail-fast |
| 第 2 章 | 泛型 | 类型擦除、通配符、PECS、类型令牌 |
| 第 3 章 | 反射与注解 | Class/Method/Field、@Retention、注解处理器、动态代理 |
| 第 4 章 | Lambda 与 Stream | 函数式接口、Stream 惰性求值、短路、并行流、Collectors |
| 第 5 章 | 并发基础 | Thread 生命周期、synchronized/volatile/wait-notify、ThreadLocal、JMM 小结 |
| 第 6 章 | 线程池与 Executor | ThreadPoolExecutor 三条队列规则、拒绝策略、Executors、ForkJoinPool |
| 第 7 章 | 锁与同步器 | ReentrantLock/Condition/ReadWriteLock/Semaphore/CountDownLatch/CyclicBarrier/Phaser、AQS |
| 第 8 章 | 原子类与并发集合 | AtomicXXX/LongAdder、ConcurrentHashMap、CopyOnWriteArrayList、BlockingQueue |
| 第 9 章 | CompletableFuture 与异步 | 串行/合并/编排/超时/异常处理 |
| 第 10 章 | 虚拟线程 | JEP 444、carrier 线程、JEP 491、适用场景 |
| 第 11 章 | IO 与 NIO | BIO/NIO/AIO、Channel/Buffer/Selector、零拷贝、Netty 概览 |
| 第 12 章 | 现代语言特性 | record、sealed、模式匹配 switch、文本块、switch 表达式 |
| 第 13 章 | 实战练习与面试题 | 8 个实验、动手练习、高频面试题 |
| 第 14 章 | 官方文档索引 | JLS/JVMS/JDK API/JEP 直达链接 |

---
## 第 0 章 版本与学习路线

### 0.1 结论要点

- 本文档以 **JDK 25 LTS** 为基准，重点覆盖 Java 后端日常开发用到的 `java.base` 核心库；与 JVM 层面的内容（运行时数据区、类加载、字节码、GC、JMM 内存屏障）在 `jvm-lab/docs/jvm-learning-guide.md` 覆盖，两篇互补不重复。
- 三大主线：**集合与语言特性**（第 1~4、12 章）→ **并发**（第 5~10 章）→ **IO**（第 11 章）。三者都建立在“官方文档为准”的前提上：`java.util`、`java.util.concurrent`、`java.nio` 的语义以 JDK 25 API 规范为准，语言行为以 JLS（Java SE 25）为准，虚拟线程等语言级新特性以对应 JEP 为准。
- 每个实验都在本机 JDK 25.0.2（`D:\soft\.jdks\openjdk-25.0.2`）与 JBR 25.0.5.1（`C:\Program Files\JetBrains\IntelliJ IDEA 2026.3\jbr`）上跑过；源码在 `java-core-lab/src/main/java/corelab/`，日志在 `java-core-lab/logs/`。

### 0.2 本机环境与命令

```powershell
# 编译所有实验源码（-d 指定 class 输出目录）
$src = "D:\ideaProject\java-learn\java-core-lab\src\main\java"
$out = "D:\ideaProject\java-learn\java-core-lab\out"
Get-ChildItem "$src\corelab\*.java" | ForEach-Object FullName |
  & "D:\soft\.jdks\openjdk-25.0.2\bin\javac.exe" -d $out
# 运行某个实验
& "D:\soft\.jdks\openjdk-25.0.2\bin\java.exe" -cp $out corelab.ThreadPoolDemo
```

> Linux/macOS 等价：`javac -d out src/main/java/corelab/*.java && java -cp out corelab.ThreadPoolDemo`。
> 若用 Maven，先把 `JAVA_HOME` 指到 JDK 目录：`$env:JAVA_HOME = "D:\soft\.jdks\openjdk-25.0.2"`（本机 Maven 3.9.9 在 `D:\soft\apache-maven-3.9.9\bin\mvn.cmd`，未设 `JAVA_HOME` 时会报 “JAVA_HOME environment variable is not defined correctly”）。

### 0.3 6 周路线

| 周 | 主题 | 目标 |
|---|---|---|
| W1 | 集合框架 + 语言特性 | 能说清 ArrayList/HashMap/HashSet 的选择与代价；会用 record/sealed/模式匹配 |
| W2 | 泛型 + 反射 + 注解 | 能说清类型擦除的三条后果；能写运行期注解并用反射读取 |
| W3 | Stream + Lambda | 能判断 Stream 惰性/短路/并行的适用与代价 |
| W4 | 并发基础 + 线程池 | 能说清线程池三条队列规则；能给一个服务算线程池大小 |
| W5 | 锁、原子类、并发集合 | 能对比 `synchronized`/`ReentrantLock`/`LongAdder`/`ConcurrentHashMap` |
| W6 | CompletableFuture + 虚拟线程 + NIO | 能写异步编排；能说清虚拟线程适用/不适用；能读懂 Selector 循环 |

### 0.4 术语表

| 术语 | 含义 |
|---|---|
| 桶（bin / bucket） | 哈希表的数组槽位，`HashMap` 里一个桶可以挂链表或红黑树 |
| 负载因子（load factor） | 哈希表允许的填充比例，超过 `capacity * loadFactor` 就 rehash |
| 类型擦除（type erasure） | JLS 4.6 定义的映射：泛型类型参数在运行期被替换为其边界，`G<T>` 的擦除是 `G` |
| 原始类型（raw type） | JLS 4.8：把参数化类型的类型参数去掉后的写法，如裸写 `List` |
| carrier thread | 承载虚拟线程的平台线程，由 JVM 的虚拟线程调度器统一分配 |
| 多路复用（multiplexing） | 一个线程用 Selector 同时监视多个 channel 的就绪状态 |
| 零拷贝（zero-copy） | 数据从内核缓冲区直接映射/传输给进程，减少用户态与内核态之间的拷贝（如 `FileChannel.transferTo`） |

### 0.5 自检清单

- [ ] 能说出本文档与 `jvm-lab` 指南的分工（语言/核心库 vs JVM/字节码/GC）
- [ ] 能在本机编译并运行 `corelab` 包下的 10 个实验类
- [ ] 能说清“以官方文档为准”具体指哪几份规范（JLS、JVMS、JDK API、JEP）

---

## 第 1 章 集合框架

### 1.1 结论要点

- **选集合先看三点**：需要有序吗（顺序插入序 / 键排序 / 自然序）？允许重复吗？读多写少还是写多读多？
- **`ArrayList` vs `LinkedList`**：`ArrayList` 底层是 `Object[]`，随机访问 O(1)、尾部插入均摊 O(1)，中间插入 O(n) 且要 `System.arraycopy`；`LinkedList` 底层是双向链表，中间插入 O(1) 但随机访问 O(n)，且缓存局部性差。绝大多数场景 `ArrayList` 更合适，除非真的要频繁在中间插删。
- **`HashMap` 两个关键参数**（JDK 25 `HashMap` javadoc）：`capacity` 是桶的数量，`loadFactor` 决定“允许有多满”；当条目数超过 `capacity * loadFactor` 时会 **rehash**，重建内部结构并**大约翻倍**桶数（默认 2x）。默认初始容量 16、默认负载因子 0.75。
- **链表转红黑树**：当某个桶的链表节点数达到 **8** 且表长达到 **64** 时，该桶转为红黑树（`TreeNode`），退化到 **6** 个节点时还原为链表。目的是把极端哈希冲突下的 O(n) 降回 O(log n)。
- **`equals` 与 `hashCode` 契约**：`equals` 相等则 `hashCode` 必须相同。只重写 `equals` 不重写 `hashCode`，放进 `HashSet` 后 `contains` 会失败（本实验实测为 `false`）。
- **`fail-fast`**：`ArrayList`/`HashMap` 等单线程集合的迭代器会检查 `modCount`，迭代期间结构性修改会抛 `ConcurrentModificationException`；这不是线程安全保证，而是快速失败提示。
- **`ConcurrentHashMap` 优于 `synchronized HashMap`**（JDK 25 `java.util.concurrent` 包文档原话）：“When many threads are expected to access a given collection, a `ConcurrentHashMap` is normally preferable to a synchronized `HashMap`”。区别在于“concurrent”类线程安全但**不受单一互斥锁约束**，允许任意并发读 + 大量并发写；`Hashtable`、`Collections.synchronizedMap` 靠单锁。

### 1.2 集合选择速查

| 需求 | 推荐 | 说明 |
|---|---|---|
| 顺序列表、随机访问、尾部追加 | `ArrayList` | 数组；预估容量用 `new ArrayList<>(n)` 避免扩容 |
| 频繁中间插删、队列语义 | `LinkedList` / `ArrayDeque` | 链表/双端数组；`ArrayDeque` 通常比 `LinkedList` 快 |
| 集合去重 | `HashSet` | 基于 `HashMap`，键的 `hashCode/equals` 决定行为 |
| 有序去重 | `LinkedHashSet` | 迭代顺序 = 插入顺序 |
| 按键排序 | `TreeSet` / `TreeMap` | 红黑树，O(log n) |
| key-value 查找 | `HashMap` | 默认负载因子 0.75 |
| 有序 key-value | `LinkedHashMap` | 可配 LRU（重写 `removeEldestEntry`） |
| 高并发读写的 map | `ConcurrentHashMap` | 分段锁思想演进为 CAS + 桶级 `synchronized` |
| 高并发有序 map | `ConcurrentSkipListMap` | 跳表，O(log n) |
| 读远多于写的列表 | `CopyOnWriteArrayList` | 写时复制，遍历不加锁，写代价 O(n) |
| 阻塞队列 | `ArrayBlockingQueue` / `LinkedBlockingQueue` | 线程池工作队列 |

### 1.3 实测：集合与 Stream 实验

源码 `CollectionsStreamDemo.java`，运行 `logs/collections-stream.out` 实测输出：

```text
=== 1. ArrayList 扩容规则 ===
  默认构造: 内部数组容量 0, 首次 add 扩容到 10, 之后按 1.5x 增长
  new ArrayList<>(n) 直接给容量 n (需手动确保不越界)
  扩容会 System.arraycopy 复制旧数组, 频繁扩容有代价 -> 预估容量 new ArrayList<>(1000)

=== 2. HashMap 关键参数 ===
  默认初始容量 16, 默认负载因子 0.75, 阈值 = capacity * loadFactor
  new HashMap(initialCapacity) 会调用 tableSizeFor 取 >= cap 的 2 的幂
  链表节点 >= 8 且表长 >= 64 时树化; 树节点 <= 6 时还原为链表
  扩容时按 2x 翻倍, 元素要么留在原桶要么移到 oldCap+原位置

=== 3. equals 与 hashCode 契约 ===
  p1.equals(p2)=true hashCode 相同=true p1.equals(p3)=false
  仅重写 equals 不改 hashCode: 放入 HashSet 后 contains 失败 -> false

=== 7. toMap 键冲突必须用合并函数 ===
  {a=apple, b=banana}
```

> `new HashMap(10)` 的实际初始容量是 **16**，因为 JDK 会取 ≥ 10 的 2 的幂（`tableSizeFor`）。`initialCapacity` 传过大的值会白占内存；传小于预估条目数的值会触发多次 rehash。

### 1.4 实测：`equals`/`hashCode` 写错的后果

实验里的两个类：

```java
static class Point {                       // 正确：equals 与 hashCode 一起重写
    final int x, y;
    Point(int x, int y) { this.x = x; this.y = y; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Point p)) return false;
        return x == p.x && y == p.y;
    }
    @Override public int hashCode() { return Objects.hash(x, y); }
}

static class PointRef {                    // 错误：只重写 equals，不改 hashCode
    final int x, y;
    PointRef(int x, int y) { this.x = x; this.y = y; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PointRef p)) return false;
        return x == p.x && y == p.y;
    }
    // 故意不重写 hashCode
}
```

实测结果：`Point` 的 `equals`/`hashCode` 一致（`equals=true, hashCode=true`），而 `PointRef` 放入 `HashSet` 后用等值对象 `contains` 返回 **`false`**——因为它用的是默认的 `Object.hashCode()`（基于身份），两个“相等”的对象落到不同桶，`contains` 找不到。

**正确写法**（现代 Java）：`equals` 用 `instanceof` 模式匹配判断类型，`hashCode` 用 `Objects.hash(...)`；两者要么都不重写，要么一起重写。不可变值类型可以直接用 `record`（自动生成这两个方法）。

### 1.5 实测：`fail-fast` 与迭代期修改

```java
ArrayList<String> list = new ArrayList<>(List.of("a", "b", "c"));
Iterator<String> it = list.iterator();
while (it.hasNext()) {
    if ("b".equals(it.next())) list.remove("b");  // 结构性修改
}
```

会抛 `ConcurrentModificationException`。三种合规写法：

```java
// 写法一：迭代器自己的 remove()（推荐）
Iterator<String> it = list.iterator();
while (it.hasNext()) if ("b".equals(it.next())) it.remove();

// 写法二：Collectors.toCollection 收集要删的，再批量删
List<String> rm = list.stream().filter(s -> s.equals("b")).toList();
list.removeAll(rm);

// 写法三：removeIf
list.removeIf(s -> s.equals("b"));
```

> `CopyOnWriteArrayList` 的迭代器在**创建时复制**底层数组，遍历期间即使修改原列表也不会抛 `ConcurrentModificationException`，但看到的是旧快照。第 1.3 节实验 3 已实测：迭代器只看到 `1 2`，而实际列表已是 `[1, 2, 3]`。

### 1.6 实测：Stream 的 `toMap` 键冲突

```text
=== 7. toMap 键冲突必须用合并函数 ===
  {a=apple, b=banana}
```

```java
List<String> words = List.of("apple", "avocado", "banana");
Map<Character, String> byFirst = words.stream().collect(
        Collectors.toMap(w -> w.charAt(0), w -> w, (a, b) -> a));
```

不加合并函数时，两个以 `a` 开头的单词会让 `toMap` 抛 `IllegalStateException`；加上 `(a, b) -> a` 后保留先出现的那个。

### 1.7 自检清单

- [ ] 能说出 `ArrayList` 与 `LinkedList` 的底层结构与各自 O(1)/O(n) 操作
- [ ] 能说出 `HashMap` 的默认初始容量、负载因子、树化与还原的阈值
- [ ] 能写出 `equals`/`hashCode` 契约，并解释为什么只重写 `equals` 会导致 `HashSet.contains` 失败
- [ ] 能说清 `fail-fast` 的三种合规修复写法
- [ ] 能说清 `ConcurrentHashMap` 为什么优于 `Collections.synchronizedMap`
- [ ] 会用 `toMap` 的合并函数避免键冲突

---
## 第 2 章 泛型

### 2.1 结论要点

- **类型擦除**（JLS 4.6）：参数化类型 `G<T1,...,Tn>` 的擦除是 `G`；类型变量 `T` 的擦除是其**最左边界**；数组 `T[]` 的擦除是 `|T|[]`。所以运行期**没有类型参数信息**，`List<Integer>` 和 `List<String>` 在字节码层面都是 `List`。
- **三个直接后果**：
  1. **不能 `new T()` / `new T[]`**：因为 `T` 运行期不存在。
  2. **运行期类型检查要显式做**：从 `List` 取出的是 `Object`，赋值给 `Integer` 会生成 `checkcast`，若实际类型不符就抛 `ClassCastException`（本实验实测：往 `List<Integer>` 用反射塞进 `"not-an-int"`，`get(0)` 抛 `ClassCastException`）。
  3. **桥方法（bridge method）**：泛型方法擦除后，编译器会生成桥接方法以保持多态（JLS 15.12.4.5 示例）。
- **泛型只在编译期起约束作用**，运行期“类型安全”靠编译器插入的 `checkcast` 与 `-Xlint:unchecked` 警告保证。
- **原始类型（raw type）**（JLS 4.8）：为了兼容非泛型旧代码才存在，尽量不用；原始类型的成员方法签名会被擦除，容易埋雷。
- **通配符 `? extends` / `? super`（PECS）**：`? extends T` 只能**读**（生产者），`? super T` 只能**写**（消费者）。`List<? extends Number>` 不能 `add`，`List<? super Integer>` 能 `add(Integer)`。
- **保留类型信息的办法**：用 `TypeReference`（Jackson/Gson）或继承参数化父类，通过 `getGenericSuperclass()` 拿到 `ParameterizedType` 的实参（本实验实测：`IntBox.getGenericSuperclass()` 得到 `Box<java.lang.Integer>`）。

### 2.2 实测：擦除与 `getGenericSuperclass`

源码 `GenericsReflectionDemo.java`，实测输出：

```text
=== 1. 泛型擦除 ===
  IntBox 的原始超类: class corelab.GenericsReflectionDemo$Box
  StrBox 的原始超类: class corelab.GenericsReflectionDemo$Box
  IntBox.getGenericSuperclass(): corelab.GenericsReflectionDemo$Box<java.lang.Integer>
  StrBox.getGenericSuperclass(): corelab.GenericsReflectionDemo$Box<java.lang.String>
  -> 原始超类都是 Box (无类型参数), 只有 getGenericSuperclass 保留 Integer/String
```

```java
static class Box<T> {}
static class IntBox extends Box<Integer> {}
static class StrBox extends Box<String> {}
```

`getSuperclass()` 返回擦除后的 `Box`；`getGenericSuperclass()` 返回带参数的 `ParameterizedType`。这就是 Jackson/Gson 的 `TypeReference`、Spring 的 `ParameterizedTypeReference` 获取泛型实参的原理。

### 2.3 实测：擦除导致的运行期限制

```text
=== 2. 擦除导致的运行时限制 ===
  add 成功, 列表: [not-an-int]
  运行期抛异常: ClassCastException: class java.lang.String cannot be cast to class java.lang.Integer
```

```java
List<Integer> li = new ArrayList<>();
li.getClass().getMethod("add", Object.class).invoke(li, "not-an-int"); // 反射绕过编译期检查
int i = li.get(0);  // 编译期是 Integer, 运行期其实是 String -> ClassCastException
```

**结论**：泛型擦除后，容器里存的是 `Object`；取出来时编译器插入 `checkcast` 到目标类型，不匹配就抛 `ClassCastException`。因此“往 `List<Integer>` 放字符串”在运行期不是“放进去了”，而是“取出来那一刻才炸”。

### 2.4 PECS 与通配符

```java
// 生产者: 只能读, 不能写 (add 编译期报错)
List<? extends Number> producers = List.of(1, 2.5, 3L);
Number n = producers.get(0);        // ok
// producers.add(4);                // 编译错误: capture of ? extends Number

// 消费者: 只能写, 不能读具体类型 (get 只能得到 Object)
List<? super Integer> consumers = new ArrayList<Number>();
consumers.add(4);                   // ok
Object o = consumers.get(0);        // ok, 但类型是 Object
```

**PECS 记忆法**：`Producer extends`（读），`Consumer super`（写）。`Collections.copy(dest, src)` 就是 `void copy(List<? super T> dest, List<? extends T> src)`。

### 2.5 泛型方法与类型推断

```java
// 泛型方法: 类型参数在方法上, 与类无关
static <T> T pick(T a, T b) { return b; }

// 类型推断: 目标类型已知时可省
List<String> list = Collections.emptyList();   // 推断为 String

// 泛型类 + 无参构造用 Diamond 推断
Map<String, List<Integer>> m = new HashMap<>(); // Diamond <>
```

### 2.6 自检清单

- [ ] 能默写类型擦除的定义（参数化类型、类型变量、数组三种情况）
- [ ] 能说出擦除的至少 3 个直接后果
- [ ] 能解释 `getGenericSuperclass()` 为什么能保留 `Integer`/`String` 实参
- [ ] 能说清 PECS 规则并给出一个 `? extends` / `? super` 的例子
- [ ] 知道为什么 `new T[]` 在 Java 里是非法的

---

## 第 3 章 反射与注解

### 3.1 结论要点

- **反射**：运行期获取 `Class` 对象（`.class` / `Class.forName` / `obj.getClass()`），再通过 `Class` 的 API 拿到字段、方法、构造器并调用。`Class` 本身是 JVM 加载时创建的单例（每个类一个）。
- **注解三种保留策略**：`SOURCE`（编译期丢弃）、`CLASS`（字节码里，运行期不可见）、`RUNTIME`（运行期可见，可被反射读取）。要“在运行期用反射读注解”，注解必须标 `@Retention(RetentionPolicy.RUNTIME)`。
- **`@Target`** 声明注解能标在哪（`FIELD`/`METHOD`/`TYPE`/`PARAMETER`...），不声明默认能标几乎所有位置。
- **JDK 动态代理**：`Proxy.newProxyInstance(loader, interfaces, handler)` 只能代理**接口**（本实验实测：代理 `Money` 这个具体类抛 `IllegalArgumentException: ... is not an interface`）。代理类运行期生成，类名形如 `corelab.$Proxy2`。
- **Spring AOP 的两种代理**：目标实现接口 → 默认用 **JDK 动态代理**；目标无接口 → 用 **CGLIB**（生成目标类的子类）。所以“Spring 代理不生效”的常见原因是类无接口且 CGLIB 不可用（如 `final` 类、`private` 方法）。
- **反射的开销**：`getMethod`/`invoke` 有方法查找与装箱/拆箱代价；高频调用可缓存 `Method` 或用 `MethodHandle`/`LambdaMetafactory`（`java.lang.invoke`）。

### 3.2 实测：读取运行期注解

```text
=== 3. 反射读取 @Column 注解 ===
  字段 amount -> @Column(name="amount", scale=0)
  字段 currency -> @Column(name="currency", scale=0)
```

```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@interface Column { String name() default ""; int scale() default 0; }

static class Money {
    @Column(name = "amount") double amount;
    @Column(name = "currency") String currency;
}

for (Field f : Money.class.getDeclaredFields()) {
    Column c = f.getAnnotation(Column.class);
    System.out.println("  字段 " + f.getName() + " -> @Column(name=\"" + c.name() + "\", scale=" + c.scale() + ")");
}
```

这就是 ORM（MyBatis/JPA）、`@Autowired`、`@Transactional`、Jackson 序列化配置等的共同机制：**注解 = 元数据，反射 = 读取元数据并驱动行为**。

### 3.3 实测：JDK 动态代理

```text
=== 4. JDK 动态代理(仅接口) ===
  proxy.name() = proxy-of-name
  proxy 类型: corelab.$Proxy2

=== 5. 动态代理不能代理具体类 ===
  IllegalArgumentException: corelab.GenericsReflectionDemo$Money is not an interface
```

```java
interface Named { String name(); }

Named proxy = (Named) Proxy.newProxyInstance(
        Named.class.getClassLoader(),
        new Class[]{Named.class},
        (p, method, args) -> "proxy-of-" + method.getName());
System.out.println(proxy.name());  // proxy-of-name
```

**为什么只能接口**：JDK 动态代理生成的是 `interface` 的**实现类**（`$ProxyN`），它 `implements` 你给的接口，无法 `extends` 一个具体类。要代理类就要 CGLIB/ByteBuddy 生成子类。

### 3.4 注解处理器（编译期，与反射不同）

```java
// 编译期注解处理器: 处理 @Retention(SOURCE)/@Retention(CLASS) 的注解, 生成代码
// 需要: javax.annotation.processing.AbstractProcessor + @SupportedAnnotationTypes
// 用 javac -processor 指定, 或 META-INF/services/javax.annotation.processing.Processor 注册
```

> 反射读注解是运行期（`RUNTIME`）；`@Processor` 是编译期（`SOURCE`），像 Lombok、MapStruct、Spring Boot ConfigurationProcessor 就是用它生成代码，不依赖反射。

### 3.5 自检清单

- [ ] 能说出三种 `@Retention` 的区别与适用场景
- [ ] 能写一个 `@Retention(RUNTIME)` 注解并用反射读取字段值
- [ ] 能说出 JDK 动态代理为什么只能代理接口，Spring 何时用 CGLIB
- [ ] 能区分“反射读运行期注解”与“编译期注解处理器”两条路径
- [ ] 知道反射高频调用的性能优化手段（缓存 `Method`、`MethodHandle`）

---
## 第 4 章 Lambda 与 Stream

### 4.1 结论要点

- **函数式接口**：只含一个抽象方法的接口（`Runnable`、`Callable`、`Function`、`Predicate`、`Consumer`、`Supplier`），可用 lambda/方法引用实现，`@FunctionalInterface` 只是编译期检查。
- **Stream 的 5 个特性**（JDK 25 `java.util.stream` 包文档）：① **无存储**，不保存元素，而是从源（集合/数组/生成器/IO 通道）经流水线搬运；② **函数式**，操作不修改源；③ **惰性**（laziness-seeking），中间操作 `filter/map/distinct` 等可惰性实现，例如“找第一个含三个连续元音的字符串”不必检查全部输入；④ **可能无界**，`limit(n)`/`findFirst()` 等短路操作能让无限流有限完成；⑤ **一次性**，同一条 Stream 只能消费一次。
- **中间操作永远惰性**：直到遇到终止操作（`collect`/`forEach`/`reduce`/`toList`/`count`...）才真正执行。本实验实测：构造流水线时 `filter` 无任何输出，`toList()` 才触发。
- **短路操作**：`limit`/`findFirst`/`anyMatch`/`findAny` 可能在处理完全部元素前提前结束（实测：`findAny` 只让 `filter` 看了 1~4 就返回）。
- **并行流**：`parallelStream()` / `.parallel()` 用 `ForkJoinPool.commonPool()`。**不是所有场景都快**——只有“元素够多 + 每元素计算够重 + 无共享可变状态 + 顺序不重要”才值得。本机实测 1000 万累加：顺序 24ms、并行 38ms，**并行反而慢**（拆分的开销大于收益），这是重要教训。
- **`toMap` 键冲突必须给合并函数**（否则 `IllegalStateException`）。
- **`Collectors`** 常用：`toList`/`toSet`/`toMap`/`groupingBy`/`partitioningBy`/`joining`/`counting`/`summingInt`。

### 4.2 实测：惰性求值

```text
=== 4. Stream 惰性求值 ===
  上面没有输出任何 filter 日志 -> 中间操作未执行
  filter 处理 1 ... 8
  toList 后: [9, 16, 25, 36, 49, 64]

=== 5. Stream 短路操作 ===
  filter 看 1 2 3 4
  findAny 结果: [4] (filter 未处理全部元素)
```

```java
Stream<Integer> s = nums.stream()
        .filter(n -> { System.out.println("  filter 处理 " + n); return n > 2; })
        .map(n -> n * n);
System.out.println("  上面没有输出任何 filter 日志 -> 中间操作未执行");  // 确实无输出
List<Integer> result = s.toList();   // 这里才真正执行
```

### 4.3 实测：并行流 vs 顺序流

```text
=== 6. 并行流 vs 顺序流 (1000万累加) ===
  顺序流 24 ms, sum=50000005000000
  并行流 38 ms, sum=50000005000000
```

```java
long t0 = System.nanoTime();
long sum1 = IntStream.rangeClosed(1, 10_000_000).mapToLong(i -> i).sum();
long t1 = System.nanoTime();
long sum2 = IntStream.rangeClosed(1, 10_000_000).mapToLong(i -> i).parallel().sum();
```

**结论**：本机 8 核下，这个“轻量计算 + 顺序无关”的任务并行反而更慢。并行流适合的是：`map` 里做较重计算（如 JSON 解析、加解密）、元素数大且无共享状态。并行流共享 `ForkJoinPool.commonPool`，若用它做阻塞 IO 会拖累其它并行流。

### 4.4 Stream 常用操作速查

```java
List<Order> orders = ...;
// 过滤 + 排序 + 取前 N + 映射
List<String> top = orders.stream()
        .filter(o -> o.getAmount() > 100)
        .sorted(Comparator.comparing(Order::getAmount).reversed())
        .limit(3)
        .map(Order::getUser)
        .toList();

// 分组
Map<String, List<Order>> byUser = orders.stream()
        .collect(Collectors.groupingBy(Order::getUser));

// 分区
Map<Boolean, List<Order>> big = orders.stream()
        .collect(Collectors.partitioningBy(o -> o.getAmount() > 1000));

// 聚合
double total = orders.stream().mapToDouble(Order::getAmount).sum();
Optional<Order> max = orders.stream().max(Comparator.comparing(Order::getAmount));

// flatMap 展开嵌套
List<String> all = listOfLists.stream().flatMap(List::stream).toList();

// 方法引用四种形式
// 类::静态方法   Integer::parseInt
// 类::实例方法   String::length
// 对象::实例方法 someObj::method
// 类::new        构造器引用
```

> **注意**：`Stream.toList()`（JDK 16+）返回**不可修改**列表；`Collectors.toList()` 返回**可变** `ArrayList`。别把两者混用。

### 4.5 自检清单

- [ ] 能说出 Stream 与集合的 5 点区别（无存储/函数式/惰性/可能无界/一次性）
- [ ] 能解释为什么中间操作不执行、终止操作才执行
- [ ] 能举出并行流不如顺序流的例子，并说明何时才该用并行
- [ ] 能用 `groupingBy`/`partitioningBy`/`flatMap` 完成分组与展开
- [ ] 知道 `Stream.toList()` 与 `Collectors.toList()` 返回列表的可变性差异

---

## 第 5 章 并发基础

### 5.1 结论要点

- **线程**：`Thread` 对象包装一个执行流；`start()` 启动（内部调 native 创建平台线程），`run()` 是任务体。**`start()` 只能调一次**，否则 `IllegalThreadStateException`。
- **线程生命周期**：`NEW`（未 start）→ `RUNNABLE`（可运行/运行中）→ `BLOCKED`/`WAITING`/`TIMED_WAITING` → `TERMINATED`。`BLOCKED` 是等监视器锁，`WAITING` 是等 `wait/join/park`，`TIMED_WAITING` 是带超时的等待。
- **`synchronized`**：JLS 17.4 保证“对一个锁的 unlock happens-before 后续对同一锁的 lock”，从而保证临界区的**可见性与互斥**。字节码层面是 `monitorenter`/`monitorexit`（含异常路径的第二个 `monitorexit`），方法级是 `ACC_SYNCHRONIZED`。
- **`volatile`**（JLS 8.3.1.4）：`volatile` 字段保证所有线程看到一致值；JLS 17.4 保证“对 volatile 字段的写 happens-before 后续对同一字段的读”。**不保证原子性**（`i++` 仍非原子）。`final` 字段不能同时声明 `volatile`（编译期错误）。
- **`wait/notify/notifyAll`**：必须在 `synchronized` 块内调用（否则 `IllegalMonitorStateException`）；`wait` 释放锁并进入等待，`notify` 唤醒一个、`notifyAll` 唤醒全部；被唤醒后要**重新竞争锁**。经典模式：`while (condition) { wait(); }` 防止虚假唤醒。
- **JMM happens-before 规则**（JLS 17.4.5）：程序顺序、监视器锁（unlock hb 后续 lock）、volatile（写 hb 后续读）、线程启动（`start()` hb 被启动线程动作）、线程终止（线程动作 hb `join()` 返回）、中断、对象终结、传递性。详见 `jvm-lab` 指南第 8 章。
- **`ThreadLocal`**：每个线程一份，用 `ThreadLocalMap`（key 是 `ThreadLocal` 弱引用、value 强引用）实现。**内存泄漏**：线程池线程长期存活，若 key 被 GC 而 value 仍被线程引用 → value 无法访问却无法回收；解决：用完后 `finally { tl.remove(); }`。

### 5.2 实测：ThreadLocal 线程隔离

```text
=== 1. ThreadLocal 每个线程一份 ===
  T2 读到: thread-2
  T3 读到: thread-3
  T1 读到: thread-1
```

```java
ThreadLocal<String> tl = ThreadLocal.withInitial(() -> "init");
for (int i = 1; i <= 3; i++) {
    final int id = i;
    new Thread(() -> { tl.set("thread-" + id); System.out.println(tl.get()); }, "T" + id).start();
}
```

每个线程设置并读到自己的值，互不干扰。**注意**：`ThreadLocal` 的键是 `ThreadLocal` 对象本身（弱引用），所以同一个 `ThreadLocal` 实例在多个线程里各有一份值。

### 5.3 实测：`wait/notify` 经典模式

```java
// 生产者-消费者用 wait/notifyAll
class Queue {
    private final List<String> list = new ArrayList<>();
    private final int cap;
    synchronized void put(String s) throws InterruptedException {
        while (list.size() >= cap) wait();          // 满则等
        list.add(s); notifyAll();                   // 通知消费者
    }
    synchronized String take() throws InterruptedException {
        while (list.isEmpty()) wait();              // 空则等
        String s = list.remove(0); notifyAll();
        return s;
    }
}
```

> 用 `while` 而非 `if` 是必须的：`wait()` 可能被虚假唤醒（spurious wakeup），唤醒后要重新检查条件。生产环境更推荐 `BlockingQueue`（如 `ArrayBlockingQueue`），它封装了条件变量与锁。

### 5.4 实测：synchronized vs ReentrantLock（`logs/locks.out`）

```text
=== 3. synchronized vs ReentrantLock (8线程 x 1000000次 ++) ===
  synchronized  : 482 ms, 值=8000000
  ReentrantLock : 126 ms, 值=8000000
```

> **解释**：两者都正确（值都是 8,000,000）。本机这个“锁竞争严重”场景下 `ReentrantLock` 更快，但这是**特定 JVM/硬件/竞争强度**下的结果，不能一概而论；`synchronized` 是 JVM 内建、JIT 可做锁消除/粗化，通常更简单也更稳。**结论是“能用 `synchronized` 就别上 `ReentrantLock`”，`ReentrantLock` 用在需要可中断/公平/超时/多条件变量的场景。**

### 5.5 自检清单

- [ ] 能画出线程生命周期 6 态与转换条件
- [ ] 能说出 `synchronized`/`volatile`/`wait-notify` 在 JMM 里的 happens-before 语义
- [ ] 能解释为什么 `wait` 要用 `while` 循环
- [ ] 能说清 `ThreadLocal` 的内存泄漏机理与 `remove()` 的时机
- [ ] 能说出 `synchronized` 与 `ReentrantLock` 各自的适用场景

---
## 第 6 章 线程池与 Executor

### 6.1 结论要点

- **`ThreadPoolExecutor` 三条队列规则**（JDK 25 javadoc 原文归纳）：
  1. 运行线程数 **少于 `corePoolSize`** 时，**总是优先新建线程**，而不是入队；
  2. 运行线程数达到 `corePoolSize` 时，**总是优先入队**，而不是新建线程；
  3. 入队失败（队列满）才新建线程；若此时会超过 `maximumPoolSize`，则**拒绝**。
- **`corePoolSize` 线程即使空闲也保留**，除非设置 `allowCoreThreadTimeOut(true)`；`keepAliveTime` **只作用于超过 core 的多余空闲线程**。
- **`Executors` 工厂方法有坑**：`newFixedThreadPool`/`newSingleThreadExecutor` 用 `LinkedBlockingQueue`（**无界**），任务堆积会 OOM；`newCachedThreadPool` 的 `maximumPoolSize = Integer.MAX_VALUE`（**无上限**），突发流量会打爆。推荐直接 `new ThreadPoolExecutor(...)` 显式指定队列与拒绝策略。
- **`newWorkStealingPool`** 用 `ForkJoinPool`，适合 CPU 密集的分治任务（`RecursiveTask`），不适合 IO 密集。
- **拒绝策略**：`AbortPolicy`（默认，抛 `RejectedExecutionException`）、`CallerRunsPolicy`（调用者线程执行，形成反压）、`DiscardPolicy`（静默丢弃）、`DiscardOldestPolicy`（丢弃最老的，注意丢的是队列头而非当前任务）。
- **核心数怎么选**：IO 密集型 ≈ `2N`（N = CPU 核数，含少量 buffer），CPU 密集型 ≈ `N+1`；再配合压测调整。**线程池是“限流 + 资源池”，不是“越多越快”**。

### 6.2 实测：三条队列规则（`logs/threadpool.out`）

配置 `corePoolSize=2, maximumPoolSize=4, ArrayBlockingQueue(2)`，提交 8 个任务：

```text
=== 1. corePoolSize=2 max=4 queue=2, 提交 8 个任务 ===
  提交任务 1 -> poolSize=1 queue=0
  提交任务 2 -> poolSize=2 queue=0
  提交任务 3 -> poolSize=2 queue=1
  提交任务 4 -> poolSize=2 queue=2
  提交任务 5 -> poolSize=3 queue=2
  提交任务 6 -> poolSize=4 queue=2
  提交任务 7 -> 被拒绝(RejectedExecutionException), poolSize=4 queue=2
  提交任务 8 -> 被拒绝(RejectedExecutionException), poolSize=4 queue=2
  任务 1 在 worker-1 执行, poolSize=4
  任务 5 在 worker-3 执行, poolSize=4
  任务 2 在 worker-2 执行, poolSize=4
  任务 6 在 worker-4 执行, poolSize=4
  任务 3 在 worker-1 执行, poolSize=2
  任务 4 在 worker-3 执行, poolSize=1
=== 1 结束 ===
```

**逐行对照三条规则**：

| 提交 | poolSize | queue | 依据的规则 |
|---|---|---|---|
| 1 | 1 | 0 | 规则 1：运行 0 < core 2 → 新建线程（不入队） |
| 2 | 2 | 0 | 规则 1：运行 1 < core 2 → 新建线程 |
| 3 | 2 | 1 | 规则 2：运行 2 = core → **入队**（不新建） |
| 4 | 2 | 2 | 规则 2：继续入队，队列已满（容量 2） |
| 5 | 3 | 2 | 规则 3：入队失败 → 新建线程（未超 max=4） |
| 6 | 4 | 2 | 规则 3：继续新建线程，达到 max=4 |
| 7、8 | 4 | 2 | 规则 3：新建会超 max=4 → **拒绝** |

**结论**：`poolSize` 与 `queue` 的变化完全符合官方三条规则。注意任务 3、4（先入队的）在任务 5、6（后新建线程的）**之后**才执行完——这是队列满后才扩容的正常顺序，不违反 FIFO。

### 6.3 实测：`allowCoreThreadTimeOut` 与非核心线程回收

```text
=== 2. allowCoreThreadTimeOut(true), keepAlive=1s ===
  提交后 poolSize=2
  空闲 2.5s 后 poolSize=0 (核心线程也超时回收)
```

- 默认（不开 `allowCoreThreadTimeOut`）：`poolSize` 只降到 `corePoolSize`，核心线程常驻；
- 开 `allowCoreThreadTimeOut(true)`：空闲超过 `keepAliveTime` 后核心线程也回收，`poolSize` 可降到 **0**。适合流量波动大的场景（省资源）。

### 6.4 实测：`newFixedThreadPool` 与 `newSingleThreadExecutor`

```text
=== 3. Executors.newFixedThreadPool(3), 无界队列 ===
  pool-2-thread-1 / pool-2-thread-3 / pool-2-thread-2 / ...（10 个任务用 3 个线程交错执行）

=== 4. newSingleThreadExecutor 顺序执行 ===
  pool-3-thread-1 (5 次全是同一个线程名)
```

> `newSingleThreadExecutor` 保证**同一时刻只有一个线程**顺序执行，等价于“单线程队列”，适合必须保序的任务（如写文件、按序发 MQ）。底层是 `corePoolSize=1, maximumPoolSize=1, LinkedBlockingQueue`（无界）。

### 6.5 线程池参数与拒绝策略速查

| 参数 | 含义 | 默认值 |
|---|---|---|
| `corePoolSize` | 常驻线程数（空闲也保留，除非 `allowCoreThreadTimeOut`） | 必须指定 |
| `maximumPoolSize` | 线程数上限（含 core） | 必须指定；≥ core |
| `keepAliveTime` | 多余空闲线程的存活上限 | 必须指定（仅对非 core 线程） |
| `workQueue` | 工作队列；core 线程忙时任务先入此队列 | `ArrayBlockingQueue`/`LinkedBlockingQueue`/`SynchronousQueue` |
| `threadFactory` | 创建线程（命名、优先级、守护性） | `DefaultThreadFactory` |
| `handler` | 拒绝策略 | `AbortPolicy` |

| 队列 | 适用 | 行为 |
|---|---|---|
| `ArrayBlockingQueue(n)` | 有界、限流 | 满则触发规则 3；`LinkedBlockingQueue()` 默认容量 `Integer.MAX_VALUE`（无界坑） |
| `LinkedBlockingQueue(n)` | 有界、限流 | 同上，链表实现 |
| `SynchronousQueue` | 不存任务，直接交接 | 任务必须立即被接手，否则触发拒绝；`newCachedThreadPool` 用它 |

### 6.6 拒绝策略对照

| 策略 | 行为 | 适用 |
|---|---|---|
| `AbortPolicy` | 抛 `RejectedExecutionException` | 需要显式感知过载（默认） |
| `CallerRunsPolicy` | 由提交任务的线程自己执行 | 形成反压，削峰但不丢任务 |
| `DiscardPolicy` | 静默丢弃当前任务 | 可丢的任务（如批量统计） |
| `DiscardOldestPolicy` | 丢弃队列头任务，再尝试入队 | 只要最新数据的场景 |

**生产建议**：自定义 `RejectedExecutionHandler`，在拒绝时打点 + 降级 + 落盘重试，而不是裸用默认。

### 6.7 自检清单

- [ ] 能默写线程池三条队列规则并说明每条对应的行为
- [ ] 能说出 `corePoolSize` 线程为何默认不超时，以及 `allowCoreThreadTimeOut` 的作用
- [ ] 能说出 4 种拒绝策略的行为差异
- [ ] 能指出 `Executors` 工厂的无界队列/无上限坑
- [ ] 能给一个 IO 密集型服务算线程池大小并说明依据

---

## 第 7 章 锁与同步器

### 7.1 结论要点

- **`synchronized` vs `ReentrantLock`**：`synchronized` 是 JVM 内建（monitor），自动释放（异常也释放），JIT 可做锁消除/粗化/偏向锁（JDK 15 起偏向锁废弃，JEP 374）；`ReentrantLock` 基于 AQS，支持**可中断、超时、公平、多 `Condition`、tryLock**。默认（`ReentrantLock(false)`）是**非公平**锁，`new ReentrantLock(true)` 才是公平锁。
- **AQS（`AbstractQueuedSynchronizer`）**：绝大多数 `synchronized` 之外的并发工具（`ReentrantLock`、`Semaphore`、`CountDownLatch`、`ThreadPoolExecutor` 的 Worker）都继承它。核心是两个 `volatile int state` + 一个 CLH 等待队列；获取锁失败就构造节点入队并 `LockSupport.park()`。
- **`Semaphore`（信号量）**：维护许可数；`acquire()` 无许可则等待，`release()` 归还。用于限流（如“最多 50 个下载任务同时跑”）。
- **`CountDownLatch`（一次性）**：`countDown()` 递减到 0，`await()` 阻塞到 0。用于“等 N 个任务全部完成”。**用完不能复用**。
- **`CyclicBarrier`（可复用、自同步）**：N 个线程互相等待到同一点（`await()`），都到齐才一起放行，到齐后可 `reset()` 复用。用于“分批处理”。
- **`Phaser`（多阶段、动态注册）**：`arriveAndAwaitAdvance()` 到达当前阶段，所有注册者到齐进入下一阶段，运行期可注册/注销参与者。比 `CyclicBarrier` 更灵活。
- **`Thread` 的 `interrupt()`**：不真正中断线程，而是设置中断标志；`sleep/wait/join/park` 会被打断并抛 `InterruptedException`（同时**清除**中断标志）。协作式中断是 Java 的标准做法。

### 7.2 实测：公平锁 / 可重入 / `tryLock` 超时（`logs/locks.out`）

```text
=== 4. 公平锁 vs 非公平锁 ===
  公平锁 isFair=true 非公平锁 isFair=false
  公平锁: 等待线程按 FIFO 排队; 非公平锁: 新线程可插队(吞吐更高但可能饿死)

=== 5. ReentrantLock 可重入 ===
  lock 两次, holdCount=2, 需 unlock 2 次

=== 6. tryLock(timeout) 超时 ===
  100ms 后 tryLock 返回 false, 耗时 100 ms (锁被另一线程持有, 预期 false)
```

**要点**：
- `isFair()` 反映构造参数；`new ReentrantLock()` 默认非公平；
- **可重入**：同一线程多次 `lock()` 后 `getHoldCount()==2`，需要同等次数的 `unlock()` 才真正释放；
- `tryLock(timeout, unit)` 在超时时间内拿不到锁返回 `false`（不抛异常），本实验实测耗时恰为 100 ms、返回 `false`。生产用法：“尝试一下，拿不到就走降级/返回默认值”，避免线程长期阻塞。

### 7.3 `ReentrantLock` vs `synchronized` 对照

| 维度 | `synchronized` | `ReentrantLock` |
|---|---|---|
| 实现 | JVM 内建 monitor（字节码 `monitorenter/exit`） | AQS（`state` + CLH 队列 + `LockSupport`） |
| 释放 | 自动（异常也释放） | 必须 `finally { unlock(); }` |
| 公平性 | 非公平 | 可选公平/非公平 |
| 可中断/超时 | 不可（`wait` 可中断） | `lockInterruptibly()` / `tryLock(timeout)` |
| 条件变量 | 单个等待队列（`wait/notify`） | 多个 `Condition` |
| 性能 | JDK 6 后优化良好，一般够用 | 复杂场景更灵活 |
| 推荐 | 首选 | 需要上述高级特性时 |

### 7.4 `Condition`：多条件等待（`wait/notify` 的精细版）

```java
// 一个锁配两个条件: 生产者等"不空"、消费者等"不空", 互不唤醒
ReentrantLock lock = new ReentrantLock();
Condition notEmpty = lock.newCondition();
Condition notFull  = lock.newCondition();
lock.lock();
try {
    notEmpty.await();      // 只释放 notEmpty 的等待线程
    ...
    notFull.signal();
} finally { lock.unlock(); }
```

> `Object.wait/notify` 只有一个等待队列，生产者会误唤醒生产者；`Condition` 把等待线程分成多个队列，可精确唤醒。

### 7.5 同步器选型

| 需求 | 用哪个 | 关键方法 |
|---|---|---|
| 等 N 个任务完成 | `CountDownLatch` | `await()` / `countDown()` |
| N 个线程汇合再一起走 | `CyclicBarrier` | `await()` / `reset()` |
| 多阶段、动态参与者 | `Phaser` | `arriveAndAwaitAdvance()` |
| 限并发数 | `Semaphore` | `acquire(n)` / `release(n)` |
| 单值读写协调 | `ReadWriteLock` | `readLock()` / `writeLock()` |
| 生产者-消费者 | `BlockingQueue` | `put()` / `take()` |
| 原子操作 | `AtomicLong` / `LongAdder` | `incrementAndGet()` / `increment()` |

### 7.6 自检清单

- [ ] 能画出 `ReentrantLock`/`Semaphore`/`CountDownLatch` 继承自 AQS 的关系
- [ ] 能说出公平锁与非公平锁的差异与代价
- [ ] 能说出可重入的实现要点（`holdCount`）与 `unlock` 次数要求
- [ ] 能区分 `CountDownLatch`、`CyclicBarrier`、`Phaser` 的适用场景
- [ ] 能说清 `tryLock(timeout)` 的返回值与生产用途

---
## 第 8 章 原子类与并发集合

### 8.1 结论要点

- **原子类基于 CAS**：`AtomicInteger`/`AtomicLong`/`AtomicReference`/`AtomicBoolean` 用 `Unsafe`/`VarHandle` 的 `compareAndSet` 实现无锁更新；`AtomicIntegerFieldUpdater`/`AtomicReferenceFieldUpdater` 可对已有字段做原子更新（对象须 `volatile` 字段）。
- **`LongAdder`/`DoubleAdder`（分段累加）**：把竞争分散到多个 Cell，`sum()` 非强一致但高并发吞吐高，适合“计数”场景（如 QPS、请求计数）。`AtomicLong` 适合“读多、需要强一致快照”的场景（如 ID 生成器）。
- **`ConcurrentHashMap`**：JDK 8+ 用 CAS + 桶头节点 `synchronized`（无分段锁）；`computeIfAbsent` **整个方法调用原子执行**，key 不存在时映射函数**恰好调用一次**，计算期间其它线程的更新可能被阻塞，故计算应**短小简单**，且映射函数**不得**修改本 map。
- **`CopyOnWriteArrayList`**：写时复制整个底层数组，读（含迭代）不加锁、无 `ConcurrentModificationException`；写代价 O(n)。适合“读远多于写”（配置列表、监听器列表）。
- **`BlockingQueue`**：线程安全队列，`put` 满则阻塞、`take` 空则阻塞。`ArrayBlockingQueue`（有界）与 `LinkedBlockingQueue`（可无界）是线程池工作队列常用；`SynchronousQueue` 零容量；`LinkedTransferQueue` 有 `transfer`（直接交接）。
- **`ConcurrentSkipListMap`/`ConcurrentSkipListSet`**：跳表，线程安全且**按键有序**，优于 `synchronized TreeMap`（JDK 25 包文档原话）。

### 8.2 实测：`computeIfAbsent` 原子性（`logs/collections.out`）

```text
=== 1. ConcurrentHashMap.computeIfAbsent 原子性 ===
  参与线程=8, map.size=1, 映射函数实际调用次数=1
```

```java
ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
AtomicLong fnCalls = new AtomicLong();
// 8 个线程同时抢同一个 key
map.computeIfAbsent("key", k -> { fnCalls.incrementAndGet(); sleep(20); return 1; });
// map.size=1, fnCalls.get()=1  -> 只有一次真正计算, 其余线程等待复用结果
```

**结论**：8 个线程同时调 `computeIfAbsent("key", ...)`，映射函数只执行 **1 次**，`map.size` 为 1。这正是“初始化缓存/去重”的原子做法——**不要用 `get` 判空再 `put` 的 check-then-act**（会重复计算并覆盖）。

### 8.3 实测：并发累加正确性与吞吐（`logs/collections.out`）

```text
=== 2. 8 线程 x 1000000 次累加: 正确性核对 ===
  ConcurrentHashMap.merge: 872 ms, 结果=8000000
  synchronized + HashMap : 606 ms, 结果=8000000

=== 4. LongAdder vs AtomicLong (8 线程 x 1000000) ===
  LongAdder : 42 ms, sum=8000000
  AtomicLong: 89 ms, sum=8000000
```

| 场景 | 结果 | 备注 |
|---|---|---|
| `ConcurrentHashMap.merge` | 8,000,000 正确 | 单 key 竞争下 CAS/锁开销大，本机反而比加锁 HashMap 慢 |
| `synchronized + HashMap` | 8,000,000 正确 | 单 key 竞争时单锁更简单，本机更快 |
| `LongAdder` | 8,000,000，42 ms | 分段累加，高并发吞吐高 |
| `AtomicLong` | 8,000,000，89 ms | CAS 竞争激烈，约慢 2 倍 |

> **注意**：`ConcurrentHashMap.merge` 本机比 `synchronized+HashMap` 慢，是因为**8 线程都抢同一个 key**、`merge` 在该桶上串行 + CAS 重试；而 `synchronized` 是单锁进入临界区。这**不代表** `ConcurrentHashMap` 不优——真实多 key 场景下 CHM 允许并行写，优势明显。**结论：选型要结合“key 分布”**。

### 8.4 实测：`CopyOnWriteArrayList` 迭代期修改（`logs/collections.out`）

```text
=== 3. CopyOnWriteArrayList 写时复制 ===
  迭代器可见: 1 2 | 实际列表: [1, 2, 3]
```

```java
CopyOnWriteArrayList<Integer> cow = new CopyOnWriteArrayList<>();
cow.add(1); cow.add(2);
Iterator<Integer> it = cow.iterator();
cow.add(3);           // 迭代期间修改, 不抛异常
while (it.hasNext()) it.next();  // 只看到 1 2
```

**结论**：迭代器在创建时引用当时底层数组的快照，之后 `add(3)` 复制出新数组，迭代器仍看旧快照 `[1,2]`。**读不加锁、无 fail-fast**，适合读多写少的共享列表。

### 8.5 原子类速查

```java
AtomicInteger ai = new AtomicInteger(0);
ai.incrementAndGet();          // 先增后取
ai.getAndIncrement();          // 先取后增
ai.compareAndSet(1, 2);        // CAS: 期望1则更新为2
ai.updateAndGet(x -> x + 5);   // 函数式更新(可带复杂逻辑)
ai.accumulateAndGet(10, Integer::sum);

LongAdder adder = new LongAdder();
adder.increment(); adder.add(5); adder.sum();  // sum 非强一致
```

### 8.6 自检清单

- [ ] 能说出 CAS 与 `LongAdder` 分段累加的原理
- [ ] 能解释 `computeIfAbsent` 为什么是“初始化缓存”的原子做法，并指出 check-then-act 的错
- [ ] 能说明 `ConcurrentHashMap` 与 `synchronized HashMap` 在单 key vs 多 key 场景的差异
- [ ] 能说清 `CopyOnWriteArrayList` 迭代快照的语义
- [ ] 能选对 `BlockingQueue` 各实现

---

## 第 9 章 CompletableFuture 与异步

### 9.1 结论要点

- **CompletableFuture** 实现了 `Future` + `CompletionStage`，用**回调式**组合取代手动 `get()` 轮询。它把“异步计算”表达成一系列可组合的阶段。
- **两类方法**：`Async` 结尾的方法（`supplyAsync`/`thenApplyAsync`/`thenCombineAsync`...）在**指定/默认的线程池**执行后续阶段；不带 `Async` 的方法在当前完成线程上继续（同步执行）。不带 `Async` 的方法默认用 **`ForkJoinPool.commonPool()`** 作为异步源（`supplyAsync` 用默认执行器）。
- **结果获取**：`join()` 返回结果，异常完成时抛**未检查**的 `CompletionException`（cause 为底层异常）；`get()` 抛受检 `ExecutionException`。`CancellationException` 若被取消。
- **异常传播**：`exceptionally(fn)` 把异常转成值；`handle(biFn)` 无论成功/失败都回调；`whenComplete(biConsumer)` 不吞异常。**`exceptionally` 之后链路就“痊愈”了**。
- **组合**：`thenApply`（映射）、`thenCompose`（扁平化，返回新的 stage）、`thenCombine`（两个合并）、`allOf`（等全部，返回 `CompletableFuture<Void>`）、`anyOf`（任一完成，返回 `Object`）。
- **超时**：`orTimeout(ms, unit)` 超时后**异常完成**（抛 `TimeoutException`，`join` 时包在 `CompletionException`）；`completeOnTimeout(value, ms, unit)` 超时后**补默认值**。两者都不中断任务本身。
- **不要阻塞主线程**：异步编排里 `join()`/`get()` 会阻塞调用线程；高吞吐场景应避免在回调里做阻塞 IO 再手动 `join`，而是继续组合。

### 9.2 实测：串行 + 异常恢复（`logs/cf.out`）

```text
=== 1. supplyAsync -> thenApply -> exceptionally ===
  阶段1 线程 ForkJoinPool.commonPool-worker-1
  阶段2 线程 ForkJoinPool.commonPool-worker-1
  阶段3 线程 ForkJoinPool.commonPool-worker-1
  最终: 结果=40
```

```java
String r = CompletableFuture.supplyAsync(() -> { ...; return 20; })
        .thenApply(x -> x * 2)
        .thenApply(x -> "结果=" + x)
        .exceptionally(e -> "异常: " + e.getMessage())
        .join();
// 结果=40
```

三个阶段都在 `ForkJoinPool.commonPool-worker-1`（同一线程）执行——`thenApply` 不带 `Async` 时在上一阶段的完成线程上**同步**执行。

### 9.3 实测：`thenCombine` / `allOf` / `anyOf`（`logs/cf.out`）

```text
=== 2. thenCombine 两个异步任务合并 ===
  a+b = 30
=== 3. allOf 等待全部 ===
  f1=1 f2=2 f3=3
=== 4. anyOf 任一完成 ===
  先返回: fast
```

```java
CompletableFuture<Integer> a = supplyAsync(() -> { sleep(100); return 10; });
CompletableFuture<Integer> b = supplyAsync(() -> { sleep(200); return 20; });
a.thenCombine(b, Integer::sum).join();        // 30

CompletableFuture.allOf(f1, f2, f3).join();   // 全部完成(返回 Void)
CompletableFuture.anyOf(slow, fast).join();   // 返回先完成者的结果 -> "fast"
```

**要点**：`thenCombine` 要求两个 stage 都完成再合并；`allOf` 等全部（适合并行请求聚合）；`anyOf` 返回最先完成者（适合“多数据源取其一/超时降级”）。

### 9.4 实测：自定义线程池 + `thenApplyAsync`（`logs/cf.out`）

```text
=== 5. 自定义线程池 thenApplyAsync ===
  源线程 cf-pool
  后续线程 cf-pool
  结果: xy
```

```java
ExecutorService pool = Executors.newFixedThreadPool(2, task -> new Thread(task, "cf-pool"));
CompletableFuture<String> cf = CompletableFuture.supplyAsync(() -> "...", pool)
        .thenApplyAsync(v -> v + "y", pool);
```

**结论**：显式传线程池，让异步链路跑在**受控的**线程池（而非 `commonPool`）。**生产必须这样做**——默认 `commonPool` 是全局共享、且 `parallelism = CPU-1`，阻塞任务多了会互相拖累。

### 9.5 实测：`orTimeout` 超时（`logs/cf.out`）

```text
=== 6. orTimeout 超时 ===
  预期超时: java.util.concurrent.TimeoutException
```

```java
CompletableFuture.supplyAsync(() -> { sleep(3000); return "done"; })
        .orTimeout(500, TimeUnit.MILLISECONDS)
        .join();   // 抛 CompletionException, cause = TimeoutException
```

**结论**：`orTimeout` 只让**这个 future** 异常完成，**不取消**底层任务（sleep 3s 的任务还会跑完）。要取消需 `cancel()`。生产里常把 `orTimeout` 与 `exceptionally` 配合实现“超时返回默认值”。

### 9.6 异步编排实战骨架

```java
public CompletableFuture<Result> load(String id) {
    CompletableFuture<User> user = CompletableFuture
            .supplyAsync(() -> userService.get(id), bizPool);
    CompletableFuture<List<Order>> orders = CompletableFuture
            .supplyAsync(() -> orderService.list(id), bizPool);
    return user.thenCombine(orders, (u, o) -> Result.of(u, o))
            .orTimeout(3, TimeUnit.SECONDS)
            .exceptionally(e -> Result.fallback(id));   // 超时/异常 -> 降级
}
```

### 9.7 自检清单

- [ ] 能说出 `join()` 与 `get()` 的异常类型差异
- [ ] 能说出带 `Async` 与不带 `Async` 的方法的执行线程差异
- [ ] 能说出 `exceptionally`/`handle`/`whenComplete` 的区别
- [ ] 能说清 `orTimeout` 不取消任务的语义
- [ ] 能用 `thenCombine`/`allOf`/`anyOf` 写出并行聚合

---
## 第 10 章 虚拟线程

### 10.1 结论要点

- **JEP 444（JDK 21 正式）**：虚拟线程是 `java.lang.Thread` 的实例，由 **Java 运行时（JVM）** 调度，而不是操作系统。虚拟线程**所需资源少**，一个 JVM 可支持**数百万**个；适合“大部分时间阻塞（等待 IO）”的任务，**不适合**长期 CPU 密集型任务（`Thread` javadoc 原文）。
- **carrier 线程**：虚拟线程用**少量平台线程作为 carrier**。锁与 IO 是 carrier 可能从一个虚拟线程重新调度到另一个的示例；虚拟线程内代码**感知不到**底层 carrier，`Thread.currentThread()` 始终返回虚拟线程对象。
- **特性**：虚拟线程默认**无名字**（`getName()` 返回空串，若未设置）；是**守护线程**（不阻止 JVM 关闭）；**固定优先级**不可改。默认不设名字时，用 `Thread.ofVirtual().name("...")` 便于排查。
- **JEP 491（JDK 24）**：让 `synchronized` 不再“钉住”虚拟线程——此前在 `synchronized` 块里阻塞会占用 carrier，可能耗尽 carrier 池；JDK 24 起 `synchronized` 与 `ReentrantLock` 对虚拟线程同样友好（native 方法/JNI 仍可能钉住）。
- **不要池化**：虚拟线程创建便宜，按任务创建、用完即弃；`ThreadLocal` 在虚拟线程里可用，但海量虚拟线程 + `ThreadLocal` 可能造成内存压力（JEP 444 说明虚拟线程始终支持 thread-local）。
- **调度器可观测**：`jcmd <pid> Thread.vthread_scheduler`、`Thread.vthread_pollers`、`Thread.dump_to_file` 可导出虚拟线程转储（JDK 25 `jcmd help` 实测存在）。
- **创建方式**：`Thread.ofVirtual().start(runnable)`、`Thread.startVirtualThread(runnable)`、`Executors.newVirtualThreadPerTaskExecutor()`。`ExecutorService` 在 JDK 19+ 实现 `AutoCloseable`，`try-with-resources` 关闭时等待所有任务完成。

### 10.2 实测：1 万个虚拟线程模拟 100ms IO（`logs/virtual-thread.out`）

```text
=== 1. 10000 个虚拟线程, 每个模拟 100ms IO ===
  完成=10000, 耗时 159 ms
  JVM 当前线程总数(含 carrier+平台): 25

=== 3. 虚拟线程调度器状态 ===
  100 个虚拟线程都在 sleep(2s), 但活跃 carrier 线程极少
```

```java
try (var ex = Executors.newVirtualThreadPerTaskExecutor()) {
    for (int i = 0; i < 10_000; i++) {
        ex.submit(() -> { Thread.sleep(Duration.ofMillis(100)); return null; });
    }
}   // try-with-resources 关闭时等待所有任务
```

**解读**：10,000 个任务各等 100ms，**总共 159ms** 跑完；全程 JVM 线程数仅 **25** 个左右（carrier 很少，远小于 10,000）。而如果用 `newFixedThreadPool(200)`，至少需要 50 轮、约 5 秒。这就是虚拟线程“阻塞时让出 carrier、海量并发”的威力。

### 10.3 适用与不适用

| 场景 | 适合虚拟线程？ | 说明 |
|---|---|---|
| HTTP 客户端调用（等待网络） | ✅ | 阻塞让出 carrier，海量并发 |
| 数据库访问（等待连接/查询） | ✅ | 同上 |
| 文件/IO 等待 | ✅ | 阻塞型 |
| 纯计算（CPU 密集） | ❌ | 不增加吞吐，反增调度开销 |
| 短任务、高并发 | ✅ | 创建便宜 |
| 大量使用 `ThreadLocal` | ⚠️ | 注意内存压力；JDK 25 `ScopedValue` 是更轻量替代 |
| `synchronized` 阻塞 | ✅ | JDK 24 JEP 491 已解决钉住问题 |
| JNI/native 阻塞 | ❌ | 仍可能钉住 carrier |

### 10.4 创建方式与排查

```java
Thread.ofVirtual().start(() -> System.out.println("vt"));   // 无返回, 不 join
Thread v = Thread.ofVirtual().name("my-vt").start(...);      // 命名便于排查
Thread.startVirtualThread(() -> { ... });                    // 便捷静态方法

try (var ex = Executors.newVirtualThreadPerTaskExecutor()) { // 每任务一个虚拟线程
    ex.submit(() -> { ... });
}
```

```powershell
# 观察虚拟线程调度器(JDK 21+)
jcmd <pid> Thread.vthread_scheduler
jcmd <pid> Thread.vthread_pollers
jcmd <pid> Thread.dump_to_file -format=json threads.json
```

### 10.5 自检清单

- [ ] 能说出虚拟线程由谁调度、carrier 线程的角色
- [ ] 能说出 JEP 444 适用/不适用场景与原因
- [ ] 能说出 JEP 491 解决了什么问题
- [ ] 知道为何不要池化虚拟线程
- [ ] 会用 `Thread.ofVirtual()` 与 `newVirtualThreadPerTaskExecutor()` 创建

---

## 第 11 章 IO 与 NIO

### 11.1 结论要点

- **BIO/NIO/AIO 三模型**：BIO 阻塞、一连接一线程（线程浪费）；NIO 非阻塞、一线程多连接（`Selector` 多路复用）；AIO（JDK 7+，`AsynchronousChannel`）基于回调，适合大量长连接但编程复杂。**Java 后端主流是 NIO**（Netty/Spring WebFlux 均基于 NIO）。
- **`java.nio.channels` 包文档（JDK 25）**：`Selector` 是 **selectable channel 的多路复用器**；selectable channel 可置于**非阻塞模式**；注册时指定“待测试的 I/O 操作集合”，返回 `SelectionKey` 表示该注册。**要注册到 Selector，channel 必须是非阻塞**（`IllegalBlockingModeException` 否则）。
- **`Buffer` 四个状态**：`position`（当前读写位置）、`limit`（读模式下是有效数据末尾，写模式下是容量）、`capacity`（固定）、`mark`（重置标记）。`flip()` 从写转读（`limit=position, position=0`），`clear()` 复位为写（`position=0, limit=capacity`），`compact()` 保留未读数据。实测见 11.3。
- **零拷贝**：`FileChannel.transferTo(position, count, WritableByteChannel)` 利用 OS 的 `sendfile`/`copy_file_range`，数据在内核态直接传输，避免用户态缓冲拷贝。实测：50MB 文件 BIO 拷贝 131ms，`transferTo` 90ms（约快 1.5x）。
- **Selector 选择三步骤**（JDK 25 `Selector` javadoc）：① 移除 cancelled-key 集中的 key 并注销 channel；② 向 OS 查询每个 channel 的就绪状态；③ 就绪的 channel 的 key 加入 selected-key 集，ready set 置为“新就绪的操作”（已在该集合的则按位并入）。每次 `select()` 后要**遍历 `selectedKeys()` 并用 `it.remove()` 移除**，否则会重复处理。
- **`SelectionKey` 的兴趣集**：`OP_ACCEPT`（服务端接受）、`OP_CONNECT`（客户端连接）、`OP_READ`、`OP_WRITE`。就绪集 `readyOps()` 是 `select()` 更新后的。

### 11.2 实测：非阻塞 NIO 回显服务器（`logs/nio-echo.out`）

```text
=== 非阻塞 NIO 回显服务器: 端口 19090 ===
  accept: /127.0.0.1:50064
  read(19B): hello-from-client-1
  client got: echo:hello-from-client-1
  accept: /127.0.0.1:50065
  accept: /127.0.0.1:50066
  read(19B): world-from-client-2
  client got: echo:world-from-client-2
  read(17B): multi-plex-test-3
  client got: echo:multi-plex-test-3
  close: /127.0.0.1:50064
  服务器停止, 回显次数=3
```

```java
Selector selector = Selector.open();
ServerSocketChannel server = ServerSocketChannel.open();
server.bind(new InetSocketAddress(port));
server.configureBlocking(false);                       // 必须非阻塞
server.register(selector, SelectionKey.OP_ACCEPT);

while (...) {
    int n = selector.select(200);                      // 阻塞直到有就绪或超时
    Iterator<SelectionKey> it = selector.selectedKeys().iterator();
    while (it.hasNext()) {
        SelectionKey key = it.next();
        it.remove();                                   // 必须移除, 否则重复处理
        if (key.isAcceptable()) {
            SocketChannel sc = server.accept();
            sc.configureBlocking(false);
            sc.register(selector, SelectionKey.OP_READ);
        } else if (key.isReadable()) {
            SocketChannel sc = (SocketChannel) key.channel();
            // 读 + 回显
        }
    }
}
```

**要点**：一个线程 + 一个 `Selector` 同时处理**多个客户端连接**（多路复用）；accept 出来的 `SocketChannel` 也要 `configureBlocking(false)` 才能注册 `OP_READ`；`it.remove()` 是必须的。这就是 Netty 的 `EventLoop`（NioEventLoop）核心循环模型。

### 11.3 实测：`ByteBuffer` 状态（`logs/fileio.out`）

```text
=== 2. ByteBuffer 基础(filp/clear/compact) ===
  写入3字节: pos=3 limit=10 cap=10
  flip 后: pos=0 limit=3 (读模式)
  读取: a b c
  clear 后: pos=0 limit=10 (复位为写模式)
```

```java
ByteBuffer buf = ByteBuffer.allocate(10);
buf.put((byte)'a'); buf.put((byte)'b'); buf.put((byte)'c');   // pos=3
buf.flip();       // 写转读: limit=pos(3), pos=0
buf.get();        // 读取
buf.clear();      // 复位写: pos=0, limit=capacity(10)
```

**记法**：`flip` 是“写完要读时翻过来”，`clear` 是“读完要写时复位”，`compact` 是“只保留未读部分再写”。`ByteBuffer` 还有 `duplicate()`/`asReadOnlyBuffer()`/`slice()`（`slice` 共享内容、独立 position）。

### 11.4 实测：零拷贝 `transferTo`（`logs/fileio.out`）

```text
=== 生成测试文件 50MB: 50 MB ===
  BIO  拷贝(8KB 缓冲区): 131 ms, 大小 50 MB
  NIO  transferTo(零拷贝): 90 ms, 大小 50 MB
```

```java
try (FileChannel in = FileChannel.open(src);
     FileChannel out = FileChannel.open(dst, CREATE, WRITE, TRUNCATE_EXISTING)) {
    long pos = 0, size = in.size();
    while (pos < size) pos += in.transferTo(pos, size - pos, out);  // 零拷贝
}
```

**结论**：50MB 文件，`transferTo`（零拷贝，走 OS `sendfile`）比 BIO 8KB 缓冲拷贝快约 1.5x，且不占用户态缓冲。**注意**：`transferTo` 的返回值是实际传输字节数，可能小于剩余，要循环。

### 11.5 BIO vs NIO vs AIO

| 模型 | 阻塞 | 线程模型 | 典型 | 说明 |
|---|---|---|---|---|
| BIO | 阻塞 | 一连接一线程 | 传统 Servlet（Tomcat 老版本） | 线程多、上下文切换成本高 |
| NIO | 非阻塞 | 一线程多连接（Selector） | Netty、Spring WebFlux | 高并发、回调/事件驱动 |
| AIO | 非阻塞 | 回调（CompletableFuture） | `AsynchronousFileChannel` | 编程复杂，较少用 |

### 11.6 Netty 概览（第 11 章扩展，不展开）

- Netty 是 NIO 封装框架：`EventLoopGroup`（boss/worker）、`NioEventLoop`（复用 Selector 循环）、`ChannelPipeline`（`ChannelHandler` 责任链）、`ByteBuf`（比 `ByteBuffer` 更好用的缓冲区，支持池化/引用计数）、`ChannelFuture`（异步结果）。
- 面试常问：**Netty 的零拷贝**（`CompositeByteBuf` 逻辑合并 + `FileRegion` 传输）、**内存泄漏**（`ByteBuf` 要 `release`/`ReferenceCountUtil.release`）、**粘包拆包**（`LengthFieldBasedFrameDecoder`）。
- 本 lab 不深入 Netty；后续 `netty-lab` 单独覆盖。

### 11.7 自检清单

- [ ] 能画出 BIO/NIO/AIO 的线程模型差异
- [ ] 能说清 `Buffer` 的 `position`/`limit`/`capacity` 与 `flip`/`clear`/`compact`
- [ ] 能写出 Selector 循环骨架并说明为什么必须 `it.remove()`
- [ ] 能说出 `transferTo` 零拷贝的原理与适用场景
- [ ] 能说出 Netty 的 `EventLoop`/`ChannelPipeline`/`ByteBuf` 三个核心概念

---
## 第 12 章 现代语言特性

### 12.1 结论要点

- **`record`（JEP 395，JDK 16 正式）**：不可变值类型，自动生成**紧凑构造器、`accessor`、`equals`/`hashCode`、`toString`**。字段都是 `final`。适合 DTO/值对象/聚合结果。`record Point(int x, int y)` 生成 `x()`/`y()`。可自定义紧凑构造器做校验。
- **`sealed`（JEP 409，JDK 17 正式）**：限制接口/类的允许子类，`sealed interface Shape permits Circle, Rect {}`；子类必须 `final`/`sealed`/`non-sealed`。配合模式匹配 switch 实现**穷尽性检查**（编译器能确认所有分支已覆盖）。
- **模式匹配 `instanceof`（JEP 394，JDK 16 正式）**：`if (o instanceof String s && s.length() > 3)`，声明并绑定变量，省去强制转换。
- **模式匹配 `switch`（JEP 441，JDK 21 正式）**：`switch (shape) { case Circle c -> ...; case Rect r -> ...; }`；对 `sealed` 类型可**穷尽**（无需 `default`）。
- **`switch` 表达式（JEP 361，JDK 14 正式）**：箭头语法 `case 1,2,3 -> "workday"`，`switch` 作为表达式返回值，无 fall-through。
- **文本块（JEP 378，JDK 15 正式）**：`"""..."""` 多行字符串，用于 JSON/SQL/HTML；自动处理缩进与转义。
- **其它**：`instanceof` 模式匹配可**否定**（`!`）、`case null`（JEP 441 支持 `case null`）、`@Deprecated` forRemoval、`var`（JDK 10，局部类型推断）。

### 12.2 实测：record（`logs/modern.out`）

```text
=== 1. record ===
  User[name=Alice, age=30], name()=Alice, age()=30
  equals=true, hashCode=true
```

```java
record User(String name, int age) {}
User u = new User("Alice", 30);
User u2 = new User("Alice", 30);
System.out.println(u);            // User[name=Alice, age=30]
System.out.println(u.name());     // Alice (accessor, 不是 getName)
System.out.println(u.equals(u2)); // true (值相等)
```

**要点**：`record` 的 accessor 是 `name()` 而非 `getName()`；`equals` 是**值相等**（逐字段），所以两个内容相同的 record 相等且 `hashCode` 相同。`record` 自动实现 `Serializable`？——**默认不实现**，需显式 `implements Serializable`（但 `record` 已隐式是 `final`）。

### 12.3 实测：sealed + 模式匹配 switch（`logs/modern.out`）

```text
=== 3. switch 模式匹配(sealed) ===
  12.566370614359172
  12.0
  0.0
```

```java
sealed interface Shape permits Circle, Rect, Point {}
record Circle(double r) implements Shape {}
record Rect(double w, double h) implements Shape {}
record Point(double x, double y) implements Shape {}

static double area(Shape s) {
    return switch (s) {                       // 模式匹配 switch
        case Circle c -> Math.PI * c.r() * c.r();
        case Rect r -> r.w() * r.h();
        case Point p -> 0.0;                  // 因 sealed 穷尽, 无需 default
    };
}
```

**要点**：`sealed` + 模式匹配 switch 让编译器检查**所有子类都已覆盖**；若新增一个 `Shape` 子类而忘记加 case，编译器会报错（非穷尽）。这是“代数数据类型（ADT）+ 穷尽性”的 Java 实现，常与 DDD 的状态/策略枚举配合。

### 12.4 实测：`instanceof` 模式匹配与文本块（`logs/modern.out`）

```text
=== 2. instanceof 模式匹配 ===
  字符串长度>3: hello
=== 4. switch 表达式(箭头语法) ===
  day=3 -> workday
=== 5. 文本块 text block ===
{
  "name": "java-core",
  "version": 25
}
```

```java
Object o = "hello";
if (o instanceof String s && s.length() > 3) System.out.println("  " + s);  // hello

int day = 3;
String name = switch (day) { case 1,2,3 -> "workday"; case 6,7 -> "weekend"; default -> "unknown"; };

String json = """
        { "name": "java-core", "version": 25 }
        """;
```

**要点**：`instanceof` 模式匹配把“类型检查 + 强转 + 绑定变量”合成一步；文本块用 `"""` 包裹，`\` 可做换行续接，`stripTrailing()` 去掉末尾空白。

### 12.5 新特性与 JEP 对照

| 特性 | JEP | JDK 正式 |
|---|---|---|
| `switch` 表达式 | JEP 361 | 14 |
| `record` | JEP 395 | 16 |
| `instanceof` 模式匹配 | JEP 394 | 16 |
| 文本块 | JEP 378 | 15 |
| `sealed` | JEP 409 | 17 |
| 模式匹配 `switch` | JEP 441 | 21 |
| 虚拟线程 | JEP 444 | 21 |
| 字符串模板（预览） | JEP 459/465/473 | 21 起预览（未正式） |

### 12.6 自检清单

- [ ] 能说出 `record` 自动生成哪些成员，accessor 命名规则
- [ ] 能说清 `sealed` 的穷尽性检查如何配合模式匹配 switch
- [ ] 能用 `instanceof` 模式匹配绑定变量
- [ ] 能用 `switch` 表达式返回多个 case 合并的值
- [ ] 知道 `sealed` 与 `record` 常一起使用的原因（ADT）

---

## 第 13 章 实战练习与面试题

### 13.1 十个 `java-core-lab` 实验

源码在 `java-core-lab/src/main/java/corelab/`，运行 `java -cp out corelab.<类名>`。编译：`javac -d out src/main/java/corelab/*.java`。

| # | 实验类 | 主题 | 关键观测 | 对应章节 |
|---|---|---|---|---|
| 1 | `ThreadPoolDemo` | 线程池三条队列规则 | `poolSize` 从 1→2→(入队)→3→4，任务 7/8 被拒绝 | 6.2 |
| 2 | `CompletableFutureDemo` | 异步编排 | 阶段都在 `commonPool-worker`；`orTimeout` 抛 `TimeoutException` | 9.2 |
| 3 | `ConcurrentCollectionsDemo` | 并发集合/原子类 | `computeIfAbsent` 函数只调 1 次；`LongAdder` 42ms vs `AtomicLong` 89ms | 8.2 |
| 4 | `CollectionsStreamDemo` | 集合/Stream | `equals`/`hashCode` 契约；Stream 惰性；并行流反而慢 | 1.3、4.2 |
| 5 | `GenericsReflectionDemo` | 泛型擦除/反射 | `getGenericSuperclass` 保留 `Integer`；擦除后取数抛 `ClassCastException` | 2.2、3.2 |
| 6 | `ModernFeaturesDemo` | record/sealed/模式匹配 | sealed switch 穷尽无 `default`；`record` 值相等 | 12.2 |
| 7 | `VirtualThreadDemo` | 虚拟线程 | 1 万虚拟线程 159ms；JVM 线程数仅 25 | 10.2 |
| 8 | `NioEchoDemo` | NIO Selector 多路复用 | 单线程处理 3 连接；`it.remove()` 必须 | 11.2 |
| 9 | `LockThreadLocalDemo` | 锁/ThreadLocal | `tryLock(100ms)` 返回 false；`synchronized` vs `ReentrantLock` | 5.4、7.2 |
| 10 | `FileIoDemo` | 零拷贝 | 50MB：BIO 131ms vs `transferTo` 90ms | 11.4 |

### 13.2 动手练习

#### 练习 1：线程池大小估算（第 4 周）
写一个模拟 IO 密集服务的 demo（每个任务 `sleep(100)` 模拟等待），用 `ThreadPoolExecutor` 分别以 `corePoolSize = CPU/2`、`CPU`、`2*CPU`、`4*CPU` 跑同一批任务，画出“线程数 vs 总耗时”曲线，验证“线程不是越多越快”。

#### 练习 2：缓存穿透的正确写法（第 8 章延伸）
用 `ConcurrentHashMap<String, CompletableFuture<V>>` 实现“同一 key 的并发请求只加载一次”（`computeIfAbsent` + future 缓存），验证并发下源函数只被调用一次。再对比“`get` 判空再 `put`”的错误写法。

#### 练习 3：生产者-消费者（第 7 章）
用 `ArrayBlockingQueue` + 2 个生产者 + 3 个消费者跑一个简单流水线；再分别用 `ReentrantLock`+`Condition` 手写实现，对比两种写法的代码量与正确性。

#### 练习 4：NIO 粘包/拆包（第 11 章扩展）
在 `NioEchoDemo` 基础上，让客户端一次写超过 1KB 的数据，观察服务器 `read` 是否一次收不完；再实现一个简单的定长/`LengthFieldBasedFrameDecoder` 思路处理。

#### 练习 5：虚拟线程 vs 平台线程池（第 10 章）
用同一批“阻塞 100ms 的任务”（比如 5000 个），分别跑 `newFixedThreadPool(100)`、`newVirtualThreadPerTaskExecutor()`，记录总耗时与峰值线程数，写一页结论。

### 13.3 高频面试题（20 题）

1. **`ArrayList` 与 `LinkedList` 区别？** 底层数组 vs 双向链表；随机访问 O(1) vs O(n)；中间插入 O(n)(要 arraycopy) vs O(1)；`ArrayList` 默认初始容量 10、扩容 1.5x。
2. **`HashMap` 的扩容与树化？** 默认容量 16、负载因子 0.75；超过 `capacity*loadFactor` 就 rehash 翻倍；链表节点 ≥8 且表长 ≥64 树化，≤6 还原。
3. **`equals` 与 `hashCode` 契约？** `equals` 相等则 `hashCode` 必相等；只重写 `equals` 会导致 `HashSet`/`HashMap` 失效（落到不同桶）。
4. **为什么重写 `equals` 必须重写 `hashCode`？** 因为哈希表先算 `hashCode` 找桶，桶不同直接判不相等。
5. **泛型擦除是什么？** JLS 4.6：`G<T>` 擦除为 `G`，类型变量擦除为其左边界；运行期无类型参数，取出时靠 `checkcast`。
6. **为什么不能 `new T()`？** 因为 `T` 运行期被擦除，无构造器信息。
7. **`List<? extends Number>` 与 `List<? super Integer>` 区别？** PECS：`? extends` 只能读（生产者），`? super` 只能写（消费者）。
8. **Stream 的惰性是什么？** 中间操作（`filter/map`）不立即执行，遇到终止操作才执行；可短路（`limit/findFirst`）。
9. **并行流什么时候快？** 元素多、每元素计算重、无共享可变状态、顺序无关；否则拆分开销可能超过收益。
10. **`synchronized` 与 `volatile` 区别？** `synchronized` 保证互斥+可见性（unlock hb 后续 lock）；`volatile` 只保证可见性与禁止重排序，不保证原子性（`i++` 仍非原子）。
11. **`volatile` 能保证 `i++` 原子吗？** 不能，`i++` 是“读-改-写”三步；需 `AtomicInteger`/`LongAdder`/`synchronized`。
12. **`ThreadLocal` 为什么内存泄漏？** key 是弱引用、value 强引用；线程池线程存活时若 key 被 GC，value 无法访问仍被引用；用 `remove()` 解决。
13. **线程池三条队列规则？** 少于 core 新建线程；达到 core 入队；入队失败新建线程，超 max 则拒绝。
14. **`newFixedThreadPool` 有什么坑？** 无界 `LinkedBlockingQueue`，任务堆积 OOM；`newCachedThreadPool` 最大线程数无上限，突发打爆。
15. **拒绝策略有哪几种？** `AbortPolicy`（抛异常）/`CallerRunsPolicy`（调用者执行）/`DiscardPolicy`（丢弃）/`DiscardOldestPolicy`（丢弃最老）。
16. **`synchronized` 与 `ReentrantLock` 区别？** 内建 vs AQS；自动释放 vs 手动；公平性；可中断/超时；多 `Condition`。
17. **`CountDownLatch`、`CyclicBarrier`、`Phaser` 区别？** 一次性等待 vs 可复用汇合 vs 多阶段动态注册。
18. **`ConcurrentHashMap` 为什么比 `synchronized HashMap` 好？** 并发集合不受单一互斥锁约束，允许并发读+大量并发写；`Hashtable`/`Collections.synchronizedMap` 靠单锁。
19. **`LongAdder` 与 `AtomicLong`？** `LongAdder` 分段累加、`sum()` 非强一致但高并发吞吐高；`AtomicLong` 强一致，适合读多/ID 生成。
20. **虚拟线程与平台线程？** 虚拟线程由 JVM 调度到少量 carrier 线程，适合 IO 密集（阻塞让出），不适合 CPU 密集；JDK 24 JEP 491 解决 `synchronized` 钉住问题。

### 13.4 自检清单

- [ ] 能复现第 6 章线程池三条规则（`poolSize`/`queue` 变化）
- [ ] 能解释并行流为什么可能比顺序流慢
- [ ] 能写出 `computeIfAbsent` 的原子缓存写法
- [ ] 能解释 `ThreadLocal` 内存泄漏与 `remove()` 时机
- [ ] 能解释零拷贝 `transferTo` 的原理

---

## 第 14 章 官方文档索引

以下链接均为 Oracle / OpenJDK 官方文档（JDK 25 主线）：

| 主题 | 官方页面 |
|---|---|
| JLS 25 首页（Java Language Specification） | <https://docs.oracle.com/javase/specs/jls/se25/html/index.html> |
| JLS 第 4 章 Types（泛型/擦除/原始类型） | <https://docs.oracle.com/javase/specs/jls/se25/html/jls-4.html> |
| JLS 第 8 章 Classes（volatile 字段、record） | <https://docs.oracle.com/javase/specs/jls/se25/html/jls-8.html> |
| JLS 第 14 章 Blocks and Statements（switch 表达式） | <https://docs.oracle.com/javase/specs/jls/se25/html/jls-14.html> |
| JLS 第 15 章 Expressions（invokedynamic、方法调用） | <https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html> |
| JLS 第 17 章 Threads and Locks（JMM/happens-before） | <https://docs.oracle.com/javase/specs/jls/se25/html/jls-17.html> |
| JVMS 25 首页 | <https://docs.oracle.com/javase/specs/jvms/se25/html/index.html> |
| JDK 25 API 规范（`java.base`） | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/module-summary.html> |
| `java.util` 包 | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/package-summary.html> |
| `java.util.concurrent` 包 | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/package-summary.html> |
| `ThreadPoolExecutor` | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ThreadPoolExecutor.html> |
| `CompletableFuture` | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CompletableFuture.html> |
| `ConcurrentHashMap` | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html> |
| `HashMap` | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/HashMap.html> |
| `java.util.stream` 包 | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/package-summary.html> |
| `java.nio.channels` 包（Selector/Channel） | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/channels/package-summary.html> |
| `java.nio.Buffer` | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/Buffer.html> |
| `java.lang.Thread`（虚拟线程） | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Thread.html> |
| `java.lang.reflect` 包 | <https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/reflect/package-summary.html> |
| JEP 395 Records | <https://openjdk.org/jeps/395> |
| JEP 409 Sealed Classes | <https://openjdk.org/jeps/409> |
| JEP 441 Pattern Matching for switch | <https://openjdk.org/jeps/441> |
| JEP 444 Virtual Threads | <https://openjdk.org/jeps/444> |
| JEP 491 Synchronize Virtual Threads without Pinning | <https://openjdk.org/jeps/491> |
| JEP 361 Switch Expressions | <https://openjdk.org/jeps/361> |
| JEP 378 Text Blocks | <https://openjdk.org/jeps/378> |
| JEP 394 Pattern Matching for instanceof | <https://openjdk.org/jeps/394> |
| OpenJDK JEP 索引 | <https://openjdk.org/jeps/0> |

> 文档编写说明：本文档依据 Oracle《Java Language Specification》Java SE 25（第 4/8/14/15/17 章）、Oracle《Java Virtual Machine Specification》Java SE 25、Oracle JDK 25 API 规范（`java.util`、`java.util.concurrent`、`java.nio`、`java.lang.reflect`、`java.lang`、`java.util.stream`）与 OpenJDK JEP 索引整理编写；写作时通过 Context7（`/websites/oracle_en_java_javase_api` 与 `/websites/oracle_javase_specs`）核对了 `ThreadPoolExecutor` 队列规则、`CompletableFuture.join`、`Selector`/`Buffer`/`Channel`、`ConcurrentHashMap.computeIfAbsent`、`HashMap` 负载因子、JLS 4.6 类型擦除、JLS 17.4 happens-before、虚拟线程等关键语义；所有实验（第 1~12 章）均在本机 JDK 25.0.2（`D:\soft\.jdks\openjdk-25.0.2`）实测，输出保存在 `java-core-lab/logs/`（`threadpool.out`、`cf.out`、`collections.out`、`collections-stream.out`、`nio-echo.out`、`virtual-thread.out`、`modern.out`、`generics.out`、`locks.out`、`fileio.out`）；性能数据（并行流、`LongAdder` vs `AtomicLong`、`synchronized` vs `ReentrantLock`、BIO vs `transferTo`）为单机单次实测，仅供量级参考，不同机器/负载结果会不同。与 `jvm-lab/docs/jvm-learning-guide.md`、`redis-lab/docs/redis-learning-guide.md`、`mysql-lab/docs/mysql-learning-guide.md`、`kafka-lab/docs/kafka-learning-guide.md` 配套使用。

---
