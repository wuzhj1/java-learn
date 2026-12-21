# Redis 由浅入深学习指南（基于 Redis 8.x 官方文档）

> 参考来源：Redis 官方文档（<https://redis.io/docs/latest/>），重点参考 Develop / Operate 两大板块以及各版本的 What's new 页面；写作时同时通过 Context7（`/redis/docs`）核对了关键命令与配置项。
> 定位：从“会用 `SET/GET`”到“懂数据结构选型、懂单线程与内存模型、会持久化与高可用、能排障与做缓存设计”的渐进式学习路线。
> 风格约定：每章先给**结论要点**，再给**可运行示例**（默认以 `redis-cli` 交互式会话展示），最后给**自检清单**；示例默认基于单机 Redis 8.x（Redis Open Source / Redis Stack 统一发行版）。
> 说明：本机环境未安装 Redis 服务与 Docker，文中命令与配置均按官方文档语法编写，**未在本机实测**；不同小版本（尤其是 8.4 之后新增的命令）请以官方命令页的 “Since” 版本标注为准。

## 目录

| 阶段 | 章节 | 你会学到 |
|---|---|---|
| 入门 | [第 0 章 版本与学习路线](#第-0-章-版本与学习路线) | Redis 8.x 关键变化、学习地图、术语 |
| 入门 | [第 1 章 Redis 快速上手](#第-1-章-redis-快速上手) | 安装启动、redis.conf、redis-cli、客户端生态 |
| 基础 | [第 2 章 核心数据结构与命令](#第-2-章-核心数据结构与命令) | String/List/Hash/Set/ZSet 与扩展类型选型 |
| 进阶 | [第 3 章 进阶特性](#第-3-章-进阶特性) | 事务、Lua 脚本、Functions、Pub/Sub、Streams、Pipeline、客户端缓存 |
| 底层 | [第 4 章 底层原理](#第-4-章-底层原理) | 单线程事件循环、RESP、对象编码、SDS、dict、listpack、跳表、rax、过期删除 |
| 核心 | [第 5 章 持久化](#第-5-章-持久化) | RDB、AOF、混合持久化、修复与备份 |
| 核心 | [第 6 章 高可用与扩展](#第-6-章-高可用与扩展) | 主从复制、Sentinel、Cluster 哈希槽与故障转移 |
| 核心 | [第 7 章 内存管理与缓存实战](#第-7-章-内存管理与缓存实战) | maxmemory、淘汰策略、bigkey/hotkey、缓存问题、分布式锁、限流 |
| 运维 | [第 8 章 运维、监控与安全](#第-8-章-运维监控与安全) | INFO、慢日志、LATENCY、CLIENT、ACL、TLS、安全基线 |
| 实战 | [第 9 章 实战练习与面试高频问答](#第-9-章-实战练习与面试高频问答) | 5 个场景演练 + 20 道高频问答 |
| 附录 | [第 10 章 官方文档索引](#第-10-章-官方文档索引) | 按主题列出官方链接 |

---

## 第 0 章 版本与学习路线

### 0.1 为什么以 Redis 8.x 为主线

- **统一发行版**：Redis 8.0 起，原 “Redis Community Edition” 更名为 **Redis Open Source**，并把过去以模块形式分发的 **JSON、Search & Query、TimeSeries、Probabilistic（Bloom 等）** 等能力合并进同一发行版——官方文档的说法是 “no modules, no fragmentation, just Redis”。安装后即可直接使用 `JSON.*`、`FT.*`、`TS.*`、`BF.*` 等命令。
- **数据结构持续演进**：8.0 引入 Vector Set（beta），8.6 新增 `allkeys-lrm`/`volatile-lrm` 淘汰策略与热 key 检测，8.8 新增 Array 类型、`INCREX`、`XNACK`，8.10 新增 Compact Hash 与 `HIMPORT`、`LMOVEM/BLMOVEM`，8.12 新增 Roaring 压缩位图、集合成员级过期（`SEXPIRE` 等）、`ZMOVE` 系列、`BLESS` 淘汰保护。
- **命令数量庞大**：核心 5 大类型 + Streams + Bitmap + GEO + HLL 已覆盖绝大多数业务；JSON/TimeSeries/Vector Set/Search 属于“同一二进制内的扩展命令组”，可按需查阅。
- **许可提示**：Redis 8.0 起采用 AGPLv3（另有 RSALv2 / SSPLv1 的双授权可选），商用前请自行确认合规性；本指南只讨论技术用法。
- **向下兼容**：绝大多数 7.x 命令与配置在 8.x 中保持兼容，但部分默认值（如小集合编码阈值、配置文件名 `redis-full.conf` 在 8.0–8.8 的拆分与 8.10 合并回单一 `redis.conf`）有变化，升级时不要照搬旧经验。

### 0.2 Redis 8.x 版本演进速览

| 版本 | 值得关注的新增/变化（官方 What's new） |
|---|---|
| 8.0 | Vector Set（beta）；`HGETEX`/`HSETEX`/`HGETDEL` 哈希字段级过期配套命令；性能大幅提升（官方称命令执行最高快 87%、复制最高快 18%）；JSON/Search/TimeSeries/Probabilistic 内置 |
| 8.2 | Stream 增强：`XDELEX`/`XACKDEL` 原子删除/确认并删除、`XADD`/`XTRIM` 新增 `KEEPREF`/`DELREF`/`ACKED`；`CLUSTER SLOT-STATS` 按槽位统计资源；`VSIM` 支持 `IN` 过滤；`BITOP` 新增 `DIFF`/`DIFF1`/`ANDOR`/`ONE` 运算；keyspace 通知新增事件类型；向量压缩与多项性能优化 |
| 8.4 | `DELEX`（按值/摘要条件删除）、`DIGEST`（XXH3 摘要）、`MSETEX`（批量设置共享过期）；分布式锁推荐写法 `DELEX key IFEQ value` 可用 |
| 8.6 | 新增淘汰策略 `allkeys-lrm` / `volatile-lrm`（最近最少修改）；热 key 检测与上报；TLS 基于证书的自动客户端认证；Stream 幂等；hash/zset 内存进一步优化 |
| 8.8 | 新 **Array** 数据结构；哈希字段级 keyspace 通知；`INCREX` 窗口计数器限流；`XNACK` 显式释放 PEL 消息；`ZUNION/ZINTER` 支持 `COUNT` 聚合器；HLL、`MGET/MSET`、`HGETALL` 性能优化 |
| 8.10 | **Compact Hash** 编码与 `HIMPORT`；`BACKUP` 节点级在线备份/恢复（基于 MP-AOF）；`LMOVEM`/`BLMOVEM`；`SUNIONCARD`/`SDIFFCARD`；`XREAD/XREADGROUP` 的 `MAXCOUNT`/`MAXSIZE`；JSONPath 扩展；TimeSeries 新命令 `TS.NRANGE/TS.NREVRANGE/TS.READ/TS.QUERYLABELS`；配置统一回单一 `redis.conf` |
| 8.12 | **Roaring 压缩位图**（默认关闭，`bitmap-default-roaring` 开启）与 `BITRANGEINTARRAY`；集合成员过期 `SEXPIRE/SPEXPIRE/SEXPIREAT/SPEXPIREAT/STTL/SPTTL/SEXPIRETIME/SPEXPIRETIME`；`ZMOVE`/`BZMOVE`/`ZMOVEMEMBER`；`BLESS` 淘汰保护；`CLUSTER MIGRATION STATUS`；`SLOWLOG GET` 增加 CPU 时间字段；Count-Min Sketch 支持 `CELL_SIZE` 与负增量；JSON 深层路径自动创建；HNSW 向量 SQ8 量化 |

### 0.3 学习路线（建议 4 周）

```text
第 1 周  入门 + 核心类型        第 0~2 章   能独立装好 Redis，按场景选对数据结构并写出命令
第 2 周  进阶特性                第 3 章     掌握事务/脚本/PubSub/Streams/Pipeline/客户端缓存
第 3 周  底层原理 + 持久化       第 4~5 章   能解释单线程为何快、编码转换、RDB/AOF 取舍
第 4 周  高可用 + 缓存实战 + 运维 第 6~8 章   能搭主从/Sentinel/Cluster，会设计缓存与锁，会排障
```

### 0.4 如何阅读本指南

- **只会 `SET/GET` 的开发者**：第 1~3 章必读，第 4 章至少掌握“单线程 + 过期删除 + 编码转换”三件事，第 7 章是日常工作的核心。
- **后端/架构方向**：全部章节，重点第 4、6、7 章。
- **运维/SRE 方向**：第 1、5、6、8 章 + 第 10 章官方文档索引。
- 每章末尾的“自检清单”用于判断是否掌握，建议准备一台可运行 Redis 的机器（Docker 或 Linux 虚拟机）亲手敲一遍示例。

### 0.5 术语速查

| 术语 | 含义 |
|---|---|
| RESP | Redis Serialization Protocol，客户端与服务端之间的通信协议，有 RESP2 / RESP3 两个版本 |
| RDB | Redis Database，某一时刻数据集的二进制快照文件 |
| AOF | Append Only File，追加写命令日志；7.0 起为 Multi-Part AOF（MP-AOF） |
| fork / COW | 持久化与全量同步时通过 `fork()` 创建子进程，借助写时复制（Copy-On-Write）共享内存页 |
| bigkey | 单个 key 的 value 过大或元素过多（如 String 数 MB、Hash/List 数十万成员） |
| hotkey | 访问频率远高于其他 key 的热点 key，可能打满单个分片或单个线程 |
| TTL | Time To Live，键的剩余存活时间 |
| LRU / LFU / LRM | 最近最少使用 / 最不经常使用 / 最近最少修改（Redis 8.6+）淘汰度量 |
| 哈希槽 | Cluster 将 16384 个槽位分配给主节点，key 经 CRC16 取模决定归属 |
| Sentinel | 哨兵，独立进程集合，负责监控主从并在主库故障时自动选主 |
| 缓存穿透/击穿/雪崩 | 查不存在的数据 / 热点 key 过期瞬间 / 大量 key 同时过期导致的数据库压力问题 |
| Redlock | 基于多个独立 Redis 主节点的分布式锁算法，用于提升锁的容错性 |

### 0.6 自检清单

- [ ] 能说出 Redis 8.x 中 JSON、Search、TimeSeries、Vector Set 属于内置能力而不是需要单独装的模块。
- [ ] 知道 8.4、8.6、8.8、8.10、8.12 各新增了哪些自己可能用到的特性（如 `DELEX`、LRM、`INCREX`、Compact Hash、`BLESS`）。
- [ ] 能说出 RESP、RDB、AOF、COW、哈希槽、bigkey/hotkey 的基本含义。

---

## 第 1 章 Redis 快速上手

### 1.1 核心要点

- Redis 是 **内存型 Key-Value 数据库**，同时可用作**缓存、消息中间件（Pub/Sub、Streams）、计数器、排行榜、分布式锁、向量检索**等；数据模型是“键 → 数据结构”，不是表。
- 采用 **C/S 架构**：服务端 `redis-server`，命令行客户端 `redis-cli`，以及各语言客户端库（Java 常用 Jedis / Lettuce，Python 用 redis-py，Go 用 go-redis 等）。
- 默认端口 **6379**，默认**无密码、无 TLS**，仅适合本机开发；生产必须做网络隔离、认证与 ACL。
- Redis 默认使用 **0 号逻辑数据库**（`SELECT 0`），单机默认 16 个库（`databases 16`）；**Cluster 模式只有 db0**。
- 命令是**原子执行**的：一条命令在服务端单线程中一次跑完，不会被其他命令插队（长耗时命令会阻塞所有客户端）。
- 键是二进制安全的字符串，值按类型区分：`string`、`list`、`set`、`zset`、`hash`、`stream`，以及 8.x 的 `vectorset` 等扩展类型。

### 1.2 安装与启动

#### 方式一：Docker（全平台最省事）

```bash
# 启动一个带密码的 Redis 8.x，并映射 6379 端口
docker run -d --name redis -p 6379:6379 redis:8 --requirepass "change-me"

# 查看日志
docker logs -f redis

# 进入 redis-cli
docker exec -it redis redis-cli -a "change-me"
```

官方快速开始就是一条命令：`docker run -d --name redis -p 6379:6379 redis`。需要持久化时把数据目录 `/data` 挂载到宿主机卷，并配合配置文件启动：

```bash
docker run -d --name redis -p 6379:6379 \
  -v /srv/redis/data:/data \
  -v /srv/redis/redis.conf:/usr/local/etc/redis/redis.conf \
  redis:8 redis-server /usr/local/etc/redis/redis.conf
```

#### 方式二：Linux 包管理器

```bash
# Ubuntu / Debian（官方 APT 仓库）
sudo apt-get install lsb-release curl gpg
curl -fsSL https://packages.redis.io/gpg | sudo gpg --dearmor -o /usr/share/keyrings/redis-archive-keyring.gpg
sudo chmod 644 /usr/share/keyrings/redis-archive-keyring.gpg
echo "deb [signed-by=/usr/share/keyrings/redis-archive-keyring.gpg] https://packages.redis.io/deb $(lsb_release -cs) main" | sudo tee /etc/apt/sources.list.d/redis.list
sudo apt-get update
sudo apt-get install redis
```

```bash
# Rocky Linux / AlmaLinux（RPM 仓库）
# 先写 /etc/yum.repos.d/redis.repo，再导入 GPG key 并安装
curl -fsSL https://packages.redis.io/gpg > /tmp/redis.key
sudo rpm --import /tmp/redis.key
sudo yum install redis
```

#### 方式三：macOS（Homebrew）

```bash
brew install redis
brew services start redis
```

#### 方式四：Windows

官方文档给出的 Windows 路径是 **Docker Desktop（Linux 容器）**：

```powershell
docker run -d --name redis -p 6379:6379 redis
```

此外官方合作伙伴 Memurai 提供兼容 Windows 的预览版。原生 Windows 版 Redis 早已停止官方维护，不建议生产使用。

#### 从源码编译（了解即可）

```bash
wget https://download.redis.io/releases/redis-8.12.0.tar.gz
tar xzf redis-8.12.0.tar.gz
cd redis-8.12.0
make
make install PREFIX=/opt/redis
```

编译产物包含 `redis-server`、`redis-cli`、`redis-benchmark`、`redis-check-aof`、`redis-check-rdb`、`redis-sentinel`（通常是指向 `redis-server` 的软链）。

### 1.3 配置文件与启动方式

- **不指定配置文件也能启动**，但只用内置默认值，官方明确仅推荐用于测试开发。
- 生产通过 `redis.conf` 配置。Redis 8.0–8.8 的 Open Source 发行版有两个文件：`redis.conf`（仅服务端）与 `redis-full.conf`（首行 `include redis.conf`，并 `loadmodule` 加载 Search、TimeSeries、Probabilistic 等组件）；**8.10 起统一为一个 `redis.conf`**。
- 命令行参数优先级最高，格式为配置项前加 `--`：

```bash
# 以 6380 端口启动，并作为 127.0.0.1:6379 的从库
./redis-server --port 6380 --replicaof 127.0.0.1 6379
```

一份“最小可用”的 `redis.conf` 示例（单机缓存场景）：

```conf
# 网络
bind 127.0.0.1 -::1
port 6379
protected-mode yes
# 仅开发环境：requirepass 与 ACL 二选一或叠加
requirepass "change-me-strong-password"
timeout 0
tcp-keepalive 300

# 通用
daemonize yes
loglevel notice
logfile /var/log/redis/redis.log
dir /var/lib/redis
databases 16

# 持久化（按需取舍，详见第 5 章）
save 3600 1 300 100 60 10000
appendonly yes
appendfsync everysec

# 内存（详见第 7 章）
maxmemory 2gb
maxmemory-policy allkeys-lru
```

常用配置项速查：

| 配置项 | 作用 | 常用值 |
|---|---|---|
| `bind` | 监听地址，多个用空格分隔 | `127.0.0.1 -::1` 或内网 IP |
| `port` | 监听端口 | `6379` |
| `protected-mode` | 无密码且未 bind 时拒绝非本机连接 | `yes` |
| `requirepass` | 设置 default 用户密码（等价于给 default 用户加密码） | 强密码 |
| `daemonize` | 后台运行（Docker 中应设 `no`） | `yes` / `no` |
| `dir` | 工作目录，RDB/AOF 文件存放处 | `/var/lib/redis` |
| `maxmemory` | 内存上限，`0` 表示不限制（32 位实例隐式 3GB） | 如 `2gb` |
| `maxmemory-policy` | 达到上限后的淘汰策略 | `allkeys-lru`、`noeviction` 等 |
| `appendonly` | 是否开启 AOF | `yes` / `no` |
| `save` | RDB 自动快照触发条件 | `3600 1 300 100 60 10000` |
| `cluster-enabled` | 是否启用 Cluster | `yes` / `no` |
| `replicaof` | 作为某实例的从库 | `replicaof host port` |

运行时查询与修改配置：

```bash
# 查看配置项（支持通配符）
CONFIG GET maxmemory
CONFIG GET maxmemory*

# 运行时修改（立即生效，但重启后丢失）
CONFIG SET maxmemory 4gb
CONFIG SET maxmemory-policy allkeys-lfu

# 把当前运行时配置写回配置文件（需要启动时指定了配置文件且文件可写）
CONFIG REWRITE
```

> 注意：并非所有配置都支持 `CONFIG SET` 热修改（例如 `bind`、`port`、`daemonize` 等启动期配置）；`CONFIG REWRITE` 只重写启动时加载的那个配置文件，通过命令行参数传入的配置不会被持久化。

### 1.4 redis-cli 基本用法

```bash
# 连接本机
redis-cli

# 指定主机、端口、密码、库号
redis-cli -h 127.0.0.1 -p 6379 -a "change-me" -n 0

# 直接执行单条命令
redis-cli -h 127.0.0.1 -p 6379 PING
redis-cli SET greeting "hello redis"
redis-cli GET greeting

# 集群模式客户端：自动跟随 MOVED/ASK 重定向
redis-cli -c -p 7000
```

排查类参数（详见第 8 章）：

| 参数 | 用途 |
|---|---|
| `--scan` | 基于 `SCAN` 安全遍历 key，替代 `KEYS *` |
| `--bigkeys` | 扫描各类型中元素最多的 key，找出大 key |
| `--memkeys` | 采样估算 key 的内存占用（需要 `INFO` 支持） |
| `--hotkeys` | 找出访问频率高的热 key（要求淘汰策略为 LFU） |
| `--stat` | 持续打印 `INFO` 关键指标 |
| `--latency` / `--latency-history` | 测量往返延迟 |
| `--pipe` | 批量管道导入数据，适合灌数据 |
| `--rdb file.rdb` | 把远端实例的 RDB 拉到本地，可用于备份 |
| `--cluster create/check/reshard/rebalance/add-node/del-node` | Cluster 运维 |
| `-i` / `-r` | 每条命令间隔秒数 / 重复执行次数 |
| `--no-raw` | 输出原始格式（含引号），便于脚本处理 |

交互式会话里按 `TAB` 可补全命令，输入 `HELP <command>` 查看帮助，`QUIT` 退出。

### 1.5 第一个会话

```text
127.0.0.1:6379> PING
PONG
127.0.0.1:6379> SET user:1:name "Alice" EX 3600
OK
127.0.0.1:6379> GET user:1:name
"Alice"
127.0.0.1:6379> TTL user:1:name
(integer) 3598
127.0.0.1:6379> TYPE user:1:name
string
127.0.0.1:6379> HSET user:1 age 20 city "Shanghai"
(integer) 2
127.0.0.1:6379> HGETALL user:1
1) "age"
2) "20"
3) "city"
4) "Shanghai"
127.0.0.1:6379> EXPIRE user:1 3600
(integer) 1
127.0.0.1:6379> DEL user:1
(integer) 1
```

读命令返回的几种典型结果：

| 返回 | 含义 |
|---|---|
| `OK` | 写命令成功 |
| `(integer) n` | 整数结果，如 `INCR`、`DEL` 删除个数、`EXISTS` |
| `(nil)` | 键不存在或值不存在 |
| `(empty array)` / `(empty list or set)` | 空集合 |
| `1) "a"` … | 多行数组结果 |
| `(error) WRONGTYPE ...` | 对键执行了不匹配其类型的命令 |

### 1.6 数据类型总览与选型

| 类型 | 一句话定位 | 典型场景 |
|---|---|---|
| String | 二进制安全的字符串/数字/位图 | 缓存对象、计数器、分布式锁、限流、Bitmap 签到 |
| Hash | 字段 → 值 的映射，适合存对象的多个字段 | 购物车、用户属性、配置项，可做字段级过期 |
| List | 有序可重复的双向链表（底层 quicklist） | 简单队列/栈、时间线、最近浏览 |
| Set | 无序去重集合，支持交并差 | 标签、去重、抽奖、共同关注 |
| Sorted Set（ZSet） | 按 `score` 排序的去重集合 | 排行榜、延时队列、范围查询、带权重的优先队列 |
| Stream | 追加写的消息流，支持消费组与 PEL | 消息队列、事件日志、可回溯的消费 |
| Bitmap / Bitfield | 在 String 上做位操作 | 签到打卡、布隆式统计、紧凑计数器 |
| GEO | 基于 ZSet 的地理位置索引 | 附近的人/门店、距离计算 |
| HyperLogLog | 基数估算（标准误差 0.81%，最多约 12KB） | UV 统计 |
| JSON（8.x 内置） | 存储并局部读写 JSON 文档（JSONPath） | 复杂对象、免去整存整取 |
| TimeSeries（8.x 内置） | 带时间戳的采样序列与降采样 | 监控指标、传感器数据 |
| Vector Set（8.0+） | 向量集合，支持相似度检索 | 语义搜索、推荐召回 |
| Bloom / Cuckoo / CMS / TopK（8.x 内置） | 概率型数据结构 | 防缓存穿透、UV 估算、热度统计 |

> 选型口诀：**要整存整取用 String；要改局部字段用 Hash；要顺序用 List/Stream；要去重/交并用 Set；要排序/范围用 ZSet；只要“存在性”用 Bloom；只估算数量用 HLL。**

### 1.7 客户端生态（Java 视角）

| 客户端 | 特点 | Maven 坐标（示例） |
|---|---|---|
| **Jedis** | 同步、API 直观，连接池（`JedisPool`）管理；适合简单场景 | `redis.clients:jedis:5.x` |
| **Lettuce** | 基于 Netty，异步/响应式（Reactive），线程安全、可共享连接；Spring Boot 默认客户端 | `io.lettuce:lettuce-core:6.x` |
| **Redisson** | 分布式对象与锁、信号量、布隆过滤器等高级封装 | `org.redisson:redisson:3.x` |
| **Spring Data Redis** | 对 Jedis/Lettuce 的模板封装 | `org.springframework.data:spring-data-redis` |

官方文档中 Java 示例同时给出 Jedis（同步）与 Lettuce（异步/响应式）两套写法，学习命令时以 `redis-cli` 为准，接入项目时再对照官方 `develop/clients/jedis` 与 `develop/clients/lettuce` 页面。选型时记住：**Jedis 连接非线程安全、需连接池；Lettuce 连接线程安全、默认单连接即可，但阻塞命令（如 `BLPOP`）要使用独立连接**。

### 1.8 自检清单

- [ ] 能用 Docker 或包管理器装好 Redis 并用 `redis-cli` 连接、认证、执行 `PING`。
- [ ] 能说出 `redis.conf` 中 `bind`、`port`、`requirepass`、`dir`、`maxmemory`、`appendonly` 的作用。
- [ ] 知道 `CONFIG GET/SET/REWRITE` 的用途与限制。
- [ ] 能解释 `KEYS *` 为什么不推荐，应该用 `SCAN` 或 `redis-cli --scan`。
- [ ] 能说出 Jedis 与 Lettuce 的核心差异及适用场景。

---

## 第 2 章 核心数据结构与命令

### 2.1 通用键命令与过期

键名规范建议：`业务:对象:ID:属性`（如 `user:1001:profile`、`order:2024:rank`），便于排查与 `SCAN` 匹配；避免过长的 key 和含空格/换行的 key。

```text
# 存在性与类型
EXISTS key1 key2          # 返回存在的个数（可重复计数，如 EXISTS k k 返回 2）
TYPE key                  # string/list/set/zset/hash/stream/vectorset/...
UNLINK key [key ...]      # 异步删除大 key（4.0+），DEL 是同步删除
DEL key [key ...]

# 过期时间
EXPIRE key 60             # 60 秒后过期；支持 NX/XX/GT/LT（7.0+）条件
PEXPIRE key 60000         # 毫秒
EXPIREAT key 1700000000   # 绝对 Unix 时间戳（秒）
PEXPIREAT key 1700000000000
TTL key                   # -1 永不过期，-2 键不存在
PTTL key
EXPIRETIME key            # 返回绝对过期时间戳（秒）
PERSIST key               # 移除过期时间

# 遍历（增量迭代，不阻塞）
SCAN 0 MATCH user:* COUNT 100
SCAN 0 TYPE hash          # 6.0+ 按类型过滤
```

过期语义要点：

- **惰性删除**：访问某个 key 时发现已过期，才删除并返回空。
- **定期删除**：后台周期性抽样检查带过期时间的 key，删除其中已过期的；过期 key 占 `expires` 字典。
- 过期时间到达并不保证立刻释放内存，**内存回收存在延迟**；大量 key 同时过期会触发集中删除。
- 从库不会主动删除过期 key（逻辑上不可见，等待主库传播 `DEL`）；`SET` 会清除该键原有的 TTL，`GETSET` 语义的 `GETEX` 可只改 TTL，`INCR` 等原地修改不会清除 TTL。

### 2.2 String（字符串）

- 二进制安全，可存任意字节（图片、序列化对象），**单个值最大 512MB**。
- 整数、浮点直接存成文本，`INCR`/`INCRBY` 等按 64 位有符号整数原子增减。

```text
SET name "Redis"                     # 覆盖写，清除 TTL
SET name "Redis" EX 60 NX            # 不存在才写，60 秒过期
SET name "Redis" XX GET              # 存在才写，并返回旧值
MSET k1 v1 k2 v2                     # 批量写（原子）
MGET k1 k2                           # 批量读，不存在返回 nil
MSETEX 2 k1 v1 k2 v2 EX 60           # 8.4+ 批量写并共享过期时间
SETNX lock:order:1 "uuid"            # 等价于 SET ... NX
SETEX cache:home 300 "html"          # 带秒级过期
PSETEX cache:home 300000 "html"

GET name
GETDEL name                          # 读并删除（6.2+）
GETEX name EX 120                    # 读并重置过期时间（6.2+），PERSIST 则移除过期
GETRANGE name 0 2                    # 子串，O(n)
SETRANGE name 6 "8"                  # 从偏移写，必要时补 0 字节，O(n)
STRLEN name
APPEND name "!"

INCR counter                         # 不存在从 0 开始，返回 1
INCRBY counter 10
DECR counter
DECRBY counter 5
INCRBYFLOAT price 1.5
INCREX rate:user:1 BYINT 1 UBOUND 100 EX 60 ENX  # 8.8+ 固定窗口限流：返回 [新值, 实际增量]，增量 0 表示已达上限（详见 7.7）

LCS key1 key2                        # 最长公共子序列（7.0+）
DELEX key IFEQ "old-value"           # 8.4+ 值等于才删（分布式锁安全释放）
DELEX key IFDEQ "digest"             # 8.4+ 摘要相等才删（适合大 value）
DIGEST key                           # 8.4+ 返回值的 XXH3 摘要
```

要点：

- `SET ... NX PX 30000` 是**分布式锁**的基石；释放锁要用 `DELEX ... IFEQ`（8.4+）或 Lua 脚本比对后删除（见 7.6）。
- `INCR` 要求值是合法 64 位整数，否则报错；计数器的 TTL 在首次 `INCR` 时不会自动设置，需配合 `EXPIRE`/`INCREX`。
- 大 String 的 `GETRANGE/SETRANGE/APPEND` 是 `O(n)`，不要在 MB 级 value 上频繁调用。

### 2.3 List（列表）

- 有序、可重复，两端插入/弹出 `O(1)`，按下标访问 `O(n)`；7.0 起底层为 **quicklist**（节点是 listpack 的双向链表）。
- 适合栈、队列、时间线；**不适合**需要“中间插入/随机读”的场景。

```text
LPUSH mylist a b c        # 头插，结果 c b a
RPUSH mylist d            # 尾插
LPUSHX mylist e           # 仅当 key 存在时才头插
RPUSHX mylist f
LPOP mylist               # 弹头；LPOP mylist 2 可一次弹 2 个（6.2+）
RPOP mylist
LRANGE mylist 0 -1        # 全量，O(n)，大列表慎用
LLEN mylist
LINDEX mylist 0
LSET mylist 0 "x"
LINSERT mylist BEFORE "x" "y"
LREM mylist 1 "y"         # count>0 从头删，count<0 从尾删，0 全删
LTRIM mylist 0 99         # 截断，常配合 LPUSH+LTRIM 做定长时间线
LPOS mylist "c"           # 查找位置（6.0+）
LMOVE src dst LEFT RIGHT  # 从 src 弹出并压入 dst（6.2+，原子）
RPOPLPUSH src dst         # 等价于 LMOVE src dst RIGHT LEFT（旧命令）
LMPOP 2 list1 list2 LEFT  # 从多个列表首个非空者弹出（7.0+）
LMOVEM list1 list2 LEFT RIGHT COUNT 10 BULK  # 8.10+ 批量移动（需同时给 COUNT/EXACTLY 与 OBO/BULK）

# 阻塞版本（超时秒数，0 表示永久阻塞）
BLPOP mylist 5
BRPOP mylist 5
BLMOVE src dst LEFT RIGHT 5
BRPOPLPUSH src dst 5
BLMPOP 5 2 list1 list2 LEFT
BLMOVEM list1 list2 LEFT RIGHT 5 COUNT 10 BULK  # 8.10+（timeout 在位置参数中）
```

要点：

- **空列表自动删除**：弹出最后一个元素后 key 消失。
- **阻塞命令**在数据到达时立即返回，适合做轻量队列；同一连接上阻塞期间不能执行其他命令，客户端需用独立连接。
- 使用 `LPUSH` + `BRPOP` 是“左进右出”的 FIFO；`LPUSH` + `BLPOP` 是 LIFO。
- 大 List 的 `LRANGE 0 -1`、`LINDEX`、`LREM` 都是 `O(n)`，线上避免全量拉取；可用 `LTRIM` 控制长度。

### 2.4 Hash（哈希）

- 字段 → 值的映射，适合表示对象；字段级读写是 `O(1)`。
- 7.4+ 支持**字段级过期**（`HEXPIRE` 系列）；8.0 增加 `HGETEX`/`HSETEX`/`HGETDEL`；8.10 引入 **Compact Hash** 编码降低内存并新增 `HIMPORT` 批量导入。

```text
HSET user:1 name "Alice" age 20 city "Shanghai"
HSETNX user:1 name "Bob"          # 字段不存在才写，返回 0（未修改）
HGET user:1 name
HMGET user:1 name age
HGETALL user:1                    # O(n)，大 hash 慎用
HMSET user:1 name "Alice" age 21  # 旧命令，新代码用 HSET 即可（HSET 支持多字段）
HDEL user:1 city
HEXISTS user:1 age
HLEN user:1
HKEYS user:1
HVALS user:1
HINCRBY user:1 age 1
HINCRBYFLOAT user:1 score 1.5
HSTRLEN user:1 name
HRANDFIELD user:1 2 WITHVALUES     # 随机取字段，适合抽奖/随机推荐
HSCAN user:1 0 MATCH "a*" COUNT 10 # 增量遍历大 hash

# 字段级过期（7.4+）
HEXPIRE user:1 60 FIELDS 1 name       # 60 秒后 name 字段过期
HPEXPIRE user:1 60000 FIELDS 1 name
HEXPIREAT user:1 1700000000 FIELDS 1 name
HPEXPIREAT user:1 1700000000000 FIELDS 1 name
HTTL user:1 FIELDS 1 name             # 返回剩余秒数
HPTTL user:1 FIELDS 1 name
HEXPIRETIME user:1 FIELDS 1 name
HPEXPIRETIME user:1 FIELDS 1 name
HPERSIST user:1 FIELDS 1 name         # 移除字段过期

# 8.0+
HGETEX user:1 EX 60 FIELDS 1 name     # 读字段并设置过期
HSETEX user:1 EX 60 FIELDS 1 token "abc"  # 写字段并设置过期
HGETDEL user:1 FIELDS 1 token         # 读并删除字段（一次性验证码/令牌）
```

要点：

- 对象字段多且需要单独更新时用 Hash，比“序列化整个对象存 String”更省流量、可局部更新。
- 小 Hash 用 listpack 紧凑存储，超过 `hash-max-listpack-entries`（默认 512）或单个字段/值超过 `hash-max-listpack-value`（默认 64 字节）后转为哈希表编码（见 4.3）。
- 避免把 Hash 当“超大规模字典”用：`HGETALL`、`HKEYS`、`HVALS` 都是 `O(n)`，大 hash 用 `HSCAN` 或按字段取。

### 2.5 Set（集合）

- 无序、去重；支持交、并、差运算；成员是字符串（整数集合有 intset 紧凑编码）。

```text
SADD tags:1 "redis" "java" "mysql"
SREM tags:1 "mysql"
SMEMBERS tags:1                    # O(n)，大集合慎用
SISMEMBER tags:1 "redis"
SMISMEMBER tags:1 "redis" "java"   # 批量判断（6.2+）
SCARD tags:1                       # 基数
SINTER tags:1 tags:2               # 交集
SINTERCARD 2 tags:1 tags:2         # 交集基数（7.0+），LIMIT 可限制计数上限
SINTERSTORE dest 2 tags:1 tags:2   # 交集存到 dest
SUNION tags:1 tags:2
SUNIONCARD 2 tags:1 tags:2         # 8.10+ 并集基数（numkeys + keys）
SUNIONSTORE dest 2 tags:1 tags:2
SDIFF tags:1 tags:2                # 差集（1 有 2 没有）
SDIFFCARD 2 tags:1 tags:2          # 8.10+ 差集基数（numkeys + keys）
SDIFFSTORE dest 2 tags:1 tags:2
SMOVE src dst "redis"              # 原子移动
SPOP tags:1                        # 随机弹出并删除（抽奖）
SPOP tags:1 2                      # 弹 2 个（6.2+ count）
SRANDMEMBER tags:1 3               # 随机取 3 个不删除（可能重复/负 count 可重复）
SSCAN tags:1 0 MATCH "r*" COUNT 10

# 成员级过期（8.12+，成员级命令统一使用 MEMBERS n member ... 形式）
SADDEX mytags EX 60 MEMBERS 1 "vip"       # 添加带过期时间的成员（可选 MNX/MXX）
SEXPIRE mytags 120 MEMBERS 1 "vip"        # 给已有成员设置秒级过期
SPEXPIRE mytags 120000 MEMBERS 1 "vip"
SEXPIREAT mytags 1700000000 MEMBERS 1 "vip"
SPEXPIREAT mytags 1700000000000 MEMBERS 1 "vip"
STTL mytags MEMBERS 1 "vip"               # 剩余秒数
SPTTL mytags MEMBERS 1 "vip"
SEXPIRETIME mytags MEMBERS 1 "vip"
SPEXPIRETIME mytags MEMBERS 1 "vip"
SPERSIST mytags MEMBERS 1 "vip"           # 移除成员过期
```

要点：

- 小整数集合用 **intset**；7.2+ 还可用 listpack 编码小集合（`set-max-listpack-entries 128`、`set-max-listpack-value 64`）。
- `SINTER`/`SUNION`/`SDIFF` 是 `O(n)`，大集合求交可能阻塞，优先用 `SINTERCARD` 或先在业务上控制集合规模。
- 场景：标签系统、共同关注（`SINTER`）、抽奖（`SPOP`/`SRANDMEMBER`）、UV 去重（小规模）、成员有效期（8.12 `SADDEX`）。

### 2.6 Sorted Set（有序集合 / ZSet）

- 成员唯一，每个成员带一个双精度 `score`，按 `score` 升序排列（相同 score 按成员字典序）；范围查询、排名是 `O(log n)`。
- 小 ZSet 用 listpack 编码（默认 128 个元素、值 64 字节以内），否则用**跳表 + 哈希表**（见 4.7）。

```text
ZADD rank 100 "Alice" 90 "Bob" 80 "Carol"
ZADD rank NX 95 "Dave"             # 仅新增不更新
ZADD rank XX 96 "Dave"             # 仅更新已存在成员
ZADD rank GT 70 "Carol"            # 仅当新 score 大于旧值才更新
ZADD rank CH 85 "Bob"              # 返回发生变化的元素个数
ZADD rank INCR 5 "Alice"           # 自增 score

ZREM rank "Dave"
ZCARD rank
ZCOUNT rank 80 100                 # score 区间计数，支持 (80 表示不含 80，-inf/+inf
ZSCORE rank "Alice"
ZMSCORE rank "Alice" "Bob"         # 批量取 score（6.2+）
ZRANK rank "Alice"                 # 升序排名，0 开始；ZRANK rank "Alice" WITHSCORE（7.2+）
ZREVRANK rank "Alice"              # 降序排名
ZRANGE rank 0 -1 WITHSCORES        # 按排名区间
ZRANGE rank 0 -1 REV WITHSCORES    # 降序
ZRANGEBYSCORE rank 80 100 WITHSCORES
ZRANGEBYSCORE rank (80 +inf LIMIT 0 10
ZRANGEBYLEX mylex [a (z         # 所有 score 相同时按字典序区间
ZREVRANGEBYSCORE rank 100 80
ZLEXCOUNT mylex - +
ZRANGESTORE dest rank 0 2          # 把范围结果存到新 zset（6.2+）
ZREMRANGEBYRANK rank 0 2
ZREMRANGEBYSCORE rank 0 80
ZREMRANGEBYLEX mylex [a [c

ZINCRBY rank 10 "Alice"
ZPOPMIN rank                       # 弹出 score 最小的一个（ZPOPMIN rank 2 弹两个）
ZPOPMAX rank
ZMPOP 2 rank1 rank2 MIN COUNT 2    # 从多个 zset 中弹（7.0+）
BZPOPMIN rank 5                    # 阻塞弹，适合延时队列
BZPOPMAX rank 5
BZMPOP 5 2 rank1 rank2 MIN COUNT 2
ZRANDMEMBER rank 3 WITHSCORES      # 随机取成员（6.2+）
ZSCAN rank 0 COUNT 10

# 集合运算（支持 WEIGHTS 权重与 AGGREGATE SUM/MIN/MAX，8.8+ 新增 COUNT 聚合器）
ZINTER 2 rank1 rank2 WEIGHTS 2 1 AGGREGATE SUM
ZINTERCARD 2 rank1 rank2           # 交集基数（7.0+）
ZINTERSTORE dest 2 rank1 rank2
ZUNION 2 rank1 rank2
ZUNIONSTORE dest 2 rank1 rank2
ZDIFF 2 rank1 rank2
ZDIFFSTORE dest 2 rank1 rank2

# 8.12+：有序集合间原子移动成员（保留 score；目标已有同名成员时用源 score 覆盖）
ZMOVE src dst MIN [COUNT 10]              # 移动 score 最小的成员
ZMOVE src dst MAX [COUNT 10]              # 移动 score 最大的成员
ZMOVE src dst BYSCORE -inf (1700000000 COUNT 500   # 按 score 范围批量移动
ZMOVEMEMBER src dst MEMBERS 2 "Alice" "Bob"         # 按成员名移动；支持 NX/XX 目标条件
BZMOVE src dst MIN 5 COUNT 3              # 阻塞版：源为空时最多等 5 秒（0 为永久）
```

> `ZMOVE` 支持 `MIN`/`MAX`/`BYSCORE` 三种选取方式与 `COUNT` 批量；`ZMOVEMEMBER` 按成员名移动，`NX` 仅移动目标中不存在的成员、`XX` 仅移动目标中已存在的成员；被移动成员若已存在于目标集合，其 score 会被源 score 覆盖，其余目标成员保留；源集合最后一个成员被移走后源 key 自动删除。以上语法与行为来自官方 `ZMOVE`/`BZMOVE`/`ZMOVEMEMBER` 命令页（Since 8.12.0）。

要点：

- **排行榜**：`ZADD` 更新分数、`ZREVRANGE rank 0 9 WITHSCORES` 取 TopN、`ZREVRANK` 查自己排名。
- **延时队列**：`score` 存“到期时间戳”，消费者用 `ZRANGEBYSCORE key 0 now LIMIT 0 10` 轮询或 `BZPOPMIN` 阻塞等待。
- **范围分页**：按 score 分页用 `ZRANGEBYSCORE ... LIMIT offset count`；按排名分页用 `ZRANGE start stop`。
- **字典序**：只有当所有成员 score 相同时，`ZRANGEBYLEX` 才有确定意义。
- `ZRANGE` 在 6.2+ 统一了 `BYSCORE`/`BYLEX`/`REV`/`LIMIT` 选项，新代码优先用 `ZRANGE` 而不是旧的分拆命令。

### 2.7 扩展类型概览

以下类型在 Redis 8.x 中同样可用，入门阶段先知道“有、能干什么、核心命令”即可，需要时再查官方命令页。

#### 2.7.1 Bitmap 与 Bitfield

- 在 String 上按位读写，适合签到、活跃用户统计、状态位；8.12 引入 Roaring 压缩位图（需开启 `bitmap-default-roaring`）与 `BITRANGEINTARRAY` 命令。

```text
SETBIT sign:1001:202612 21 1     # 第 21 天签到（偏移从 0 开始）
GETBIT sign:1001:202612 21
BITCOUNT sign:1001:202612        # 统计 1 的个数，可带 BYTE/BIT 范围
BITPOS sign:1001:202612 1        # 第一个 1 的位置
BITOP AND dest b1 b2             # AND/OR/XOR/NOT 位运算
BITFIELD counters INCRBY u8 0 1 GET u8 0   # 位域：按位段读写有符号/无符号整数
```

#### 2.7.2 Geospatial（GEO）

- 基于 ZSet 实现，把经纬度编码成 52 位 geohash 作为 score。

```text
GEOADD stores 116.397 39.909 "beijing" 121.473 31.230 "shanghai"
GEODIST stores "beijing" "shanghai" km
GEOPOS stores "beijing"
GEOHASH stores "beijing"
GEOSEARCH stores FROMLONLAT 116.40 39.90 BYRADIUS 50 km ASC COUNT 10
GEOSEARCH stores FROMMEMBER "beijing" BYBOX 100 100 km ASC
GEOSEARCHSTORE nearby stores FROMLONLAT 116.40 39.90 BYRADIUS 50 km
```

#### 2.7.3 HyperLogLog（基数统计）

- 用固定最多约 **12KB** 估算不重复元素数量，标准误差 **0.81%**，适合 UV 统计；不能取出具体成员。

```text
PFADD uv:20261221 user1 user2 user3
PFCOUNT uv:20261221
PFMERGE uv:week uv:20261220 uv:20261221
PFCOUNT uv:week
```

#### 2.7.4 Streams（流）

- 追加写的消息流，每条消息有递增的 ID `<毫秒时间戳>-<序号>`，支持消费组、待处理列表（PEL）、阻塞读。第 3.6 节详细展开。

```text
XADD orders * user 1001 amount 99.5
XRANGE orders - +
XLEN orders
XREAD COUNT 10 STREAMS orders 0
```

#### 2.7.5 JSON（8.x 内置）

- 完整 JSON 标准支持，使用 JSONPath 选择/更新子元素，文档以二进制树结构存储，可局部读写；命令前缀 `JSON.`。

```text
JSON.SET bike $ '{"model":"Deimos","price":4972}'
JSON.GET bike $.model
JSON.TYPE bike $
JSON.NUMINCRBY bike $.price 100
JSON.SET bike $.color '"blue"'         # 新增字段
JSON.ARRAPPEND bike $.colors '"red"'
JSON.DEL bike $.color
```

#### 2.7.6 TimeSeries（8.x 内置）

- 带时间戳的采样序列，支持保留期（retention）、压缩块、标签（labels）、降采样规则（compaction rule）；命令前缀 `TS.`。

```text
TS.CREATE temp:1 RETENTION 86400000 LABELS sensor 1 location "room-a"
TS.ADD temp:1 * 23.5
TS.ADD temp:1 * 24.1
TS.RANGE temp:1 - +
TS.GET temp:1
TS.CREATERULE temp:1 temp:1:avg AGGREGATION avg 3600000
TS.INFO temp:1
```

#### 2.7.7 Vector Set（8.0+，AI 相似度检索）

- 存储高维向量并支持相似度查询（HNSW 图），`TYPE key` 返回 `vectorset`。

```text
VADD points VALUES 2 1.0 1.0 pt:A
VADD points VALUES 2 -1.0 -1.0 pt:B
VCARD points
VDIM points
VEMB points pt:A
VSIM points VALUES 2 1.0 0.9 COUNT 1 WITHSCORES   # 按向量查最相似成员
VINFO points
```

> `VSIM` 未在上面官方示例表中列出，但属于 Vector Set 命令组的查询命令；具体参数请查官方 `VSIM` 命令页。

#### 2.7.8 概率型数据结构（8.x 内置）

- **Bloom Filter**（`BF.*`）：判断“可能存在/一定不存在”，有假阳性无假阴性，常用于防缓存穿透。
- **Cuckoo Filter**（`CF.*`）：支持删除的布隆变体。
- **Count-Min Sketch**（`CMS.*`）：估算元素出现频次（8.12 支持 `CELL_SIZE` 与负增量）。
- **Top-K**（`TOPK.*`）：近似统计出现次数最多的 K 个元素。
- **t-digest**（`TDIGEST.*`）：分位数估算。

```text
BF.RESERVE bikes:models 0.001 1000000
BF.ADD bikes:models "Smoky Mountain Striker"
BF.EXISTS bikes:models "Smoky Mountain Striker"
BF.MADD bikes:models "Rocky Mountain Racer" "Cloudy City Cruiser"
BF.MEXISTS bikes:models "Rocky Mountain Racer" "Cloudy City Cruiser"
BF.INFO bikes:models
```

### 2.8 自检清单

- [ ] 能根据业务场景在 String/Hash/List/Set/ZSet/Stream 中选出合适类型并说明理由。
- [ ] 能写出“排行榜 TopN + 查某人排名”“签到 Bitmap”“UV 用 HLL”“附近门店 GEO”的完整命令序列。
- [ ] 知道 `KEYS *`、`HGETALL`、`SMEMBERS`、`LRANGE 0 -1` 在数据量大时的风险。
- [ ] 能解释 `SET key v NX PX 30000` 每个选项的含义。
- [ ] 知道 Hash 字段级过期（`HEXPIRE`）、Set 成员级过期（`SEXPIRE`）分别从哪个版本开始支持。
- [ ] 能说出 `ZMOVE`、`HGETDEL`、`SADDEX`、`INCREX`、`MSETEX`、`DELEX` 的用途。

---

## 第 3 章 进阶特性

### 3.1 事务：MULTI / EXEC / DISCARD / WATCH

- Redis 事务把多条命令打包，由 `MULTI` 入队、`EXEC` 一次性顺序执行；**执行期间不会被其他客户端命令插队**（单线程 + 原子执行）。
- 它**不是**关系型数据库意义上的事务：**不支持回滚**，也没有隔离级别。

```text
MULTI
SET account:1 100
DECRBY account:1 30
INCRBY account:2 30
EXEC
# EXEC 返回数组：OK, 70, 30
```

```text
# 取消事务
MULTI
SET k v
DISCARD
```

错误处理的两类情况（务必区分）：

| 错误类型 | 发生时机 | 结果 |
|---|---|---|
| 入队错误（语法错误、命令不存在、参数个数不对） | `MULTI` 后、`EXEC` 前 | 命令入队失败并返回错误；`EXEC` 时整个事务被拒绝执行（Redis 2.6.5+） |
| 执行错误（如对 String 执行 `LPUSH` 报 `WRONGTYPE`） | `EXEC` 执行期间 | 出错命令失败，**其余命令继续执行**，事务不回滚 |

```text
MULTI
SET foo bar
LPUSH foo 1          # 入队时不知道 foo 是 string，入队成功
EXEC
# 返回: OK, (error) WRONGTYPE Operation against a key holding the wrong kind of value
# 事务没有回滚
```

**乐观锁 `WATCH`**：在 `MULTI` 之前 `WATCH` 一个或多个 key；若在 `EXEC` 之前这些 key 被其他客户端修改，`EXEC` 返回 `nil`（事务被放弃），需要业务重试。

```text
WATCH balance:1
GET balance:1
# 假设读到 100，业务决定扣 30
MULTI
DECRBY balance:1 30
EXEC
# 若 balance:1 在 WATCH 后被别人改过 -> (nil)，需要重新读取并重试
UNWATCH   # 放弃监视（EXEC/DISCARD 也会自动取消 WATCH）
```

要点：

- 事务内命令只是入队，**读结果在 `EXEC` 之后才能拿到**；需要“读—算—写”的原子逻辑，用 `WATCH` 重试或直接用 Lua 脚本 / Functions（更推荐）。
- AOF 中事务以单次 `write(2)` 写入，若写到一半崩溃，可用 `redis-check-aof` 修复。
- Cluster 模式下事务涉及的所有 key 必须在同一个哈希槽（可用 hash tag `{tag}` 强制同槽）。

### 3.2 Lua 脚本：EVAL / EVALSHA

- 服务端执行 Lua 5.1 脚本，**整段脚本原子执行**，执行期间阻塞所有其他命令（类似事务，但可以在脚本里做条件判断和循环）。
- 适合：分布式锁的安全释放、原子“读-改-写”、组合多命令减少 RTT、限流/防重。

```text
# 直接执行：参数 0 表示后面没有 KEYS
EVAL "return 'Hello, scripting!'" 0

# 参数化：KEYS 与 ARGV 通过下标访问
EVAL "return {KEYS[1], KEYS[2], ARGV[1], ARGV[2]}" 2 key1 key2 first second
# 返回: 1) "key1"  2) "key2"  3) "first"  4) "second"

# 在脚本中调用 Redis 命令
EVAL "return redis.call('SET', KEYS[1], ARGV[1])" 1 mykey myvalue
EVAL "return redis.call('GET', KEYS[1])" 1 mykey

# 条件更新：只有值匹配才删除（分布式锁释放）
EVAL "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) else return 0 end" 1 lock:order:1 my-uuid
```

脚本缓存与 `SCRIPT` 命令：

```text
SCRIPT LOAD "return redis.call('GET', KEYS[1])"
# 返回 SHA1，例如 "4b1c...": 之后可用 EVALSHA 调用
EVALSHA "4b1c..." 1 mykey
SCRIPT EXISTS "4b1c..." "0000000000000000000000000000000000000000"
SCRIPT FLUSH            # 清空脚本缓存（ASYNC/SYNC 可选）
SCRIPT KILL             # 杀掉正在运行且尚未执行写操作的慢脚本
```

要点与限制：

- **必须通过 `KEYS`/`ARGV` 传参**，不要在脚本里拼接 key 字符串；所有被访问的 key 都应通过 `KEYS` 声明，这样 Cluster 才能正确路由与校验同槽。
- 用 `redis.call()` 调用出错会直接中止脚本并返回错误；`redis.pcall()` 捕获错误返回 Lua 表。
- 脚本内命令的执行结果会被复制/传播到从库与 AOF（Redis 7 起默认按“效果”复制，也保留 `redis.replicate_commands()` 的旧语义；新代码无需手动调用）。
- 脚本缓存**不持久化**：重启、主从切换或 `SCRIPT FLUSH` 后丢失，应用需在遇到 `NOSCRIPT` 错误时重新 `SCRIPT LOAD` 并重试 `EVALSHA`。
- 脚本不能包含随机性未声明的写操作；`TIME`、`RANDOMKEY` 等非确定性命令在写操作前调用有限制（旧版本），新版本按效果复制后放宽。
- 慢脚本会阻塞全服，默认 `lua-time-limit 5000`（毫秒）只是允许 `SCRIPT KILL` 的阈值，并不会自动终止脚本；执行 `SCRIPT KILL` 后，若脚本已做过写操作则只能用 `SHUTDOWN NOSAVE` 强制终止。

### 3.3 Redis Functions（7.0+）

- Functions 是**持久化的服务端函数库**，随 AOF 与复制传播，主从切换/重启不丢；是 `EVAL` 的演进版。
- 一个库以 shebang 开头 `#!lua name=<libname>`，用 `redis.register_function()` 注册入口函数，通过 `FCALL <fn> <numkeys> key... arg...` 调用。

```lua
-- mylib.lua
#!lua name=mylib
local function my_hset(keys, args)
  local hash = keys[1]
  local time = redis.call('TIME')[1]
  return redis.call('HSET', hash, '_last_modified_', time, unpack(args))
end
redis.register_function('my_hset', my_hset)
```

```bash
# 加载（REPLACE 覆盖同名库）；-x 从标准输入读取文件内容
cat mylib.lua | redis-cli -x FUNCTION LOAD REPLACE
```

```text
FCALL my_hset 1 myhash myfield "some value" another_field "another value"
HGETALL myhash

FUNCTION LIST
FUNCTION STATS
FUNCTION DELETE mylib
FUNCTION FLUSH          # 清空所有函数库（ASYNC/SYNC）
```

要点：

- 函数回调签名为 `function(keys, args)`，`keys` 是声明的 key 数组，`args` 是其余参数；同样**所有 key 必须通过 `keys` 传入**。
- 函数执行同样是原子的、阻塞全服的，必须短小快速。
- 库内函数可以互相调用；库内容不可局部修改，只能整库 `FUNCTION LOAD REPLACE`。
- `FUNCTION LOAD` 要求库内至少注册一个函数；不指定 `REPLACE` 时同名库会报错。
- 需要**持久化函数库**时依赖 AOF/RDB；若把 Redis 当纯缓存（未开持久化）又需要函数可用，需在应用启动时自行加载。
- Cluster 中函数需通过 `FCALL` 调用，所有 key 同槽；`FUNCTION` 管理命令需在每台节点执行或通过 `redis-cli --cluster call` 广播。

### 3.4 Pipeline（管道）

- Redis 是“请求-响应”协议，每条命令一次 RTT；**Pipeline 把多条命令一次性发出、一次性读回响应**，把 N 次 RTT 降为 1 次，大幅提升吞吐（尤其是跨机房/跨可用区）。
- 与事务/脚本的区别：Pipeline **不保证原子性**，只是批量发送；服务端仍按顺序逐条执行，期间可以插入其他客户端的命令。

```bash
# redis-cli 的 --pipe：把原始 RESP 命令流从标准输入导入
# 生成命令文件示例：
for i in $(seq 1 100000); do echo "SET key:$i value:$i"; done > cmds.txt
redis-cli --pipe < cmds.txt

# 交互式会话中 redis-cli 不支持多行管道，需要用 printf | redis-cli --pipe 或客户端 API
```

Java（Lettuce 示例，伪代码风格，接口以实际版本为准）：

```java
// Lettuce 管道：先发出命令拿到 RedisFuture，再统一 await
List<RedisFuture<String>> futures = new ArrayList<>();
for (int i = 0; i < 1000; i++) {
    futures.add(syncAsync.set("key:" + i, "value:" + i));   // 非阻塞发送
}
LettuceFutures.awaitAll(1, TimeUnit.SECONDS, futures.toArray(new RedisFuture[0]));
```

要点：

- 一次 Pipeline 的命令数要适中（几百到几千条），太大占用服务端输出缓冲与客户端内存；可用 `redis-benchmark -P 16` 体验 Pipeline 对 QPS 的提升。
- Pipeline 与事务可组合（`MULTI ... EXEC` 放进一个 Pipeline 批量发送），但事务仍然只保证 `EXEC` 内部连续执行。
- 用 Pipeline 时注意错误处理：响应是逐条对应的，某条失败不影响后续命令。

### 3.5 Pub/Sub 与 Sharded Pub/Sub

- 发布订阅是“发后即忘”的消息模式：`PUBLISH` 把消息发给所有订阅了对应频道的客户端，不持久化、不保证送达。

```text
# 终端 A：订阅
SUBSCRIBE news:sports news:tech
PSUBSCRIBE news:*          # 模式订阅（glob）

# 终端 B：发布
PUBLISH news:sports "Team A won"
PUBSUB CHANNELS
PUBSUB NUMSUB news:sports
PUBSUB NUMPAT
```

- 订阅状态下的连接只能执行 `SUBSCRIBE/UNSUBSCRIBE/PSUBSCRIBE/PUNSUBSCRIBE/SSUBSCRIBE/SUNSUBSCRIBE/PING/QUIT/RESET`（RESP2）；RESP3 下订阅连接仍可执行普通命令。
- **Sharded Pub/Sub（7.0+）**：`SSUBSCRIBE` / `SUNSUBSCRIBE` / `SPUBLISH`，消息只在 Cluster 中负责该频道的分片内广播，避免全集群广播带来的带宽放大。

```text
SSUBSCRIBE orders
SPUBLISH orders "order:1 created"
```

- 适用场景：配置变更通知、简单事件广播、缓存失效通知；**需要可靠投递、消费组、回溯**时用 Streams（3.6）或外部 MQ（Kafka/RabbitMQ）。
- Keyspace Notifications 本质也是基于 Pub/Sub（见 3.5.1）。

#### 3.5.1 Keyspace Notifications（键空间通知）

- 默认关闭，需配置 `notify-keyspace-events`（如 `KEA` 表示所有事件 + 所有类型 + 键事件频道）；可在运行时 `CONFIG SET notify-keyspace-events "KEA"`。
- 每次操作会产生两类事件：`__keyspace@<db>__:<key>` 频道（消息是事件名）与 `__keyevent@<db>__:<event>` 频道（消息是 key 名）。

```text
CONFIG SET notify-keyspace-events "KEA"
# 终端 A
PSUBSCRIBE __keyevent@0__:expired __keyevent@0__:del __keyspace@0__:mykey
# 终端 B
SET mykey hello EX 5
# 5 秒后终端 A 收到 __keyevent@0__:expired 消息 "mykey"
```

- 事件类别字符：`K` 键空间事件、`E` 键事件、`g` 通用命令、`$` 字符串、`l` 列表、`s` 集合、`h` 哈希、`z` 有序集合、`x` 过期事件、`e` 淘汰事件、`t` 流、`d` 模块事件、`A` 是 `g$lshzxe` 的别名。
- 注意：通知是**发后即忘**，断线期间事件丢失；过期事件是在 key 实际被删除时触发的（惰性删除可能延迟触发，甚至在没有访问时不触发，直到定期删除扫到）。
- 8.8 起支持**哈希字段级通知**（subkey notifications）。

### 3.6 Streams 与消费组

Stream 是 Redis 的日志型消息结构：每条消息有自增 ID `<毫秒时间戳>-<序号>`，可以按范围读取、阻塞读取、用消费组分发、用 PEL 追踪未确认消息。

```text
# 生产消息：* 让服务端生成 ID
XADD orders * user 1001 amount 99.5
# 返回如 "1700000000000-0"

# 定长流（近似裁剪，性能更好）
XADD orders MAXLEN ~ 100000 * user 1002 amount 10

# 范围读取
XRANGE orders - +
XREVRANGE orders + - COUNT 10
XLEN orders

# 按 ID 读取（$ 表示只读新消息，0 表示从头读）
XREAD COUNT 10 BLOCK 5000 STREAMS orders $
XREAD COUNT 10 STREAMS orders 0-0

# 删除、裁剪
XDEL orders 1700000000000-0
XTRIM orders MAXLEN ~ 100000
```

消费组：

```text
# 创建消费组：从 0 开始消费历史消息（$ 表示只消费新消息）
XGROUP CREATE orders g1 0
XGROUP CREATE orders g2 $ MKSTREAM   # key 不存在时创建

# 组内消费者读取：> 表示读取尚未投递给组内任何消费者的新消息
XREADGROUP GROUP g1 consumer1 COUNT 10 STREAMS orders >
XREADGROUP GROUP g1 consumer2 COUNT 10 BLOCK 5000 STREAMS orders >

# 查看待确认消息（PEL）
XPENDING orders g1
XPENDING orders g1 - + 10 consumer1

# 处理成功后确认
XACK orders g1 1700000000000-0

# 认领超时未确认的消息
XAUTOCLAIM orders g1 consumer2 60000 0-0 COUNT 10
XCLAIM orders g1 consumer2 60000 1700000000000-0
# 8.8+：显式把 PEL 中的消息标记为失败（SILENT/FAIL/FATAL），便于重试/转移
XNACK orders g1 FAIL IDS 1 1700000000000-0

# 8.6+ 流幂等：XADD 支持 IDMP producer-id idempotent-id | IDMPAUTO producer-id（须配合 * 自动生成 ID）
# 并用 XCFGSET orders IDMP-DURATION 300 IDMP-MAXSIZE 1000 配置幂等 ID 的保留时长与数量上限
# 8.2+ 原子确认并删除：XACKDEL / XDELEX（KEEPREF | DELREF | ACKED）
# 管理
XINFO STREAM orders
XINFO GROUPS orders
XINFO CONSUMERS orders g1
XGROUP CREATECONSUMER orders g1 consumer3
XGROUP DELCONSUMER orders g1 consumer3
XGROUP SETID orders g1 0
XGROUP DESTROY orders g1
```

要点：

- 每个消费组维护一个 PEL（Pending Entries List），记录已投递未 `XACK` 的消息；消息只投递给组内的**一个**消费者，多个消费组之间互不影响（各自独立消费全量）。
- 消费失败/消费者崩溃时，消息留在 PEL，通过 `XPENDING` 查看、`XCLAIM`/`XAUTOCLAIM` 转交给其他消费者（需超过 `min-idle-time`）。
- Stream 不会自动删除已确认消息，需要 `XDEL`/`XTRIM` 或 `XADD MAXLEN/MINID` 控制长度。
- 底层用 **rax 基数树 + listpack** 存储消息，ID 是单调递增的。
- `XREADGROUP ... NOACK` 可以跳过 PEL（最多一次语义，适合可丢消息）；默认是至少一次语义，消费逻辑需幂等。

### 3.7 客户端缓存（Client-Side Caching / Tracking）

- 客户端库在本地缓存数据，读取时直接命中本地缓存，减少网络往返与服务端负载；服务端通过 **invalidation 推送** 通知客户端哪些 key 失效。
- 默认模式（`CLIENT TRACKING ON`）：服务端记录客户端读过的 key，当 key 被修改时向订阅了失效消息的连接推送 invalidation。
- RESP3 下可直接在普通连接上接收 push 消息；RESP2 需要开启 `CLIENT TRACKING ON REDIRECT <client-id>` 并让另一个连接用 `SUBSCRIBE __redis__:invalidate` 接收。

```text
# 开启追踪（RESP3 连接）
CLIENT TRACKING ON
GET user:1:name
# 当其他客户端 SET user:1:name 时，本连接会收到 invalidation 推送
CLIENT TRACKINGINFO
CLIENT TRACKING OFF
```

- `CLIENT CACHING YES`（或 `NO`）可只让下一条命令参与/不参与追踪（用于精细控制哪些读取需要缓存）。
- 支持的客户端：Jedis 5.2+、Lettuce、redis-py 5.1+、node-redis 5.1+、go-redis 9.22+ 等；具体用法看各客户端 `connect` 文档。
- 不可缓存的命令：概率型与 TimeSeries 命令、非确定性命令（`HRANDFIELD`、`HSCAN`、`ZRANDMEMBER`）、Search（`FT.*`）等。

### 3.8 自检清单

- [ ] 能说明 Redis 事务“入队错误整体拒绝、执行错误不回滚”的规则，并会用 `WATCH` 实现乐观锁。
- [ ] 能写出用 Lua 脚本实现“值匹配才删除”的分布式锁释放，并说出为什么不能用 `GET` + `DEL` 两步。
- [ ] 能说出 Functions 相对 `EVAL` 的三个优势（持久化、可命名、可复用）以及 `FCALL` 的调用格式。
- [ ] 能解释 Pipeline 与事务的区别，并知道如何估算 Pipeline 的收益。
- [ ] 能说出 Pub/Sub 与 Streams 的适用场景差异，以及 Sharded Pub/Sub 解决什么问题。
- [ ] 能写出创建消费组、`XREADGROUP` 读取、`XACK` 确认、`XAUTOCLAIM` 认领的完整流程。
- [ ] 知道 `notify-keyspace-events` 的 `K`/`E`/`A` 含义和“过期事件可能延迟触发”的原因。

---

## 第 4 章 底层原理

### 4.1 单线程模型与 I/O 多线程

- Redis 的核心命令执行长期是**单线程**的：一个主线程通过事件循环（`ae` 库，Linux 下为 epoll）处理所有客户端连接的可读/可写事件与定时事件。
- 单线程的好处：无锁、无上下文切换、数据结构操作无并发竞争、CPU 缓存友好、实现简单；代价是**一条慢命令阻塞所有人**。
- Redis 6.0 起支持 **I/O 线程**（`io-threads 4`）用于 socket 读写与协议解析的并行化，但**命令执行仍然是单线程**；4.0 起有后台线程处理 `UNLINK`/`FLUSHALL ASYNC` 等惰性释放与 AOF 刷盘。
- 时间事件（`serverCron`，默认每秒 `hz 10` 次）负责定期删除过期 key、渐进式 rehash、AOF 重写触发、统计更新、主从心跳等。

```text
# 查看 I/O 线程配置
CONFIG GET io-threads
CONFIG GET io-threads-do-reads
```

### 4.2 RESP 协议

- 客户端发送的是一段段“数组形式的二进制安全字符串”（`*3\r\n$3\r\nSET\r\n$1\r\nk\r\n$1\r\nv\r\n`），服务端按类型前缀回复。
- RESP2 的 5 种基础类型：`+` 简单字符串、`-` 错误、`:` 整数、`$` 批量字符串（`$-1` 为 nil）、`*` 数组（`*-1` 为 nil 数组）。
- RESP3（`HELLO 3` 切换）新增 Map、Set、Double、Boolean、Big Number、Null、Push、Verbatim 等类型，支持客户端缓存的推送消息。
- 协议是二进制安全的，value 可以包含 `\r\n` 与 `\0`。
- 客户端也可以直接发送内联命令（如用 `telnet` 敲 `PING`），但正式客户端一律使用 RESP 数组。

### 4.3 键空间、对象与编码（OBJECT ENCODING）

- 每个 key 对应一个 `robj` 对象，`type` 是逻辑类型（string/list/set/zset/hash/stream），`encoding` 是底层编码；编码会随数据增长**自动转换**（单向，通常不可逆）。

```text
SET n 123
OBJECT ENCODING n            # "int"（整数用 long 直接存）
SET s "hello"
OBJECT ENCODING s            # "embstr"（<=44 字节）或 "raw"（>44 字节）
SET big "....(100 bytes)...."
OBJECT ENCODING big          # "raw"

RPUSH l a b c
OBJECT ENCODING l            # "listpack"（小列表）-> 元素多了变 "quicklist"
SADD si 1 2 3
OBJECT ENCODING si           # "intset"（全整数小集合）-> 有字符串后变 "listpack"/"hashtable"
SADD ss a b c
OBJECT ENCODING ss           # "listpack"（7.2+ 小集合）或 "hashtable"
HSET h f1 v1
OBJECT ENCODING h            # "listpack" -> 超阈值变 "hashtable"（8.10+ 有 compact hash）
ZADD z 1 a 2 b
OBJECT ENCODING z            # "listpack" -> 超阈值变 "skiplist"
XADD st * f v
OBJECT ENCODING st           # "stream"
```

| 逻辑类型 | 可能的编码 | 触发转换的条件（默认配置） |
|---|---|---|
| String | `int`、`embstr`、`raw` | 整数且能放入 `long` → `int`；长度 ≤ 44 字节 → `embstr`；否则 `raw` |
| List | `listpack`（7.0+，小列表）、`quicklist` | 超过 `list-max-listpack-size`（默认 128 或 8KB 等，按配置）后节点升级 |
| Hash | `listpack`、`hashtable`（8.10+ 引入 compact hash 编码） | 字段数 > `hash-max-listpack-entries`（512）或任一字段/值 > `hash-max-listpack-value`（64） |
| Set | `intset`、`listpack`（7.2+）、`hashtable` | 全整数且 ≤ `set-max-intset-entries`（512）→ `intset`；小集合 ≤ `set-max-listpack-entries`（128）且值 ≤ 64 → `listpack`；否则 `hashtable` |
| ZSet | `listpack`、`skiplist` | 成员数 > `zset-max-listpack-entries`（128）或成员 > `zset-max-listpack-value`（64） |
| Stream | `stream`（rax + listpack） | 固定 |

> 小聚合类型（hash/list/set/zset）用 listpack/intset 紧凑编码可节省约 5~10 倍内存；阈值可调，但调大会增加单次操作 CPU 开销，需权衡。

### 4.4 SDS（简单动态字符串）

- Redis 自己实现的字符串结构 `sds`，替代 C 字符串：记录 `len`（已用长度）与 `alloc`（分配长度），`flags` 表示类型（`sdshdr5/8/16/32/64`，按长度选择最小头）。
- 优点：`O(1)` 取长度；二进制安全（不依赖 `\0` 结尾）；**空间预分配**（`< 1MB` 时翻倍，`≥ 1MB` 时每次多分配 1MB）减少 `APPEND` 的重新分配；**惰性释放**（缩短时不立即归还内存，供后续追加复用）；杜绝缓冲区溢出。
- String、Hash 的 field/value、Set 成员、ZSet 成员等底层都用 SDS 存字符串。

### 4.5 dict（哈希表）与渐进式 rehash

- Redis 的全局键空间、Hash 类型的大编码、Set 的 `hashtable` 编码都基于 `dict`：内部是**两张哈希表** `ht[0]`、`ht[1]` + 一个 `rehashidx`。
- 负载因子（`used / size`）超过阈值（未做 `BGSAVE/BGREWRITEAOF` 时 ≥ 1，做持久化时 ≥ 5）或低于 0.1（`dict_force_resize_ratio` 等）时触发扩容/缩容。
- **渐进式 rehash**：不在一次操作中搬迁全部桶，而是在后续每次增删改查时顺便搬迁 `rehashidx` 上的一个桶，并配合定时任务批量搬迁；期间查询同时查 `ht[0]` 和 `ht[1]`，新增只写入 `ht[1]`。
- 这样避免了大 key 空间一次性 rehash 造成的长时间阻塞；`DICT_HT_INITIAL_SIZE` 默认 4。
- 哈希函数用 SipHash（`dict` 的 `hashFunction`，带随机种子）防哈希碰撞攻击。

### 4.6 listpack / ziplist / quicklist / intset

- **ziplist**（旧版，≤ 6.2 用于 hash/zset/list）：连续内存的紧凑双向链表，每项存 `prevlen`、`encoding`、`data`；缺点是级联更新（一个 entry 变长可能引发后续 `prevlen` 连锁扩容）。
- **listpack**（7.0+ 替代 ziplist 用于 hash/zset，7.2+ 也用于小 set）：同样连续内存，但每个 entry 只记录自身长度（`entry-len` + `backlen`），**没有级联更新问题**，遍历可从两端进行。
- **quicklist**（List 的编码）：一个双向链表，每个节点是一个 listpack；通过 `list-max-listpack-size` 控制每个节点大小，兼顾内存紧凑与两端 `O(1)` 操作；7.0+ 的 quicklist 节点统一为 listpack（旧版有 ziplist 节点）。
- **intset**（全整数小 Set）：有序数组，按整数宽度（int16/int32/int64）存储，二分查找；插入非整数或超过 `set-max-intset-entries` 后转 `listpack`/`hashtable`。

### 4.7 跳表（skiplist）

- ZSet 在大编码下使用 **跳表 + 哈希表**：哈希表存 `member → score`（`O(1)` 查分数），跳表按 `score` 有序排列（`O(log n)` 范围查询与排名）。
- 跳表节点有随机层数（每层晋升概率 1/4，最高 32 层），每层有前进指针与跨度 `span`（用于 `ZRANK` 计算排名）。
- 相比红黑树：实现简单、范围查询友好、内存稍多但可调；Redis 作者认为在“范围查询 + 插入删除”混合场景跳表更合适。

### 4.8 rax（基数树）与 Streams

- Stream 底层是 **rax**（压缩前缀树/基数树），每个 key 是消息 ID（大端编码的 16 字节），value 是消息体（一个 listpack 存多个字段值）。
- rax 支持快速按 ID 定位、范围遍历、前缀匹配；Stream 的消费组、PEL 也基于 rax 存储。
- 消息 ID 单调递增，`XADD` 是 `O(1)` 追加；`XRANGE` 按 ID 区间定位是 `O(log n)` 起。

### 4.9 过期删除与内存回收

- **惰性删除**：任何读写 key 的命令都会先 `expireIfNeeded()`，过期则删除（主库删除并传播 `DEL`，从库返回空但不删）。
- **定期删除**：`serverCron` 中的 `activeExpireCycle` 周期性从 `expires` 字典抽样（默认 `active-expire-effort 1`，可调 1~10 提高力度），每轮限时执行，避免长时间阻塞。
- 过期键多、内存压力大时可调大 `active-expire-effort` 或缩短 `hz`；`INFO stats` 的 `expired_keys` 可观察累计过期删除数。
- 主库删除过期键后会向从库/AOF 传播 `DEL`/`UNLINK`，保证主从一致；从库不会自行删除过期键（逻辑上不可见）。
- **淘汰**（`maxmemory` 触发）与**过期**是两套机制：过期是按 TTL 主动/被动删除，淘汰是内存达到上限后按 `maxmemory-policy` 选择牺牲品，详见第 7 章。

### 4.10 为什么单线程还这么快，以及哪些操作会阻塞

快的因素：纯内存操作、单线程无锁无竞争、高效数据结构（listpack/跳表/rax/SDS）、I/O 多路复用、RESP 协议简单、Pipeline 减少 RTT。

可能阻塞全服的操作（线上要避开）：

| 操作 | 原因 |
|---|---|
| `KEYS *`、`FLUSHALL`/`FLUSHDB`（同步）、`HGETALL`/`SMEMBERS`/`LRANGE 0 -1` 大对象 | `O(n)` 遍历，数据量大时耗时 |
| `DEL` 大 key | 同步释放内存；改用 `UNLINK` |
| 大 key 的 `ZADD`/`HSET` 触发编码转换或扩容 | 一次性分配与搬迁 |
| Lua 脚本/Functions 死循环或慢逻辑 | 阻塞全服；用 `SCRIPT KILL`/`lua-time-limit` |
| AOF `appendfsync always` 且磁盘慢 | 主线程等待 fsync |
| `fork()` 大内存实例（RDB/AOF 重写/全量同步） | 页表复制耗时（与内存页数成正比） |
| 大范围 `SCAN` 一次 `COUNT` 太大、`SORT` 大列表 | 单次耗时高 |
| `DEBUG SLEEP`、`MONITOR` 高并发下 | 调试/监控开销 |

### 4.11 自检清单

- [ ] 能解释“Redis 单线程”指什么、I/O 线程与后台线程分别做什么。
- [ ] 能说出 SDS 相比 C 字符串的 4 个优点。
- [ ] 能描述 dict 渐进式 rehash 的触发条件与过程，以及为什么不会阻塞。
- [ ] 能说出 listpack 相比 ziplist 解决了什么问题、quicklist 的结构。
- [ ] 能解释 ZSet 为什么同时用跳表和哈希表，`ZRANK` 如何做到 `O(log n)`。
- [ ] 能说出惰性删除、定期删除、淘汰三者的区别，以及从库为什么不会主动删过期 key。
- [ ] 能列出至少 5 种会阻塞 Redis 的常见操作并给出替代方案。

---

## 第 5 章 持久化

### 5.1 核心要点

- Redis 提供三种持久化方式：**RDB 快照**、**AOF 命令日志**、**RDB + AOF 混合**（7.0+ 默认 AOF 格式即“RDB 前导 + 增量命令”）；也可以完全关闭持久化（纯缓存场景）。
- 持久化主要用于**重启恢复**与**备份/灾备**；主从复制解决的是可用性，不等于备份。
- 持久化通过 `fork()` 子进程完成，主进程借助 **写时复制（COW）** 继续服务；`fork` 与 COW 会带来额外内存占用（极端情况可接近翻倍）与短暂停顿。
- 宕机时可能丢失的数据量：RDB 取决于 `save` 间隔；AOF 取决于 `appendfsync`（`always` 几乎不丢，`everysec` 最多约 1 秒，`no` 由操作系统决定）。

### 5.2 RDB（Redis Database）

RDB 是某一时刻数据集的紧凑二进制快照。

```conf
# redis.conf
dbfilename dump.rdb
dir /var/lib/redis

# 自动快照触发条件：满足任意一行即触发 BGSAVE
# 语法：save <秒> <写命令次数>
save 3600 1 300 100 60 10000
# 关闭自动 RDB：save ""
```

```text
# 手动触发
SAVE          # 同步阻塞，直到快照完成（生产慎用，会阻塞所有客户端）
BGSAVE        # 后台 fork 子进程生成快照（推荐）
LASTSAVE      # 最近一次成功快照的 Unix 时间戳
INFO persistence
```

- **优点**（官方列举）：单文件紧凑，非常适合备份与归档（如每小时保留 24 小时、每天保留 30 天）；适合灾备，可传到远端数据中心或对象存储；对性能影响小（主进程只 fork 子进程，不做磁盘 I/O）；大数据集重启恢复比 AOF 快；从库支持重启/故障转移后的部分重同步。
- **缺点**：无法做到秒级最小化数据丢失（`save` 之间宕机会丢失这段写入）；`fork()` 在大内存实例上可能耗时（与页表大小相关）；RDB 格式跨版本兼容性有限（旧版本无法加载新版本生成的 RDB）。
- 相关配置：`stop-writes-on-bgsave-error yes`（快照失败时拒绝写，默认开）、`rdbcompression yes`（LZF 压缩）、`rdbchecksum yes`（CRC64 校验）、`rdb-del-sync-files no`。
- RDB 文件校验与修复：`redis-check-rdb dump.rdb`。

### 5.3 AOF（Append Only File）

AOF 记录每条写命令（以 RESP 协议格式追加），重启时重放重建数据集。

```conf
appendonly yes
appendfilename "appendonly.aof"
appenddirname "appendonlydir"        # 7.0+ AOF 文件所在目录
appendfsync everysec                 # always | everysec | no

# 自动重写触发条件：AOF 大小比上次重写后增长 >= 100%，且不小于 64mb
auto-aof-rewrite-percentage 100
auto-aof-rewrite-min-size 64mb

# 重写期间不 fsync（降低延迟抖动，但可能多丢数据）
no-appendfsync-on-rewrite no

# 7.0+ 混合格式（默认 yes）：重写时用 RDB 格式写前导，后续追加 AOF 命令
aof-use-rdb-preamble yes

# 启动时若 AOF 末尾被截断是否继续加载（默认 yes）
aof-load-truncated yes

# AOF 写入时是否带时间戳注释（便于按时间点恢复）
aof-timestamp-enabled no
```

`appendfsync` 三选一（官方对比）：

| 取值 | 行为 | 数据丢失窗口 | 性能 |
|---|---|---|---|
| `always` | 每次写命令追加后都 `fsync` | 几乎不丢（除非磁盘/系统故障） | 最慢 |
| `everysec` | 每秒 `fsync` 一次（默认） | 最多约 1 秒 | 足够快，官方推荐 |
| `no` | 不主动 `fsync`，交给操作系统刷盘 | 可能数十秒 | 最快，最不安全 |

**AOF 重写**：AOF 会随写入不断膨胀（如 `INCR` 100 次产生 100 条记录，但只需保留最终值）。重写用当前数据集生成“重建所需的最小命令集”：

- 7.0 起 AOF 是**多部分 AOF（MP-AOF）**：一个 `base` 文件（RDB 或 AOF 格式）+ 多个 `incr` 增量文件 + `manifest` 清单文件，统一放在 `appenddirname` 目录下；重写时父进程打开新的增量文件继续写，子进程生成新 base，完成后原子替换 manifest。
- 触发方式：`BGREWRITEAOF` 手动触发，或满足 `auto-aof-rewrite-percentage` + `auto-aof-rewrite-min-size` 自动触发。
- 重写期间若失败会按退避策略降低重试频率，避免频繁失败重试产生大量增量文件。
- 混合持久化（`aof-use-rdb-preamble yes`）：AOF 重写时 base 部分用 RDB 二进制格式，加载快、体积小；增量部分仍是命令日志，兼顾恢复速度与数据安全。

### 5.4 AOF 损坏与截断处理

- **末尾截断**（机器掉电常见）：默认 `aof-load-truncated yes` 会打印警告并截断到最后一个完整命令继续启动；设为 `no` 则拒绝启动。
- **文件损坏**（中间出现非法命令）：可用 `redis-check-aof` 修复：

```bash
# 检查并修复 AOF（--fix 会截断到第一个错误位置，丢弃之后的命令）
redis-check-aof --fix appendonlydir/appendonly.aof.1.incr.aof

# 检查 RDB 文件
redis-check-rdb dump.rdb
```

> 7.0+ 的 AOF 目录包含 manifest、base、incr 多个文件，修复前先备份整个 `appendonlydir` 目录；官方建议在修复后启动对比数据。

### 5.5 如何选择与组合

| 场景 | 推荐 |
|---|---|
| 纯缓存，可接受重启后冷启动 | 可关闭持久化（`save ""`、`appendonly no`）；或只留 RDB 做冷备 |
| 一般业务，允许秒级丢失 | `appendonly yes` + `appendfsync everysec`（默认即混合持久化） |
| 对丢失极敏感（订单、账务） | `appendonly yes` + `appendfsync always`（评估延迟），配合主从/集群与外部持久化方案 |
| 需要定期归档、跨机房传输 | 周期性 `BGSAVE` 或 `redis-cli --rdb`，把 RDB 传到对象存储 |
| 从 RDB 切换到 AOF | 先 `CONFIG SET appendonly yes` 开启 AOF（后台生成初始 AOF），再 `CONFIG SET save ""` 关闭 RDB 自动快照，最后 `CONFIG REWRITE` 持久化配置；切换后重启验证 |

启动加载优先级：**若 AOF 开启且文件存在，优先加载 AOF**；否则加载 RDB。混合持久化下 AOF 文件本身就是“RDB 前导 + AOF 增量”。

### 5.6 备份与恢复

```bash
# 1. 生成 RDB 快照（后台）
redis-cli BGSAVE
redis-cli LASTSAVE

# 2. 复制 RDB 文件到备份目录（建议先确认 BGSAVE 完成，或直接拉取）
cp /var/lib/redis/dump.rdb /backup/dump-$(date +%F-%H%M).rdb

# 也可以从远端实例直接拉取 RDB（不影响线上服务）
redis-cli -h prod-redis --rdb /backup/prod-$(date +%F).rdb

# 3. 恢复：停服务 -> 放回 dump.rdb 到 dir 目录 -> 启动（确保文件名与 dbfilename 一致）
```

AOF 备份的注意事项（官方明确提示）：

- 7.0+ 直接拷贝/tar `appendonlydir` 目录即可备份，但**若备份时正在重写，可能得到无效备份**。
- 安全做法：备份前先关闭自动重写并确认当前没有重写在进行：

```text
CONFIG SET auto-aof-rewrite-percentage 0
INFO persistence
# 确认 aof_rewrite_in_progress:0
# 然后打包 appendonlydir 目录；备份完成后恢复原值
```

- **8.10+ `BACKUP` 命令族**：基于多部分 AOF 提供节点级在线备份与恢复（命令页见官方文档，可配合 `CLUSTER MIGRATION STATUS` 等能力使用）；在 8.10+ 版本中优先考虑用 `BACKUP` 替代手工拷贝。

### 5.7 自检清单

- [ ] 能说出 RDB 与 AOF 各自的优缺点，以及 `appendfsync` 三种取值的数据丢失窗口。
- [ ] 能解释 `BGSAVE` 的 `fork()` + COW 机制，以及它为什么可能造成延迟与内存上涨。
- [ ] 知道 AOF 重写的触发条件、`BGREWRITEAOF` 的作用和 7.0+ MP-AOF 的文件组成（base/incr/manifest）。
- [ ] 能说出 AOF 末尾截断与中间损坏分别怎么处理（`aof-load-truncated`、`redis-check-aof --fix`）。
- [ ] 知道从 RDB 切到 AOF 的步骤，以及 AOF 开启时启动优先加载 AOF。
- [ ] 能写出一次完整的 RDB 备份与恢复流程，并说出备份 AOF 目录时的重写风险。

---

## 第 6 章 高可用与扩展

### 6.1 主从复制

- 一主多从（主库可写、从库默认只读 `replica-read-only yes`），复制是**异步**的；从库可以级联挂载从库。
- 主库继续处理请求的同时，从库进行初次全量同步或断线后的部分重同步，主库侧非阻塞；从库初次同步完成后需清空旧数据并加载新数据，期间会阻塞读请求。

```conf
# 从库配置（方式一：配置文件）
replicaof 127.0.0.1 6379
masterauth "master-password"
replica-read-only yes

# 从库配置（方式二：运行时命令，7.0+ 使用 REPLICAOF）
REPLICAOF 127.0.0.1 6379
# 取消复制，晋升为主库
REPLICAOF NO ONE
```

复制的工作过程（`PSYNC`）：

1. 从库连接主库，发送 `PSYNC <replid> <offset>`；首次同步时 replid 未知，发送 `PSYNC ? -1`。
2. 主库若判定可以**部分重同步**（replid 匹配且 offset 在复制积压缓冲区 `repl-backlog` 范围内），只发送缺失部分；否则执行**全量同步**：主库 `fork` 子进程生成 RDB 发送给从库，期间的新写命令缓存在复制缓冲区，RDB 发完后补发。
3. 之后主库持续把写命令流（复制流）发给从库；从库异步回报已处理的偏移量（`replconf ack`）。
4. 主库使用**复制积压缓冲区**（环形缓冲区，`repl-backlog-size` 默认 1MB，可调大）支持断线后的部分重同步；从库重启/故障转移后若新主库 `replid` 与偏移匹配，也可用 `PSYNC` 做部分同步。
5. **无盘复制**（`repl-diskless-sync yes`，`repl-diskless-sync-delay 5`）：主库不落盘，直接通过 socket 把 RDB 发给从库，适合磁盘慢/网络快的场景。

关键配置与命令：

```conf
repl-backlog-size 64mb
repl-backlog-ttl 3600
repl-timeout 60
repl-ping-replica-period 10
repl-diskless-sync yes
repl-diskless-sync-delay 5
repl-diskless-load disabled        # disabled | on-empty-db | swapdb

# 主库可配置“至少有 N 个从库且延迟不超过 L 秒才允许写”，降低脑裂丢数据风险
min-replicas-to-write 1
min-replicas-max-lag 10
```

```text
INFO replication
ROLE
```

要点与限制：

- **异步复制 = 可能丢数据**：主库在确认写成功但尚未同步到从库时宕机，故障转移后这些写入会丢失；`min-replicas-to-write` 可缩小窗口但会牺牲可用性。
- **过期键**：主库删除过期键后向从库传播 `DEL`；从库不自行删除过期键，读时逻辑上视为不存在（保证主从一致）。
- **从库的 maxmemory**：从库也会触发淘汰（按自身 `maxmemory`），若从库内存上限小于主库，可能提前淘汰数据导致主从不一致——从库的 `maxmemory` 应不小于主库（或适当忽略淘汰）。
- 复制用于**读写分离、故障转移、备份**；从库读存在主从延迟（`INFO replication` 的 `master_repl_offset` 与 `slave_repl_offset` 差值），强一致读必须读主库。
- 只读从库可用于报表、备份、全量扫描等重操作，避免影响主库。

### 6.2 Sentinel（哨兵）

Sentinel 是独立运行的监控进程（通常 3 个或 5 个奇数个节点），负责：**监控**主从是否存活、**通知**客户端/其他哨兵、**自动故障转移**（选新主、改配置、通知从库）、**配置提供者**（客户端通过 Sentinel 查询当前主库地址）。

部署要求（官方）：

1. **至少 3 个 Sentinel 实例**，且分布在相互独立故障域的机器/可用区上。
2. Sentinel + Redis 不保证故障时已确认写入不丢失（异步复制）；只能通过配置缩小丢失窗口。
3. 客户端需要支持 Sentinel（主流客户端都支持）。
4. 高可用方案必须定期演练，否则可能在凌晨故障时才发现配置错误。
5. **Docker/NAT 环境**要特别注意端口映射与 `announce-ip/announce-port` 等配置，否则 Sentinel 自动发现会拿到容器内网地址导致客户端连不上。
6. 若 Redis 有密码，Sentinel 自身也需要认证配置（`requirepass` 与 `sentinel auth-pass`）。

```conf
# sentinel.conf 示例
port 26379
daemonize yes
logfile /var/log/redis/sentinel.log
dir /var/lib/redis/sentinel

# 监控主库：quorum=2 表示至少 2 个哨兵认为主库客观下线才触发故障转移
sentinel monitor mymaster 127.0.0.1 6379 2

# 主库认证密码（若主库设置了 requirepass）
sentinel auth-pass mymaster "master-password"

# 超过 30 秒无响应视为主观下线
sentinel down-after-milliseconds mymaster 30000

# 故障转移后最多允许多少个从库同时同步新主库
sentinel parallel-syncs mymaster 1

# 故障转移超时时间（毫秒）
sentinel failover-timeout mymaster 180000
```

```bash
# 启动哨兵（redis-sentinel 是 redis-server 的软链，等价于 redis-server sentinel.conf --sentinel）
redis-sentinel /etc/redis/sentinel.conf
# 或
redis-server /etc/redis/sentinel.conf --sentinel
```

```text
# 常用命令
SENTINEL masters
SENTINEL master mymaster
SENTINEL replicas mymaster
SENTINEL sentinels mymaster
SENTINEL get-master-addr-by-name mymaster
SENTINEL failover mymaster        # 手动强制故障转移
SENTINEL ckquorum mymaster        # 检查 quorum 与可用哨兵数量
SENTINEL reset mymaster
```

故障判定与转移流程：

1. **SDOWN（主观下线）**：单个 Sentinel 在 `down-after-milliseconds` 内收不到主库有效响应（`PING` 未回），认为主库主观下线。
2. **ODOWN（客观下线）**：该 Sentinel 询问其他哨兵，若同意主库下线的哨兵数达到 `quorum`，则标记为客观下线并进入选举。
3. **选举领头哨兵（leader）**：基于 Raft 风格的投票，得到多数哨兵票数（`max(quorum, 多数)`）的哨兵负责执行故障转移；每个配置纪元（config epoch）只能选一次，保证唯一。
4. **选新主库**：过滤掉下线、断线太久、`replica-priority` 为 0 的从库；按 `replica-priority` 从小到大、复制偏移量最大、runid 字典序最小的顺序选择。
5. **切换**：对选中的从库执行 `REPLICAOF NO ONE` 晋升为主库；向其余从库发送 `REPLICAOF new-master`；更新 Sentinel 配置并**通过 Pub/Sub 发布事件**（如 `+switch-master`、`+sdown`、`-sdown`、`+odown`、`+failover-state-*`）；客户端订阅 `+switch-master` 或重新向 Sentinel 查询主库地址。
6. **TILT 模式**：若 Sentinel 发现系统时间异常跳变或 CPU 负载过高，会进入 TILT 模式（最长 30 秒）暂停操作，防止错误判定。

要点：

- Sentinel 自身没有持久化数据，但会持久化配置文件中的主从拓扑与纪元信息；哨兵之间通过 `__sentinel__:hello` 频道自动发现。
- `quorum` 只用于判定 ODOWN，**不决定**选举票数；要保证真正容错，至少需要 `majority` 个哨兵存活。
- Sentinel 只解决“主从 + 自动选主”，**不解决数据分片**；数据量大或写入高时需要 Cluster。

### 6.3 Redis Cluster（集群）

#### 6.3.1 核心概念

- **哈希槽（hash slot）**：Cluster 固定有 **16384 个槽**；每个 key 通过 `CRC16(key) mod 16384` 映射到一个槽，槽分配给某个主节点。
- **数据分片**：每个主节点负责一部分槽；客户端访问不在本节点的 key 时，节点返回 `MOVED <slot> <ip:port>`（槽已稳定归属别的节点）或 `ASK <slot> <ip:port>`（槽正在迁移中）重定向。
- **复制与高可用**：每个主节点可以有若干从节点；主节点故障且多数主节点判定其下线后，其从节点参与选举晋升；**集群在多数主节点不可用或无法互相通信时整体不可用**（不满足 CP，也不满足强 AP，官方描述为“在分区时提供一定程度的可用性”）。
- **节点通信**：节点间通过 **cluster bus 端口**（默认客户端端口 + 10000）使用二进制 gossip 协议交换节点状态、槽分配、故障检测信息。
- **集群规模建议**：官方建议集群主节点数量不超过约 1000 个；主节点数应至少 3 个（满足多数选举）。
- **多键操作限制**：`MGET`、`MSET`、`SUNION`、事务、Lua 脚本涉及的所有 key 必须在同一个槽；可用 **hash tag** 强制同槽：`{user1000}.following` 与 `{user1000}.followers` 都按 `user1000` 计算槽位。
- **数据库**：Cluster 只有 **db0**，`SELECT` 其他库不可用。

#### 6.3.2 配置与搭建

每个节点的 `redis.conf` 最小配置：

```conf
port 7000
cluster-enabled yes
cluster-config-file nodes-7000.conf
cluster-node-timeout 5000
appendonly yes
dir /var/lib/redis/7000
```

- `cluster-enabled yes`：启用集群模式。
- `cluster-config-file`：集群自动维护的状态文件（**不要手工编辑**），记录节点 ID、槽分配、其他节点信息等。
- `cluster-node-timeout`：节点失联超过该时间（毫秒）被视为故障；同时影响故障检测、副本迁移等。
- 其他重要项：`cluster-port`（bus 端口，默认 `port+10000`）、`cluster-require-full-coverage`（默认 `yes`：只要有槽未被覆盖则整个集群拒绝服务；设为 `no` 可让部分槽不可用时其他槽继续服务）、`cluster-allow-reads-when-down`、`cluster-replica-validity-factor`、`cluster-replica-no-failover`、`cluster-announce-ip/port/bus-port`（NAT/Docker 场景）。

6 节点（3 主 3 从）创建集群：

```bash
# 1. 启动 6 个实例（端口 7000~7005），每个用对应端口的配置
redis-server /etc/redis/7000/redis.conf
# ... 其余 5 个实例

# 2. 创建集群，--cluster-replicas 1 表示每个主节点配 1 个从节点
redis-cli --cluster create 127.0.0.1:7000 127.0.0.1:7001 127.0.0.1:7002 \
  127.0.0.1:7003 127.0.0.1:7004 127.0.0.1:7005 \
  --cluster-replicas 1

# 3. 校验集群
redis-cli --cluster check 127.0.0.1:7000
redis-cli --cluster info 127.0.0.1:7000
```

常用集群管理命令：

```text
CLUSTER INFO                          # 集群状态：cluster_state:ok、槽数量等
CLUSTER SLOTS                         # 槽区间与节点映射
CLUSTER SHARDS                        # 更结构化的分片信息（7.0+）
CLUSTER NODES                         # 节点列表、角色、槽、复制关系
CLUSTER KEYSLOT mykey                 # 计算 key 所在槽
CLUSTER COUNTKEYSINSLOT 1234          # 某槽中的 key 数量
CLUSTER GETKEYSINSLOT 1234 10         # 列出某槽中的 key
CLUSTER MEET <ip> <port>              # 将节点加入集群
CLUSTER ADDSLOTS 0 1 2 ...            # 手动分配槽
CLUSTER FORGET <node-id>              # 从集群移除某节点（需在每个节点执行）
CLUSTER REPLICATE <node-id>           # 把当前节点设为某主节点的从节点
CLUSTER FAILOVER [FORCE|TAKEOVER]     # 在从节点上手动故障转移到该从节点
CLUSTER MIGRATION STATUS              # 8.12+ 查看迁移进度
```

```bash
# 带 -c 的 redis-cli 会自动跟随重定向
redis-cli -c -p 7000
127.0.0.1:7000> SET user:1000 "Alice"
-> Redirected to slot [5370] located at 127.0.0.1:7001
OK
```

#### 6.3.3 扩缩容与槽迁移

```bash
# 在线重分片：把指定槽从源节点迁到目标节点
redis-cli --cluster reshard 127.0.0.1:7000 \
  --cluster-from <source-node-id> \
  --cluster-to <target-node-id> \
  --cluster-slots 1000 \
  --cluster-yes

# 平衡各主节点槽数量
redis-cli --cluster rebalance 127.0.0.1:7000

# 加入新节点（空节点）
redis-cli --cluster add-node 127.0.0.1:7006 127.0.0.1:7000
# 作为某主节点的从节点加入
redis-cli --cluster add-node 127.0.0.1:7007 127.0.0.1:7000 --cluster-slave --cluster-master-id <master-id>

# 移除节点（主节点必须先清空槽或先 failover 成从节点）
redis-cli --cluster del-node 127.0.0.1:7000 <node-id>
# 移除已故障节点：向所有节点广播 CLUSTER FORGET
redis-cli --cluster call 127.0.0.1:7000 cluster forget <node-id>

# 升级节点：先 CLUSTER FAILOVER 把主库切到从库，再升级原主库
```

槽迁移过程中 `MIGRATE` 命令逐个搬迁 key；槽处于 `MIGRATING`（源节点）/`IMPORTING`（目标节点）状态时，客户端访问会收到 `ASK` 重定向并需发送 `ASKING` 命令。集群还支持**副本自动迁移（replica migration）**：当某主节点没有任何可用从节点时，其他有多余从节点的主节点会自动转移一个从节点过去，提升容错。

#### 6.3.4 故障转移与一致性

- **故障检测**：节点间通过 gossip 互相 `PING/PONG`；超过 `cluster-node-timeout` 无响应标记为 `PFAIL`（可能下线），当多数主节点都认为其 `PFAIL` 时升级为 `FAIL`（客观下线）。
- **从节点晋升**：主节点 `FAIL` 后，其从节点延迟一段时间（按复制偏移量排序，偏移量最大的更早发起选举）发起选举，获得多数主节点投票后晋升，接管原主节点的槽。
- **手动故障转移**：`CLUSTER FAILOVER` 在从节点执行，会先与主节点协商暂停写入、等待复制偏移追上，再切换，尽量不丢数据；`FORCE`/`TAKEOVER` 用于主节点不可达时的强制切换。
- **数据一致性**：Cluster 使用异步复制，故障转移时同样可能丢失未同步的写入；`WAIT numreplicas timeout` 可等待指定数量的从节点确认。
- **集群限制**：不支持跨槽的多键命令/事务/Lua；不支持 `SELECT`；`KEYS`/`SCAN` 只能看到当前节点上的 key（需要遍历所有主节点）；`MIGRATE` 用于槽迁移。

#### 6.3.5 客户端如何访问 Cluster

- 客户端需支持 Cluster 协议（Jedis 的 `JedisCluster`、Lettuce 的 `RedisClusterClient`、Spring Data Redis 的 `RedisClusterConfiguration` 等），启动时提供种子节点列表，客户端通过 `CLUSTER SLOTS/SHARDS` 缓存槽映射。
- 客户端收到 `MOVED` 会更新槽映射并重试；收到 `ASK` 只对本次请求先发 `ASKING` 再访问目标节点，不更新映射。
- 集群模式下 key 设计要提前考虑 hash tag，避免需要跨槽的多键操作。

### 6.4 高可用方案选型对比

| 方案 | 数据分片 | 自动故障转移 | 适用场景 | 主要限制 |
|---|---|---|---|---|
| 单机 + 持久化 | 否 | 否 | 开发、小规模、可容忍短时中断 | 单点 |
| 主从复制 | 否 | 需人工/外部脚本 | 读写分离、备份、冷备 | 主库故障需手动切换 |
| 主从 + Sentinel | 否 | 是 | 数据量不大、需要自动选主 | 不能水平扩展写能力；异步复制可能丢写 |
| Redis Cluster | 是（16384 槽） | 是 | 大数据量、高写入吞吐 | 多键操作受槽限制；运维复杂度高；只有 db0 |

### 6.5 自检清单

- [ ] 能说出主从复制的全量同步与部分重同步（`PSYNC`、replid、offset、repl-backlog）的区别与触发条件。
- [ ] 知道 `min-replicas-to-write`/`min-replicas-max-lag` 的作用，以及异步复制为什么会丢数据。
- [ ] 能描述 Sentinel 的 SDOWN/ODOWN、quorum、leader 选举、选新主的规则。
- [ ] 能说出至少 3 条 Sentinel 部署注意事项（至少 3 个实例、独立故障域、Docker/NAT 地址、客户端支持、定期演练）。
- [ ] 能解释 16384 个哈希槽、`MOVED` 与 `ASK` 的区别、hash tag 的用途。
- [ ] 能写出搭建 3 主 3 从 Cluster 的关键配置和 `redis-cli --cluster create` 命令。
- [ ] 知道 Cluster 的多键限制、`cluster-require-full-coverage` 的含义，以及 `CLUSTER FAILOVER` 的用途。
- [ ] 能对比主从、Sentinel、Cluster 的适用场景与限制。

---

## 第 7 章 内存管理与缓存实战

### 7.1 内存都花在哪了

- `INFO memory` 的关键字段：`used_memory`（Redis 分配器实际分配的总字节数）、`used_memory_human`、`used_memory_rss`（操作系统看到的常驻内存）、`used_memory_peak`（峰值）、`used_memory_dataset`（数据集本身占用）、`mem_fragmentation_ratio`（`used_memory_rss / used_memory`，大于 1 说明有内存碎片，远大于 1.5 可考虑开启 `activedefrag yes`）。
- 内存组成：**数据本身**（key 对象、value 对象、过期时间字典）+ **数据结构开销**（dict 哈希表、跳表、listpack 节点等）+ **客户端缓冲区** + **复制积压缓冲区 / AOF 缓冲区** + **Lua 脚本缓存 / 函数库 / 模块** + **内存碎片**。
- `INFO memory` 中 `mem_not_counted_for_evict` 是未被计入 `maxmemory` 统计的复制缓冲与 AOF 缓冲；`maxmemory` 约束的是 `used_memory`，**复制与 AOF 缓冲不在 `maxmemory` 内**，因此需要为它们预留内存，否则可能超过物理内存。
- `MEMORY USAGE key [SAMPLES n]` 可查看单个 key 的字节占用；`MEMORY STATS` 给出整体内存分布；`MEMORY DOCTOR` 给出诊断建议。

```text
CONFIG GET maxmemory
CONFIG GET maxmemory-policy
INFO memory
MEMORY USAGE user:1
MEMORY STATS
MEMORY DOCTOR
```

### 7.2 maxmemory 与淘汰策略

- `maxmemory` 默认 `0`（不限制，32 位实例隐式 3GB）；当 `used_memory` 超过 `maxmemory` 时，Redis 按 `maxmemory-policy` 淘汰 key，直到降到限制以下，或返回 `OOM command not allowed when used memory > 'maxmemory'` 错误。
- **只有写命令会触发淘汰与 OOM**；读命令在 `noeviction` 下仍正常返回。
- 淘汰是**近似算法**：每次从候选池随机采样 `maxmemory-samples`（默认 5，可调到 10 提高准确度）个 key，按策略挑选牺牲品；不是全局精确排序。

| 策略 | 含义 | 适用场景 |
|---|---|---|
| `noeviction`（默认） | 不淘汰，写命令直接报 OOM 错误 | 数据不允许丢、Redis 当主存储 |
| `allkeys-lru` | 在所有 key 中淘汰最近最少使用的 | 通用缓存，无明确偏好时的推荐默认 |
| `allkeys-lrm`（8.6+） | 淘汰**最近最少修改**（Least Recently Modified）的 key，只读访问不更新“最近使用”时间 | 读多写少、希望保留“经常被读但很久没改”的数据 |
| `allkeys-lfu` | 淘汰访问频率最低的（LFU） | 有明显热点、访问频率差异大 |
| `allkeys-random` | 随机淘汰 | 所有 key 访问概率相近 |
| `volatile-lru` | 只在设置了过期时间的 key 中按 LRU 淘汰 | 同一实例混放缓存与持久数据 |
| `volatile-lrm`（8.6+） | 只在带过期时间的 key 中按 LRM 淘汰 | 同上，按修改时间 |
| `volatile-lfu` | 只在带过期时间的 key 中按 LFU 淘汰 | 同上，按频率 |
| `volatile-random` | 只在带过期时间的 key 中随机淘汰 | 同上 |
| `volatile-ttl` | 淘汰剩余 TTL 最短的 key | 业务能给“更该被淘汰”的数据设更短 TTL |

> `volatile-*` 策略在没有带过期时间 key 时的行为等同于 `noeviction`。纯缓存实例推荐 `allkeys-lru` 或 `allkeys-lfu`，不要用 `volatile-*` 以免缓存 key 没设 TTL 时无法淘汰。

**LRU 的实现**：Redis 的 LRU 是**近似 LRU**，每个对象头里只存一个 24 位的“最近访问时钟”（`lru` 字段），不维护完整链表；采样比较 `lru` 值选最旧者淘汰。LFU 也复用该字段：16 位存储访问频率（Morris 计数器，0~255，按概率递增），8 位存储上次衰减时间。

**LFU 相关配置**：

```conf
# 默认 allkeys-lfu/volatile-lfu 生效
lfu-log-factor 10       # 计数器增长的对数因子：越大，达到高频率需要越多访问
lfu-decay-time 1        # 计数器衰减周期（分钟）：越大衰减越慢
```

**BLESS 淘汰保护（8.12+）**：可以指定某些 key 在任何 `maxmemory-policy` 下都不被选为淘汰候选（适用于 `allkeys-*` 与 `volatile-*`）：

```text
SET session:42 "some value"
BLESS SET session:42 NO-EVICT     # 保护该 key 不被淘汰（key 必须已存在；重复调用返回 0）
BLESS GET session:42              # 查看保护状态，返回 ["NO-EVICT"] 或空数组
BLESS SCAN 0 NO-EVICT             # 遍历受保护的 key（cursor 协议同 SCAN）
BLESS CLEAR session:42 NO-EVICT   # 取消保护（幂等；不受 OOM 限制，始终可执行）
```

- 受保护的 key 永远不会被淘汰；若保护了过多 key 导致无法通过淘汰释放足够内存，Redis 会**容忍一定超额**：`used_memory` 超过 `1.25 × maxmemory` 之后才开始对写命令报 OOM（所有 `maxmemory-policy` 均如此）。
- `INFO stats` 的 `blessed_keys` 报告受保护 key 总数；`MEMORY STATS` 的 `overhead.hashtable.blessed` 报告追踪这些 key 的字典开销。
- 保护标志**跨重启持久化**并随复制传播；生成 `bless`/`unbless` keyspace 通知；`DUMP` 输出不含该标志，`RESTORE` 不会设置它，但 `RESTORE ... REPLACE` 的目标 key 若原本受保护则保留原保护。

**用 `INFO` 评估淘汰效果**：

```text
INFO stats
# keyspace_hits / keyspace_misses   -> 命中率
# evicted_keys                      -> 因 maxmemory 淘汰的 key 数
# expired_keys                      -> 因 TTL 过期的 key 数
# current_eviction_exceeded_time    -> 淘汰超时累计时间
INFO memory
# used_memory_dataset / mem_not_counted_for_evict
INFO commandstats
# 各命令调用次数与耗时（usec）
```

- 如果 `evicted_keys` 持续增长且命中率下降，说明内存不足或策略不合适；如果 `keyspace_misses` 高但 `evicted_keys` 不高，检查 key 是否根本没写进去或 TTL 过短。
- 命中率估算：`keyspace_hits / (keyspace_hits + keyspace_misses)`。

### 7.3 内存优化手段

- **用小聚合编码**：尽量让 hash/list/set/zset 的元素数与单元素大小低于 listpack/intset 阈值（见 4.3）；例如把大量小对象用 Hash 分桶存储，比每个对象一个 String key 省得多。
- **缩短 key 名**：key 名本身占用内存（每个 key 至少一个 SDS 头 + 字典项），在可读性与长度间平衡；共享前缀可用业务缩写。
- **控制过期**：给缓存 key 设置合理 TTL，让过期机制分担淘汰压力；避免大量 key 在同一时刻过期（加随机抖动）。
- **32 位实例**（仅限小内存场景）：指针 4 字节，同等数据内存占用更低，但地址空间受限（`maxmemory` 最多 3GB 左右）；64 位是主流。
- **bit/byte 级操作**：用 Bitmap/Bitfield 存布尔状态、小整数计数器，避免一个字段一个 key。
- **避免大 key**：大 key 不仅占内存，还会导致删除/迁移/同步阻塞；用 `redis-cli --bigkeys` 与 `MEMORY USAGE` 排查，必要时拆分。
- **惰性释放**：开启 `lazyfree-lazy-eviction yes`、`lazyfree-lazy-expire yes`、`lazyfree-lazy-server-del yes`、`replica-lazy-flush yes` 可把大 key 释放放到后台线程（`UNLINK` 也可手动异步删）。
- **内存碎片整理**：`activedefrag yes`（配合 `active-defrag-ignore-bytes`、`active-defrag-threshold-lower/upper`）在碎片率高时在线整理，会消耗一些 CPU。
- **Hash 分片**：单个大 Hash 拆成多个小 Hash（如 `user:1000:{0..15}`），既控制单 key 大小也利于并行与集群分布。

### 7.4 客户端缓冲区与输出限制

- 客户端输出缓冲区过大会导致内存暴涨；通过 `client-output-buffer-limit` 限制：

```conf
# 语法：class hard-limit soft-limit soft-seconds
# normal 普通客户端、slave 从库、pubsub 发布订阅客户端
client-output-buffer-limit normal 0 0 0
client-output-buffer-limit replica 256mb 64mb 60
client-output-buffer-limit pubsub 32mb 8mb 60
```

- 超过硬限制或软限制持续时间超过软秒数，Redis 会强制断开该客户端连接；`INFO clients` 的 `client_output_buffer_limit_disconnections` 可观察。
- `CLIENT LIST` 查看每个连接的 `omem`（输出缓冲占用）、`qbuf`、`obl` 等；慢消费者或大范围查询（如 `LRANGE 0 -1` 大列表）都可能撑爆输出缓冲。

### 7.5 bigkey 与 hotkey

**bigkey**：单个 key 的 value 过大或元素过多（经验阈值：String > 10KB、集合类元素 > 5000 个或总大小 > 1MB，视业务而定）。

- 危害：网络传输耗时（单次响应大）、阻塞其他命令（`O(n)` 操作）、删除时阻塞、集群槽迁移慢、主从全量/部分同步流量大。
- 发现：`redis-cli --bigkeys`（按类型统计元素最多的 key）、`redis-cli --memkeys`（按内存占用采样）、`MEMORY USAGE key`、`DEBUG OBJECT key`（`serializedlength`）。
- 处理：拆分大 key；用 `HSCAN`/`SSCAN`/`ZSCAN`/`SCAN` 增量遍历；删除用 `UNLINK`；压缩 value；集合类分桶。

**hotkey**：某个 key 的 QPS 远高于其他 key。

- 危害：单节点/单分片 CPU 打满；集群下无法通过加节点分摊。
- 发现：`redis-cli --hotkeys`（需要 `maxmemory-policy` 为 LFU，否则会提示不支持）、`INFO commandstats`、`MONITOR`（谨慎，影响性能）、`redis-cli --stat`、客户端埋点或代理层统计。
- 处理：**本地缓存**（客户端缓存/`CLIENT TRACKING` 或 Caffeine 等本地缓存）+ 短 TTL；把 hotkey 复制多份分散到不同节点（加随机后缀，如 `hot:key:{0..9}`，读取时随机选一份）；读写分离（从库分担读）；限流与降级。
- Redis 8.6 起提供原生的热 key 检测命令 `HOTKEYS`（实时统计并上报热 key）：

```text
HOTKEYS START METRICS 2 CPU NET COUNT 10   # 启动检测，按 CPU/NET 指标统计，上报前 10 个热 key
HOTKEYS GET                                # 获取当前热 key 列表
HOTKEYS RESET                              # 清空统计
HOTKEYS STOP                               # 停止检测
```

### 7.6 分布式锁

**基本实现（单实例）**：用 `SET key value NX PX ttl` 一条命令完成“不存在才设置 + 带过期”，避免死锁；`value` 必须是**唯一随机值**（如 UUID）标识持有者，防止误删他人锁。

```text
# 加锁：NX 不存在才成功，PX 30000 表示 30 秒自动过期
SET lock:order:1001 "9b1c7f0e-..." NX PX 30000
# 返回 OK 表示加锁成功；返回 nil 表示锁已被占用

# 释放锁：必须“比较持有者再删除”，保证原子性
# 方式一（8.4+ 原生命令，O(1)）：
DELEX lock:order:1001 IFEQ "9b1c7f0e-..."
# 方式二（Lua 脚本，全版本通用）：
EVAL "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) else return 0 end" 1 lock:order:1001 "9b1c7f0e-..."
```

- **为什么不能用 `GET` + `DEL`**：两步之间锁可能过期并被别人拿到，导致误删他人的锁；必须用 Lua/`DELEX` 保证“判断 + 删除”原子。
- **为什么不能直接用 `DEL`**：可能删除锁超时后被其他客户端持有的锁。
- **续期**：业务执行时间可能超过锁 TTL，需要“看门狗”机制（如 Redisson 的自动续期）定期把锁 TTL 延长；但续期也可能掩盖死锁/阻塞，需谨慎设计。
- **重入**：`SET NX` 实现本身不可重入；需要可重入锁用 Hash 记录 `持有者 + 重入次数` 的 Lua 脚本，或直接用 Redisson。

**Redlock（多主容错）**：当单个 Redis 主节点宕机/主从切换可能丢锁时，官方文档介绍的 Redlock 算法：

1. 准备 **N 个（通常 5 个）相互独立的 Redis 主节点**（不共享复制、不在同一故障域）。
2. 客户端依次向每个节点用相同 key/value/TTL 请求加锁，记录总耗时。
3. 当**多数节点（≥ N/2+1，例如 3/5）**加锁成功，且总耗时小于锁 TTL（需留出时钟漂移余量），认为加锁成功。
4. 若失败，向**所有节点**发送释放锁请求（包括加锁成功的节点）。
5. 失败后随机延迟一段时间重试；获取锁后若需要等待或重试，应重新计算。

要点与争议：

- Redlock 解决的是“单主故障/切换导致锁丢失”的问题，但**不能解决**时钟漂移、进程暂停（GC/虚拟机挂起）导致锁过期后两个客户端同时持锁的竞争问题，需要 fencing token 等额外手段；对正确性要求极高的场景应使用带共识的协调服务（如 ZooKeeper/etcd）或在数据层做幂等校验。
- 官方也指出：**主从异步复制下的单实例锁不满足互斥安全性**（主库加锁成功后宕机，从库未同步该锁，切换后锁丢失）。Redlock 依赖独立节点多数派来降低该风险。
- 现成实现：Redisson（`RLock`）、Lettuce 手动封装、Jedis 手动封装；使用前了解其续期、重试、公平锁等行为。

**高并发互斥的最佳实践**：

- 锁粒度尽量小（按业务 ID 加锁）；锁内逻辑尽量短；设置合理 TTL 并处理续期。
- 释放锁一定校验持有者；业务成功与否都要 `try/finally` 释放。
- 分布式锁**不是**事务：锁只保证互斥，不能保证多操作原子；真正的原子操作应放到 Lua 脚本 / 数据库事务中。
- 能幂等就不要依赖锁：唯一索引、状态机、`SETNX` 去重（如防止重复提交）往往更简单可靠。

### 7.7 缓存问题与限流

#### 7.7.1 缓存穿透

- 现象：查询**不存在**的数据，缓存不命中，请求每次都落到数据库。
- 解决：
  - **缓存空值**：查不到时也写入一个空结果并设短 TTL（如 1~5 分钟），防止同一 key 反复穿透。
  - **布隆过滤器**：在缓存前加 Bloom Filter（`BF.RESERVE`/`BF.ADD`/`BF.EXISTS`），一定不存在的请求直接拒绝；支持删除可用 Cuckoo Filter（`CF.*`）。
  - 参数校验与限流：非法 ID 格式直接拦截。

```text
# Bloom 防穿透示意
BF.RESERVE valid:users 0.001 1000000
BF.ADD valid:users user:1001
BF.EXISTS valid:users user:999999    # 返回 0 直接拒绝，不必查缓存和数据库
```

#### 7.7.2 缓存击穿

- 现象：**某个热点 key 过期的瞬间**，大量并发请求同时未命中，全部打到数据库。
- 解决：
  - **互斥重建**：用分布式锁 `SET lock:rebuild:<key> ... NX PX 5000` 保证只有一个线程回源加载，其他线程短暂等待后重试缓存。
  - **逻辑过期**：value 中存“逻辑过期时间”，物理上不设 TTL 或设较长 TTL；读取发现逻辑过期时由一个线程异步重建，其余线程先返回旧值。
  - **热点数据不设过期/定时后台刷新**，或对热点 key 做多级缓存。

#### 7.7.3 缓存雪崩

- 现象：**大量 key 在同一时间集中过期**，或 Redis 实例整体不可用，导致数据库瞬间压力暴增。
- 解决：
  - TTL 加**随机抖动**（如基础 30 分钟 ± 0~5 分钟），避免集中过期。
  - 多级缓存（本地缓存 + Redis）与 Redis 高可用（主从 + Sentinel/Cluster）。
  - 服务端限流、熔断、降级；数据库连接池保护。
  - 缓存预热：上线/重启前把热点数据提前加载。

#### 7.7.4 缓存与数据库一致性

- 常见模式：**Cache Aside（旁路缓存）**——读时先读缓存，未命中查库并回填；写时先更新数据库，再**删除**缓存（不是更新缓存）。
- 为什么删除而不是更新：并发写时更新缓存可能出现旧值覆盖新值；删除 + 下次读回填更简单。
- 仍有并发窗口（读未命中 → 查库旧值 → 另一个请求更新库并删缓存 → 前一个请求把旧值回填缓存）：常用补偿是**延迟双删**（更新库后延迟几百毫秒再删一次）、**binlog 订阅删除缓存**（如 Canal 订阅 MySQL binlog 后删 Redis）、或给缓存设短 TTL 兜底。
- 强一致场景不要只靠缓存：关键读走数据库或加分布式锁串行化；最终一致是缓存方案的一般目标。

#### 7.7.5 限流与计数器

```text
# 固定窗口：INCR + EXPIRE（非原子，两步之间宕机可能留下无 TTL 的计数）
INCR rate:api:user:1001:2026122110
EXPIRE rate:api:user:1001:2026122110 60

# 原子固定窗口（8.8+）：INCREX 一条命令完成加一、上限判断与设置过期
INCREX rate:api:user:1001 BYINT 1 UBOUND 100 EX 60 ENX
# 返回 [new_value, actual_increment]：
#   - 首次调用返回 [1, 1] 并设置 60s 过期；ENX 保证已存在 TTL 时不会重置窗口
#   - 达到上限后返回 [100, 0]（增量 0 表示本次未生效，不是报错），业务据此拒绝请求
#   - 加 SATURATE 则改为封顶在 100 并返回饱和增量；不加则越界时跳过且不改 TTL

# 滑动窗口日志（ZSet）：score 存时间戳，先清理旧记录再计数
ZADD rate:api:user:1001 1700000000000 "req-1"
ZREMRANGEBYSCORE rate:api:user:1001 -inf (1700000000000-60000
ZCARD rate:api:user:1001
EXPIRE rate:api:user:1001 60
```

- 固定窗口实现简单但有“临界突刺”问题；滑动窗口更平滑但内存占用更高；生产可使用令牌桶（Lua 脚本实现）或网关限流。
- 限流与幂等：`SET idempotent:order:1001 1 NX EX 300` 可实现“5 分钟内同一订单号只处理一次”。

### 7.8 自检清单

- [ ] 能解释 `used_memory`、`used_memory_rss`、`used_memory_peak`、`mem_fragmentation_ratio` 的含义。
- [ ] 能根据业务场景选择合适的 `maxmemory-policy`，并说出 `allkeys-lru` 与 `allkeys-lrm` 的区别。
- [ ] 知道 LRU/LFU 是近似算法，以及 `maxmemory-samples`、`lfu-log-factor`、`lfu-decay-time` 的作用。
- [ ] 能说出 `BLESS SET/GET/CLEAR/SCAN` 的用途及 1.25 倍 `maxmemory` 超额规则。
- [ ] 能说出至少 4 种内存优化手段和至少 3 种排查 bigkey 的方法。
- [ ] 能写出基于 `SET NX PX` + `DELEX IFEQ`（或 Lua）的分布式锁加锁/释放代码，并解释 Redlock 的流程与局限。
- [ ] 能分别说明缓存穿透、击穿、雪崩的现象与至少 2 种解决方案。
- [ ] 能写出 Cache Aside 的读写流程，并解释“为什么删除缓存而不是更新缓存”。
- [ ] 能用 `INCR`+`EXPIRE`、`INCREX`、ZSet 分别实现限流并说明优缺点。

---

## 第 8 章 运维、监控与安全

### 8.1 INFO 命令与关键指标

```text
INFO                # 全部信息
INFO server         # 版本、运行时间、进程 ID、配置文件路径、可执行文件路径
INFO clients        # 连接数、阻塞客户端数、最大输入/输出缓冲
INFO memory         # 内存使用（见 7.1）
INFO persistence    # RDB/AOF 状态：rdb_bgsave_in_progress、aof_enabled、aof_rewrite_in_progress、aof_last_bgrewrite_status 等
INFO stats          # 连接接收数、命令处理数、命中/未命中、过期/淘汰数、网络流量
INFO replication    # 角色、主从地址、偏移量、从库延迟
INFO cpu            # 主进程与子进程 CPU 消耗
INFO commandstats   # 各命令调用次数、总耗时、平均耗时（usec）
INFO latencystats   # 各命令延迟百分位分布
INFO errorstats     # 各类错误计数
INFO keyspace       # 各数据库 key 数量、带过期时间 key 数量、平均 TTL
INFO modules        # 已加载模块
```

`INFO keyspace` 输出示例：

```text
db0:keys=12345,expires=1000,avg_ttl=3600000
```

日常关注：`connected_clients`、`blocked_clients`、`used_memory` 与 `maxmemory`、`evicted_keys`、`keyspace_hits/misses`、`rejected_connections`、`total_commands_processed`、`instantaneous_ops_per_sec`、`rdb_last_bgsave_status`、`aof_last_write_status`、`master_link_status`（从库是否与主库连接正常）。

### 8.2 慢查询日志 SLOWLOG

- 记录执行时间超过阈值的命令（**不含网络往返与排队时间**，只统计命令在服务端的执行耗时）；日志保存在内存列表中，重启丢失。

```conf
slowlog-log-slower-than 10000    # 单位微秒，10000 = 10ms；设为 0 记录所有命令，负数关闭
slowlog-max-len 128              # 最多保留的慢日志条数
```

```text
SLOWLOG GET 10        # 查看最近 10 条；8.12+ 返回第 8 个字段为命令的 CPU 时间
SLOWLOG LEN
SLOWLOG RESET
```

- 慢日志条目包含：自增 ID、Unix 时间戳、执行耗时（微秒）、命令及参数（过长会截断）、客户端地址、客户端名称；8.12 起增加 CPU 时间字段（用于区分“命令本身慢”与“被调度/CPU 饥饿拖慢”，由 `off-cpu-tracking` 配置控制）。
- 阈值建议：一般设为 10ms 左右；QPS 高的实例可设为 1~5ms；通过 `SLOWLOG GET` 找出 `KEYS *`、大范围 `HGETALL`、`SORT`、慢 Lua 脚本等。

### 8.3 延迟监控 LATENCY 与延迟基线

```conf
latency-monitor-threshold 100    # 毫秒，超过该值的事件会被记录；0 表示关闭
```

```text
LATENCY LATEST          # 各事件类型的最新延迟记录
LATENCY HISTORY event   # 某事件的历史记录
LATENCY RESET           # 重置
LATENCY DOCTOR          # 人类可读的诊断建议
```

- 延迟监控记录的是**事件**（`command`、`fast-command`、`fork`、`expire-cycle`、`aof-write`、`eviction-cycle` 等），用于发现“偶发毛刺”。
- `redis-cli --latency`、`--latency-history`、`--latency-dist` 可从客户端视角测量 RTT。
- 常见延迟来源：`fork()`（大内存实例）、慢命令、大 key 删除、AOF `always` 刷盘、内存 swap、CPU 争抢、透明大页（THP）、网络抖动。
- 官方优化方向：使用 `redis-cli --intrinsic-latency 100` 测量系统固有延迟；关闭 THP；避免 swap；使用独立机器；合理设置 `appendfsync`；大 key 拆分与 `UNLINK`。

### 8.4 MONITOR、CLIENT 与实时诊断

```text
MONITOR                 # 实时打印服务端收到的每条命令（调试用，高并发下会严重拖慢性能，严禁长期开启）
CLIENT LIST             # 列出所有连接：id、addr、name、age、idle、cmd、omem、qbuf、obl 等
CLIENT INFO             # 当前连接信息
CLIENT GETNAME
CLIENT SETNAME worker-1
CLIENT KILL ID 12345    # 杀掉指定连接（也可按 ADDR、TYPE、USER、SKIPME 等过滤）
CLIENT PAUSE 5000 WRITE # 暂停写命令 5 秒（用于主从切换/升级窗口）；ALL 表示全部暂停
CLIENT NO-EVICT ON      # 当前连接的输出缓冲不计入淘汰（8.x）
CLIENT TRACKING ON      # 客户端缓存追踪（见 3.7）
```

- `CLIENT LIST` 里 `omem` 大说明该客户端消费慢或查询结果大；`qbuf` 大说明输入缓冲堆积；`idle` 大是空闲连接，可配合 `timeout` 回收。
- `redis-cli --stat` 实时显示 keys、mem、clients、blocked、requests、connections；`--scan` 安全遍历 key。
- `DEBUG` 命令（如 `DEBUG SLEEP`、`DEBUG OBJECT`、`DEBUG JMAP`、`DEBUG SEGFAULT`）仅用于测试，生产应通过 `rename-command` 禁用或限制 ACL。

### 8.5 安全基线

官方安全模型明确指出：**Redis 设计为在受信任环境中由受信任客户端访问**，不要把 Redis 直接暴露到公网。

1. **网络隔离**：`bind` 只监听内网地址或 `127.0.0.1`；用防火墙/安全组限制 6379（以及 Cluster 的 bus 端口 `+10000`）只允许应用服务器访问；`protected-mode yes` 保持开启。
2. **认证与 ACL**：设置强密码（`requirepass` 或 ACL `default` 用户），为不同应用创建最小权限用户；禁用或重命名危险命令。
3. **TLS 加密**：跨网段/云环境启用 TLS，防止明文嗅探。
4. **禁用危险命令**：`FLUSHALL`、`FLUSHDB`、`KEYS`、`CONFIG`、`DEBUG`、`SHUTDOWN`、`MONITOR`、`EVAL` 等通过 ACL 或 `rename-command` 限制。

```conf
# redis.conf 安全示例
bind 10.0.0.11 127.0.0.1
protected-mode yes
requirepass "use-ACL-or-strong-password"
# 重命名危险命令（新名字为空字符串表示禁用该命令）
rename-command FLUSHALL ""
rename-command FLUSHDB ""
rename-command DEBUG ""
rename-command KEYS ""
rename-command CONFIG "CONFIG-5f3a9c"
```

> `rename-command` 只能写在配置文件中，不支持 `CONFIG SET` 运行时修改；使用 `rename-command` 后记得同步修改运维脚本与客户端调用。新版本更推荐用 ACL 精确控制用户可执行的命令。

### 8.6 ACL（访问控制列表）

- Redis 6.0 引入 ACL，支持多用户、按命令/子命令、按 key 模式、按 Pub/Sub 频道授权；`requirepass` 只是给 `default` 用户设密码的旧方式。
- 默认只有一个 `default` 用户：`user default on nopass ~* &* +@all`（无密码、可访问所有 key、所有频道、所有命令）。

**ACL 规则速查**：

| 规则 | 含义 |
|---|---|
| `on` / `off` | 启用/禁用用户（`off` 用户无法 `AUTH`） |
| `>password` | 添加明文密码（存储为 SHA-256 哈希） |
| `<password` | 移除密码 |
| `#hash` | 添加已哈希的密码（SHA-256 十六进制） |
| `!hash` | 移除哈希密码 |
| `~pattern` | 允许访问匹配的 key（`~*` 所有 key；`~cache:*` 仅 `cache:` 前缀） |
| `%R~pattern` / `%W~pattern` / `%RW~pattern` | 按读/写权限限定 key 模式 |
| `allkeys` / `resetkeys` | 等价于 `~*` / 清空 key 模式 |
| `&channel` / `allchannels` / `resetchannels` | Pub/Sub 频道权限（7.0 起新用户默认 `resetchannels`） |
| `+@all` / `-@all` | 允许/禁止所有命令（`+@all` 包含模块命令，其他分类不含） |
| `+@read`、`+@write`、`+@keyspace`、`+@string`、`+@hash`、`+@dangerous` 等 | 按命令分类授权（`ACL CAT` 查看全部） |
| `+command` / `-command` | 允许/禁止单个命令 |
| `+config|get` / `-config|set` | 允许/禁止子命令（用 `|` 分隔） |
| `reset` | 重置为新建用户的默认状态（`off`、`-@all`、无密码、无 key 权限） |
| `clearselectors` / `(...)` | 清除/添加选择器（selector，附加的权限规则组，用于更细粒度组合授权） |

**常用 ACL 命令**：

```text
ACL WHOAMI                       # 当前连接用户
ACL LIST                         # 以配置文件格式列出所有用户规则
ACL GETUSER alice                # 查看某用户详情
ACL USERS                        # 列出所有用户名
ACL CAT                          # 列出所有命令分类
ACL CAT string                   # 查看某分类下命令
ACL GENPASS                      # 生成 256 位随机密码（十六进制字符串）
ACL GENPASS 64                   # 生成指定位数的随机密码

# 创建/修改用户
ACL SETUSER alice reset
ACL SETUSER alice on >p1pp0 ~cached:* +get +set +expire
ACL SETUSER alice +@read -@dangerous
ACL DELUSER alice
ACL LOAD                         # 从 aclfile 重新加载（8.8+ 加载失败保留旧配置并报错）
ACL SAVE                         # 把当前用户保存到 aclfile
```

示例：给缓存应用创建一个只能读写 `cache:` 前缀、不能执行管理命令的用户：

```text
ACL SETUSER app-cache reset on >S3curePassw0rd ~cache:* %R~public:* +@read +@write -@dangerous -@admin
ACL LIST
# 客户端使用：redis-cli --user app-cache --pass S3curePassw0rd
```

示例：把用户定义写进配置文件（`redis.conf` 内或 `aclfile /etc/redis/users.acl` 指向的文件）：

```conf
user default on >admin-strong-pass ~* &* +@all
user worker on >worker-pass ~jobs:* &jobs.* +@list +@connection +@read
```

- 使用外部 `aclfile` 时：`ACL SAVE` 保存、`ACL LOAD` 重新加载；`CONFIG REWRITE` **不会**自动执行 `ACL SAVE`，配置与 ACL 文件分开维护。
- ACL 日志：`ACL LOG` 可查看被拒绝的命令与原因（8.6 起日志对敏感信息做了隐藏）。
- 常见错误：`NOPERM this user has no permissions to access one of the keys used as arguments`（key 模式不匹配）或 `NOPERM this user has no permissions to run the 'set' command`（命令未授权）。

### 8.7 TLS 加密

```conf
# 仅 TLS 端口
port 0
tls-port 6379
tls-cert-file /etc/redis/tls/redis.crt
tls-key-file /etc/redis/tls/redis.key
tls-ca-cert-file /etc/redis/tls/ca.crt
tls-dh-params-file /etc/redis/tls/redis.dh   # 可选，DH 参数
tls-auth-clients yes                         # 默认 yes：双向认证，要求客户端提供受信任证书
tls-replication yes                          # 主从复制链路也走 TLS（从库侧配置）
tls-cluster yes                              # Cluster 总线与节点间连接走 TLS
tls-groups X25519:P-256                      # 8.12+ 配置 TLS named groups
```

```bash
redis-cli --tls \
  --cert /etc/redis/tls/redis.crt \
  --key /etc/redis/tls/redis.key \
  --cacert /etc/redis/tls/ca.crt \
  -h redis.example.com -p 6379
```

要点：

- TLS 是**额外监听端口**，可与明文 `port` 同时存在；生产可只留 TLS 端口。
- 默认 `tls-auth-clients yes`（mTLS），不需要客户端证书时可设为 `no`（此时仍服务端证书加密）。
- 主从、Cluster、Sentinel 都需要分别配置 TLS（见上）；`tls-replication` 同时决定 Sentinel 对外的 TLS 监听与连接主库的方式。
- 证书到期与轮换要纳入运维监控。

### 8.8 其他安全注意事项

- **危险命令面**：`EVAL`/`FCALL` 可执行任意 Lua 逻辑，`CONFIG SET dir` + `SAVE` 可能被利用写文件（历史漏洞），因此必须限制 `CONFIG`/`DEBUG` 等命令并做好网络隔离。
- **Lua 沙箱**：脚本不能访问文件系统/网络，只能通过 `redis.call/pcall` 操作数据；但仍要防止脚本死循环（`SCRIPT KILL`、`lua-time-limit`）与脚本注入（不要拼接用户输入到脚本源码，用 `KEYS/ARGV` 传参）。
- **输入校验**：避免把用户输入直接当 key 或命令参数（防命令注入与异常大 key）；限制单次请求参数大小（`proto-max-bulk-len`，默认 512MB）与客户端连接数（`maxclients`）。
- **日志与隐私**：8.6 起 ACL 日志与服务日志对个人身份信息做了隐藏；仍应避免在 key 名中放手机号/身份证等敏感信息。
- **版本安全更新**：关注官方 release notes 中的安全修复（如 8.8、8.12 的 CVE 修复），及时升级小版本。
- **持久化文件权限**：RDB/AOF 文件包含全部数据，目录权限应仅限 redis 用户可读写。

### 8.9 自检清单

- [ ] 能说出 `INFO` 各 section 的作用，并列出至少 8 个日常监控指标。
- [ ] 能配置 `slowlog-log-slower-than` 并用 `SLOWLOG GET` 定位慢命令；知道 8.12 新增的 CPU 时间字段含义。
- [ ] 知道 `latency-monitor-threshold`、`LATENCY LATEST/HISTORY/DOCTOR` 的用途，以及 `fork`、大 key 等常见延迟来源。
- [ ] 知道 `MONITOR` 为什么不能长期开启，以及 `CLIENT LIST` 中 `omem`/`qbuf` 的含义。
- [ ] 能写出安全基线清单：网络隔离、认证、ACL、TLS、禁用危险命令、及时升级。
- [ ] 能创建只允许访问 `cache:*` 前缀、只能执行读写命令的 ACL 用户，并验证 `NOPERM` 错误。
- [ ] 能说出 `requirepass` 与 ACL 的关系，以及 `rename-command` 的限制（只能在配置文件中设置）。
- [ ] 能说出 `tls-port`、`tls-auth-clients`、`tls-replication`、`tls-cluster` 的作用。

---

## 第 9 章 实战练习与面试高频问答

### 9.1 场景演练一：排行榜（ZSet）

需求：游戏积分榜，支持更新分数、取 TopN、查询某人排名与分数、同分按加入时间排序。

```text
# 1. 上报分数（同分时按 member 字典序排列；如需按时间先后，可把时间戳拼进 member，如 "1001:1700000000"）
ZADD rank:game:2026 1200 "user:1001" 980 "user:1002" 1500 "user:1003"

# 2. 给某人加分
ZINCRBY rank:game:2026 50 "user:1002"

# 3. Top 10（降序 + 分数）
ZRANGE rank:game:2026 0 9 REV WITHSCORES

# 4. 查询某人的排名（降序，0 开始）与分数
ZREVRANK rank:game:2026 "user:1001"
ZSCORE rank:game:2026 "user:1001"

# 5. 分数区间人数（例如 1000 分以上）
ZCOUNT rank:game:2026 1000 +inf

# 6. 只保留前 1000 名（裁剪榜尾）
ZREMRANGEBYRANK rank:game:2026 0 -1001
```

练习：把“最近 7 天榜单”改成按天分 key（`rank:game:2026-12-21`）并用 `ZUNIONSTORE` 合并 7 天分数（`AGGREGATE SUM`）。

### 9.2 场景演练二：签到与 UV 统计（Bitmap + HyperLogLog）

```text
# 每人每月一个 Bitmap：第 n 天对应偏移 n-1
SETBIT sign:1001:202612 0 1       # 12 月 1 日签到
SETBIT sign:1001:202612 20 1      # 12 月 21 日签到
BITCOUNT sign:1001:202612         # 本月签到天数

# 某天连续签到判断（简化为检查某天是否签到）
GETBIT sign:1001:202612 20

# 12 月 21 日的 UV：同一 key 用 PFADD 累加
PFADD uv:page:home:20261221 user:1 user:2 user:3
PFADD uv:page:home:20261221 user:2 user:4
PFCOUNT uv:page:home:20261221      # 约 4，误差 0.81% 以内

# 合并多天 UV
PFMERGE uv:page:home:week uv:page:home:20261220 uv:page:home:20261221
PFCOUNT uv:page:home:week
```

思考：为什么 Bitmap 适合“每人每月”而不是“全站所有用户一个 Bitmap”？（稀疏 Bitmap 浪费内存，且按用户分 key 更容易设 TTL 与并行访问。）

### 9.3 场景演练三：用 Streams 做可重试的订单消息队列

需求：订单创建后投递消息，下游消费成功要 `XACK`，失败/超时要能重试。

```text
# 生产者：写入订单事件，并限制流长度约 10 万条
XADD stream:orders MAXLEN ~ 100000 * order_id 1001 amount 99.5 status CREATED

# 初始化消费组（从第一条消息开始消费）
XGROUP CREATE stream:orders order-worker 0

# 消费者 A 拉取新消息（> 表示未投递给组内任何消费者的消息）
XREADGROUP GROUP order-worker worker-a COUNT 10 BLOCK 5000 STREAMS stream:orders >

# 处理成功：确认
XACK stream:orders order-worker 1700000000000-0

# 定时巡检：查看超过 60 秒未确认的消息，转交给 worker-b 重试
XAUTOCLAIM stream:orders order-worker worker-b 60000 0-0 COUNT 10

# 监控积压
XPENDING stream:orders order-worker
XINFO GROUPS stream:orders
```

练习：为消费逻辑加幂等（用 `SET idempotent:order:1001 1 NX EX 3600` 或数据库唯一键），说明为什么 Streams 是“至少一次”而不是“恰好一次”。

### 9.4 场景演练四：分布式锁 + 幂等下单

需求：同一订单号并发请求只处理一次，且防止重复扣减库存。

```text
# 1. 幂等占位：同一订单号 5 分钟内只允许一次（业务成功后保留占位直到 TTL 结束）
SET idempotent:order:1001 "1" NX EX 300
# 返回 OK 表示第一次请求；返回 nil 表示重复请求，直接返回已有结果

# 2. 获取资源锁（唯一 token 标识持有者，30 秒自动过期）
SET lock:stock:sku:42 "token-7f3a..." NX PX 30000

# 3. 在锁内做“读-改-写”的原子逻辑（推荐 Lua 脚本 / Functions，避免多命令间被插队）
EVAL "local s = tonumber(redis.call('GET', KEYS[1]) or '0'); if s >= tonumber(ARGV[1]) then redis.call('DECRBY', KEYS[1], ARGV[1]); return 1 else return 0 end" 1 stock:sku:42 1

# 4. 释放锁：比较 token 后删除
DELEX lock:stock:sku:42 IFEQ "token-7f3a..."
# 或 EVAL "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) else return 0 end" 1 lock:stock:sku:42 "token-7f3a..."

# 5. 库存扣减本身也可以直接用 DECRBY 原子完成；锁用于跨多个 key 的复杂业务
```

练习：画出“加锁失败重试 → 业务执行超时 → 看门狗续期 → 释放”的时序，并说明如果 Redis 主从切换导致锁丢失，业务层如何用数据库唯一约束/状态机兜底。

### 9.5 场景演练五：缓存读写与热点 key 防护

```text
# 读缓存：未命中返回 nil
GET cache:product:1001
# 未命中 -> 查库 -> 回填并设置带抖动的 TTL（基础 1800s + 0~300s 随机）
SET cache:product:1001 "{\"id\":1001,\"name\":\"Book\"}" EX 1923

# 写缓存：先更新数据库，再删除缓存（Cache Aside）
DEL cache:product:1001

# 防止击穿：重建时用互斥锁，只让一个请求回源
SET lock:rebuild:product:1001 "1" NX PX 5000

# 防止穿透：不存在的商品缓存空值短 TTL，或前置 Bloom Filter
SET cache:product:999999 "__NULL__" EX 60
BF.EXISTS valid:products product:999999

# 热点 key：本地缓存 + 短 TTL；或复制多副本分散读
SET hot:product:1001:copy:0 "value" EX 60
SET hot:product:1001:copy:1 "value" EX 60
```

练习：列出“先删缓存再更新库”“先更新库再删缓存”两种顺序在并发读写下可能出现的不一致窗口，以及延迟双删/binlog 订阅的补偿思路。

### 9.6 面试高频 20 问（速答版）

1. **Redis 为什么快？** 纯内存操作；单线程命令执行避免锁与上下文切换；I/O 多路复用（epoll）；高效数据结构（SDS、listpack、跳表、rax）；RESP 协议简单 + Pipeline 降低 RTT；6.0+ 可用 I/O 线程并行读写 socket。
2. **Redis 单线程是什么意思？** 命令执行在一个主线程中串行完成，天然原子；6.0 的 I/O 线程只做网络读写与协议解析，4.0 的后台线程只做异步释放/刷盘等；慢命令会阻塞所有客户端。
3. **Redis 有哪些数据类型及典型场景？** String（缓存/计数/锁/Bitmap）、Hash（对象字段/购物车/字段过期）、List（队列/时间线）、Set（标签/去重/交并差/成员过期）、ZSet（排行榜/延时队列）、Stream（消息队列/消费组）、GEO、HLL、JSON、TimeSeries、Vector Set、概率型结构。
4. **String 底层编码有哪几种？** `int`（long 整数）、`embstr`（≤44 字节，一次分配）、`raw`（>44 字节，SDS）；`APPEND`/`SETRANGE` 等修改后 embstr 可能转 raw。
5. **Hash/Set/ZSet 小对象为什么省内存？** 用 listpack/intset 连续内存紧凑编码；超过阈值转 hashtable/quicklist/skiplist。阈值可配置（`hash-max-listpack-entries` 等），调大省内存但增加单次操作 CPU。
6. **dict 的渐进式 rehash 是什么？** 维护 `ht[0]`、`ht[1]` 与 `rehashidx`；扩容/缩容时不一次性搬迁，而在每次增删改查时顺带搬迁一个桶并配合定时任务；期间查询查两张表、新增写入 `ht[1]`，避免长时间阻塞。
7. **ZSet 为什么用跳表而不是红黑树？** 跳表实现简单、范围查询（`ZRANGE`/`ZRANK` 用 span）高效、内存可通过层概率调节；同时配哈希表实现 O(1) 查 score。
8. **Redis 的过期删除策略？** 惰性删除（访问时检查）+ 定期删除（`serverCron` 抽样）；从库不主动删除过期 key，等待主库传播 `DEL`，读时逻辑上视为不存在；过期与 `maxmemory` 淘汰是两套机制。
9. **Redis 事务是原子的吗？会回滚吗？** `MULTI/EXEC` 内命令连续执行不被打断；入队语法错误（2.6.5+）导致整个事务被拒绝；执行期错误（如 WRONGTYPE）只该条失败，其余继续，**不回滚**；乐观锁用 `WATCH`，被改动时 `EXEC` 返回 nil。
10. **Lua 脚本与 Pipeline 的区别？** Pipeline 批量发送降低 RTT，但不保证原子性；Lua/Functions 在服务端原子执行且可做条件逻辑；两者都需控制单次规模，避免阻塞。
11. **RDB 和 AOF 如何选？** RDB 紧凑、恢复快、适合备份灾备，但可能丢一段数据；AOF 按 `appendfsync` 可把丢失窗口降到秒级/几乎为 0，但文件更大、恢复慢；生产常用 AOF（`everysec`）+ 混合持久化，RDB 用于归档。
12. **AOF 重写是什么？** 用当前数据集生成最小重建命令集（7.0+ 为 MP-AOF：base+incr+manifest，base 可为 RDB 格式），由 `BGREWRITEAOF` 或 `auto-aof-rewrite-percentage` 触发；期间继续写旧文件/新增量文件，完成后切换。
13. **fork + COW 有什么风险？** `fork()` 需复制页表，内存越大耗时越长；COW 期间大量写入导致内存页复制，内存占用可能翻倍；需预留内存并监控 `used_memory` 与延迟。
14. **主从复制全量与部分重同步？** 首次 `PSYNC ? -1` 触发全量（fork 生成 RDB + 缓冲区补发）；断线重连若 replid 匹配且 offset 在 `repl-backlog` 内则只发增量；复制是异步的，主库宕机可能丢未同步写入；`min-replicas-to-write` 可缩小窗口。
15. **Sentinel 如何判定主库下线并选新主？** 单个哨兵超时未收到 PING 为 SDOWN；询问其他哨兵达到 `quorum` 为 ODOWN；哨兵间选出 leader（多数票）；在从库中按 `replica-priority`、复制偏移量最大、runid 最小选新主，执行 `REPLICAOF NO ONE` 并通知其余从库与客户端（Pub/Sub `+switch-master`）。
16. **Cluster 的槽、MOVED、ASK 与 hash tag？** 16384 槽，`CRC16(key) mod 16384`；槽归属稳定时重定向 `MOVED`，迁移中为 `ASK`（需先发 `ASKING`）；多键操作需同槽，用 `{tag}` 强制同槽；集群只有 db0，多数主节点不可用时整体不可用。
17. **缓存穿透/击穿/雪崩？** 穿透查不存在数据 → 缓存空值、Bloom Filter、参数校验；击穿热点 key 过期瞬间 → 互斥重建、逻辑过期、后台刷新；雪崩大量 key 同时过期或实例不可用 → TTL 抖动、多级缓存、高可用、限流熔断、预热。
18. **如何保证缓存与数据库一致性？** Cache Aside：读先缓存后库并回填，写先更新库再删缓存；并发不一致窗口用延迟双删、binlog 订阅、短 TTL 兜底；强一致场景以数据库为准。
19. **Redis 分布式锁怎么实现？有哪些坑？** `SET key uuid NX PX ttl`；释放用 `DELEX key IFEQ uuid` 或 Lua 比较后删除；坑：锁过期业务未完成（续期/看门狗）、误删他人锁、主从异步复制丢锁、不可重入、时钟漂移与 GC 停顿；Redlock 用 N 个独立主节点取多数。
20. **如何排查 bigkey、hotkey 与慢查询？** `redis-cli --bigkeys/--memkeys`、`MEMORY USAGE`、`DEBUG OBJECT`；`--hotkeys`（LFU）、`MONITOR`（慎用）、`INFO commandstats`；`SLOWLOG GET`（8.12+ 含 CPU 时间）、`LATENCY LATEST/HISTORY/DOCTOR`、`redis-cli --latency`、`--stat`；处理：拆分、`UNLINK`、`SCAN` 系列命令、本地缓存、多副本、限流降级。

### 9.7 进一步学习建议

- 在自己的机器上用 Docker 搭一套 **1 主 2 从 + 3 Sentinel**，再做一次 `DEBUG SEGFAULT` 或 `SHUTDOWN` 触发主从切换，观察 `INFO replication` 与 Sentinel 日志。
- 搭一个 **3 主 3 从 Cluster**，练习 `--cluster reshard` 与 `CLUSTER FAILOVER`，用 `redis-cli -c` 验证 `MOVED` 重定向。
- 用 `redis-benchmark` 对比 `-P 1` 与 `-P 16`（Pipeline）的 QPS，再用 `redis-cli --latency` 观察延迟。
- 把本文示例改写成 Java 代码（Jedis 同步版 + Lettuce 异步版各一遍），重点体会连接池/共享连接、Pipeline、Lua 脚本、Streams 消费组在客户端中的写法。
- 阅读 Redis 源码（`src/server.c` 事件循环、`src/t_string.c`、`src/t_zset.c`、`src/dict.c`、`src/listpack.c`、`src/rax.c`）以加深对第 4 章的理解。

---

## 第 10 章 官方文档索引

以下链接均指向 Redis 官方文档（<https://redis.io/docs/latest/>），建议以官方英文页面为准（部分页面可能提供多语言版本）。

| 主题 | 官方页面 |
|---|---|
| 文档首页 | <https://redis.io/docs/latest/> |
| 快速开始 | <https://redis.io/docs/latest/get-started/> |
| 命令参考（总入口） | <https://redis.io/docs/latest/commands/> |
| Redis 8.0 新特性 | <https://redis.io/docs/latest/develop/whats-new/8-0/> |
| Redis 8.2 新特性 | <https://redis.io/docs/latest/develop/whats-new/8-2/> |
| Redis 8.4 新特性 | <https://redis.io/docs/latest/develop/whats-new/8-4/> |
| Redis 8.6 新特性 | <https://redis.io/docs/latest/develop/whats-new/8-6/> |
| Redis 8.8 新特性 | <https://redis.io/docs/latest/develop/whats-new/8-8/> |
| Redis 8.10 新特性 | <https://redis.io/docs/latest/develop/whats-new/8-10/> |
| Redis 8.12 新特性 | <https://redis.io/docs/latest/develop/whats-new/8-12/> |
| Strings 数据类型 | <https://redis.io/docs/latest/develop/data-types/strings/> |
| Lists 数据类型 | <https://redis.io/docs/latest/develop/data-types/lists/> |
| Hashes 数据类型 | <https://redis.io/docs/latest/develop/data-types/hashes/> |
| Sets 数据类型 | <https://redis.io/docs/latest/develop/data-types/sets/> |
| Sorted sets 数据类型 | <https://redis.io/docs/latest/develop/data-types/sorted-sets/> |
| Streams 数据类型 | <https://redis.io/docs/latest/develop/data-types/streams/> |
| Geospatial 数据类型 | <https://redis.io/docs/latest/develop/data-types/geospatial/> |
| JSON 数据类型 | <https://redis.io/docs/latest/develop/data-types/json/> |
| TimeSeries 数据类型 | <https://redis.io/docs/latest/develop/data-types/timeseries/> |
| Vector sets 数据类型 | <https://redis.io/docs/latest/develop/data-types/vector-sets/> |
| HyperLogLog | <https://redis.io/docs/latest/develop/data-types/probabilistic/hyperloglogs/> |
| Bloom Filter | <https://redis.io/docs/latest/develop/data-types/probabilistic/bloom-filter/> |
| 键空间与过期 | <https://redis.io/docs/latest/develop/using-commands/keyspace/> |
| 事务 | <https://redis.io/docs/latest/develop/using-commands/transactions/> |
| 管道（Pipelining） | <https://redis.io/docs/latest/develop/using-commands/pipelining/> |
| 发布订阅 Pub/Sub | <https://redis.io/docs/latest/develop/pubsub/> |
| 键空间通知 | <https://redis.io/docs/latest/develop/pubsub/keyspace-notifications/> |
| Lua 脚本（EVAL） | <https://redis.io/docs/latest/develop/programmability/eval-intro/> |
| Redis Functions | <https://redis.io/docs/latest/develop/programmability/functions-intro/> |
| 客户端缓存（Tracking） | <https://redis.io/docs/latest/develop/clients/client-side-caching/> |
| RESP 协议规范 | <https://redis.io/docs/latest/develop/reference/protocol-spec/> |
| redis-cli 工具 | <https://redis.io/docs/latest/develop/tools/cli/> |
| Jedis 客户端 | <https://redis.io/docs/latest/develop/clients/jedis/> |
| Lettuce 客户端 | <https://redis.io/docs/latest/develop/clients/lettuce/> |
| redis-py 客户端 | <https://redis.io/docs/latest/develop/clients/redis-py/> |
| 分布式锁模式 | <https://redis.io/docs/latest/develop/clients/patterns/distributed-locks/> |
| 淘汰策略（Eviction） | <https://redis.io/docs/latest/develop/reference/eviction/> |
| 安装（Install Redis） | <https://redis.io/docs/latest/operate/oss_and_stack/install/install-stack/> |
| 配置（Configuration） | <https://redis.io/docs/latest/operate/oss_and_stack/management/config/> |
| 持久化（Persistence） | <https://redis.io/docs/latest/operate/oss_and_stack/management/persistence/> |
| 复制（Replication） | <https://redis.io/docs/latest/operate/oss_and_stack/management/replication/> |
| Sentinel 高可用 | <https://redis.io/docs/latest/operate/oss_and_stack/management/sentinel/> |
| 扩展与 Cluster | <https://redis.io/docs/latest/operate/oss_and_stack/management/scaling/> |
| Cluster 规范 | <https://redis.io/docs/latest/operate/oss_and_stack/reference/cluster-spec/> |
| 内存优化 | <https://redis.io/docs/latest/operate/oss_and_stack/management/optimization/memory-optimization/> |
| 延迟监控 | <https://redis.io/docs/latest/operate/oss_and_stack/management/optimization/latency-monitor/> |
| 安全（Security） | <https://redis.io/docs/latest/operate/oss_and_stack/management/security/> |
| ACL | <https://redis.io/docs/latest/operate/oss_and_stack/management/security/acl/> |
| TLS 加密 | <https://redis.io/docs/latest/operate/oss_and_stack/management/security/encryption/> |
| 基准测试 | <https://redis.io/docs/latest/operate/oss_and_stack/management/optimization/benchmarks/> |
| CPU 性能分析 | <https://redis.io/docs/latest/operate/oss_and_stack/management/optimization/cpu-profiling/> |

> 文档编写说明：本文档依据 Redis 官方文档（redis.io/docs/latest，Redis 8.x 主线）与 Context7（`/redis/docs`）整理编写，示例命令与配置按官方文档语法书写；由于编写环境未安装 Redis 服务与 Docker，**文中示例未在本机实测**，不同小版本（尤其是 8.4 之后新增的命令与配置项）的行为差异请以对应版本官方命令页/配置页的 “Since” 标注为准。与 MySQL 学习指南（`mysql-lab/docs/mysql-learning-guide.md`）配套使用。

