# Kafka 由浅入深学习指南（基于 Apache Kafka 4.4 官方文档）

> 参考来源：Apache Kafka 官方文档（<https://kafka.apache.org/documentation/>，当前 4.4 版本，页面路径前缀为 <https://kafka.apache.org/44/>），重点参考 Getting Started、Design、Implementation、Operations、Configuration、Security、Kafka Connect、Kafka Streams 各章；写作时同时通过 Context7（`/apache/kafka`）核对了关键概念与配置项。
> 定位：从“会用命令行收发一条消息”到“懂分区与副本、懂生产者/消费者调优、懂日志存储与 KRaft 元数据、会做可靠性设计、运维监控与安全加固”的渐进式学习路线。
> 风格约定：每章先给**结论要点**，再给**可运行的命令/配置/Java 示例**，最后给**自检清单**；示例默认基于 Apache Kafka 4.4.0 单机 KRaft（combined 模式）环境，生产环境请使用独立的 broker/controller 进程。
> 说明：本机环境未安装 Kafka 服务与 Docker，文中命令、配置与 Java 代码均按官方 4.4 文档与源码语法编写，**未在本机实测**；不同小版本（尤其是 4.2 之后新增的特性，如 Share Groups、Streams Rebalance Protocol）请以对应版本官方页面的版本标注为准。

## 目录

| 阶段 | 章节 | 你会学到 |
|---|---|---|
| 入门 | [第 0 章 版本与学习路线](#第-0-章-版本与学习路线) | Kafka 4.x 关键变化、版本演进、学习地图、术语 |
| 入门 | [第 1 章 Kafka 快速上手](#第-1-章-kafka-快速上手) | 安装启动、KRaft 单机、目录与脚本、CLI 第一会话、Java 客户端初体验 |
| 基础 | [第 2 章 核心概念与架构](#第-2-章-核心概念与架构) | Topic/Partition/Offset、副本与 ISR、Controller、Consumer Group、有序性与保留策略 |
| 核心 | [第 3 章 生产者](#第-3-章-生产者) | KafkaProducer API、序列化、分区器、批处理与压缩、acks/重试/幂等/事务、异常处理 |
| 核心 | [第 4 章 消费者](#第-4-章-消费者) | KafkaConsumer API、poll 循环、提交 offset、Rebalance 与 KIP-848、Fetch 调优、重置位点 |
| 底层 | [第 5 章 存储与底层原理](#第-5-章-存储与底层原理) | 日志分段、稀疏索引、page cache、零拷贝、RecordBatch 格式、日志压缩、复制与 HW/LEO、KRaft 元数据 |
| 核心 | [第 6 章 高可用与运维](#第-6-章-高可用与运维) | 集群规划与搭建、Topic 管理、扩缩容与分区重分配、动态配置、升级、JMX 监控、Tiered Storage、跨集群复制 |
| 进阶 | [第 7 章 可靠性、事务与高级特性](#第-7-章-可靠性事务与高级特性) | 交付语义、幂等与事务原理、Exactly-Once 实践、Share Groups、KIP-848、Quotas 与多租户 |
| 生态 | [第 8 章 生态与安全](#第-8-章-生态与安全) | Kafka Connect、Kafka Streams、Schema Registry、Listener、SASL、SSL/mTLS、ACL 授权 |
| 实战 | [第 9 章 实战练习与面试高频问答](#第-9-章-实战练习与面试高频问答) | 5 个场景演练 + 20 道高频问答 |
| 附录 | [第 10 章 官方文档索引](#第-10-章-官方文档索引) | 按主题列出官方链接 |

---

## 第 0 章 版本与学习路线

### 0.1 为什么以 Kafka 4.4 为主线

- **只支持 KRaft**：Kafka 4.0 起**彻底移除了 ZooKeeper 模式**，元数据管理全部由内置的 KRaft controller quorum 负责。学习 4.x 不再需要先学 ZooKeeper，但也意味着老资料里 `zookeeper.connect`、`zookeeper.properties`、`kafka-topics.sh --zookeeper` 等写法全部作废。
- **元数据版本决定升级路径**：4.4 / 4.3 / 4.2 只支持从 **3.3.x 及以上**（KRaft 首个生产可用版本）升级；更老的 KRaft 集群建议先升到 3.9.x，ZooKeeper 集群必须先迁移到 KRaft。
- **新消费模型陆续成熟**：4.0 起新一代消费者组协议 **KIP-848** GA；4.1 起新集群默认启用 **ELR（Eligible Leader Replicas，KIP-966）** 与动态 controller quorum（`kraft.version=1`）；4.2 起 **Share Groups（KIP-932）** 与 **Streams Rebalance Protocol（KIP-1071）** GA；4.4 增加 Share Group 死信队列（KIP-1191）与 Tiered Storage 延迟上传（KIP-1241）。
- **配置与脚本持续演进**：4.4 起 `broker.id` 弃用改用 `node.id`；`kafka-broker-api-versions.sh` 由 `kafka-cluster.sh api-versions` 取代；ACL 的 host 支持 CIDR；`kafka-storage` 格式化的目录不再向前兼容（KIP-1170），broker 版本必须不低于格式化时使用的工具版本。
- **官方 quickstart 已默认 combined 模式**：4.4 的 `config/server.properties` 默认就是 `process.roles=broker,controller`、`node.id=1`、`controller.quorum.bootstrap.servers=localhost:9093`，一个进程同时当 broker 和 controller，方便本机学习，但**官方明确 combined 模式不推荐用于关键生产环境**（controller 与 broker 无法独立滚动升级和扩缩容）。

### 0.2 Kafka 版本演进速览

| 版本 | 值得关注的新增/变化（官方 Upgrade / Notable changes） |
|---|---|
| 0.11.0.0 | 引入幂等生产者（producer ID + 序列号去重）与事务，首次支持 exactly-once 语义（Kafka→Kafka） |
| 2.8.0 | KRaft 早期预览（KIP-500），ZooKeeper 之外的元数据管理新路径 |
| 3.3.0 | KRaft 正式生产可用（metadata.version 3.3-IV3 起），成为 4.x 升级的最低门槛 |
| 3.7.0 | 消费者组新协议（KIP-848）Early Access；Streams Rebalance Protocol 预览；Docker 镜像 `apache/kafka` 可用 |
| 3.8.0 | 实验性原生镜像 `apache/kafka-native`（仅本地开发测试，不推荐生产） |
| 3.9.x | 4.x 之前的最后一个 3.x 版本，旧 KRaft 集群建议先升到此版本 |
| 4.0.0 | **移除 ZooKeeper 模式**；KIP-848 消费者组协议 GA；ELR（KIP-966）引入；事务服务端防护 KIP-890（`transaction.version=2`）；移除旧协议版本与部分废弃 API |
| 4.1.0 | Share Groups 预览（`share.version=1`）；新集群默认启用 ELR；动态 controller quorum（`kraft.version=1`） |
| 4.2.0 | **Share Groups GA（KIP-932）**；**Streams Rebalance Protocol GA（KIP-1071）**；`cleanup.policy` 空值表示无限保留；CLI 统一 `--command-property` / `--command-config` |
| 4.3.0 | `kafka-streams-scala` 弃用；log directory cordoning（日志目录隔离下线） |
| 4.4.0 | `broker.id` 弃用改 `node.id`；`kafka-cluster.sh api-versions` 取代 `kafka-broker-api-versions.sh`；ACL host 支持 CIDR；`bootstrap.resolve.timeout.ms`；Share Group DLQ（KIP-1191）；Connect `internal.topics.automatic.creation.enable`；Tiered Storage `remote.copy.lag.bytes` / `remote.copy.lag.ms`（KIP-1241）；`kafka-storage` 格式化目录不再向前兼容（KIP-1170）；`ClientQuotaCallback#updateClusterMetadata` 弃用（KIP-1200） |

### 0.3 学习路线（建议 5 周）

```text
第 1 周  入门 + 核心概念        第 0~2 章   能独立用 KRaft 启动 Kafka，会用 CLI 收发消息，能讲清 Topic/Partition/副本/消费组
第 2 周  生产者 + 消费者        第 3~4 章   能写出可靠的生产者与消费者，理解批处理、acks、提交位点与 Rebalance
第 3 周  底层原理               第 5 章     能解释日志分段、零拷贝、RecordBatch、ISR 与 KRaft 元数据
第 4 周  高可用与运维 + 可靠性  第 6~7 章   能规划集群、扩缩容、看 JMX 指标，理解事务/EOS/Share Groups/Quotas
第 5 周  生态与安全 + 实战      第 8~9 章   能配置 Connect/Streams、配置 SASL/SSL/ACL，能回答高频面试题
```

### 0.4 如何阅读本指南

- **只会写 `producer.send()` / `consumer.poll()` 的开发者**：第 1~4 章必读，重点补齐第 3.6 节（可靠性三件套）与第 4.4 节（Rebalance）。
- **后端/架构方向**：全部章节，重点第 5、6、7 章，尤其是 ISR 与 HW、事务与 Exactly-Once、Share Groups 的取舍。
- **运维/SRE 方向**：第 1、5、6、8 章 + 第 10 章官方文档索引，重点掌握扩缩容限速、JMX 指标、安全配置与升级流程。
- 每章末尾的“自检清单”用于判断是否掌握；建议准备一台能跑 Docker 或 Linux 的机器，亲手敲一遍第 1 章与第 6 章的示例。

### 0.5 术语速查

| 术语 | 含义 |
|---|---|
| Event / Record | Kafka 中的一条事件（消息），包含 key、value、timestamp、headers |
| Topic | 事件流的逻辑名称，类似数据库中的表，但只能追加、按 offset 读取 |
| Partition | Topic 的分区，是并行、有序与复制的物理单元；每个分区是一个有序日志 |
| Offset | 分区内每条记录的唯一递增编号，也是消费者位点与日志恢复的基础 |
| Replica | 分区的副本；分为 leader 与 follower，副本总数即 Replication Factor（RF） |
| ISR | In-Sync Replicas，与 leader 保持同步的副本集合，只有 ISR 成员可被选为新 leader |
| Leader / Follower | 每个分区一个 leader 负责读写；follower 主动从 leader 拉取并追加日志 |
| Controller | KRaft 模式下管理集群元数据的角色，多个 controller 组成 Raft quorum |
| KRaft | Kafka Raft，Kafka 4.x 唯一的元数据共识机制，取代 ZooKeeper |
| Metadata Quorum | 由 controller 组成的 Raft 复制组，维护元数据日志与 active controller 选举 |
| Broker | 负责存储分区日志、服务生产与消费请求的 Kafka 服务端进程 |
| Producer | 向 Topic 写入事件的客户端；负责分区、攒批、压缩、重试与幂等/事务 |
| Consumer | 从 Topic 拉取事件的客户端；按消费组协调分区分配并维护消费位点 |
| Consumer Group | 消费组，同一组内一个分区同一时刻只分给一个消费者；用于横向扩展消费能力 |
| Rebalance | 消费组成员或订阅变化时重新分配分区的过程 |
| Share Group | 4.2 GA 的共享消费组，分区可同时被多个消费者协作消费、逐条 ack（KIP-932） |
| Offset Commit | 消费者提交“下一条要消费的 offset”，broker 持久化在 `__consumer_offsets` |
| Log Compaction | 日志压缩，按 key 只保留最新值（或删除 tombstone），用于 changelog 与状态恢复 |
| Tiered Storage | 分层存储，把冷数据从本地磁盘卸载到远程对象存储（KIP-405） |
| ELR | Eligible Leader Replicas，ISR 全部失效时的候选 leader 集合（KIP-966） |
| Delivery Semantics | 投递语义：at-most-once、at-least-once、exactly-once |
| Idempotent Producer | 幂等生产者，broker 按 producer ID + 序列号去重，单分区单会话内不重复 |
| Transaction | 事务，把多条消息及消费位点作为一个原子单元写入，用于跨分区 EOS |
| `__consumer_offsets` | 内部 Topic，存储各消费组提交的位点 |
| `__transaction_state` | 内部 Topic，存储事务状态（transaction coordinator） |
| `__cluster_metadata` | KRaft 的元数据日志 Topic，由 controller quorum 维护 |

### 0.6 自检清单

- [ ] 能说出为什么 Kafka 4.x 不需要 ZooKeeper，以及 KRaft 中 controller 的职责。
- [ ] 知道 4.0、4.1、4.2、4.4 各引入了哪些关键特性（KIP-848、ELR、Share Groups、DLQ 等）。
- [ ] 能说出 combined 模式为什么只适合开发环境。
- [ ] 能用自己的话解释 Topic、Partition、Offset、ISR、Consumer Group、Rebalance 的含义。

---

## 第 1 章 Kafka 快速上手

### 1.1 核心要点

- Kafka 是**分布式事件流平台**：以日志形式持久化事件流，支持发布/订阅、持久化存储、流式处理与连接到其他系统。
- 官方推荐通过 **KRaft** 运行；4.x 已经没有 ZooKeeper。单机学习用 combined 模式即可，生产环境至少 3 个 controller + 3 个 broker。
- 默认端口：**9092** 是客户端（PLAINTEXT）监听端口，**9093** 是 controller 监听端口（4.4 默认 `server.properties`）。
- Kafka 自带完整的命令行工具链（`bin/kafka-*.sh`），不写一行代码就能建 Topic、收发消息、查看消费组与位点。
- Java 客户端依赖 `org.apache.kafka:kafka-clients`，Java 代码只需要一个 `bootstrap.servers` 就能开始；broker 与命令行工具需要 **Java 17+**。

### 1.2 环境准备与安装

#### 方式一：下载二进制包（Linux/macOS 推荐）

```bash
# 1. 需要 Java 17 或更高版本
java -version

# 2. 下载并解压 Kafka 4.4.0（Scala 2.13 构建）
wget https://downloads.apache.org/kafka/4.4.0/kafka_2.13-4.4.0.tgz
tar -xzf kafka_2.13-4.4.0.tgz
cd kafka_2.13-4.4.0
```

#### 方式二：Docker（全平台最省事）

```bash
# 官方镜像从 3.7.0 起可用；默认监听 9092
docker run -d --name kafka -p 9092:9092 apache/kafka:4.4.0

# 查看容器日志，确认 KRaft 启动成功
docker logs -f kafka
```

- `apache/kafka-native:4.4.0` 是 3.8.0 起提供的原生镜像（更小、更快启动），但官方标注为**实验性，仅用于本地开发测试，不推荐生产**。
- Docker 镜像内部同样是 KRaft combined 模式，默认把 `localhost:9092` 作为 bootstrap 地址，适合做本机练习。

#### 方式三：Windows

Kafka 服务端官方不支持原生 Windows 运行，推荐 **Docker Desktop（Linux 容器）** 或 **WSL2**；命令行脚本 `bin/kafka-*.sh` 是 Shell 脚本，Windows 下可在 WSL2/Git Bash 中执行，或直接使用 Docker 容器内的脚本：

```bash
docker exec -it kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
```

### 1.3 单机启动（KRaft standalone 模式）

4.4 官方 quickstart 的标准流程如下：

```bash
# 1. 生成集群 ID（任意 UUID，所有节点必须一致）
KAFKA_CLUSTER_ID="$(bin/kafka-storage.sh random-uuid)"

# 2. 格式化存储目录（--standalone 表示单 voter 引导，自动生成 controller 元数据）
bin/kafka-storage.sh format --standalone -t $KAFKA_CLUSTER_ID -c config/server.properties

# 3. 启动 broker（同时作为 controller）
bin/kafka-server-start.sh config/server.properties
```

启动后日志目录默认是 `/tmp/kraft-combined-logs`，里面会有：

```text
/tmp/kraft-combined-logs/
├── meta.properties                               # 集群 ID、node.id、directory.id
├── bootstrap.checkpoint                          # 引导检查点（含 KRaftVersionRecord 与 VotersRecord）
├── __cluster_metadata-0/                         # KRaft 元数据日志
└── quickstart-events-0/                          # 之后创建的 Topic 分区目录
```

`config/server.properties`（4.4 默认）的核心配置：

```properties
# Server Basics
process.roles=broker,controller
node.id=1
controller.quorum.bootstrap.servers=localhost:9093

# Socket Server Settings
listeners=PLAINTEXT://:9092,CONTROLLER://:9093
inter.broker.listener.name=PLAINTEXT
advertised.listeners=PLAINTEXT://localhost:9092,CONTROLLER://localhost:9093
controller.listener.names=CONTROLLER
listener.security.protocol.map=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT,SSL:SSL,SASL_PLAINTEXT:SASL_PLAINTEXT,SASL_SSL:SASL_SSL
num.network.threads=3
num.io.threads=8
socket.send.buffer.bytes=102400
socket.receive.buffer.bytes=102400
socket.request.max.bytes=104857600

# Log Basics
log.dirs=/tmp/kraft-combined-logs
num.partitions=1
num.recovery.threads.per.data.dir=2

# Internal Topic Defaults（单机 quickstart 设为 1，生产建议 3）
offsets.topic.replication.factor=1
share.coordinator.state.topic.replication.factor=1
share.coordinator.state.topic.min.isr=1
transaction.state.log.replication.factor=1
transaction.state.log.min.isr=1

# Log Retention
log.retention.hours=168
log.segment.bytes=1073741824
log.retention.check.interval.ms=300000
```

常用配置项速查：

| 配置项 | 作用 | 常用值 |
|---|---|---|
| `process.roles` | 节点角色 | `broker` / `controller` / `broker,controller` |
| `node.id` | 节点唯一 ID（4.4 起取代 `broker.id`） | 整数，集群内唯一 |
| `listeners` | 监听地址，格式 `NAME://host:port` | `PLAINTEXT://:9092,CONTROLLER://:9093` |
| `advertised.listeners` | 对外公布给客户端与其他节点的地址 | 生产必须是客户端可达的地址 |
| `controller.quorum.bootstrap.servers` | controller quorum 的引导地址（所有节点都要配） | `controller1:9093,controller2:9093,controller3:9093` |
| `controller.listener.names` | controller 使用的 listener 名称 | `CONTROLLER` |
| `log.dirs` | 日志目录，多个用逗号分隔 | 独立磁盘挂载点 |
| `num.partitions` | 自动创建 Topic 时的默认分区数 | 生产通常显式建 Topic，不依赖默认值 |
| `default.replication.factor` | 自动创建 Topic 时的默认副本数 | 生产建议 3 |
| `offsets.topic.replication.factor` | `__consumer_offsets` 副本数 | 生产 3 |
| `log.retention.hours` | 日志保留小时数（默认 168 即 7 天） | 按业务与磁盘容量 |
| `log.segment.bytes` | 单个日志段大小（默认 1 GiB） | 默认即可 |

> 注意：单机 quickstart 把内部 Topic 的副本数设为 1 只是为了让单节点能跑起来；生产环境必须恢复为 3，并配合 `transaction.state.log.min.isr=2`。

停止服务直接 `Ctrl+C`，然后清理本地数据（quickstart 的清理步骤）：

```bash
rm -rf /tmp/kraft-combined-logs
```

### 1.4 目录结构与常用脚本

解压后的目录大致如下：

```text
kafka_2.13-4.4.0/
├── bin/                  # 所有可执行脚本（*.sh 与 Windows 用的 *.bat）
├── config/               # server.properties、connect-*.properties 等示例配置
├── libs/                 # Kafka 与依赖 JAR
├── licenses/             # 许可证
└── site-docs/            # 随包文档（部分发行包包含）
```

最常用的脚本（4.4）：

| 脚本 | 用途 | 典型命令 |
|---|---|---|
| `kafka-storage.sh` | 格式化/查看存储目录、生成集群 ID | `kafka-storage.sh format --standalone -t <id> -c config/server.properties` |
| `kafka-server-start.sh` | 启动 broker | `kafka-server-start.sh config/server.properties` |
| `kafka-topics.sh` | 创建/查看/修改/删除 Topic | `kafka-topics.sh --bootstrap-server localhost:9092 --create --topic t` |
| `kafka-console-producer.sh` | 控制台生产者 | `kafka-console-producer.sh --topic t --bootstrap-server localhost:9092` |
| `kafka-console-consumer.sh` | 控制台消费者 | `kafka-console-consumer.sh --topic t --from-beginning --bootstrap-server localhost:9092` |
| `kafka-consumer-groups.sh` | 查看/重置/删除经典消费组与位点 | `kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group g` |
| `kafka-groups.sh` | 列出所有类型消费组（Consumer / Share 与协议） | `kafka-groups.sh --bootstrap-server localhost:9092 --list` |
| `kafka-share-groups.sh` | 管理 Share Groups（4.2+） | `kafka-share-groups.sh --bootstrap-server localhost:9092 --describe --group g` |
| `kafka-configs.sh` | 查看/修改 broker、topic、user 等动态配置与配额 | `kafka-configs.sh --bootstrap-server localhost:9092 --describe --entity-type topics` |
| `kafka-acls.sh` | 管理 ACL | `kafka-acls.sh --bootstrap-server localhost:9092 --list` |
| `kafka-features.sh` | 查看/升级特性版本（`metadata.version`、`group.version` 等） | `kafka-features.sh --bootstrap-server localhost:9092 describe` |
| `kafka-metadata-quorum.sh` | 查看 KRaft quorum 状态与成员 | `kafka-metadata-quorum.sh --bootstrap-server localhost:9092 describe --replication` |
| `kafka-reassign-partitions.sh` | 分区副本重分配/扩缩容 | 见第 6 章 |
| `kafka-leader-election.sh` | 触发 preferred leader 选举 | 见第 6 章 |
| `kafka-cluster.sh` | 集群级工具；4.4 起 `api-versions` 取代 `kafka-broker-api-versions.sh` | `kafka-cluster.sh api-versions --bootstrap-server localhost:9092` |
| `kafka-streams-application-reset.sh` | 重置 Streams 应用的输入位点与内部 Topic | 见第 8 章 |
| `connect-standalone.sh` / `connect-distributed.sh` | 启动 Kafka Connect | 见第 8 章 |

> 4.2 起命令行参数统一：连接配置用 `--command-config <file>`，额外配置项用 `--command-property <k=v>`，老参数写法逐步被替换。

### 1.5 第一个 Kafka 会话

#### 1）创建并查看 Topic

```bash
# 创建一个 1 分区、1 副本的 Topic
bin/kafka-topics.sh --create --topic quickstart-events --bootstrap-server localhost:9092

# 查看 Topic 详情
bin/kafka-topics.sh --describe --topic quickstart-events --bootstrap-server localhost:9092
```

`--describe` 输出示例（字段含义见第 2 章）：

```text
Topic: quickstart-events	TopicId: <uuid>	PartitionCount: 1	ReplicationFactor: 1	Configs: segment.bytes=1073741824
	Topic: quickstart-events	Partition: 0	Leader: 1	Replicas: 1	Isr: 1	Elr: 	LastKnownElr:
```

#### 2）用控制台生产者写入消息

```bash
bin/kafka-console-producer.sh --topic quickstart-events --bootstrap-server localhost:9092
```

进入交互提示后逐行输入，每行回车即发送一条：

```text
This is my first event
This is my second event
```

按 `Ctrl+C` 退出。如果要发送带 key 的消息，可开启解析：

```bash
bin/kafka-console-producer.sh --topic quickstart-events --bootstrap-server localhost:9092 \
  --property parse.key=true --property key.separator=:
```

```text
order-1001:{"orderId":1001,"status":"CREATED"}
order-1002:{"orderId":1002,"status":"CREATED"}
order-1001:{"orderId":1001,"status":"PAID"}
```

#### 3）用控制台消费者读取消息

```bash
# 从头读取
bin/kafka-console-consumer.sh --topic quickstart-events --from-beginning --bootstrap-server localhost:9092

# 显示 key、value 与时间戳
bin/kafka-console-consumer.sh --topic quickstart-events --from-beginning --bootstrap-server localhost:9092 \
  --property print.key=true --property print.timestamp=true

# 只看最新消息（默认 auto.offset.reset=latest）
bin/kafka-console-consumer.sh --topic quickstart-events --bootstrap-server localhost:9092
```

> 说明：控制台消费者默认属于随机消费组，不会提交位点；`--from-beginning` 只影响没有已提交位点时从何处开始，不会覆盖已提交位点。

#### 4）查看消费组

```bash
# 列出所有消费组及其类型/协议
bin/kafka-groups.sh --bootstrap-server localhost:9092 --list

# 查看某消费组各分区的位点与积压
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group my-group
```

输出列：`TOPIC`、`PARTITION`、`CURRENT-OFFSET`、`LOG-END-OFFSET`、`LAG`、`CONSUMER-ID`、`HOST`、`CLIENT-ID`。`LAG = LOG-END-OFFSET - CURRENT-OFFSET`，是消费积压的核心指标。

### 1.6 用 Java 客户端发第一条消息

#### Maven 依赖

```xml
<dependency>
    <groupId>org.apache.kafka</groupId>
    <artifactId>kafka-clients</artifactId>
    <version>4.4.0</version>
</dependency>
```

#### 生产者示例

```java
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;

public class FirstProducer {
    public static void main(String[] args) {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        // 4.x 默认值已经是 acks=all + enable.idempotence=true，这里显式写出便于理解
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);

        try (Producer<String, String> producer = new KafkaProducer<>(props)) {
            ProducerRecord<String, String> record =
                    new ProducerRecord<>("quickstart-events", "order-1001",
                            "{\"orderId\":1001,\"status\":\"CREATED\"}");
            producer.send(record, (metadata, exception) -> {
                if (exception != null) {
                    System.err.println("发送失败: " + exception);
                } else {
                    System.out.printf("发送成功 topic=%s partition=%d offset=%d%n",
                            metadata.topic(), metadata.partition(), metadata.offset());
                }
            });
            producer.flush(); // 等待异步发送完成
        }
    }
}
```

#### 消费者示例

```java
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.serialization.StringDeserializer;

import java.time.Duration;
import java.util.List;
import java.util.Properties;

public class FirstConsumer {
    public static void main(String[] args) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "my-group");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

        try (Consumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of("quickstart-events"));
            while (true) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(1000));
                for (ConsumerRecord<String, String> r : records) {
                    System.out.printf("partition=%d offset=%d key=%s value=%s%n",
                            r.partition(), r.offset(), r.key(), r.value());
                }
                if (!records.isEmpty()) {
                    consumer.commitSync(); // 处理完成后手动同步提交位点
                }
            }
        }
    }
}
```

### 1.7 官方 quickstart 里的 Connect 与 Streams 初体验

#### Kafka Connect：文件 Source → Kafka → 文件 Sink

```bash
# 让 standalone worker 能加载自带的 file connector
echo "plugin.path=libs/connect-file-4.4.0.jar" >> config/connect-standalone.properties

# 准备输入文件
echo "foo" > test.txt
echo "bar" >> test.txt

# 启动 standalone worker，同时加载一个 source 和一个 sink connector
bin/connect-standalone.sh config/connect-standalone.properties \
  config/connect-file-source.properties config/connect-file-sink.properties
```

- source connector 读取 `test.txt` 写入 Topic `connect-test`；
- sink connector 读取 `connect-test` 写入 `test.sink.txt`；
- 文件里的每一行会被转成带 schema 的记录，`test.sink.txt` 中形如 `{"schema":{"type":"string","optional":false},"payload":"foo"}`。

#### Kafka Streams：WordCount

```java
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.*;
import org.apache.kafka.streams.kstream.*;

import java.util.Properties;

public class WordCount {
    public static void main(String[] args) {
        Properties props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "wordcount-app");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        props.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass());
        props.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.String().getClass());

        StreamsBuilder builder = new StreamsBuilder();
        KStream<String, String> textLines = builder.stream("quickstart-events");
        KTable<String, Long> wordCounts = textLines
                .flatMapValues(line -> java.util.Arrays.asList(line.toLowerCase().split("\\W+")))
                .groupBy((key, word) -> word)
                .count(Materialized.as("counts-store"));

        wordCounts.toStream().to("output-topic", Produced.with(Serdes.String(), Serdes.Long()));

        Topology topology = builder.build();
        System.out.println(topology.describe()); // 打印拓扑，便于理解

        try (KafkaStreams streams = new KafkaStreams(topology, props)) {
            streams.start();
            Runtime.getRuntime().addShutdownHook(new Thread(streams::close));
            Thread.sleep(Long.MAX_VALUE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

> 细节、状态存储、窗口、交互式查询与 Streams Rebalance Protocol 见第 8.2 节；Connect 的分布式模式、REST API、SMT 与 ACL 见第 8.1 节。

### 1.8 自检清单

- [ ] 能在本机（Docker 或二进制包）用 `kafka-storage.sh format --standalone` 启动一个 KRaft 单机 broker。
- [ ] 能说出 `config/server.properties` 中 `process.roles`、`node.id`、`listeners`、`controller.quorum.bootstrap.servers` 的作用。
- [ ] 会用 `kafka-topics.sh` 创建/查看 Topic，用控制台生产者/消费者收发消息。
- [ ] 能运行第一个 Java 生产者与消费者，并解释 `bootstrap.servers`、`group.id`、`auto.offset.reset`。
- [ ] 能说出 Connect 与 Streams 各自解决什么问题（不必现在就会配置）。

---

## 第 2 章 核心概念与架构

### 2.1 核心要点

- Kafka 的数据模型可以概括为：**Topic（逻辑流） → Partition（有序日志） → Record（带 key/value/timestamp/headers 的记录）**，每条记录在分区内有唯一的 **offset**。
- **分区是有序性、并行度和复制的最小单位**：Kafka 只保证**单个分区内**有序，不保证跨分区有序；要保证同一业务实体有序，就给它相同的 key。
- 每个分区有多个**副本**，同一时刻只有一个 **leader** 提供读写，其他 **follower** 主动从 leader 拉取数据；处于同步状态的副本集合叫 **ISR**。
- 4.x 集群由 **KRaft controller quorum** 管理元数据，不再有 ZooKeeper；broker 负责数据面，controller 负责控制面。
- **消费者以 pull（拉）模式工作**，多个消费者通过 **Consumer Group** 协调分区分配；组内成员变化会触发 **Rebalance**。

### 2.2 从一条消息看 Kafka 的数据模型

一条 Kafka 消息（`ProducerRecord` / `ConsumerRecord` / `Record`）包含以下字段：

| 字段 | 说明 |
|---|---|
| `topic` | 所属 Topic |
| `partition` | 所在分区（生产者可指定，不指定由分区器决定） |
| `offset` | 分区内唯一递增编号，写入后由 broker 分配 |
| `timestamp` | 时间戳，默认 `CreateTime`（生产者创建时的时间） |
| `key` | 分区键，可为 null；决定分区与日志压缩语义 |
| `value` | 消息体，可为 null（null 值在压缩日志中表示删除 tombstone） |
| `headers` | 键值对列表，可放追踪 ID、来源、schema 版本等元数据 |

用一句话串起来：**Producer 把 Record 发到 Topic 的某个 Partition，broker 给它分配一个 Offset 并追加到分区日志末尾；Consumer 按 offset 顺序从分区日志中拉取记录，并提交自己的消费位点。**

### 2.3 Topic、Partition 与有序性

#### Topic

- Topic 是事件流的逻辑名称，比如 `orders`、`user-events`、`payment-transactions`。
- Topic 名称最长 **249 个字符**，允许字母、数字、`.`、`_`、`-`；不建议混用 `.` 和 `_`，因为指标命名中二者会被视为相同。
- Topic 是**只能追加**的日志，不会被就地修改；删除或清理只按保留策略与压缩策略进行。
- Topic 创建时可以指定分区数、副本数、配置项：

```bash
bin/kafka-topics.sh --bootstrap-server localhost:9092 \
  --create --topic orders \
  --partitions 6 --replication-factor 3 \
  --config retention.ms=604800000 --config min.insync.replicas=2
```

#### Partition

- 每个 Partition 在 broker 上是一个**有序、不可变、可追加的日志**，由多个日志段（segment）文件组成。
- 分区是 Kafka **并行处理与水平扩展**的基础：分区数决定了同一消费组内最多有多少个消费者能并行消费，也决定了生产写入可以分散到多少个 leader 上。
- 分区在物理上通常以轮询方式分布在 broker 上，每个分区的 leader 也会尽量均衡。

#### 有序性与 key

- Kafka **只保证同一分区内有序**，跨分区没有任何全局顺序。
- 默认分区器（未显式设置 `partitioner.class` 时）的行为：
  - **有 key**：按 `key` 的哈希（murmur2，取正后对分区数取模）选择分区 → **相同 key 总是进入同一分区**，从而保证同一 key 有序；
  - **无 key**：使用 **sticky（粘性）分区**，在一批消息内固定选一个分区，攒够 `batch.size` 才切换，避免旧版 round-robin 造成的“小批量分散、压缩率差”问题；
  - 当客户端配置了 `client.rack` 且 `partitioner.rack.aware=true` 时，会优先选择与客户端同机架 leader 所在的分区（降低跨机架流量）。
- 因此，**“订单 1001 的创建、支付、发货事件要有序”** 的做法是：以 `orderId` 为 key 发送到同一 Topic，它们必然落在同一分区并按发送顺序被消费。
- 注意：**扩容分区会破坏 key 到分区的映射**（`hash(key) % 新分区数` 变化），历史 key 与新 key 可能落在不同分区，顺序性会被打破。所以对有序性有要求的 Topic 不要轻易增加分区；必须扩时，应选业务低峰或停机窗口，并处理旧数据。

#### 分区数怎么定

- 粗略估算：`目标吞吐 / 单分区吞吐`，再考虑消费者并行度上限与 broker 数量。单分区吞吐受副本同步、磁盘、网络、压缩率影响，需要压测。
- 分区不是越多越好：分区多 → 元数据、文件句柄、controller 故障切换时间、端到端延迟都会增加；而且分区数只能增不能减。
- 常见经验：中小业务每 Topic 6~12 个分区起步；大流量按 broker 数与压测结果设计；确保**分区数是消费组消费者数量的整数倍或至少 ≥ 预期最大消费者数**。

### 2.4 副本、Leader/Follower 与 ISR

#### 副本角色

- 每个分区有 `ReplicationFactor`（RF）个副本，分布在不同的 broker 上（应尽量跨机架）。
- 其中一个副本是 **leader**：所有生产写请求都必须发给 leader（或由 broker 转发给 leader）；消费者通常从 leader 读（Kafka 允许从 follower 读，但需要额外配置，且不常用）。
- 其余副本是 **follower**：像普通消费者一样从 leader **主动拉取**消息并追加到本地日志，保持与 leader 同步。

#### ISR（In-Sync Replicas）

- ISR 是与 leader 保持同步的副本集合（包含 leader 自身）。
- follower 落后 leader 超过 `replica.lag.time.max.ms`（默认 30000ms）会被移出 ISR；追上来后重新加入 ISR。
- leader 负责维护 ISR，并把它持久化到集群元数据；**只有 ISR 中的副本才有资格被选为新 leader**（除非开启 unclean leader election）。
- `kafka-topics.sh --describe` 输出中的 `Isr`、`Elr`（4.1+ 的 Eligible Leader Replicas）、`LastKnownElr` 字段就对应这些集合；示例：

```text
Topic: orders  Partition: 0  Leader: 1  Replicas: 1,2,3  Isr: 1,2,3  Elr:  LastKnownElr:
```

#### 副本数与容错

| RF | 可容忍 broker 故障数（配合 `min.insync.replicas` 与 `acks=all`） | 适用场景 |
|---|---|---|
| 1 | 0（单点） | 本地开发、可丢数据的日志 |
| 2 | 1 | 成本敏感、可接受短暂不可写 |
| 3 | 1（写可用）或 2（只读/等待恢复） | **生产推荐**，绝大多数场景 |
| 4/5 | 更高 | 关键金融数据或跨 AZ 部署 |

> 官方 Basic Operations 的建议：RF=3 允许最多 2 台 broker 故障而不丢数据，但写入时若 `min.insync.replicas=2`，只剩 1 个副本时写入会被拒绝（以可用性换一致性）。

#### Unclean Leader Election

- 当 ISR 全部下线时，有两种选择：
  1. 等待 ISR 中某个副本恢复再选 leader —— 保证不丢数据，但分区不可用；
  2. 允许非 ISR 副本成为 leader（unclean leader election）—— 恢复可用性，但可能丢失消息。
- 自 0.11.0.0 起，**`unclean.leader.election.enable` 默认 `false`**（选 1），这是数据可靠性的默认保障。对可靠性要求高的 Topic 不要打开它。

### 2.5 Controller 与 KRaft 元数据

- 4.x 集群中，一部分节点（通常 3 或 5 个）以 `process.roles=controller` 运行，组成 **KRaft quorum**；其中一个为 active controller，其余为热备。
- Controller quorum 维护一条 Raft 复制的元数据日志（内部 Topic `__cluster_metadata`），记录：broker 注册、Topic 配置、分区分配、ISR、leader 与 epoch、ACL、配额、特性版本等。
- **Broker 的存活判定**（KRaft 模式）：broker 与 active controller 保持心跳会话，超过 `broker.session.timeout.ms` 未收到心跳则判定离线，controller 会为它上面的分区选新 leader。
- 元数据日志有快照机制，controller 启动时加载快照并回放后续日志，因此元数据规模不会无限增长。
- 3 个 controller 可容忍 1 个故障，5 个可容忍 2 个（多数派原则：`2f+1` 容忍 `f` 个故障）。
- 4.1 起支持**动态 controller quorum**（`kraft.version=1`）：新增/移除 controller 不需要改静态配置并滚动重启，可用 `kafka-metadata-quorum.sh add-controller/remove-controller` 完成。

### 2.6 生产者与消费者模型：pull vs push

| 维度 | 生产者（Producer） | 消费者（Consumer） |
|---|---|---|
| 交互方式 | push：主动把记录发到分区 leader | **pull**：主动向 broker 拉取一批记录 |
| 客户端负责 | 分区、攒批、压缩、重试、幂等/事务 | 加入消费组、拉取、反序列化、处理、提交位点 |
| 关键配置 | `acks`、`linger.ms`、`batch.size`、`compression.type`、`enable.idempotence` | `group.id`、`fetch.min.bytes`、`max.poll.records`、`enable.auto.commit`、`auto.offset.reset` |

**为什么消费者是 pull 而不是 broker push？**

- 如果 broker 主动 push，消费者处理速度慢时会被淹没，broker 需要为每个消费者维护发送速率与缓冲；
- pull 让消费者按自己的节奏拉取，天然适合批量化处理（一次 `poll` 拿一批）；
- pull 的缺点是没有数据时可能忙轮询，Kafka 用 **long poll** 解决：`fetch.min.bytes` + `fetch.max.wait.ms`，没有足够数据时请求会挂起等待，而不是立即返回空结果。

**Kafka 只存“位点”而不存“每条消息的 ack 状态”**：

- 消费者只维护“每个分区下一条要消费的 offset”，并周期性地把该 offset 提交到 `__consumer_offsets`；
- broker 不逐条记录“谁消费了哪条消息”，因此 ack 成本极低，消费者可以任意回退（`seek`）重放数据——这是 Kafka 能做“重放/回溯”的根本原因。

### 2.7 Consumer Group 与 Rebalance

- 消费者通过设置相同的 `group.id` 组成一个 **Consumer Group**。
- **核心语义：同一消费组内，一个分区同一时刻只会分配给一个消费者**；因此：
  - 消费者数量 ≤ 分区数时，每个消费者分到若干分区，负载均衡；
  - 消费者数量 > 分区数时，多出来的消费者处于空闲状态，不会分到分区；
  - 不同消费组之间互不影响，各自独立消费全量数据（类似广播）。
- 消费组协调者（Group Coordinator）负责成员管理与分区分配。4.x 有两条路径：
  - **Classic 协议**（`group.protocol=classic`，默认）：由组内第一个消费者作为 leader 计算分配方案，通过心跳与 Join/SyncGroup 协议协调；Rebalance 通常是 stop-the-world（Eager）或协作式（Cooperative）。
  - **Consumer 协议（KIP-848）**（`group.protocol=consumer`，4.0 GA）：**由 broker 端计算并持续更新分配**，消费者只负责拉取与确认，Rebalance 更平滑、更少停顿，详见第 4.4 节。
- **触发 Rebalance 的常见原因**：消费者加入/离开、消费者心跳超时（`session.timeout.ms`）、处理时间过长导致 `max.poll.interval.ms` 超时被踢出、订阅 Topic 的分区数变化、订阅正则匹配的 Topic 变化。
- **Rebalance 的影响**：期间分区会短暂停止消费（或发生分区迁移），可能造成重复消费；因此要合理设置 `session.timeout.ms`、`heartbeat.interval.ms`、`max.poll.interval.ms`，并配合**静态成员（`group.instance.id`）**、**CooperativeStickyAssignor** 或 **KIP-848** 来降低影响。

### 2.8 保留策略与日志清理

Kafka 的数据不会因为被消费就删除，而是按 **Topic 级别**的策略保留：

| 策略 | 配置 | 行为 | 典型场景 |
|---|---|---|---|
| 删除（delete） | `cleanup.policy=delete`（默认） | 按时间（`retention.ms`，默认 7 天）或大小（`retention.bytes`，默认 -1 不限制）删除旧日志段 | 普通事件流、日志、点击流 |
| 压缩（compact） | `cleanup.policy=compact` | 按 key 保留每个 key 的最新值；值为 null 的记录是删除标记（tombstone），保留 `delete.retention.ms` 后清除 | 状态快照、CDC、KTable changelog、配置分发 |
| 删除 + 压缩 | `cleanup.policy=compact,delete` | 先压缩，再按时间/大小删除 | 需要长期保留最新状态但也要清理过期数据 |

- 保留时间按**日志段（segment）**粒度删除：当前正在写的 active segment 不会被删除，直到它滚动成非活跃段。
- 4.2 起 `cleanup.policy` 设为空值表示**无限保留**（不再默认 delete）。
- 日志压缩细节（active segment 不压缩、dirty ratio、compaction lag、tombstone）见第 5.6 节。

### 2.9 Kafka 与其他消息系统对比

| 维度 | Kafka | RabbitMQ | Redis Streams |
|---|---|---|---|
| 定位 | 分布式事件流平台 / 日志 | 传统消息队列（AMQP） | 轻量内存流 |
| 消息模型 | 分区日志 + 消费组 + 位点 | 队列/交换机，消息被消费后删除 | Stream + 消费组 + PEL |
| 顺序性 | 分区内有序 | 队列内有序（单消费者） | 流内有序 |
| 持久化 | 磁盘顺序写，多副本 | 磁盘/内存，镜像队列 | 内存 + AOF/RDB |
| 消费语义 | at-least-once / exactly-once（事务） | ack + 重投，通常 at-least-once | at-least-once（XAUTOCLAIM） |
| 回溯/重放 | 天然支持（按 offset/时间 seek） | 不支持（消息消费即删） | 支持（按 ID 范围读取，受内存限制） |
| 吞吐 | 极高（批处理、顺序 I/O、零拷贝） | 中等（单条路由与 ack） | 高但受内存与单线程限制 |
| 生态 | Connect、Streams、MirrorMaker、Schema Registry | 插件丰富，协议多 | Redis 生态，适合轻量场景 |

选型建议：**高吞吐事件流、需要重放与多消费组、需要流处理/数据集成 → Kafka**；**复杂路由、延迟队列、RPC 式请求响应 → RabbitMQ**；**已有 Redis、轻量短队列 → Redis Streams**。

### 2.10 自检清单

- [ ] 能画出 Producer → Partition Leader → Follower → ISR → Consumer Group 的数据流图。
- [ ] 能解释为什么 Kafka 只保证分区内有序，以及如何用 key 保证业务有序。
- [ ] 能说出 ISR 的定义、follower 何时被移出 ISR、只有 ISR 成员可当选 leader 的原因。
- [ ] 能解释 `acks=all`、`min.insync.replicas`、`unclean.leader.election.enable` 三者如何共同决定可靠性。
- [ ] 能解释为什么消费者是 pull 模式，以及“只存位点”带来的重放能力。
- [ ] 能说出 Consumer Group 的分区分配规则与 Rebalance 的常见触发原因。
- [ ] 能区分 `cleanup.policy=delete` 与 `compact` 的适用场景。

---

## 第 3 章 生产者

### 3.1 核心要点

- Kafka 生产者是**线程安全**的：一个应用通常共享一个 `KafkaProducer` 实例，而不是每次发送都新建。
- `send()` 是**异步**的：它把记录放入累加器（Accumulator）后立即返回 `Future<RecordMetadata>`，由后台 **Sender 线程**按 broker 批量发送；`flush()` 等待发送完成，`close()` 释放资源并等待未完成请求。
- 4.x 默认值已经相当可靠：`acks=all`、`enable.idempotence=true`、`retries=2147483647`、`max.in.flight.requests.per.connection=5`、`linger.ms=5`、`batch.size=16384`。
- 生产者性能主要靠**攒批（batch.size + linger.ms）+ 压缩（compression.type）+ 异步回调**；可靠性靠**acks + retries + 幂等 + min.insync.replicas**。
- 事务（`transactional.id`）用于跨分区原子写与 exactly-once，详见第 7.3 节。

### 3.2 发送流程与线程模型

`KafkaProducer.send()` 的内部流程：

```text
send(record)
  ├─ 拦截器 ProducerInterceptor.onSend（如有）
  ├─ 序列化 key/value（Serializer）
  ├─ 分区器 Partitioner 选择分区（有 key 按 key 哈希，无 key 粘性分区）
  ├─ 放入 RecordAccumulator 中对应分区的批次（按 batch.size 与 linger.ms 触发）
  └─ 返回 Future<RecordMetadata>（异步）
Sender 线程（后台 IO 线程）
  ├─ 从 Accumulator 取出已就绪的批次，按 broker 分组
  ├─ 发送 ProduceRequest（含压缩后的 RecordBatch）
  ├─ 根据响应更新 metadata、触发回调或重试
  └─ 维护 in-flight 请求与幂等序列号
```

关键结论：

- **一个 producer 一个后台 Sender 线程**，但所有业务线程共享它，所以 producer 实例必须复用；
- **`send()` 返回 Future 不代表发送成功**，要看 `get()` 或回调里的异常；
- 回调在 **Sender 线程（IO 线程）** 上执行，**不要在回调里做耗时操作或再次调用 `send()` 阻塞等待**，否则会拖慢整个 producer 的发送。

### 3.3 序列化

Kafka 只传输字节数组，key 与 value 的序列化由 `Serializer<T>` 完成，反序列化由 `Deserializer<T>` 完成。

内置序列化器（`org.apache.kafka.common.serialization`）：

| 类型 | Serializer | Deserializer |
|---|---|---|
| String | `StringSerializer` | `StringDeserializer` |
| byte[] | `ByteArraySerializer` | `ByteArrayDeserializer` |
| Integer/Long/Double/Float | `IntegerSerializer`、`LongSerializer` 等 | 对应 `*Deserializer` |
| UUID | `UuidSerializer`（4.x 提供） | `UuidDeserializer` |
| Void | `VoidSerializer` | `VoidDeserializer` |

生产中最常用的是**自定义 JSON/Avro/Protobuf 序列化器**，或使用 `KafkaJsonSchemaSerializer`、Confluent Schema Registry 的 `KafkaAvroSerializer` / `KafkaProtobufSerializer`。

自定义 JSON 序列化示例：

```java
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.serialization.Serializer;

public class JsonSerializer<T> implements Serializer<T> {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public byte[] serialize(String topic, T data) {
        if (data == null) {
            return null; // null 值在 compacted topic 中表示删除
        }
        try {
            return mapper.writeValueAsBytes(data);
        } catch (Exception e) {
            throw new RuntimeException("JSON 序列化失败: " + data, e);
        }
    }
}
```

> 序列化器需要与下游消费者（以及其他消费该 Topic 的应用）约定一致。使用 Schema Registry 时，Schema 的演进规则（BACKWARD/FORWARD/FULL）比序列化器本身更重要；详见第 8.3 节。

### 3.4 分区器

#### 默认分区逻辑

不设置 `partitioner.class` 时，Kafka 4.x 的行为：

1. **记录指定了 partition** → 直接使用指定分区；
2. **有 key 且未设置 `partitioner.ignore.keys=true`** → `Utils.toPositive(Utils.murmur2(keyBytes)) % numPartitions`；
3. **无 key** → 使用粘性分区（sticky）：优先复用当前批次所在分区，攒满 `batch.size` 或批次完成后才切换分区；同时受 `partitioner.adaptive.partitioning.enable=true`（默认）影响，会避开写入慢的分区；
4. 若客户端配置了 `client.rack` 且 `partitioner.rack.aware=true`，会优先选择与客户端同机架 leader 所在分区。

#### 内置分区器

| 分区器 | 行为 | 说明 |
|---|---|---|
| 默认（不设置） | 有 key 哈希，无 key 粘性 | 推荐，绝大多数场景用默认 |
| `RoundRobinPartitioner` | 忽略 key，按分区轮询 | 有已知分布不均问题（KAFKA-9965），新代码不建议 |
| `UniformStickyPartitioner` | 忽略 key，粘性分区 | 需要“无 key 也要粘性”时使用 |
| `BuiltInPartitioner` | 内部使用 | 自适应与粘性逻辑所在 |
| 自定义 `Partitioner` | 自己实现 `partition()` | 如按业务字段路由、大 key 拆分 |

自定义分区器示例（按租户 ID 路由，保证同一租户固定分区）：

```java
import org.apache.kafka.clients.producer.Partitioner;
import org.apache.kafka.common.Cluster;
import org.apache.kafka.common.utils.Utils;

import java.util.Map;

public class TenantPartitioner implements Partitioner {
    private int numPartitions = 1;

    @Override
    public void configure(Map<String, ?> configs) {
        // 可从 configs 读取自定义配置
    }

    @Override
    public int partition(String topic, Object key, byte[] keyBytes,
                         Object value, byte[] valueBytes, Cluster cluster) {
        int n = cluster.partitionsForTopic(topic).size();
        if (key == null) {
            return Utils.toPositive(Utils.murmur2(valueBytes)) % n;
        }
        return Utils.toPositive(Utils.murmur2(keyBytes)) % n;
    }

    @Override
    public void close() {
    }
}
```

配置：`props.put(ProducerConfig.PARTITIONER_CLASS_CONFIG, TenantPartitioner.class.getName());`

> 注意：自定义分区器时，如果 `keyBytes` 为 null 而你又用了 `murmur2(valueBytes)`，value 也可能为 null，需要判空；另外分区器在客户端热路径上执行，不要做耗时逻辑。

### 3.5 攒批、linger 与压缩

Kafka 高吞吐的核心是**批处理**：Producer 把发往同一分区的多条记录合并成一个 `RecordBatch` 发送，broker 一次落盘，消费者一次拉取。

| 配置 | 默认值 | 作用 |
|---|---|---|
| `batch.size` | `16384`（16 KiB） | 每个分区批次的内存上限；满了就发送，不是条数限制 |
| `linger.ms` | `5` | 批次未满时最多等待多少毫秒再发送；调大可提升吞吐与压缩率，但增加延迟 |
| `buffer.memory` | `33554432`（32 MiB） | Producer 本地缓冲总大小；满了 `send()` 会阻塞 `max.block.ms`（默认 60s） |
| `compression.type` | `none` | 可选 `none`、`gzip`、`snappy`、`lz4`、`zstd`；**压缩以整批为单位**，批越大压缩率越高 |
| `max.request.size` | `1048576`（1 MiB） | 单个请求最大字节数（含批次）；消息过大需同时调整 broker 的 `message.max.bytes` 与 Topic 的 `max.message.bytes` |
| `buffer.memory.allocation.strategy` | `append`（4.x 默认） | 4.x 新增的内存分配策略，可选增量分配（`incremental`）以减少大缓冲占用 |

压缩算法选型：

| 算法 | 压缩率 | CPU 开销 | 延迟 | 适用场景 |
|---|---|---|---|---|
| `none` | 1x | 无 | 最低 | 本地调试、已压缩数据（图片/视频） |
| `lz4` | 中等 | 低 | 低 | **通用推荐**，高吞吐场景首选 |
| `snappy` | 中等 | 低 | 低 | 兼容旧客户端时常用 |
| `zstd` | 高 | 中高 | 中 | 带宽/存储敏感、可接受一些 CPU |
| `gzip` | 高 | 高 | 高 | 兼容性最好但性能最差 |

- 压缩后的批次在 broker 端**不解压**直接落盘（broker 可配置 `compression.type` 二次压缩，但一般保持默认 `producer`），消费者拉取后解压。
- 更大的 `batch.size` + `linger.ms` 与压缩配合，可以显著降低网络与磁盘占用；代价是端到端延迟增加，实时性要求高时保持 `linger.ms` 在 0~10ms。

### 3.6 可靠性三件套：acks、retries 与幂等

#### acks：写入确认级别

| 值 | 含义 | 可靠性 | 延迟 |
|---|---|---|---|
| `acks=0` | 发送后不等待 broker 响应 | 最低（网络/落盘失败无感知） | 最低 |
| `acks=1` | leader 写入本地日志即返回 | 中（leader 在同步给 follower 前宕机可能丢） | 中 |
| `acks=all`（`-1`） | **等待当前 ISR 全部副本写入成功**（受 `min.insync.replicas` 约束） | 最高 | 较高 |

- 4.x 默认 `acks=all`，不要为了“性能”随意降为 1 或 0。
- 注意：`acks=all` 只等**当前 ISR**，不是等所有已分配的副本；若 ISR 只剩 leader 一个副本，`acks=all` 也能成功——这正是需要 `min.insync.replicas` 的原因。

#### min.insync.replicas（Topic/Broker 配置）

- `min.insync.replicas` 默认 1；生产建议 Topic 设置 `min.insync.replicas=2` 且 RF=3。
- 当 ISR 大小小于 `min.insync.replicas` 时，`acks=all` 的写入会收到 `NotEnoughReplicasException` / `NotEnoughReplicasAfterAppendException`，**以牺牲写可用性换取一致性**。
- 组合矩阵（RF=3，`min.insync.replicas=2`，`acks=all`）：

| 存活副本数 | 写入 | 读取 |
|---|---|---|
| 3 | 成功 | 正常 |
| 2 | 成功（ISR=2 ≥ 2） | 正常 |
| 1 | **失败**（ISR=1 < 2） | 只能读已有数据 |

#### retries 与 delivery.timeout.ms

- `retries` 默认 `2147483647`（几乎无限重试）；`retry.backoff.ms` 默认 100ms，`retry.backoff.max.ms` 默认 1000ms，采用指数退避 + 0.2 随机抖动。
- `delivery.timeout.ms` 默认 120000ms（2 分钟）：从 `send()` 返回到收到成功/失败的总时间上限，包含重试与等待；超过后 `send()` 的 Future 以 `TimeoutException` 失败。通常**不需要修改 `retries`**，而是通过 `delivery.timeout.ms` 控制重试窗口。
- 关系：`delivery.timeout.ms >= linger.ms + request.timeout.ms`（否则启动时会告警/报错）。
- `request.timeout.ms` 默认 30000ms：单次请求等待响应的超时。

#### 幂等生产者（Idempotent Producer）

- 4.x 默认 **`enable.idempotence=true`**。开启后 broker 为每个 producer 分配 `producerId`，每条记录带 `producerEpoch` 与分区级递增的 `sequence`；broker 对重复序列号去重，避免**重试导致的重复写入**。
- 幂等保证的是**单分区、单会话内不重复、不乱序**；`max.in.flight.requests.per.connection` 默认 5，在幂等开启下仍能保持顺序（每个分区内的批次按序列号排序）。
- 若要跨重启/跨分区去重，需要**事务**（`transactional.id`，见第 7.3 节）。
- 开启幂等的约束：`acks` 必须为 `all`、`retries > 0`、`max.in.flight.requests.per.connection <= 5`；不满足时若显式关闭幂等会告警。

#### 可靠写入的推荐组合

```properties
acks=all
enable.idempotence=true
retries=2147483647
delivery.timeout.ms=120000
linger.ms=5
batch.size=16384
compression.type=lz4
```

Topic 侧：`replication.factor=3`、`min.insync.replicas=2`、`unclean.leader.election.enable=false`。

### 3.7 事务 API 速览

事务用于**把多条消息（可跨分区）以及消费位点作为一个原子单元**提交或中止：

```java
Properties props = new Properties();
props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
props.put(ProducerConfig.TRANSACTIONAL_ID_CONFIG, "order-tx-1"); // 必须唯一且稳定

KafkaProducer<String, String> producer = new KafkaProducer<>(props);
producer.initTransactions();

try {
    producer.beginTransaction();
    producer.send(new ProducerRecord<>("orders", "order-1001", "{\"status\":\"CREATED\"}"));
    producer.send(new ProducerRecord<>("payments", "order-1001", "{\"amount\":99.5}"));
    producer.commitTransaction();
} catch (ProducerFencedException | OutOfOrderSequenceException | AuthorizationException e) {
    // 不可恢复：必须关闭 producer
    producer.close();
} catch (KafkaException e) {
    // 可恢复：中止事务
    producer.abortTransaction();
}
```

- `transactional.id` 相同的新 producer 实例化时会递增 epoch，**旧的僵尸实例会被 fencing**（`ProducerFencedException`），防止重复事务提交。
- 消费端要看到事务隔离效果需设置 `isolation.level=read_committed`（默认 `read_uncommitted`，会读到已中止事务的消息）。
- 4.0 起 KIP-890 服务端防护（`transaction.version=2`），每次事务都会递增 producer epoch，安全性更高。
- 完整原理与 Exactly-Once 实践见第 7.2、7.3 节。

### 3.8 回调、异常与发送结果

```java
producer.send(record, (metadata, exception) -> {
    if (exception != null) {
        // 分类处理：可重试异常由 producer 内部处理，这里通常只剩不可重试异常或超时
        log.error("发送失败 topic={} key={}", record.topic(), record.key(), exception);
        // 可写入本地重试队列 / 告警 / 死信表
    } else {
        log.debug("topic={} partition={} offset={}",
                metadata.topic(), metadata.partition(), metadata.offset());
    }
});
```

常见异常（`org.apache.kafka.common.errors`）：

| 异常 | 原因 | 处理建议 |
|---|---|---|
| `TimeoutException` | 超过 `delivery.timeout.ms` 仍未成功 | 检查 broker 可用性/网络/是否被限流；重试或降级 |
| `NotEnoughReplicasException` | ISR 数量小于 `min.insync.replicas` | 等待副本恢复；这是保护机制，不要绕过 |
| `RecordTooLargeException` | 记录超过 `max.request.size` / `max.message.bytes` | 调大配置或拆分消息 |
| `SerializationException` | 序列化失败 | 检查序列化器与数据 |
| `ProducerFencedException` | 事务 producer 被新实例取代 | 关闭旧实例，不要继续使用 |
| `OutOfOrderSequenceException` | 幂等序列号异常（通常是严重状态错误） | 关闭并重建 producer |
| `UnknownTopicOrPartitionException` | Topic 不存在或元数据未就绪 | 检查 Topic、`auto.create.topics.enable` 与权限 |
| `ClusterAuthorizationException` | 无写入权限 | 检查 ACL（见第 8.4 节） |

> 异步回调里拿不到 `send()` 之前的同步异常（如 `SerializationException` 可能在 `send()` 时就抛出）；`producer.send()` 也可能直接抛出 `InterruptException`（`buffer.memory` 满且等待被中断）。生产代码建议同时 try-catch 同步调用与处理回调异常。

### 3.9 拦截器与指标

- **拦截器**：实现 `ProducerInterceptor<K, V>`，可在 `onSend` 修改记录、在 `onAcknowledgement` 统计成功/失败，配置 `interceptor.classes=com.example.MyInterceptor`（多个用逗号分隔）。
- **常用 JMX 指标**（MBean：`kafka.producer:type=producer-metrics,client-id="{client-id}"`）：
  - `record-send-rate` / `record-send-total`：发送速率与总数；
  - `record-error-rate`：发送失败速率；
  - `record-retry-rate`：重试速率（突增说明 broker/网络抖动）；
  - `batch-size-avg`：平均批大小（远小于 `batch.size` 说明攒批不足）；
  - `compression-rate-avg`：压缩率；
  - `record-queue-time-avg`：记录在累加器排队时间；
  - `request-latency-avg` / `request-latency-max`：请求延迟；
  - `metadata-age`：元数据年龄；
  - `requests-in-flight`：在途请求数；
  - `produce-throttle-time-avg`：被配额限流的平均时间；
  - `record-size-avg`、`records-per-request-avg`。

### 3.10 关键配置清单与默认值

| 配置项 | 默认值 | 说明 |
|---|---|---|
| `bootstrap.servers` | 无（必填） | 集群地址列表，只需部分 broker |
| `key.serializer` / `value.serializer` | 无（必填） | 序列化器类名 |
| `acks` | `all` | 写入确认级别 |
| `enable.idempotence` | `true` | 幂等生产者 |
| `retries` | `2147483647` | 重试次数 |
| `retry.backoff.ms` / `retry.backoff.max.ms` | `100` / `1000` | 重试退避 |
| `delivery.timeout.ms` | `120000` | 发送总超时 |
| `request.timeout.ms` | `30000` | 单次请求超时 |
| `linger.ms` | `5` | 攒批等待 |
| `batch.size` | `16384` | 批大小（字节） |
| `buffer.memory` | `33554432` | 客户端缓冲总大小 |
| `compression.type` | `none` | 压缩算法 |
| `max.in.flight.requests.per.connection` | `5` | 每连接在途请求数 |
| `max.request.size` | `1048576` | 单请求最大字节 |
| `max.block.ms` | `60000` | `send()`/`partitionsFor()` 最长阻塞时间 |
| `partitioner.class` | 未设置（默认逻辑） | 分区器 |
| `partitioner.adaptive.partitioning.enable` | `true` | 自适应分区 |
| `partitioner.ignore.keys` | `false` | 是否忽略 key |
| `transactional.id` | `null` | 事务 ID，设置后启用事务 |
| `transaction.timeout.ms` | `60000` | 事务超时 |
| `client.id` | `""` | 客户端标识（指标与日志用） |
| `client.dns.lookup` | `use_all_dns_ips` | DNS 解析策略 |
| `metadata.max.age.ms` | `300000` | 元数据刷新周期 |
| `metadata.max.idle.ms` | `300000` | 空闲后元数据过期 |
| `connections.max.idle.ms` | `540000` | 空闲连接关闭时间 |
| `receive.buffer.bytes` / `send.buffer.bytes` | `32768` | socket 缓冲区 |
| `enable.metrics.push` | `true` | 是否推送客户端指标（4.x） |
| `interceptor.classes` | 空 | 拦截器 |
| `metric.reporters` | 空 | 自定义指标上报器 |

### 3.11 生产者调优实践

1. **复用单例**：每个应用一个 `KafkaProducer`，在应用关闭时 `close()`。
2. **吞吐优先**：`batch.size=32768~65536`、`linger.ms=10~50`、`compression.type=lz4/zstd`、`buffer.memory=64MB+`；配合监控 `batch-size-avg`、`record-queue-time-avg`。
3. **延迟优先**：`linger.ms=0~5`、`compression.type=lz4`，避免大 batch 等待；必要时减少 `max.in.flight` 以免队头阻塞。
4. **可靠性优先**：`acks=all` + `enable.idempotence=true` + Topic `min.insync.replicas=2` + `unclean.leader.election.enable=false`。
5. **大消息**：尽量避免（>1MB 消息会显著增加延迟与内存占用），确需发送时同时调大 `max.request.size`、broker `message.max.bytes`、Topic `max.message.bytes`，并考虑拆分或对象存储引用。
6. **不要吞异常**：`send()` 必须带回调或在合适时机 `get()`；只调 `send()` 不看结果会导致静默丢消息。
7. **控制 `max.block.ms`**：broker 不可用时 `send()` 可能阻塞；业务线程对延迟敏感时应设置合理值并捕获 `TimeoutException`。
8. **幂等 + 重试不是“恰好一次”**：它只保证 producer 侧不重复写入，消费侧仍需幂等（见第 7 章）。

### 3.12 自检清单

- [ ] 能说出 `send()` 的异步流程、Sender 线程的作用以及回调在哪个线程执行。
- [ ] 能解释 `batch.size`、`linger.ms`、`buffer.memory`、`compression.type` 之间的关系。
- [ ] 能说出 `acks` 三个取值的区别，以及 `min.insync.replicas` 如何影响写入可用性。
- [ ] 能解释幂等生产者如何去重，以及它与事务的区别。
- [ ] 能写出带异常处理与回调的生产者代码，并说出常见异常的处理方式。
- [ ] 能根据吞吐/延迟/可靠性目标给出一组合理的生产者配置。

---

## 第 4 章 消费者

### 4.1 核心要点

- `KafkaConsumer` **不是线程安全**的：一个消费者实例只能被一个线程使用；多线程消费的正确做法是**多实例**（每个线程一个 consumer）或“单线程 poll + 线程池处理 + 手动提交”。
- 消费是**基于位点（offset）**的：消费者记住“每个分区下一条要读的位置”，处理完后把位点提交到 `__consumer_offsets`，重启后从已提交位点继续。
- 默认 `enable.auto.commit=true`、`auto.commit.interval.ms=5000`、`auto.offset.reset=latest`：**自动提交 + 从最新开始**是开发便利，但生产通常要**手动提交**并设置 `auto.offset.reset=earliest` 或明确策略。
- 消费组的分区分配由 `partition.assignment.strategy`（默认 `RangeAssignor,CooperativeStickyAssignor`）或 **KIP-848 Consumer 协议**（`group.protocol=consumer`）决定；Rebalance 期间可能重复消费，需要幂等处理。
- 消费性能主要看 `fetch.min.bytes`、`fetch.max.wait.ms`、`max.poll.records`、`max.partition.fetch.bytes` 与单条处理耗时。

### 4.2 订阅、分配与 poll 循环

#### 订阅方式

```java
// 1. 按 Topic 名称订阅（自动加入消费组，触发 Rebalance）
consumer.subscribe(List.of("orders", "payments"));

// 2. 按正则订阅（新匹配的 Topic 会自动加入）
consumer.subscribe(Pattern.compile("order-.*"));

// 3. KIP-848 新协议下的正则订阅（RE2J 语法，服务端求值）
consumer.subscribe(new SubscriptionPattern("order-.*"));

// 4. 手动指定分区（不参与消费组协调，不需要 group.id，但需要自己管理位点）
consumer.assign(List.of(new TopicPartition("orders", 0), new TopicPartition("orders", 1)));
```

- `subscribe()` 与 `assign()` **不能混用**；`subscribe()` 会自动做分区分配与位点提交，`assign()` 不会自动提交（除非你手动 `commitSync`）也不会 Rebalance。
- `subscribe()` 之后**必须调用 `poll()`** 才会真正加入消费组、获取分区分配；只 `subscribe()` 不 `poll()` 不会消费任何数据。

#### poll 循环

```java
consumer.subscribe(List.of("orders"));
try {
    while (!Thread.currentThread().isInterrupted()) {
        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
        for (ConsumerRecord<String, String> record : records) {
            handle(record); // 业务处理
        }
        // 手动提交：处理完成后提交当前消费位置
        consumer.commitSync();
    }
} finally {
    consumer.close(); // 触发 LeaveGroup 与最后一次提交（自动提交开启时）
}
```

- `poll(timeout)`：如果没有可用数据，最多阻塞 `timeout`；返回的 `ConsumerRecords` 可能为空。
- 一次 `poll()` 返回的记录数受 `max.poll.records`（默认 500）与 `fetch.max.bytes` 等限制。
- `ConsumerRecords` 提供 `records(topic)`、`records(TopicPartition)`、`partitions()`、`count()`、`isEmpty()` 等方法。

#### ConsumerRecord 字段

| 方法 | 含义 |
|---|---|
| `topic()` / `partition()` / `offset()` | 位置 |
| `key()` / `value()` | 反序列化后的键值 |
| `timestamp()` / `timestampType()` | 时间戳与类型（`CreateTime` / `LogAppendTime`） |
| `headers()` | 消息头 |
| `serializedKeySize()` / `serializedValueSize()` | 序列化后的字节大小 |
| `leaderEpoch()` | 记录写入时的 leader epoch（用于截断检测） |

### 4.3 消费位点与提交

#### 位点的含义

- 消费者当前 `position(tp)` 是“下一条要读取的 offset”；已提交的 `committed(tp)` 是“上次提交的 offset”，重启后从这个 offset 开始消费。
- `__consumer_offsets` 是内部 Topic（默认 50 个分区，`offsets.topic.replication.factor` 默认 3），按 `group.id` 哈希到某个分区；4.x 中它由 Group Coordinator 管理。
- 位点提交是**批量**的：`commitSync()` / `commitAsync()` 提交的是“当前已处理完的位置”，即 `poll()` 返回记录的下一个 offset。

#### 自动提交 vs 手动提交

| 模式 | 配置 | 行为 | 风险 |
|---|---|---|---|
| 自动提交 | `enable.auto.commit=true`（默认） | 后台每隔 `auto.commit.interval.ms`（5000ms）提交一次当前 `position` | 处理失败或重平衡时可能**重复消费**或**丢消息**（位点在处理完成前已提交） |
| 同步手动提交 | `enable.auto.commit=false` + `commitSync()` | 处理完成后同步提交，失败会重试 | 阻塞、吞吐略低，但最可靠、可预期 |
| 异步手动提交 | `enable.auto.commit=false` + `commitAsync(callback)` | 不阻塞，失败不自动重试 | 回调里需处理失败；关闭前应 `commitSync()` 兜底 |

推荐写法（**至少一次**语义）：

```java
props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

while (running) {
    ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
    if (records.isEmpty()) continue;
    // 1. 业务处理（幂等）
    for (ConsumerRecord<String, String> r : records) {
        processIdempotently(r);
    }
    // 2. 处理成功后提交
    try {
        consumer.commitSync();
    } catch (CommitFailedException e) {
        // 分区已被重平衡分配给其他消费者，本次提交失败；
        // 业务处理应可重入，后续由新 owner 继续消费
        log.warn("commit failed", e);
    }
}
```

#### 按分区提交（更细粒度）

```java
for (TopicPartition tp : records.partitions()) {
    List<ConsumerRecord<String, String>> partRecords = records.records(tp);
    for (ConsumerRecord<String, String> r : partRecords) {
        process(r);
    }
    long lastOffset = partRecords.get(partRecords.size() - 1).offset();
    Map<TopicPartition, OffsetAndMetadata> offsets = Map.of(
            tp, new OffsetAndMetadata(lastOffset + 1)); // 提交“下一条要读的 offset”
    consumer.commitSync(offsets);
}
```

#### 提交失败与重复消费

- **重复消费**的根本原因：处理成功但提交前进程崩溃，或 Rebalance 导致分区被回收。Kafka 的提交语义是“至少一次”，**消费端必须幂等**（数据库唯一键、去重表、业务状态机、幂等 token）。
- 想做到 **exactly-once（消费 + 处理 + 提交位点原子化）**：在 Kafka 内部用 **事务** 把输出与位点一起提交（见第 7.3 节）；涉及外部数据库时，通常用“把位点与业务结果写入同一个本地事务表”的 Outbox/Inbox 模式。

### 4.4 Rebalance 与分区分配策略

#### 什么时候会发生 Rebalance

- 组内消费者加入或离开（`close()`、`unsubscribe()`、进程崩溃）；
- 消费者心跳超时：`session.timeout.ms` 内没有心跳（默认 45000ms，`heartbeat.interval.ms` 默认 3000ms）；
- 消费者处理时间过长：两次 `poll()` 间隔超过 `max.poll.interval.ms`（默认 300000ms，5 分钟），消费者被踢出组；
- 订阅的 Topic 分区数变化，或正则匹配到新 Topic；
- 主动调用 `enforceRebalance()`（4.x 中在 Consumer 协议下不可用）。

#### 分配策略

| 策略 | 说明 | 特点 |
|---|---|---|
| `RangeAssignor` | 按 Topic 独立分配，每个 Topic 的分区按连续范围分给消费者 | 简单；多 Topic 时可能不均 |
| `RoundRobinAssignor` | 所有分区轮询分给消费者 | 更均衡；Rebalance 时分区变动大 |
| `StickyAssignor` | 尽量保留原有分配，再均衡 | 减少分区迁移，但仍是 Eager 协议 |
| `CooperativeStickyAssignor` | 粘性 + 协作式增量 Rebalance | **推荐**：只迁移需要迁移的分区，减少 stop-the-world |

默认 `partition.assignment.strategy=RangeAssignor,CooperativeStickyAssignor`：优先使用 Range，但允许与协作式兼容（实际生效由组内成员共同支持的首个策略决定；新代码建议直接设为 `org.apache.kafka.clients.consumer.CooperativeStickyAssignor`）。

#### 静态成员（Static Membership）

```java
props.put(ConsumerConfig.GROUP_INSTANCE_ID_CONFIG, "order-worker-pod-0");
```

- 配置 `group.instance.id`（2.3+，KIP-345）后，消费者在 `session.timeout.ms` 内重启不会被立即踢出组，**不会触发 Rebalance**，适合 K8s 滚动发布。
- 注意：同一 `group.instance.id` 同时只能有一个实例；重复启动会触发 `FencedInstanceIdException`，旧实例需要被 fence 掉。

#### KIP-848：服务端 Consumer 协议

4.0 GA 的新一代消费组协议，4.x 默认仍是 classic（`group.protocol=classic`），但可选择启用：

```java
props.put(ConsumerConfig.GROUP_PROTOCOL_CONFIG, "consumer");
```

启用后：

- 分区分配由 **broker（Group Coordinator）** 计算并持续更新，客户端不再自己计算；
- 组协调不再依赖客户端作为 leader，Rebalance 更平滑（增量、无需 stop-the-world）；
- 服务端配置 `group.consumer.heartbeat.interval.ms`（默认 5000ms）、`group.consumer.session.timeout.ms`（默认 45000ms）；
- 服务端分配器由 `group.consumer.assignors` 控制，默认 `uniform` 与 `range`，`uniform` 为默认；客户端可用 `group.remote.assignor` 选择；
- 客户端的 `heartbeat.interval.ms`、`session.timeout.ms`、`partition.assignment.strategy`、`enforceRebalance()` 在启用 Consumer 协议后**不再生效**（由服务端控制）；
- 支持新的 `subscribe(SubscriptionPattern)` / `subscribe(SubscriptionPattern, ConsumerRebalanceListener)`，正则用 RE2J 语法，**服务端求值**；
- 升级/降级：组为空时离线自动在 Classic 与 Consumer 协议间转换；在线滚动升级时，只要旧组 assignor 不嵌入自定义 metadata，首个新协议消费者加入即可触发转换；最后一个新协议消费者离开则转回 Classic；
- 演进路线（KIP-1274）：3.7 Early Access → 4.0 GA → 5.0 KafkaConsumer 默认 Consumer 协议（仍支持 Classic）→ 6.0 KafkaConsumer 仅支持 Consumer 协议（broker 仍兼容 Classic）；
- 当前限制：不支持自定义客户端 assignor；机架感知分配尚未完全支持。

#### Rebalance 监听器

```java
consumer.subscribe(List.of("orders"), new ConsumerRebalanceListener() {
    @Override
    public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
        // 分区被收回前：提交已处理位点，释放资源
        consumer.commitSync();
        log.info("revoked: {}", partitions);
    }

    @Override
    public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
        // 分区分配后：可恢复外部状态、从数据库加载 offset 等
        log.info("assigned: {}", partitions);
    }

    @Override
    public void onPartitionsLost(Collection<TopicPartition> partitions) {
        // 分区已丢失（如 session 超时），不能再提交位点
        log.warn("lost: {}", partitions);
    }
});
```

> 协作式 Rebalance（`CooperativeStickyAssignor`）下，`onPartitionsRevoked` 只包含真正需要迁移的分区，且**不能**在其中调用 `commitSync` 阻塞太久；应尽快返回。

### 4.5 Fetch 调优

| 配置 | 默认值 | 说明 |
|---|---|---|
| `fetch.min.bytes` | `1` | 一次 Fetch 响应至少返回的字节数；调大可减少空请求、提高吞吐，但增加延迟 |
| `fetch.max.wait.ms` | `500` | 数据不足 `fetch.min.bytes` 时最多等待多久 |
| `fetch.max.bytes` | `52428800`（50 MiB） | 单次 Fetch 响应最大字节数 |
| `max.partition.fetch.bytes` | `1048576`（1 MiB） | 每个分区单次返回的最大字节数；必须 ≥ broker 的 `message.max.bytes`，否则大消息永远拉不到 |
| `max.poll.records` | `500` | 单次 `poll()` 最多返回的记录数 |
| `max.poll.interval.ms` | `300000` | 两次 `poll()` 的最大间隔，超过则被踢出组 |
| `session.timeout.ms` | `45000` | 心跳超时（必须在 broker 的 `group.min.session.timeout.ms=6000` 与 `group.max.session.timeout.ms=1800000` 之间） |
| `heartbeat.interval.ms` | `3000` | 心跳间隔，一般为 `session.timeout.ms` 的 1/3 |
| `isolation.level` | `read_uncommitted` | 事务隔离级别；要读已提交事务需 `read_committed` |
| `allow.auto.create.topics` | `true` | 消费不存在的 Topic 时是否允许 broker 自动创建 |
| `exclude.internal.topics` | `true` | 订阅正则时是否排除内部 Topic（`__consumer_offsets` 等） |

调优思路：

- **吞吐优先**：`fetch.min.bytes=1048576`、`fetch.max.wait.ms=500`、`max.partition.fetch.bytes=10485760`、`max.poll.records=1000~2000`，并保证单次处理耗时可控。
- **延迟优先**：`fetch.min.bytes=1`、`fetch.max.wait.ms=100~500`、`max.poll.records=100~500`。
- **避免 Rebalance 循环**：如果单条处理慢，应减小 `max.poll.records` 或调大 `max.poll.interval.ms`，或者把耗时处理异步化/批量化。
- **大消息**：调大 `max.partition.fetch.bytes` 与 `fetch.max.bytes`，并评估 broker 端 `replica.fetch.max.bytes`。

### 4.6 位点管理：seek、重置与回溯

#### 手动 seek 与从指定位置消费

```java
// 1. 从最早/最新开始
consumer.seekToBeginning(List.of(new TopicPartition("orders", 0)));
consumer.seekToEnd(List.of(new TopicPartition("orders", 0)));

// 2. 跳到指定 offset（例如修复 bug 后重放）
consumer.seek(new TopicPartition("orders", 0), 1000L);

// 3. 按时间查 offset（例如回到 1 小时前）
Map<TopicPartition, Long> timestamps = Map.of(new TopicPartition("orders", 0),
        System.currentTimeMillis() - 3600_000L);
Map<TopicPartition, OffsetAndTimestamp> offsets = consumer.offsetsForTimes(timestamps);
offsets.forEach((tp, o) -> {
    if (o != null) consumer.seek(tp, o.offset());
});

// 4. 查询当前位点与已提交位点
long pos = consumer.position(new TopicPartition("orders", 0));
Map<TopicPartition, OffsetAndMetadata> committed = consumer.committed(Set.of(new TopicPartition("orders", 0)));
OptionalLong lag = consumer.currentLag(new TopicPartition("orders", 0)); // 4.x 提供
```

#### `auto.offset.reset` 的语义

- 仅当**该分区没有已提交位点**（新消费组）或**已提交位点超出日志范围**（数据已被保留策略删除）时生效：
  - `latest`（默认）：从最新开始（只消费之后的新消息）；
  - `earliest`：从最早的可用消息开始；
  - `by_duration:<duration>`：从“当前时间 - duration”开始（ISO8601 格式 `PnDTnHnMn.nS`，不允许负值），例如 `by_duration:PT5S`、`by_duration:PT6M`。底层是对 `now() - duration` 发一次 `ListOffsets` 查询；若目标时间早于分区创建时间，则返回分区起始位点；
  - `none`：抛出 `NoOffsetForPartitionException`，由应用决定；
  - 其他任何值：抛出异常。
- **分区扩容时的 `latest` 静默丢消息问题**（官方 4.4 文档明确提示）：Topic 增加分区后，生产者可能已向新分区写入，而消费者尚未通过心跳/元数据刷新发现新分区；此时 `latest` 会把新分区的起始位点设到日志末尾，导致发现窗口内的消息被跳过。官方建议改用 `by_duration:<duration>`：KIP-848 consumer 协议下 duration 不小于 `group.consumer.heartbeat.interval.ms`（服务端默认 5000ms，例如 `by_duration:PT5S`）；classic 协议下要大于 `metadata.max.age.ms`（客户端默认 300000ms）加上 rebalance 时间（例如 `by_duration:PT6M`）。代价是没有已提交位点的新消费组/新分区会回放一小段数据，且要求客户端与 broker 时钟同步。
- 它**不会覆盖已提交位点**。要重放历史数据，必须重置位点或用新的 `group.id`。

#### 命令行重置位点（`kafka-consumer-groups.sh`）

```bash
# 查看消费组详情
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group order-worker

# 重置到最早（先 --dry-run 预演，再 --execute 执行）
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group order-worker \
  --topic orders --reset-offsets --to-earliest --dry-run

bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group order-worker \
  --topic orders --reset-offsets --to-earliest --execute

# 重置到指定时间、偏移、按时间偏移量或最新
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group order-worker \
  --topic orders --reset-offsets --to-datetime 2026-01-01T00:00:00.000 --execute
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group order-worker \
  --topic orders --reset-offsets --to-offset 1000 --execute
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group order-worker \
  --topic orders --reset-offsets --shift-by -100 --execute
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group order-worker \
  --topic orders --reset-offsets --by-duration PT1H --execute
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group order-worker \
  --topic orders --reset-offsets --to-latest --execute
```

- 重置要求**消费组处于 inactive 状态**（没有活跃消费者）；否则需要先停掉消费者。
- 越界的 offset 会被调整到可用的末尾；对 Topic 需要 `DESCRIBE` 权限。
- 其他子命令：`--list`、`--members [--verbose]`、`--state`、`--delete --group`（删除整个消费组）。

### 4.7 消费端可靠性实践

1. **关闭自动提交**，处理成功后手动提交；需要时按分区提交。
2. **消费逻辑幂等**：唯一键约束、去重表（`event_id`）、状态机校验、Redis `SETNX` 去重。
3. **处理失败策略**：
   - 可重试错误：原地重试 + 退避（注意不要超过 `max.poll.interval.ms`，可调用 `pause()`/`resume()`）；
   - 不可重试错误（格式错误、脏数据）：记录后提交位点跳过，或写入**死信 Topic（DLQ）** 并提交位点；
   - 避免“卡住一条消息阻塞整个分区”——Kafka 分区内有序，阻塞会拖垮整个分区。
4. **优雅关闭**：注册 shutdown hook，停止 poll 循环后调用 `consumer.close()`（提交位点并离开消费组）；配合静态成员时注意关闭顺序。
5. **监控 LAG**：`kafka-consumer-groups.sh --describe` 或 JMX `records-lag-max`；LAG 持续增长说明消费能力不足或消费者卡死。
6. **避免频繁 Rebalance**：合理设置 `session.timeout.ms`、`heartbeat.interval.ms`、`max.poll.interval.ms`，使用静态成员、`CooperativeStickyAssignor` 或 KIP-848。
7. **多线程处理**：单 consumer 线程 poll，把记录交给工作线程池处理，处理完成后按 offset 顺序提交（需要额外处理乱序完成与重平衡）；或每个线程一个 consumer 实例（分区数 ≥ 线程数）。

### 4.8 自检清单

- [ ] 能解释 `position`、`committed`、`LOG-END-OFFSET`、`LAG` 四个概念。
- [ ] 能说出自动提交与手动提交的差异，并写出“至少一次”的消费代码。
- [ ] 能列出 Rebalance 的触发原因，以及 `session.timeout.ms`、`heartbeat.interval.ms`、`max.poll.interval.ms` 的关系。
- [ ] 能说出 `RangeAssignor`、`CooperativeStickyAssignor` 的区别，以及静态成员和 KIP-848 如何减少 Rebalance 影响。
- [ ] 能根据吞吐/延迟目标调整 `fetch.min.bytes`、`fetch.max.wait.ms`、`max.poll.records`。
- [ ] 能说出 `auto.offset.reset` 的生效条件，并会用命令行重置消费组位点。

---

## 第 5 章 存储与底层原理

### 5.1 核心要点

- 每个分区就是一个**追加写日志**：物理上是一个目录（如 `orders-0/`），由多个**日志段（segment）**组成，每个段包含 `.log`（数据）、`.index`（offset 索引）、`.timeindex`（时间索引）等文件。
- 文件名是**该段第一条消息的 offset**，如 `00000000000000000000.log`；段的滚动由 `log.segment.bytes`（默认 1 GiB）或 `segment.ms` 等触发。
- Kafka 高性能的三大支柱：**顺序写磁盘 + 操作系统 page cache + 零拷贝（sendfile）**；批处理与压缩进一步把随机小写变成大块顺序写。
- 复制的基本单位是分区：leader 写、follower 拉；**HW（High Watermark）** 是 ISR 都已复制的最大 offset，**LEO（Log End Offset）** 是每个副本日志末尾的下一个 offset。
- 元数据由 **KRaft controller quorum** 维护，元数据日志 Topic 为 `__cluster_metadata`；4.x 没有 ZooKeeper。

### 5.2 日志目录与文件结构

假设 Topic `orders` 有 2 个分区，位于 `log.dirs=/var/lib/kafka/data`：

```text
/var/lib/kafka/data/
├── orders-0/                              # 分区 0
│   ├── 00000000000000000000.log           # 段文件：消息数据（RecordBatch 序列）
│   ├── 00000000000000000000.index         # offset 索引（稀疏）
│   ├── 00000000000000000000.timeindex     # 时间戳索引（稀疏）
│   ├── 00000000000000000000.snapshot      # 生产者幂等状态快照（如有）
│   ├── 00000000000000000000.txnindex      # 事务索引（如有）
│   ├── 00000000000000010000.log           # 下一个段（首条 offset=10000）
│   ├── 00000000000000010000.index
│   ├── leader-epoch-checkpoint            # leader epoch 检查点
│   └── partition.metadata                 # 分区元数据（topic id）
├── orders-1/
└── __cluster_metadata-0/                  # KRaft 元数据日志
```

关键文件说明：

| 文件 | 作用 |
|---|---|
| `.log` | 消息数据，按 RecordBatch 追加；只有当前 active segment 可写 |
| `.index` | offset → 物理文件位置的稀疏索引（`log.index.interval.bytes` 默认 4096 字节一条索引） |
| `.timeindex` | 时间戳 → offset 的稀疏索引，用于按时间查找（`offsetsForTimes`、`kafka-consumer-groups.sh --to-datetime`） |
| `.snapshot` | 幂等生产者状态快照，用于加速恢复 |
| `.txnindex` | 事务索引（已中止事务的偏移） |
| `leader-epoch-checkpoint` | leader epoch 历史，用于检测日志截断 |
| `partition.metadata` | 记录分区的 Topic ID，避免 Topic 删除重建后误复用目录 |
| `__cluster_metadata-0/` | KRaft 元数据日志与快照 |

### 5.3 日志段、稀疏索引与查找过程

#### 段滚动

- 当前可写的段称为 **active segment**。当段大小达到 `log.segment.bytes`（默认 1 GiB），或段存在时间达到 `log.roll.ms` / `log.roll.hours`（或 `segment.ms`），或索引文件满，就会滚动新段。
- 段滚动后旧段变为只读，可被清理/压缩/删除，也是 Tiered Storage 上传的单位。

#### 稀疏索引

- Kafka 不会为每条消息建索引（那会浪费内存与磁盘），而是每隔 `log.index.interval.bytes`（默认 4096 字节）写入一条索引。
- 查找 offset=123456 的过程：
  1. 在 `.index` 中用二分查找找到**不大于目标 offset 的最近索引项**（如 offset=123000 → 位置 P）；
  2. 从 `.log` 的 P 位置开始顺序扫描 RecordBatch，直到找到 offset=123456（或确认不存在）。
- 索引文件通过 `mmap` 映射到内存，查找很快；`log.index.size.max.bytes` 默认 10 MiB，索引满也会触发段滚动。

#### 按时间查找

- `.timeindex` 存储 `timestamp → relative offset`；查询时先找到不大于目标时间的最大时间戳对应 offset，再在 `.log` 中扫描到目标时间。

### 5.4 顺序写、Page Cache 与零拷贝

#### 为什么 Kafka 用磁盘也能高吞吐

- **顺序写**：追加到日志末尾是顺序 I/O，现代磁盘顺序写吞吐远高于随机写（数量级差距）；Kafka 只做追加，不做随机更新。
- **Page Cache**：Kafka 读写日志**不自己缓存数据**，而是交给操作系统的 page cache；好处是：
  - 避免 JVM 堆内对象开销与 GC 压力；
  - 热数据天然留在内存；
  - 进程重启后 page cache 仍由 OS 保留，恢复后消费者可立即命中缓存。
- **预读与写合并**：顺序访问触发 OS 预读，写入被合并成大的磁盘块，减少 I/O 次数。

#### 零拷贝（Zero-Copy）

传统方式发送文件给 socket 需要 4 次上下文/数据拷贝：磁盘 → page cache → 应用缓冲区（内核态到用户态）→ socket 缓冲区 → 网卡。Kafka 使用 `FileChannel.transferTo()`（底层 `sendfile` 系统调用）：

```text
磁盘 → page cache →（内核内直接）→ 网卡
```

- 数据不经过 JVM 用户态缓冲区，减少 CPU 拷贝与上下文切换；
- Kafka 的网络层通过 `TransferableRecords.writeTo()` 对文件背书的 message set 调用 `transferTo`，实现零拷贝发送；
- 零拷贝成立的前提是**消息在磁盘上的二进制格式就是网络上传输的格式**（RecordBatch 版本化，producer → broker → consumer 间无需重编码）；因此压缩也是以批为单位，broker 不解压。

#### 批处理与压缩

- 生产者攒批（`batch.size`、`linger.ms`）把大量小消息合并成一个大请求，broker 一次追加一个大 RecordBatch，消费者一次拉取一批；
- 压缩以整批为单位，压缩后 broker 直接存盘、直接转发，节省磁盘与网络带宽。

### 5.5 RecordBatch 二进制格式

Kafka 消息总是以 **RecordBatch** 为单位写入。RecordBatch 头字段（`implementation/message-format` 官方文档）：

| 字段 | 类型 | 说明 |
|---|---|---|
| `baseOffset` | int64 | 批次中第一条记录的 offset |
| `batchLength` | int32 | 本字段之后到批末尾的字节数；磁盘上总大小 = `batchLength + 12` |
| `partitionLeaderEpoch` | int32 | 写入时的 leader epoch |
| `magic` | int8 | 格式版本，当前为 2（0.11.0 起） |
| `crc` | uint32 | 校验码，CRC-32C（Castagnoli），覆盖 attributes 到批末尾（**不含 partitionLeaderEpoch**） |
| `attributes` | int16 | 位字段：bit0~2 压缩（0 none / 1 gzip / 2 snappy / 3 lz4 / 4 zstd）、bit3 timestampType、bit4 isTransactional、bit5 isControlBatch、bit6 hasDeleteHorizonMs、bit7~15 保留 |
| `lastOffsetDelta` | int32 | 最后一条记录与 baseOffset 的差值 |
| `baseTimestamp` | int64 | 第一条记录的时间戳（压缩日志中可能被 compaction 改写） |
| `maxTimestamp` | int64 | 批次内最大时间戳 |
| `producerId` | int64 | 幂等/事务 producer 的 ID（非幂等为 -1） |
| `producerEpoch` | int16 | producer epoch，用于 fencing |
| `baseSequence` | int32 | 第一条记录的序列号（用于幂等去重） |
| `recordsCount` | int32 | 记录条数 |
| `records` | `[Record]` | 记录数组；启用压缩时紧跟 recordsCount 的是压缩后的记录数据 |

单条 Record 的格式（使用 varint 编码，与 Protobuf 相同）：

```text
Record =>
  length: varint
  attributes: int8
  timestampDelta: varlong        # 相对 baseTimestamp
  offsetDelta: varint            # 相对 baseOffset
  keyLength: varint
  key: byte[]
  valueLength: varint
  value: byte[]
  headersCount: varint
  Headers => headerKeyLength: varint, headerKey: String,
             headerValueLength: varint, value: byte[]
```

关键细节：

- **压缩时保留首尾 offset 与序列号**：批次里仍记录 baseOffset、lastOffsetDelta、baseSequence 与记录条数，以便 leader 切换后 producer 状态能正确恢复（否则会出现 `OutOfSequence` 错误）；压缩后可能产生空 batch。
- **Control Batch**：事务提交/中止标记以 control record 的形式写入日志（`isControlBatch=true`），key 包含 `version:int16`、`type:int16`（0=ABORT、1=COMMIT，2~6 供 KRaft 内部使用）。control record **不返回给应用消费者**，仅用于在 `read_committed` 下过滤已中止事务的记录。
- **日志压缩（compaction）会改写批次**：保留每个 key 的最新记录，可能改变 `baseTimestamp`、重排 offset 连续性（保留原始 offset）。
- **Header**：key 非空，value 可为 null，顺序保留；适合放 traceId、schema version、来源等。
- 0.11 之前是旧的 MessageSet 格式（magic 0/1），4.x 已不再支持；新格式支持幂等、事务与更紧凑的 varint 编码。

### 5.6 日志清理与压缩

#### 删除策略（delete）

- 按 `retention.ms`（默认 7 天）与 `retention.bytes`（默认 -1 不限制）删除**非活跃段**；active segment 永远不会因保留策略被删。
- 保留判断基于段中最大时间戳（`maxTimestamp`）。
- `log.retention.check.interval.ms` 默认 300000ms（5 分钟）执行一次清理检查。
- 4.2 起 `cleanup.policy` 为空表示无限保留。

#### 压缩策略（compact）

- 适用：`cleanup.policy=compact` 或 `compact,delete`。
- 语义：对每个 key 保留**最新**的一条记录；value 为 null 的记录是 **tombstone（删除标记）**，用于通知下游删除该 key，tombstone 本身会在 `delete.retention.ms`（默认 86400000ms，24 小时）后被清理。
- 压缩由后台 **log cleaner 线程**（`log.cleaner.threads` 默认 1）完成：
  - **active segment 永不压缩**；当段达到 `segment.bytes` 或 `min(segment.ms, max.compaction.lag.ms)` 时滚动，使数据可被压缩；
  - 只有当段的 **dirty ratio**（未压缩数据占比）超过 `min.cleanable.dirty.ratio`（默认 0.5）且该分区最旧的可压缩段已超过 `min.compaction.lag.ms` 时才触发压缩；
  - `max.compaction.lag.ms` 有双重作用：既强制滚动段，也放宽 dirty ratio 限制，保证任何记录在 `max.compaction.lag.ms` 内被压缩；
  - `min.compaction.lag.ms`（默认 0）保证记录写入后至少保留一段时间不被压缩。
- 压缩后的日志仍保留原始 offset（offset 不连续，消费者能看到空洞），`baseOffset` 与 `lastOffsetDelta` 保持不变。
- 监控指标：`uncleanable-partitions-count`、`max-clean-time-secs`、`max-compaction-delay-secs`。
- 典型用途：`__consumer_offsets`（key 是 group+partition，只需最新位点）、Kafka Streams 的 changelog、CDC 数据库快照、配置分发 Topic。

#### 对比

| 维度 | delete | compact |
|---|---|---|
| 保留依据 | 时间/大小 | 每个 key 的最新值 |
| 记录删除后 | 整个旧段删除 | 旧记录被合并掉，key 保留 |
| 顺序性 | 保留全部 offset | offset 可能不连续 |
| 典型场景 | 事件流、日志 | 状态快照、changelog、CDC |

### 5.7 复制机制、HW/LEO 与 ISR

#### 副本与拉取

- 每个分区有一个 leader 和若干 follower（总数为 RF）。
- follower 像消费者一样定期向 leader 发送 `Fetch` 请求拉取数据（`num.replica.fetchers` 默认 1，每个 follower 的拉取线程数）；拉取后追加到本地日志。
- 生产者写入的流程：leader 追加到本地日志，等待 ISR 中副本复制（`acks=all`），当所有 ISR 都复制到该 offset 后，该消息变为 **committed**，对消费者可见。

#### LEO 与 HW

| 概念 | 定义 |
|---|---|
| **LEO**（Log End Offset） | 每个副本日志末尾的下一个 offset（即已写入的最大 offset + 1） |
| **HW**（High Watermark） | **所有 ISR 副本都已复制到的最大 offset**，消费者只能读到 HW 之前的消息 |
| **LSO**（Last Stable Offset） | 对 `read_committed` 消费者，未完成事务之前的最大 offset，即 HW 与所有开放事务最小 offset 的较小值 |

- follower 的 LEO 可以大于 HW（它已经拉到了，但 leader 还不知道其他副本是否也拉到）；leader 根据 ISR 各副本的 LEO 计算 HW = min(ISR 中所有副本的 LEO)。
- 消费者只能看到 HW 以下的记录，保证不会读到“之后可能因 leader 切换而丢失”的数据。
- leader 切换时，新 leader 会截断自己日志到 HW（或通过 leader epoch 检测并截断），保证各副本一致。

#### 副本同步与 ISR 维护

- follower 定期 Fetch；如果 follower 在 `replica.lag.time.max.ms`（默认 30000ms）内没有追上 leader 的 LEO，leader 会把它移出 ISR；追上后重新加入。
- **ISR 收缩与扩张**都会写入元数据（KRaft 的 `PartitionRecord`），并影响 `min.insync.replicas` 判定。
- 4.0 引入、4.1 新集群默认启用的 **ELR（Eligible Leader Replicas，KIP-966）**：在 strict min ISR 下，当 ISR 数量小于 `min.insync.replicas` 时，HW 不再推进；此时若 ISR 全部失效，选主顺序为：**ISR → ELR（未 fenced 的合格副本）→ last known leader**，在保证不丢已提交数据的前提下尽量恢复可用性。

#### 副本管理与均衡

- Kafka 会自动把 leader 分布在 broker 上（`auto.leader.rebalance.enable=true`），把分区副本尽量均匀分配到各 broker 与机架；
- 机架感知：broker 配置 `broker.rack` 后，Kafka 会尽量把副本分散到不同机架，并把消费者优先分配到同机架副本（需客户端 `client.rack`）；
- preferred leader（副本列表第一个）是均衡目标；`kafka-leader-election.sh --election-type preferred` 可手动触发。

### 5.8 KRaft 元数据与 Controller Quorum

- KRaft 用 Raft 共识维护元数据日志；controller quorum 中的节点用 `process.roles=controller` 配置（combined 模式下 broker 也参与）。
- 元数据日志由一系列 `MetadataRecord` 组成，例如 `TopicRecord`、`PartitionRecord`（含 ISR、ELR、leader、leader epoch、分区分配）、`ConfigRecord`、`BrokerRegistrationRecord`、`FeatureLevelRecord`、`AclRecord`、`ClientQuotaRecord` 等。
- **active controller** 处理所有元数据变更请求（建 Topic、ISR 变化、broker 上下线等），把变更写入 Raft 日志，复制到 quorum 多数派后提交；follower controller 回放日志保持同步，并在 active 故障时选举新 leader。
- Broker 通过 `Fetch` 与 `Metadata` 请求从 controller 拉取元数据快照与增量；broker 注册时通过 `BrokerRegistration` 声明自己的监听地址、机架、特性版本。
- **Snapshot**：Raft 日志定期生成快照，新 controller 或落后节点可通过快照 + 日志快速追上。
- **动态 quorum（4.1+，`kraft.version=1`）**：通过 `kafka-metadata-quorum.sh add-controller/remove-controller` 增删 controller，不需要修改静态 `controller.quorum.voters` 并重启；4.4 新集群默认是动态 quorum（格式化时使用 `--standalone` / `--initial-controllers` / `--no-initial-controllers` 且不写 `controller.quorum.voters`）。
- 常用命令：

```bash
# 查看 quorum 状态（谁是 leader、leader epoch、高水位）
bin/kafka-metadata-quorum.sh --bootstrap-server localhost:9092 describe --status

# 查看 quorum 成员与复制进度
bin/kafka-metadata-quorum.sh --bootstrap-server localhost:9092 describe --replication

# 查看特性版本（metadata.version、kraft.version、group.version、share.version 等）
bin/kafka-features.sh --bootstrap-server localhost:9092 describe
```

### 5.9 网络层与请求处理

- Kafka 使用基于 Java NIO 的自定义二进制协议（`design/protocol` 与 `implementation/network-layer`）。
- Broker 线程模型：
  - **1 个 Acceptor 线程**：接受新连接并分发给 Processor；
  - **N 个 Processor 线程**（`num.network.threads` 默认 3）：每个处理固定数量的连接，负责读写请求/响应（网络 I/O）；
  - **M 个 RequestHandler 线程**（`num.io.threads` 默认 8）：从请求队列取请求并执行业务逻辑（读写日志、复制等）；
  - `queued.max.requests`（默认 500）限制请求队列长度，防止过载。
- 协议是**版本化**的：客户端通过 `ApiVersions` 请求协商支持的 API 版本，便于集群滚动升级与新旧客户端共存；4.4 可用 `kafka-cluster.sh api-versions` 查看各 broker 支持的 API 版本。
- 每个请求都有 correlation ID、client ID 与超时设置（`connections.max.idle.ms`、`socket.request.max.bytes` 等）。

### 5.10 自检清单

- [ ] 能说出 `.log`、`.index`、`.timeindex`、`leader-epoch-checkpoint` 的作用与命名规则。
- [ ] 能描述根据 offset 查找消息的过程，以及为什么索引是稀疏的。
- [ ] 能解释顺序写、page cache 与零拷贝为什么让 Kafka 吞吐高。
- [ ] 能画出 RecordBatch 的主要字段，并说出 `attributes` 位字段的含义。
- [ ] 能区分 `delete` 与 `compact` 清理策略，并说出 active segment 为什么不会被压缩。
- [ ] 能解释 LEO、HW、LSO 的含义，以及 follower 何时被移出 ISR。
- [ ] 能说出 KRaft quorum 中 active controller 的职责，以及 3/5 个 controller 的容错能力。

---

## 第 6 章 高可用与运维

### 6.1 核心要点

- 生产集群至少 **3 个 controller + 3 个 broker**（推荐独立部署，不要用 combined 模式）；controller 数量取 3 或 5，容忍 1 或 2 个故障。
- 高可用不是“副本多就行”，而是 **RF + `min.insync.replicas` + `acks=all` + `unclean.leader.election.enable=false` + 跨机架分布**共同决定的。
- **新增 broker 不会自动迁移数据**，必须用 `kafka-reassign-partitions.sh` 做分区重分配；迁移必须限速，完成后必须 `--verify` 清除限速。
- 日常运维围绕：Topic 管理、消费组与 LAG、分区均衡、动态配置、滚动升级、JMX 监控、磁盘与日志保留。
- 跨机房/跨集群用 **MirrorMaker 2（基于 Kafka Connect）** 做 Geo-Replication；冷数据用 **Tiered Storage** 卸载到对象存储。

### 6.2 多节点集群搭建

#### 规划

| 组件 | 推荐规模 | 说明 |
|---|---|---|
| Controller | 3 或 5 个独立节点 | 3 容忍 1 故障，5 容忍 2；不要与 broker 混部（生产） |
| Broker | ≥ 3 个 | 每 broker 独立磁盘（`log.dirs` 可用多块盘，用逗号分隔） |
| 机架/AZ | 至少 2~3 个 | 配置 `broker.rack`，副本与 leader 分散 |
| 内部 Topic 副本 | 3 | `offsets.topic.replication.factor=3`、`transaction.state.log.replication.factor=3`、`transaction.state.log.min.isr=2`、`share.coordinator.state.topic.replication.factor=3`、`share.coordinator.state.topic.min.isr=2` |
| 内存 | page cache 尽量大 | Kafka 依赖 OS page cache，JVM 堆不用太大（6~12GB 常见） |

#### Controller 配置（`config/controller.properties`）

```properties
process.roles=controller
node.id=1
listeners=CONTROLLER://controller1.example.com:9093
controller.listener.names=CONTROLLER
listener.security.protocol.map=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT,SSL:SSL,SASL_PLAINTEXT:SASL_PLAINTEXT,SASL_SSL:SASL_SSL
controller.quorum.bootstrap.servers=controller1.example.com:9093,controller2.example.com:9093,controller3.example.com:9093
log.dirs=/var/lib/kafka/controller-logs
```

- 每个 controller 的 `node.id` 必须唯一（0、1、2 或 1、2、3），且 `controller.quorum.bootstrap.servers` 列出所有 controller 的 controller listener 地址。
- 4.4 新集群推荐动态 quorum：不写 `controller.quorum.voters`，在格式化时用 `--initial-controllers` 指定初始成员（见下）。

#### Broker 配置（`config/server.properties`）

```properties
process.roles=broker
node.id=101
listeners=PLAINTEXT://broker1.example.com:9092
advertised.listeners=PLAINTEXT://broker1.example.com:9092
inter.broker.listener.name=PLAINTEXT
controller.listener.names=CONTROLLER
listener.security.protocol.map=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT,SSL:SSL,SASL_PLAINTEXT:SASL_PLAINTEXT,SASL_SSL:SASL_SSL
controller.quorum.bootstrap.servers=controller1.example.com:9093,controller2.example.com:9093,controller3.example.com:9093
log.dirs=/var/lib/kafka/broker1-logs
num.partitions=3
default.replication.factor=3
min.insync.replicas=2
offsets.topic.replication.factor=3
transaction.state.log.replication.factor=3
transaction.state.log.min.isr=2
share.coordinator.state.topic.replication.factor=3
share.coordinator.state.topic.min.isr=2
unclean.leader.election.enable=false
broker.rack=rack-a
log.retention.hours=168
log.segment.bytes=1073741824
```

#### 格式化与启动（动态 quorum）

```bash
# 1. 生成集群 ID（所有节点共用同一个）
CLUSTER_ID=$(bin/kafka-storage.sh random-uuid)

# 2. 为每个 controller 的数据目录生成一个 directory UUID
CONTROLLER_0_UUID=$(bin/kafka-storage.sh random-uuid)
CONTROLLER_1_UUID=$(bin/kafka-storage.sh random-uuid)
CONTROLLER_2_UUID=$(bin/kafka-storage.sh random-uuid)

# 3. 在每个 controller 上用相同的 --initial-controllers 格式化（格式：id@host:port:directory-uuid）
bin/kafka-storage.sh format --cluster-id "$CLUSTER_ID" \
  --initial-controllers "0@controller-0:9093:${CONTROLLER_0_UUID},1@controller-1:9093:${CONTROLLER_1_UUID},2@controller-2:9093:${CONTROLLER_2_UUID}" \
  --config config/controller.properties

# 4. 在每个 broker 上格式化（只需 --cluster-id，不需要 --initial-controllers）
bin/kafka-storage.sh format --cluster-id "$CLUSTER_ID" --config config/server.properties

# 5. 先启动所有 controller，再启动所有 broker
bin/kafka-server-start.sh config/controller.properties
bin/kafka-server-start.sh config/server.properties
```

- 所有节点必须使用**同一个 cluster ID**；4.4 起 `kafka-storage` 格式化的目录不再向前兼容，broker 版本不得低于格式化工具版本。
- 单 voter 引导（开发）用 `--standalone`；多 controller 引导用 `--initial-controllers`（该参数在所有 controller 上必须一致）；向已有集群追加新 controller 时格式化用 `--no-initial-controllers`。
- 4.1 之前的静态 quorum 需要在每个节点配置 `controller.quorum.voters=0@host0:9093,1@host1:9093,2@host2:9093`（4.1+ 已弃用，改 `controller.quorum.bootstrap.servers`）。

#### 动态增删 controller 与 broker

```bash
# 查看 quorum 与复制状态
bin/kafka-metadata-quorum.sh --bootstrap-server broker1.example.com:9092 describe --status
bin/kafka-metadata-quorum.sh --bootstrap-server broker1.example.com:9092 describe --replication

# 新增 controller：先用 kafka-storage.sh 格式化并启动新 controller，待 describe --replication 显示其已追上后加入
# --command-config 指向“待加入 controller 的配置文件”，其中 controller.quorum.bootstrap.servers 至少要包含一个当前 quorum 成员
bin/kafka-metadata-quorum.sh --command-config config/new-controller.properties \
  --bootstrap-server broker1.example.com:9092 add-controller

# 移除 controller（需要 controller id 与 directory id；先 remove-controller 再停进程）
bin/kafka-metadata-quorum.sh --bootstrap-server broker1.example.com:9092 remove-controller \
  --controller-id 3 --controller-directory-id <directory-uuid>

# 4.4：移除 voter 的同时从集群元数据注销该 controller，或对已移除的 controller 单独注销
bin/kafka-metadata-quorum.sh --bootstrap-server broker1.example.com:9092 remove-controller \
  --controller-id 3 --controller-directory-id <directory-uuid> --unregister
bin/kafka-cluster.sh unregister-controller --bootstrap-server broker1.example.com:9092 --id 3

# 新增 broker：format 后启动即可，broker 会自动注册；然后做分区重分配
```

> 动态 controller 需要 `kraft.version=1`。quorum 是静态还是动态在格式化时就决定：不写 `controller.quorum.voters` 且使用 `--standalone` / `--initial-controllers` / `--no-initial-controllers` 之一即为动态 quorum。4.4 新集群按官方推荐流程就是动态 quorum；老集群可先执行 `kafka-features.sh --bootstrap-server <addr> upgrade --feature kraft.version=1`（或 `upgrade --release-version 4.1` 及以上），确认升级后再把各节点的 `controller.quorum.voters` 移除、改为 `controller.quorum.bootstrap.servers`。用 `kafka-features.sh --bootstrap-controller <addr> describe` 查看 `kraft.version` 的 `FinalizedVersionLevel`（0=静态，≥1=动态）。

### 6.3 Topic 管理

```bash
# 创建（显式指定分区、副本与配置）
bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic orders \
  --partitions 6 --replication-factor 3 \
  --config retention.ms=604800000 --config min.insync.replicas=2 --config compression.type=producer

# 列出所有 Topic（包含内部 Topic）
bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# 查看详情（分区、leader、副本、ISR、ELR、覆盖配置）
bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic orders

# 列出时排除内部 Topic（默认包含内部 Topic；--exclude-internal 适用于 --list/--describe）
bin/kafka-topics.sh --bootstrap-server localhost:9092 --list --exclude-internal
bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic __consumer_offsets

# 增加分区（只能增不能减；注意会破坏 key 映射）
bin/kafka-topics.sh --bootstrap-server localhost:9092 --alter --topic orders --partitions 12

# 修改 Topic 配置
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter --entity-type topics --entity-name orders \
  --add-config retention.ms=259200000,min.insync.replicas=2

# 查看 Topic 覆盖的配置
bin/kafka-configs.sh --bootstrap-server localhost:9092 --describe --entity-type topics --entity-name orders

# 删除 Topic（delete.topic.enable 默认 true）
bin/kafka-topics.sh --bootstrap-server localhost:9092 --delete --topic orders
```

分区扩容注意事项（官方 Basic Operations）：

- 增加分区会改变 `key → partition` 的映射（`hash(key) % numPartitions`），**相同 key 的历史消息与新消息可能落到不同分区**，顺序性无法保证；
- `auto.offset.reset=latest` 的消费者在新分区上可能从 latest 开始，**漏掉扩容瞬间的新消息**（官方 4.4 在 `auto.offset.reset` 配置说明中专门提示）；官方建议对可能扩容的 Topic 改用 `auto.offset.reset=by_duration:<duration>`（如 consumer 协议 `by_duration:PT5S`、classic 协议 `by_duration:PT6M`），或在扩容窗口先暂停/重置位点到 earliest；
- 元数据传播到所有 broker 有延迟，期间客户端可能仍看到旧分区数；
- **禁止手动修改内部 Topic**（`__consumer_offsets`、`__transaction_state`、`__share_group_state`、`__cluster_metadata` 等）的分区数；
- Kafka **不支持减少分区**。

### 6.4 扩缩容与分区重分配

#### 生成迁移计划

```json
// topics-to-move.json
{
  "version": 1,
  "topics": [
    {"topic": "orders"},
    {"topic": "payments"}
  ]
}
```

```bash
# 把指定 Topic 的副本迁移到 broker 1,2,3（可加 --generate 自动生成均衡方案）
bin/kafka-reassign-partitions.sh --bootstrap-server localhost:9092 \
  --topics-to-move-json-file topics-to-move.json \
  --broker-list "1,2,3" --generate > reassignment.json
```

生成的文件包含 `Current partition replica assignment` 与 `Proposed partition reassignment` 两段，把 Proposed 部分保存为 `bigger-cluster.json`（`version:1, partitions:[{topic, partition, replicas, log_dirs}]`）。

#### 执行与限速

```bash
# 以 50 MB/s 的复制限速执行重分配
bin/kafka-reassign-partitions.sh --bootstrap-server localhost:9092 \
  --execute --reassignment-json-file bigger-cluster.json \
  --throttle 50000000 --replica-alter-log-dirs-throttle 100000000

# 迁移过程中可随时调大限速（重跑同一 JSON，不会重启迁移）
bin/kafka-reassign-partitions.sh --bootstrap-server localhost:9092 \
  --additional --execute --reassignment-json-file bigger-cluster.json --throttle 700000000

# 查看进度
bin/kafka-reassign-partitions.sh --bootstrap-server localhost:9092 \
  --verify --reassignment-json-file bigger-cluster.json

# 完成后再执行一次 --verify，确保清除限速（输出 Clearing broker-level throttles on brokers 1,2,3）
bin/kafka-reassign-partitions.sh --bootstrap-server localhost:9092 \
  --verify --reassignment-json-file bigger-cluster.json
```

关键要点：

- **限速必须清除**：`--verify` 在全部完成后会清除 broker 级限速；如果忘记清除，后续正常复制流量会一直被限速。
- 限速过低会导致复制无法前进：如果 `max(BytesInPerSec) > throttle`，复制会停滞；用 `kafka.server:type=FetcherLagMetrics,name=ConsumerLag,clientId=([-.\w]+),topic=([-.\w]+),partition=([0-9]+)` 观察 follower lag 应持续下降。
- 限速相关的动态配置：
  - broker 级：`leader.replication.throttled.rate`、`follower.replication.throttled.rate`、`replica.alter.log.dirs.io.max.bytes.per.second`；
  - topic 级：`leader.replication.throttled.replicas`、`follower.replication.throttled.replicas`；
  - 查看：`kafka-configs.sh --describe --bootstrap-server localhost:9092 --entity-type brokers` 或 `--entity-type topics`。
- **下线 broker（官方 4.x 流程）**：① 先把 broker 标记为 cordoned（不再向它分配新副本）：`bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter --add-config cordoned.log.dirs="*" --entity-type brokers --entity-name 1`；② 手工编写或生成重分配计划，把该 broker 上的所有分区迁到其他 broker（官方明确 `kafka-reassign-partitions.sh` 目前**不能**自动为下线 broker 生成计划，需要管理员自己准备 JSON 并用 `--execute` 执行）；③ 迁移完成后停止该 broker 进程，并注销节点：`bin/kafka-cluster.sh unregister --bootstrap-server localhost:9092 --id 1`。
- **下线日志目录**：同样先 cordon 指定目录（如 `cordoned.log.dirs=/data/dir1`），把该目录上的分区迁走，停 broker 后用 `--bootstrap-controller` 删除 `cordoned.log.dirs` 配置，再从 `log.dirs` 中移除该目录后重启。
- **增加副本数（提高 RF）**：在 reassignment JSON 中给每个 partition 的 `replicas` 列表加一个 broker，再 `--execute`。
- **扩缩容不会自动均衡**：新增 broker 后必须手工或工具（如 Cruise Control）触发重分配；leader 均衡由 `auto.leader.rebalance.enable=true` 自动处理，也可手动 `kafka-leader-election.sh --bootstrap-server localhost:9092 --election-type preferred --all-topic-partitions`。
- 迁移动机：磁盘不均衡、broker 上下线、机架调整、扩缩容；迁移尽量在低峰期并限速，避免打满网络与磁盘 I/O。

### 6.5 优雅关闭与滚动重启

- broker 默认 `controlled.shutdown.enable=true`：关闭前会把它 leader 的分区先迁移到其他副本，减少客户端不可用时间。
- 滚动重启顺序：**先 controller，后 broker**；逐个节点操作，等待其重新加入 ISR / quorum 正常后再操作下一个。
- 重启后检查：`kafka-metadata-quorum.sh describe --status`、`kafka-topics.sh --describe --under-replicated-partitions`（或 `--unavailable-partitions`）、`kafka-features.sh describe`。
- 停止消费者时优先 `consumer.close()` 而不是 `kill -9`，避免触发不必要的 Rebalance；使用静态成员时重启不会触发 Rebalance。

### 6.6 动态配置与特性版本

- Kafka 支持动态配置（`kafka-configs.sh`），配置作用域（`read-only` / `per-broker` / `cluster-wide`）由官方配置表标注；常见可动态修改的有 `log.retention.hours`、`log.segment.bytes`、`min.insync.replicas`（Topic 级）、`num.io.threads`（per-broker）等。

```bash
# 查看集群所有动态配置
bin/kafka-configs.sh --bootstrap-server localhost:9092 --describe --entity-type brokers --entity-name 1

# 修改 broker 配置（cluster-wide 默认）
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --entity-type brokers --entity-name 1 --add-config log.retention.hours=72

# 删除动态配置（恢复默认值）
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --entity-type brokers --entity-name 1 --delete-config log.retention.hours

# 查看/升级特性版本（metadata.version、group.version、share.version、kraft.version、transaction.version）
bin/kafka-features.sh --bootstrap-server localhost:9092 describe
bin/kafka-features.sh --bootstrap-server localhost:9092 upgrade --release-version 4.4
```

- 特性版本（Feature Version）是 KRaft 的元数据版本机制：软件版本先升级，元数据版本（`metadata.version`）后升级，二者解耦才能滚动升级。
- 4.4 升级元数据有变更，**不支持降级**；升级前务必备份并阅读 Upgrade 文档。

### 6.7 滚动升级

4.4 官方升级路径（Upgrading to 4.4.0）：

- 4.4 / 4.3 / 4.2 只支持从 **3.3.x ~ 4.3.0** 的 KRaft 集群升级；更老的 KRaft 集群先升到 3.9.x；ZooKeeper 集群必须先迁移到 KRaft（4.0 起不再支持 ZooKeeper）。
- 升级步骤（概览）：
  1. 备份配置与数据，确认 `kafka-features.sh describe` 当前版本；
  2. 先滚动升级所有 **controller** 节点，再滚动升级所有 **broker** 节点（逐个停止、替换二进制、启动、等待恢复正常）；
  3. 全部节点升级完成后，执行 `bin/kafka-features.sh --bootstrap-server localhost:9092 upgrade --release-version 4.4` 更新 `metadata.version`；
  4. 验证：`kafka-features.sh describe`、`kafka-topics.sh --describe --under-replicated-partitions`、生产消费验证。
- 升级前的客户端兼容性：新版 broker 向后兼容旧版客户端协议，但 4.0 移除了部分旧协议版本与废弃 API，升级前检查客户端版本与是否使用了废弃 API（如旧版 `Metadata`、`Produce` 协议）；4.4 起 `kafka-cluster.sh api-versions` 可查看 broker 支持的 API 版本。

### 6.8 JMX 监控与关键指标

Kafka 通过 JMX 暴露大量指标（`bin/kafka-run-class.sh kafka.tools.JmxTool` 可直接查看，或接入 Prometheus JMX Exporter / Datadog 等）。官方 Monitoring 页面按组件列出所有 MBean。

#### 常用查看方式

```bash
# 查看某个 MBean 的属性（示例：broker 的请求处理线程空闲率）
bin/kafka-run-class.sh kafka.tools.JmxTool \
  --object-name "kafka.server:type=KafkaRequestHandlerPool,name=RequestHandlerAvgIdlePercent"

# 连接开启 JMX 的 broker（默认 9999 端口，需在启动脚本设置 JMX_PORT）
JMX_PORT=9999 bin/kafka-server-start.sh config/server.properties
jconsole localhost:9999
```

#### 核心指标

| 类别 | MBean / 指标（属性名） | 含义与告警思路 |
|---|---|---|
| Broker | `kafka.server:type=ReplicaManager,name=UnderReplicatedPartitions` | 副本不足（\|ISR\| < 副本总数）的分区数；持续 > 0 说明有副本落后或 broker 故障 |
| Broker | `kafka.server:type=ReplicaManager,name=UnderMinIsrPartitionCount` / `AtMinIsrPartitionCount` | ISR 低于 / 等于 `min.insync.replicas` 的分区数；`UnderMinIsr` > 0 时 `acks=all` 写入会被拒绝 |
| Broker | `kafka.server:type=ReplicaManager,name=OfflineReplicaCount`、`kafka.controller:type=KafkaController,name=OfflinePartitionsCount` | 离线副本数；没有 leader 的分区数，> 0 意味着分区不可用 |
| Broker | `kafka.server:type=ReplicaManager,name=IsrShrinksPerSec` / `IsrExpandsPerSec` | ISR 收缩/扩张速率，频繁收缩说明副本不稳 |
| Controller | `kafka.controller:type=KafkaController,name=ActiveControllerCount` | 每个集群应恰好有 1 个 active controller（各节点之和为 1） |
| Controller | `kafka.controller:type=ControllerStats,name=LeaderElectionRateAndTimeMs` / `UncleanLeaderElectionsPerSec` | leader 选举速率与耗时；`UncleanLeaderElectionsPerSec` 必须为 0 |
| Broker | `kafka.server:type=KafkaRequestHandlerPool,name=RequestHandlerAvgIdlePercent` | 请求处理线程空闲率，持续偏低说明处理线程是瓶颈 |
| Broker | `kafka.network:type=RequestMetrics,name=RequestsPerSec,request={Produce\|FetchConsumer\|FetchFollower}` / `RequestQueueTimeMs` / `TotalTimeMs` | 请求速率、排队延迟、总耗时（还可看 `LocalTimeMs` 本地处理与 `RemoteTimeMs` 等 follower 的时间） |
| Broker | `kafka.network:type=SocketServer,name=NetworkProcessorAvgIdlePercent` | 网络处理器线程空闲率 |
| Broker | `kafka.server:type=BrokerTopicMetrics,name=BytesInPerSec` / `BytesOutPerSec` / `MessagesInPerSec`（可带 `topic=...`） | 入/出流量与消息速率 |
| Broker | `kafka.network:type=RequestChannel,name=RequestQueueSize` | 请求队列长度，持续增长说明处理能力不足 |
| Broker | `kafka.log:type=Log,name=Size,topic=...,partition=...` / `NumLogSegments` / `LogStartOffset` / `LogEndOffset`；`kafka.log:type=LogManager,name=OfflineLogDirectoryCount` | 分区磁盘占用、段数、起止位点；离线日志目录数必须为 0 |
| Broker | `kafka.server:type=ReplicaFetcherManager,name=MaxLag,clientId=Replica` / `kafka.server:type=FetcherLagMetrics,name=ConsumerLag,clientId=...,topic=...,partition=...` | follower 复制最大 lag 与单副本 lag（重分配限速时观察它是否下降） |
| Broker | `kafka.server:type=DelayedOperationPurgatory,name=PurgatorySize,delayedOperation=Produce\|Fetch` | purgatory 中等待的 Produce/Fetch 请求数（`acks=all`、`fetch.min.bytes` 等会在此等待） |
| KRaft | `kafka.server:type=raft-metrics`（属性：`CurrentState`、`CurrentLeader`、`CurrentEpoch`、`HighWatermark`、`LogEndOffset`、`CommitLatencyAvg/Max`、`ElectionLatencyAvg/Max`） | quorum 成员状态（leader/candidate/voted/follower/unattached/observer）、当前 leader、epoch、高水位、提交/选举延迟 |
| KRaft | `kafka.server:type=MetadataLoader,name=CurrentMetadataVersion` / `kafka.server:type=SnapshotEmitter,name=LatestSnapshotGeneratedBytes` / `LatestSnapshotGeneratedAgeMs` | 当前生效的元数据版本、最新快照大小与年龄 |
| Producer | `kafka.producer:type=producer-metrics,client-id=...`（属性：`record-error-rate`、`record-retry-rate`、`request-latency-avg`、`batch-size-avg`、`record-queue-time-avg`、`produce-throttle-time-avg`、`records-per-request-avg`、`compression-rate-avg`、`metadata-age`、`requests-in-flight`） | 发送失败、重试、延迟、攒批、压缩、限流、元数据新鲜度 |
| Consumer | `kafka.consumer:type=consumer-fetch-manager-metrics,client-id=...`（属性：`records-lag-max`、`records-lead-min`、`records-consumed-rate`、`fetch-latency-avg`、`bytes-consumed-rate`、`fetch-throttle-time-avg`、`fetch-size-avg`） | 消费积压、吞吐、拉取延迟、限流 |
| Consumer | `kafka.consumer:type=consumer-fetch-manager-metrics,partition="{partition}",topic="{topic}",client-id="{client-id}"`（属性：`records-lag`、`records-lag-avg`、`records-lag-max`） | 单分区积压；`records-lag-max` 由消费者发布、非 broker 统计，全局 LAG 仍以 `kafka-consumer-groups.sh --describe` 为准 |
| Consumer Group | `kafka.consumer:type=consumer-coordinator-metrics,client-id=...`（属性：`commit-rate`、`commit-latency-avg`、`assigned-partitions`、`heartbeat-response-time-max`） | 客户端视角的位点提交与心跳 |
| Group Coordinator | `kafka.server:type=group-coordinator-metrics`（属性：`group-count` 按 `protocol={consumer\|classic\|streams}`、`consumer-group-count,state=...`、`offset-count`、`offset-commit-rate`、`group-completed-rebalance-rate`、`partition-load-time-max`、`event-queue-size`、`thread-idle-ratio-avg`）；旧版 `kafka.server:type=GroupMetadataManager,name=NumGroups/NumOffsets` 已弃用 | 消费组数量、位点规模、rebalance 频率、加载耗时、事件队列 |
| Share Group | `kafka.server:type=ShareGroupMetrics,name=RecordAcknowledgementsPerSec,ackType={Accept\|Release\|Reject\|Renew}` / `PartitionLoadTimeMs` / `RequestTopicPartitionsFetchRatio` / `TopicPartitionsAcquireTimeMs`；`kafka.server:type=SharePartitionMetrics,name=AcquisitionLockTimeoutPerSec` / `InFlightMessageCount`；`kafka.server:type=share-coordinator-metrics,name=partition-load-time-max` / `write-latency-avg` | 4.2+ Share Groups 的确认速率、获取锁超时、in-flight 消息、协调器负载 |
| Connect | `kafka.connect:type=connect-worker-metrics`（属性：`connector-count`、`task-count`、`connector-failed-task-count,connector="{connector}"`、`connector-running-task-count`）；`connect-worker-rebalance-metrics`（`rebalancing`、`completed-rebalances-total`） | worker 与 connector/task 运行状态 |
| Connect | `kafka.connect:type=sink-task-metrics,connector="{connector}",task="{task}"`（`sink-record-lag-max`、`sink-record-active-count`、`sink-record-send-rate`）；`source-task-metrics`（`source-record-poll-rate`、`source-record-write-rate`、`source-record-active-count`）；`task-error-metrics`（`total-record-errors`、`total-record-failures`、`total-records-skipped`、`deadletterqueue-produce-failures`） | sink 积压、source 拉取/写入、任务错误与 DLQ |
| Streams | `kafka.streams:type=stream-metrics,client-id=...`（属性：`state`、`alive-stream-threads`、`failed-stream-threads`） | 应用实例状态与线程数（`failed-stream-threads` 必须为 0） |
| Streams | `kafka.streams:type=stream-thread-metrics,thread-id=...`（属性：`process-rate`、`process-latency-avg`、`commit-rate`、`poll-rate`、`commit-latency-avg`） | 线程级处理吞吐与提交延迟 |
| Streams | `kafka.streams:type=stream-task-metrics,thread-id=...,task-id=...`（属性：`process-rate`、`process-latency-avg`、`record-lateness-avg/max`、`dropped-records-rate`） | 单 task 吞吐、延迟、迟到记录 |
| Streams | `kafka.streams:type=stream-state-metrics`（RocksDB 等）、`stream-record-cache-metrics`、`stream-processor-node-metrics` | 状态存储、record cache、算子节点指标 |
| JVM | `java.lang:type=Memory`、`GarbageCollector`、`Threading` | 堆、GC、线程数 |

> 官方提示：所有 rate 指标都有对应的 `-total` 累计计数（如 `records-consumed-total`、`record-send-total`）；官方 Monitoring 页面还给出了 JMX 远程监控的安全注意事项——**Kafka 默认禁用远程 JMX**，生产环境启用时务必配置认证与 SSL（`KAFKA_JMX_OPTS`）。

#### 监控体系建议

- **必须告警**：`UnderReplicatedPartitions > 0`（持续）、`UnderMinIsrPartitionCount > 0`、`OfflinePartitionsCount > 0`、`ActiveControllerCount != 1`、磁盘使用率、消费 LAG 持续增长、KRaft quorum 失去多数派。
- **必须看板**：入/出流量、请求延迟 P99、请求队列、ISR 收缩次数、controller 切换次数、生产/消费错误率、JVM GC。
- 客户端侧用 Micrometer/`KafkaClientMetrics` 或自建 `MetricsReporter` 上报指标；日志中关注 `WARN`/`ERROR`（如 `NotEnoughReplicas`、`FencedInstanceIdException`、`CommitFailedException`）。

### 6.9 Tiered Storage（分层存储）

Tiered Storage（KIP-405）把旧日志段从 broker 本地磁盘卸载到远程对象存储（S3、HDFS、GCS 等），本地只保留热数据，从而降低存储成本、支持更长保留时间。

- Broker 侧启用：

```properties
remote.log.storage.system.enable=true
remote.log.storage.manager.class.name=<RemoteLogStorageManager 实现类>
remote.log.storage.manager.class.path=<实现类所在 jar 路径>   # 可选
remote.log.metadata.manager.class.name=<RemoteLogMetadataManager 实现类>
remote.log.metadata.manager.listener.name=PLAINTEXT
remote.log.storage.manager.impl.prefix=rsm.config.
remote.log.metadata.manager.impl.prefix=rlmm.config.
# 例如：rlmm.config.remote.log.metadata.topic.replication.factor=3
```

- Topic 侧启用与保留：

```properties
remote.storage.enable=true
local.retention.ms=86400000        # 本地保留 1 天，之后卸载并删除本地副本
local.retention.bytes=-1
retention.ms=-1                    # 远程总保留时间（-1 无限）
retention.bytes=-1
```

- 4.4 新增**延迟上传**（KIP-1241）：`remote.copy.lag.ms`（默认 0 立即上传）、`remote.copy.lag.bytes`（默认 -1，跟随 `local.retention.bytes`），用于降低冗余、避免刚写入就上传。
- 只读远程日志：`remote.storage.enable=true, remote.log.copy.disable=true`，同时把 `local.retention.ms` 设为与 `retention.ms` 相同或 `-2`（表示不删除本地）。
- 彻底关闭分层存储：`remote.storage.enable=false, remote.log.delete.on.disable=true`（会删除远程数据）。
- 测试：官方提供 `LocalTieredStorage` 测试实现（位于 `kafka-storage-4.4.0-test-fixtures.jar`），用于本地验证，不要用于生产。
- 监控：Tiered Storage 相关指标见 Monitoring 文档的 Tiered Storage 章节（上传/获取延迟、远程复制 lag 等）。

### 6.10 跨集群复制与多数据中心

#### 多数据中心原则

官方推荐：**每个数据中心部署一套本地 Kafka 集群**，应用只与本地集群交互，集群之间通过 Geo-Replication 复制数据；这样单机房故障不会影响其他机房，跨机房流量也可控。

#### MirrorMaker 2（Geo-Replication）

MirrorMaker 2 基于 **Kafka Connect** 构建，支持：

- 复制 Topic 数据与 Topic 配置；
- 复制消费组及其 offset（使灾备集群的消费者能接着消费）；
- 复制 ACL；
- 保留分区数、自动发现新 Topic 与新分区；
- 端到端复制延迟指标、容错与水平扩展。

典型场景：灾备（active/passive）、边缘汇聚到中心、生产/测试环境物理隔离、云迁移/混合云、法律合规。

配置文件语法（`connect-mirror-maker.properties`）：

```properties
# 集群定义
clusters=primary,secondary
primary.bootstrap.servers=primary-kafka:9092
secondary.bootstrap.servers=secondary-kafka:9092

# 复制 flow：从 primary 到 secondary
primary->secondary.enabled=true
primary->secondary.topics=orders,payments
# 也可用正则：primary->secondary.topics=.*
# 复制消费组 offset：primary->secondary.groups=.*
# 复制 ACL：primary->secondary.acls=.*

# 任务与复制因子
tasks.max=4
replication.factor=3
checkpoints.topic.replication.factor=3
heartbeat.topic.replication.factor=3
```

启动：

```bash
bin/connect-mirror-maker.sh config/connect-mirror-maker.properties
```

- 官方推荐的最佳实践：**从远程集群消费（Consume from Remote），向本地集群生产（Produce to Local）**，避免跨机房写入。
- 官方示例：Active/Passive 高可用部署——主集群承载读写，MirrorMaker 2 把数据复制到备集群；故障时把应用切换到备集群（注意 offset 与消费组的复制）。
- Exactly-once 复制、安全（SASL/SSL）与自定义目标 Topic 命名（分隔符）见官方 Geo-Replication 页面。
- 注意：官方链接为 <https://kafka.apache.org/44/operations/geo-replication-cross-cluster-data-mirroring/>（旧的 `geo-replication` 路径已 404）。

### 6.11 自检清单

- [ ] 能写出 3 controller + 3 broker 的 KRaft 配置，并说出 `--initial-controllers` 的格式与用法。
- [ ] 能说出新增 broker 后为什么必须做分区重分配，以及 `--throttle`、`--verify` 的作用。
- [ ] 能说出忘记清除限速的后果，以及如何观察复制 lag。
- [ ] 能列出至少 6 个必须监控的 Kafka 指标，并知道它们的告警阈值思路。
- [ ] 能描述 4.4 滚动升级的顺序与 `kafka-features.sh upgrade --release-version 4.4` 的作用。
- [ ] 能说出 Tiered Storage 的启用配置与延迟上传参数。
- [ ] 能说出 MirrorMaker 2 的用途、基于什么构建、以及官方推荐的跨机房读写方向。

---

## 第 7 章 可靠性、事务与高级特性

### 7.1 核心要点

- 三种交付语义：**at-most-once（最多一次）**、**at-least-once（至少一次）**、**exactly-once（恰好一次）**；Kafka 默认提供 at-least-once，Exactly-Once 通过**幂等生产者 + 事务 + 消费端 `read_committed`** 在 Kafka 内部实现。
- 幂等解决的是“**生产者重试导致单分区重复写入**”；事务解决的是“**多条消息 + 消费位点跨分区的原子提交**”。
- Kafka 事务的 Exactly-Once 适用于 **Kafka → Kafka**（Streams 或 事务 producer + consumer）；写外部系统（数据库、HTTP）需要额外机制（两阶段提交、Outbox、幂等写入）。
- 4.x 新特性：**Share Groups（4.2 GA）** 用于队列式协作消费；**KIP-848** 服务端消费组协议（4.0 GA）；**Quotas** 做多租户限流；**KIP-890** 服务端事务防护（4.0，`transaction.version=2`）。

### 7.2 交付语义

| 语义 | 实现方式 | 可能的结果 | 适用场景 |
|---|---|---|---|
| at-most-once | 先提交位点再处理；或 `acks=0` 且不重试 | 可能**丢消息**，不重复 | 指标、日志等可丢数据 |
| at-least-once | 先处理再提交位点；`acks=all` + 重试 + 幂等生产者 | 不丢，但**可能重复** | 绝大多数业务（配合消费幂等） |
| exactly-once | 幂等生产者 + 事务 + `isolation.level=read_committed` | 不丢不重（Kafka 内部） | 计费、账务、状态聚合 |

- **消费端幂等**是 at-least-once 下的通用做法：数据库唯一索引、`INSERT ... ON DUPLICATE KEY`、去重表、状态机校验、Redis 去重。
- 不要在没有事务的情况下把“幂等生产者”当作“恰好一次”：它只能防止 producer 重试造成的重复，无法防止消费者处理成功但提交位点前崩溃导致的重复消费。

### 7.3 幂等生产者与事务原理

#### 幂等生产者

- 每个 producer 在 `InitProducerId` 后获得 `producerId` 与 `producerEpoch`；每个分区维护单调递增的 `sequence`。
- broker 为每个 `(producerId, partition)` 记录最近接受的序列号与最近 5 个批次的元数据（保存在 `.snapshot` 中加速恢复）；重复序列号直接丢弃并返回成功，乱序序列号返回 `OutOfOrderSequenceException`。
- 默认开启（`enable.idempotence=true`），单分区单会话内不重复、不乱序。

#### 事务

- 事务协调器（Transaction Coordinator）由 `__transaction_state`（默认 50 分区，`transaction.state.log.replication.factor=3`、`transaction.state.log.min.isr=2`）承载。
- 事务流程（简化）：

```text
1. producer.initTransactions()      → 向 Transaction Coordinator 注册 transactional.id，获取 producerId/epoch
2. producer.beginTransaction()       → 开启事务
3. producer.send(...)                → 写入多个分区（同时把分区加入事务）
4. （可选）producer.sendOffsetsToTransaction(offsets, groupMetadata)
                                     → 把消费位点也写入事务（消费者→生产者）
5. producer.commitTransaction()      → 协调器写 PREPARE_COMMIT，向所有涉及分区写 COMMIT control record
   或 producer.abortTransaction()     → 写 PREPARE_ABORT，向所有涉及分区写 ABORT control record
```

- 事务标记（control record）写入数据日志，`read_committed` 消费者通过它过滤掉已中止事务的记录；`read_uncommitted`（默认）消费者会看到已中止事务的消息。
- 事务隔离级别的可见性规则：
  - `read_uncommitted`：返回所有消息（包括未提交与已中止事务的消息）；
  - `read_committed`：只返回**已提交事务**的消息与**非事务**消息，且只读到 LSO（Last Stable Offset）之前的数据。
- **Fencing**：同一 `transactional.id` 的新实例初始化时 epoch 递增，旧实例的任何事务请求都会收到 `ProducerFencedException`，防止“僵尸 producer”提交重复事务。
- **超时**：`transaction.timeout.ms`（默认 60000ms）由事务协调器计时，超时未提交/中止的事务会被协调器主动中止；`transactional.id` 应稳定唯一（如 `app-instance-id`）。
- **4.0 KIP-890（`transaction.version=2`）**：服务端防护，每次事务都递增 producer epoch，防止客户端绕过 epoch 校验的重复提交与乱序。

#### 消费端读取事务消息

```java
props.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");
```

- 消费者只能读到已提交事务的记录，且只能读到 LSO 之前的数据（未完成事务会阻塞其后的读取，注意长事务对延迟的影响）。
- 使用 `sendOffsetsToTransaction` 时，消费者需要 `enable.auto.commit=false`，并在事务提交后不再手动提交这些位点。

### 7.4 Exactly-Once 实践

#### 场景一：Kafka → Kafka 的消费-处理-生产

```java
Properties consumerProps = new Properties();
consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, "eos-order-processor");
consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
consumerProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
consumerProps.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");
consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

Properties producerProps = new Properties();
producerProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
producerProps.put(ProducerConfig.TRANSACTIONAL_ID_CONFIG, "eos-order-processor-1");

KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps);
KafkaProducer<String, String> producer = new KafkaProducer<>(producerProps);
producer.initTransactions();
consumer.subscribe(List.of("orders"));

while (true) {
    ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
    if (records.isEmpty()) continue;
    producer.beginTransaction();
    try {
        for (ConsumerRecord<String, String> r : records) {
            // 处理并写出结果
            producer.send(new ProducerRecord<>("order-status", r.key(), transform(r.value())));
        }
        // 把消费位点加入事务：与输出消息原子提交
        producer.sendOffsetsToTransaction(currentOffsets(records), consumer.groupMetadata());
        producer.commitTransaction();
    } catch (ProducerFencedException | OutOfOrderSequenceException | AuthorizationException e) {
        producer.close();
        break; // 不可恢复
    } catch (KafkaException e) {
        producer.abortTransaction();
        // 中止后需要回退消费位点到上次提交位置，或重建 consumer 触发 rebalance 回到已提交位点
        // 官方建议：seek 到 committed offsets，或关闭重建 consumer/producer
    }
}
```

关键约束：

- 每个消费-生产对需要**独立的 `transactional.id`**，且同一个事务内**不能有两个消费者实例共享同一 transactional.id**（会被 fence）。
- 事务提交后，消费者位置需要重置到 `committed()` 返回的位置或由 `sendOffsetsToTransaction` 管理；abort 后需要 `seek` 回上次提交位点（`KafkaConsumer.committed` + `seek`）或重建 consumer 触发 rebalance。
- 官方 Design 文档总结事务三要素：**消费的分区必须独占（同一组内一个分区一个消费者）**、**producer 原子写输出与 offset**、**每个 consumer 实例一个 producer**。

#### 场景二：写外部系统（数据库/HTTP）

- Kafka 事务**不能**保证外部系统的原子性，常见方案：
  1. **幂等写入 + 至少一次**：外部系统用唯一键/版本号做幂等（推荐，最简单）；
  2. **Outbox 模式**：业务库同事务写业务表与 outbox 表，再由 CDC/轮询把 outbox 发到 Kafka；
  3. **两阶段提交 / XA**：复杂度高、性能差，不推荐；
  4. **把 offset 与结果写入同一本地事务**：如 Connect 写 HDFS 时把 offset 与输出一起存（官方文档示例），或者用数据库事务表同时记录 offset。

#### 场景三：Kafka Streams 的 Exactly-Once

```java
props.put(StreamsConfig.PROCESSING_GUARANTEE_CONFIG, StreamsConfig.EXACTLY_ONCE_V2);
```

- `processing.guarantee` 默认 `at_least_once`；`exactly_once_v2` 要求 broker ≥ 2.5，默认需要 ≥3 个 broker（开发环境可调小 `transaction.state.log.replication.factor` 与 `transaction.state.log.min.isr`）。
- Streams 内部用事务把状态存储更新、changelog 写入与 offset 提交绑定在一起。

### 7.5 异常分类与事务错误处理

Kafka 客户端异常体系（`org.apache.kafka.common.errors`）大致分几类：

| 类别 | 示例 | 处理 |
|---|---|---|
| 可重试（RetriableException） | `LeaderNotAvailableException`、`NotLeaderOrFollowerException`、`RequestTimedOutException`、`NetworkException` | 客户端内部自动重试；应用层看到时通常已超过 `delivery.timeout.ms` |
| 需刷新元数据后重试（RefreshRetriableException） | `UnknownTopicOrPartitionException`（非权限原因）、`NotLeaderOrFollowerException` | 刷新元数据重试 |
| 可中止（AbortableException） | `ProducerFencedException`、`OutOfOrderSequenceException`、`InvalidProducerEpochException` | 事务 producer 必须中止并重建 |
| 应用可恢复（ApplicationRecoverableException） | 序列化、业务校验类 | 记录并跳过/重试 |
| 配置错误（InvalidConfigurationException） | 缺少必填配置、非法值 | 启动期修复配置 |
| 权限错误 | `TopicAuthorizationException`、`GroupAuthorizationException`、`ClusterAuthorizationException` | 检查 ACL |

事务错误处理原则：

- `ProducerFencedException`、`OutOfOrderSequenceException`、`InvalidProducerEpochException`：**不可恢复**，关闭 producer，不要继续提交；
- 其他 `KafkaException`（如超时、`ConcurrentTransactionsException`）：调用 `abortTransaction()`（如果失败则关闭重建），然后重置消费者位置；
- 应用层必须保证：**abort 后的回退与业务幂等**，否则事务中止后可能重复处理。

### 7.6 Share Groups（KIP-932，4.2 GA）

#### 是什么

- 传统 Consumer Group 是“**分区独占**”：一个分区同一时刻只属于一个消费者；分区数限制了并行度，单个慢消息会阻塞整个分区。
- **Share Group** 是“**协作消费**”：一个分区的记录可以同时被多个消费者获取，消费者数量可以超过分区数，逐条确认（acknowledge），适合**任务队列式**场景（每条消息独立处理，不需要分区内严格顺序）。

#### 核心机制

- 消费者端使用 `KafkaShareConsumer`（`org.apache.kafka.clients.consumer.KafkaShareConsumer`），配置 `group.id` 与 Share Group 相关的确认模式（如隐式确认/显式确认）。
- 记录被消费者获取后进入 **acquisition lock（获取锁）**，默认 30 秒（组配置 `share.record.lock.duration.ms`）；锁内消费者可以：
  - **acknowledge**：确认处理完成，记录从共享分区移除；
  - **release**：释放回队列，供其他消费者重试；
  - **reject**：拒绝（不可处理），记录投递次数达到上限后可进入死信队列（4.4，KIP-1191）；
  - **renew**：续期锁；
  - 不做任何操作：锁超时后记录自动释放，重新投递（至少一次）。
- broker 会记录每条记录的**投递次数**，用于自动处理不可处理的记录；`group.share.partition.max.record.locks` 限制每个 topic-partition 对每个 share group 可同时被获取的记录数。
- Share Group 与 Consumer Group 并存，在 `kafka-groups.sh` 中 `TYPE` 为 `Share`，协议列为 `share`。

#### 管理命令（4.4）

```bash
# 列出所有组（包含 Consumer / Share 及其协议）
bin/kafka-groups.sh --bootstrap-server localhost:9092 --list

# Share Group 详情、成员、状态（注意 --members/--state 是 --describe 的附加选项）
bin/kafka-share-groups.sh --bootstrap-server localhost:9092 --describe --group my-share-group
bin/kafka-share-groups.sh --bootstrap-server localhost:9092 --describe --group my-share-group --members
bin/kafka-share-groups.sh --bootstrap-server localhost:9092 --describe --group my-share-group --state

# 重置 offset（先 --dry-run 预演再 --execute；也支持 --export 导出 CSV、--from-file 从 CSV 导入）、删除某 Topic 位点、删除组
bin/kafka-share-groups.sh --bootstrap-server localhost:9092 --reset-offsets --group my-share-group --topic orders --to-latest --execute
bin/kafka-share-groups.sh --bootstrap-server localhost:9092 --delete-offsets --group my-share-group --topic orders
bin/kafka-share-groups.sh --bootstrap-server localhost:9092 --delete --group my-share-group

# 开启 DLQ 需要 share.version >= 2（4.4）
bin/kafka-features.sh --bootstrap-server localhost:9092 describe | grep share.version
bin/kafka-features.sh --bootstrap-server localhost:9092 upgrade --feature share.version=2

# 为 Share Group 配置死信队列 Topic
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --entity-type groups --entity-name my-share-group \
  --add-config "errors.deadletterqueue.topic.name=dlq.orders"

# 集群级（默认 broker 配置）开启 DLQ Topic 自动创建（默认关闭）与默认前缀（默认 "dlq."）
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter --entity-type brokers --entity-default \
  --add-config "errors.deadletterqueue.auto.create.topics.enable=true,errors.deadletterqueue.topic.name.prefix=com.mycompany.dlq."

# 若使用自己手动创建的普通 Topic 作为 DLQ，需要在该 DLQ Topic 上开启以下动态配置（自动创建的 Topic 会自动附带）
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter --entity-type topics --entity-name dlq.orders \
  --add-config "errors.deadletterqueue.group.enable=true"

# 默认写入 DLQ 的只是源记录的元数据（topic/partition/offset）；如要连同 key/value 一起复制，在 Share Group 上开启：
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter --entity-type groups --entity-name my-share-group \
  --add-config "errors.deadletterqueue.copy.record.enable=true"
```
- 适用场景：订单履约任务、邮件/短信发送、图片转码、工单处理等“每条消息独立处理、允许乱序、需要高并行”的队列型负载；**需要分区内严格有序的场景仍应使用传统 Consumer Group**。

### 7.7 Quotas 与多租户

#### 两类配额

| 配额 | 配置 | 说明 |
|---|---|---|
| 网络带宽 | `producer_byte_rate`、`consumer_byte_rate` | 字节/秒，按每 broker 统计；0.9 起 |
| 请求速率 | `request_percentage` | 占请求处理线程的百分比；`n%` 表示一个线程的 `n%`，集群总量为 `(num.io.threads + num.network.threads) * 100%`；0.11 起 |

#### 配额实体与优先级

- 配额可以设置在三种实体上：`(user, client-id)` 组合、`user`、`client-id`；未设置的继承默认值（`default` 用户/客户端），默认无限。
- 优先级从高到低（8 级）：匹配的 `user+client-id` > 匹配的 `user + default client-id` > 匹配的 `user` > `default user + 匹配的 client-id` > `default user + default client-id` > `default user` > 匹配的 `client-id` > `default client-id`。
- 配额按 **per-broker** 定义，不是集群总量；客户端会被每个 broker 独立限流。
- 超限时 broker 返回 delay 并暂停该连接的读写（mute channel），客户端按 delay 退避；Kafka 用多个小窗口（如 30 个 1 秒窗口）测量速率。

#### 配置示例

```bash
# 为 user1 + clientA 设置生产/消费速率与请求占比
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --add-config 'producer_byte_rate=1024,consumer_byte_rate=2048,request_percentage=200' \
  --entity-type users --entity-name user1 \
  --entity-type clients --entity-name clientA

# 为整个 user 设置默认配额
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --add-config 'producer_byte_rate=1048576,consumer_byte_rate=2097152' \
  --entity-type users --entity-name user1

# 查看配额
bin/kafka-configs.sh --bootstrap-server localhost:9092 --describe \
  --entity-type users --entity-name user1
```

- 多租户建议：每个租户独立 `user` 或 `client-id` 前缀，设置配额；Topic 命名带租户前缀；ACL 按租户隔离；必要时用独立集群或 Share Group 做隔离。
- 其他多租户相关：`group.max.size`（消费组最大成员数）、`max.connections.per.ip`、`max.connections`、`replica.quota.window.num` 等；详见官方 `operations/multi-tenancy`。

### 7.8 顺序、延迟与去重实践

1. **顺序性**：同 key 进同分区；不要随意增加分区；消费端单分区内串行处理；需要全局有序时只能单分区（牺牲并行度）或引入序号+重排序。
2. **延迟**：生产者 `linger.ms`、消费者 `fetch.min.bytes`、`fetch.max.wait.ms`、端到端 `request-latency`、事务长事务阻塞 LSO、broker 限流与磁盘饱和都会影响；用端到端延迟指标（生产时间戳 vs 消费时间戳）监控。
3. **去重**：
   - 生产者侧：幂等 + 不重复发送（业务层唯一请求 ID）；
   - 消费侧：唯一键/去重表（带过期）、状态机校验、Redis `SETNX`；
   - 端到端：Kafka 事务（Kafka→Kafka）或 Outbox。
4. **消息顺序与重试的冲突**：消费失败重试时，如果直接 `seek` 回退重试，可能阻塞后续消息；通常选择“重试队列/延迟 Topic”或“DLQ + 告警”。
5. **消息大小**：大消息会拉低吞吐、增加延迟与内存压力；建议 ≤1MB，大文件走对象存储只传引用。

### 7.9 自检清单

- [ ] 能说出 at-most-once、at-least-once、exactly-once 的实现方式与适用场景。
- [ ] 能解释幂等生产者如何用 `producerId + epoch + sequence` 去重，以及它为什么不是 Exactly-Once。
- [ ] 能描述 Kafka 事务的完整流程，以及 `read_committed` 如何过滤中止事务的消息。
- [ ] 能写出 Kafka→Kafka 的 Exactly-Once 代码骨架，并说出 abort 后为什么需要回退位点。
- [ ] 能说出 Share Group 与 Consumer Group 的核心区别、acquisition lock 与 DLQ 的作用。
- [ ] 能说出两类 Quota 的含义、配额实体优先级与超限后的行为。
- [ ] 能给出至少 4 种消费端幂等去重的实现方式。

---

## 第 8 章 生态与安全

### 8.1 核心要点

- **Kafka Connect**：可伸缩、可靠地在 Kafka 与其他系统之间流式传输数据的工具；基于 Connector 框架，支持 standalone 与 distributed 两种模式，distributed 通过 **REST API** 管理。
- **Kafka Streams**：处理与分析 Kafka 数据的**客户端库**（不是独立集群），可嵌入任意 Java 应用，构建在 producer/consumer 之上，靠**分区**实现扩展与有序，靠**状态存储 + changelog**实现有状态处理。
- **Schema Registry**（Confluent 生态，非 Apache Kafka 发行版自带）负责 Schema 管理与兼容性检查，生产环境几乎必配。
- Kafka 的安全由 **Listener + 认证（SSL / SASL）+ 传输加密（SSL）+ 授权（ACL）** 组成；默认 PLAINTEXT 无认证无加密，生产必须开启。
- 4.4 的 ACL 支持 CIDR 主机段；4.2 起 Connect 推荐 `connector.client.config.override.policy=Allowlist`（5.0 默认）。

### 8.2 Kafka Connect

#### 8.2.1 架构与概念

| 概念 | 说明 |
|---|---|
| Connector | 连接器，描述数据从哪来到哪去（如 File source、JDBC sink）；分 Source（外部 → Kafka）与 Sink（Kafka → 外部） |
| Task | Connector 的实际执行单元；一个 Connector 可拆成多个 Task 并行运行（`tasks.max`） |
| Worker | 运行 Connector/Task 的进程（standalone 单进程，distributed 多进程组成集群） |
| Converter | 数据格式转换器：Kafka 字节 ↔ Connect 内部 `Schema`+`Struct`（如 `JsonConverter`、`AvroConverter`、`ProtobufConverter`） |
| Transform（SMT） | 单条记录级别的轻量转换（改名、加字段、过滤、脱敏等） |
| Predicate | SMT 的条件谓词（如 `TopicNameMatches`、`HasHeaderKey`、`RecordIsTombstone`） |
| 内部 Topic | `config.storage.topic`、`offset.storage.topic`、`status.storage.topic`，distributed 模式必需，均为 compact |

#### 8.2.2 Standalone 与 Distributed

```bash
# Standalone：所有 connector 在一个进程里，适合开发/单机
bin/connect-standalone.sh config/connect-standalone.properties \
  config/connector1.properties config/connector2.json

# Distributed：多 worker 组成集群，REST API 管理 connector，适合生产
bin/connect-distributed.sh config/connect-distributed.properties
```

Worker 关键配置（`connect-distributed.properties`）：

```properties
bootstrap.servers=localhost:9092
group.id=connect-cluster                 # 不得与普通消费组 ID 冲突
config.storage.topic=connect-configs     # 单分区、高复制、compact
offset.storage.topic=connect-offsets     # 多分区、高复制、compact
status.storage.topic=connect-status      # 多分区、高复制、compact
config.storage.replication.factor=3
offset.storage.replication.factor=3
status.storage.replication.factor=3
key.converter=org.apache.kafka.connect.json.JsonConverter
value.converter=org.apache.kafka.connect.json.JsonConverter
key.converter.schemas.enable=true
value.converter.schemas.enable=true
listeners=http://localhost:8083
rest.advertised.host.name=connect1.example.com
rest.advertised.port=8083
plugin.path=/usr/local/share/kafka/plugins
```

- Source/Sink 任务的 producer/consumer 参数使用 `producer.` / `consumer.` 前缀（如 `consumer.max.poll.records=200`）；只有 `bootstrap.servers` 无前缀继承。安全集群中可能需要在 worker 配置最多三处分别设置：管理访问、Kafka source、Kafka sink。
- `key.converter.schemas.enable` / `value.converter.schemas.enable` 控制 JSON 是否带 schema（官方 quickstart 的 file connector 输出形如 `{"schema":{"type":"string","optional":false},"payload":"foo"}`）。
- `plugin.path` 指定 connector 插件目录；3.x 起还有 `plugin.discovery`（`hybrid_warn` 默认 / `hybrid_fail` / `service_load` / `only_scan`）与迁移脚本 `bin/connect-plugin-path.sh`。

#### 8.2.3 REST API

默认地址 `http://localhost:8083`（可用 `listeners` / `admin.listeners` 配置多个，`rest.advertised.*` 配置对外地址）。

```bash
# 列出 connector 与插件
curl -s http://localhost:8083/connectors
curl -s http://localhost:8083/connector-plugins

# 创建一个 connector（initial_state 可选 STOPPED / PAUSED / RUNNING，默认 RUNNING）
curl -s -X POST http://localhost:8083/connectors -H "Content-Type: application/json" -d '{
  "name": "file-source",
  "config": {
    "connector.class": "org.apache.kafka.connect.file.FileStreamSourceConnector",
    "tasks.max": "1",
    "topic": "connect-test",
    "file": "test.txt"
  }
}'

# 查看/更新配置
curl -s http://localhost:8083/connectors/file-source
curl -s http://localhost:8083/connectors/file-source/config
curl -s -X PUT http://localhost:8083/connectors/file-source/config \
  -H "Content-Type: application/json" -d '{ ...完整配置... }'

# 暂停/恢复/重启/删除
curl -s -X PUT http://localhost:8083/connectors/file-source/pause
curl -s -X PUT http://localhost:8083/connectors/file-source/resume
curl -s -X DELETE http://localhost:8083/connectors/file-source

# 查看状态与 task
curl -s http://localhost:8083/connectors/file-source/status
curl -s http://localhost:8083/connectors/file-source/tasks
```

其他常用端点：`GET /connectors/{name}/tasks/{taskid}/status`、`PUT /connectors/{name}/tasks/{taskid}/restart`、`GET /connectors/{name}/offsets`、`PUT /connectors/{name}/stop`。

- REST API 默认**没有鉴权**，生产应放在内网/网关后或配置 SSL + 认证；4.2 起推荐 `connector.client.config.override.policy=Allowlist`，防止 connector 配置覆盖 worker 的客户端安全配置。

#### 8.2.4 单消息转换（SMT）

```properties
transforms=MakeMap, InsertSource
transforms.MakeMap.type=org.apache.kafka.connect.transforms.HoistField$Value
transforms.MakeMap.field=line
transforms.InsertSource.type=org.apache.kafka.connect.transforms.InsertField$Value
transforms.InsertSource.static.field=data_source
transforms.InsertSource.static.value=test-file-source
```

内置 SMT：`Cast`、`DropHeaders`、`ExtractField`、`Filter`、`Flatten`、`HeaderFrom`、`HoistField`、`InsertField`、`InsertHeader`、`MaskField`、`RegexRouter`、`ReplaceField`、`SetSchemaMetadata`、`TimestampConverter`、`TimestampRouter`、`ValueToKey`。

- 每个 transform 可加 `predicate` 与 `negate`：`transforms.Filter.predicate=IsBad`、`predicates=IsBad`、`predicates.IsBad.type=org.apache.kafka.connect.transforms.predicates.TopicNameMatches`、`predicates.IsBad.pattern=orders\..*`。
- SMT 只做单条记录的无状态转换；需要 join/聚合/窗口/多记录计算请用 Kafka Streams 或 ksqlDB。

#### 8.2.5 错误处理与死信队列

```properties
errors.tolerance=all                    # none（默认，遇错即失败）| all（跳过错误记录）
errors.log.enable=true                  # 记录错误日志
errors.log.include.messages=true        # 日志中包含记录内容
errors.deadletterqueue.topic.name=dlq-connect
errors.deadletterqueue.topic.replication.factor=3
errors.deadletterqueue.context.headers.enable=true
errors.retry.timeout=0                  # 重试超时（毫秒）；-1 无限重试
errors.retry.delay.max.ms=60000
```

- 默认 `errors.tolerance=none`：一条坏消息会让 task 失败并重启；生产通常设置 `all` + DLQ，并监控 DLQ。
- Sink connector 需要写 DLQ Topic 的权限。

#### 8.2.6 Exactly-Once 与 Connect

- **Sink**：0.11+ 支持 exactly-once，需要 worker 配置 `consumer.isolation.level=read_committed`（consumer 参数加前缀：`consumer.isolation.level=read_committed`）。
- **Source**：3.3+ distributed 模式支持 exactly-once，需要 `exactly.once.source.support=enabled`；老集群先设为 `preparing` 再滚动改为 `enabled`。
- Source connector 的 offset 写入与数据写入由事务保证原子性；Source 的 `offset.storage.topic` 需要相应权限。

#### 8.2.7 Connect 的 ACL

| 主体 | 所需权限（最小集） |
|---|---|
| Worker | `Group Read`（`group.id`）；对 config/offset/status 三个内部 Topic 有 `Read/Write/Create`；开启 EOS 时对 `TransactionalId connect-cluster-${groupId}` 有 `Write/Describe` |
| Source connector | 对目标 Topic `Write`；EOS 时对 offsets Topic `Describe`；对 `TransactionalId ${groupId}-${connector}-${taskId}` 有 `Write/Describe` |
| Sink connector | 对消费组 `connect-${connector}` 的 `Read`（可用 `consumer.group.id` / `consumer.override.group.id` 覆盖）；对 sink Topic `Read`；对 DLQ Topic `Write` |

### 8.3 Kafka Streams

#### 8.3.1 核心概念

- Kafka Streams 是**客户端库**：一个普通 Java 应用引入 `kafka-streams` 依赖，用 `StreamsBuilder` 定义拓扑，`new KafkaStreams(topology, props).start()` 即可运行；没有独立集群、不需要额外调度器。
- **分区即并行**：输入 Topic 的分区数决定最大并行度——5 个分区最多 5 个应用实例（task）并行处理，多余实例空闲待命，故障时接管。Kafka Streams 不是资源管理器，task 到分区的分配固定，实例失败时其 task 在其他实例上从同一分区继续消费。
- **时间语义**：区分 **event time**（事件发生时间，由记录时间戳决定）与 **processing time**（处理时的系统时间）；窗口与乱序处理基于 event time。
- **KStream vs KTable**：
  - `KStream`：记录流，每条记录是独立的 INSERT（追加日志），如信用卡交易、页面浏览、日志；
  - `KTable`：变更日志流（changelog），同 key 的新记录是 UPDATE，只保留最新值；
  - `GlobalKTable`：全量加载到每个实例的本地表，适合小维表 join（不需要 co-partition）。
- **状态存储**：RocksDB（默认，可超内存）或内存；每个状态变更写入本地 store 并同步到 changelog Topic，实例故障后从 changelog 恢复。
- **交互式查询**：应用可直接查询本地状态存储（`store()` / IQv2 `query()`），也可加 RPC 层对外暴露。

#### 8.3.2 依赖与 Hello World

```xml
<dependency>
    <groupId>org.apache.kafka</groupId>
    <artifactId>kafka-streams</artifactId>
    <version>4.4.0</version>
</dependency>
```

```java
Properties props = new Properties();
props.put(StreamsConfig.APPLICATION_ID_CONFIG, "wordcount-app");       // 决定消费组、状态目录、内部 Topic 前缀
props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
props.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass());
props.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.String().getClass());
// props.put(StreamsConfig.PROCESSING_GUARANTEE_CONFIG, StreamsConfig.EXACTLY_ONCE_V2);

StreamsBuilder builder = new StreamsBuilder();
KStream<String, String> lines = builder.stream("quickstart-events");
KTable<String, Long> counts = lines
        .flatMapValues(v -> Arrays.asList(v.toLowerCase().split("\\W+")))
        .groupBy((k, word) -> word)
        .count(Materialized.as("counts-store"));
counts.toStream().to("output-topic", Produced.with(Serdes.String(), Serdes.Long()));

KafkaStreams streams = new KafkaStreams(builder.build(), props);
streams.start();
Runtime.getRuntime().addShutdownHook(new Thread(streams::close));
```

- 有状态操作（`groupBy` + `count`）可能触发**重新分区**：会创建 `counts-store-repartition` 内部 Topic（Streams 自动创建，需要相应权限）；KTable 输出 Topic 建议使用 **log compaction**。
- 拓扑可以用 `topology.describe()` 打印，或用 `TopologyTestDriver` 做单元测试（`streams/developer-guide/testing`）。
- 官方教程（`streams/tutorial`）提供 Maven archetype：`mvn archetype:generate -DarchetypeGroupId=org.apache.kafka -DarchetypeArtifactId=streams-quickstart-java -DarchetypeVersion=4.4.0 ...`，包含 Pipe、Line Split、Wordcount 三个示例。

#### 8.3.3 DSL：无状态转换

| 操作 | 说明 |
|---|---|
| `filter` / `filterNot` | 按条件过滤 |
| `map` / `mapValues` | 转换 key/value |
| `flatMap` / `flatMapValues` | 一条记录展开为多条 |
| `selectKey` | 重新选择 key（会标记需要重新分区） |
| `peek` | 旁路观察（调试、打点） |
| `merge` | 合并多条流 |
| `branch` / `split` | 按条件拆分多条流 |
| `to` / `toTable` | 输出到 Topic 或转成 KTable |
| `repartition` | 显式重新分区 |

#### 8.3.4 DSL：有状态转换

- **聚合**：`groupByKey()` / `groupBy(KeyValueMapper)` 后接 `count()`、`reduce()`、`aggregate(initializer, aggregator[, materialized])`；结果类型是 `KTable` 或 `KStream`（`windowedBy` 之后）。
- **Join**：
  - `KStream-KStream`：必须指定 `JoinWindows`（如 `JoinWindows.ofTimeDifferenceWithNoGrace(Duration.ofMinutes(5))`），支持 inner/left/outer；
  - `KStream-KTable`：流与表按 key 做 lookup join（每个流记录关联表当前值）；
  - `KStream-GlobalKTable`：不需要 co-partition，适合小维表；
  - `KTable-KTable`：物化视图 join，结果随两侧更新；
  - **co-partition 要求**：两侧输入 Topic 分区数相同、分区策略一致（同 key 同分区），否则需先 `repartition`。
- **窗口（Windowing）**：
  - 滚动窗口 `TumblingWindows.ofSizeWithNoGrace(Duration.ofMinutes(1))`：不重叠、固定大小；
  - 跳跃窗口 `SlidingWindows` / `HoppingWindows`：可重叠（如每 30 秒统计 1 分钟）；
  - 会话窗口 `SessionWindows.ofInactivityGapWithNoGrace(Duration.ofMinutes(5))`：按活动间隔分组；
  - 窗口宽限期 `grace` 决定迟到记录（超过窗口末尾 + grace）被丢弃（`record-lateness` 指标）；4.x 的 `OfSizeAndGrace` / `ofSizeWithNoGrace` API 已取代旧 `JoinWindows.of`。
- **Processor API**：`KStream.process()` / `transform()`（4.x 中 `transform` 逐步迁移到 `process`）可访问 `ProcessorContext`、状态存储、调度 `Punctuator`（`context.schedule(...)`），实现 DSL 不支持的复杂逻辑；`KStream.processValues` 支持 FixedKey 等模式。

#### 8.3.5 状态存储与交互式查询

- 常用 Store：`Stores.keyValueStoreBuilder`、`windowStoreBuilder`、`sessionWindowStoreBuilder`、`timestampedKeyValueStoreBuilder`；持久化（RocksDB）或内存（`Stores.inMemoryKeyValueStore`）。
- 状态目录 `state.dir`（默认 `${java.io.tmpdir}/kafka-streams`，生产必须指向持久化磁盘路径，如 `/var/lib/kafka-streams`）。
- `num.standby.replicas`（默认 0）配置热备副本，故障切换更快但占资源；`replication.factor`（默认 -1，使用 broker 默认）控制 changelog 副本数。
- 交互式查询示例：

```java
ReadOnlyKeyValueStore<String, Long> store = streams.store(
        StoreQueryParameters.fromNameAndType("counts-store",
                QueryableStoreTypes.keyValueStore()));
Long count = store.get("hello");
```

- 本地查询只能查当前实例的状态；要查询全集群状态，需要加 RPC 层（如自定义 HTTP/gRPC）或使用 Interactive Query v2（`query()`）与实例发现机制。

#### 8.3.6 架构与并行模型

- Kafka Streams 构建在 Kafka producer/consumer 库之上，复用分区、复制与容错能力。
- **Stream partition** 对应一个 Topic 分区；**Task** 是并行逻辑单元，一个 task 处理一个 stream partition；每个 task 拥有独立的状态存储（分片）。
- 同一 `application.id` 的所有实例组成一个组，task 动态分配给实例；实例故障时其 task 在其他实例上重新启动并从**同一分区**的已提交位点继续消费（状态从本地 store 或 changelog 恢复）。
- 最大并行度 = 输入 Topic 分区数；超过的实例空闲待命（热备），故障时可快速接管。
- **Streams Rebalance Protocol（KIP-1071，4.2 GA）**：`group.protocol=streams` 让 Streams 应用注册为独立的 **streams group**，由 broker 持续计算分配，无需客户端 leader；相关配置有 broker 级与 Streams 级（`group.protocol=streams`）；`bin/kafka-streams-groups.sh` 可查看 streams group 状态（`--list`、`--describe`、`--members` 等）。

#### 8.3.7 关键配置与运维

| 配置 | 默认值 | 说明 |
|---|---|---|
| `application.id` | 必填 | 应用唯一 ID，决定消费组、状态目录、内部 Topic 前缀 |
| `processing.guarantee` | `at_least_once` | 可选 `exactly_once_v2` |
| `commit.interval.ms` | `30000` | 状态与位点提交间隔（EOS 下默认 100ms） |
| `state.dir` | `${java.io.tmpdir}` | 状态目录，生产必须独立持久化路径 |
| `replication.factor` | `-1` | 内部 Topic 副本数，-1 用 broker 默认 |
| `num.standby.replicas` | `0` | 热备副本数 |
| `num.stream.threads` | `1` | 每个实例的流处理线程数（线程数 ≤ task 数） |
| `cache.max.bytes.buffering` | `10485760`（10 MiB） | 记录缓存（减少下游写入，提交间隔内合并） |
| `statestore.cache.max.bytes` | `10485760` | 状态存储缓存大小 |
| `windowstore.changelog.additional.retention.ms` | `86400000` | 窗口存储 changelog 额外保留时间 |
| `topology.optimization` | `none` | 可选 `all`（启用单 store 优化等） |
| `default.production.exception.handler` | `org.apache.kafka.streams.errors.DefaultProductionExceptionHandler` | 生产异常处理 |

- 重置应用：`bin/kafka-streams-application-reset.sh --application-id wordcount-app --bootstrap-servers localhost:9092 [--input-topics quickstart-events] [--internal-topics ...]`，会清理内部 Topic 与消费组位点（谨慎使用）。
- 监控指标：`process-rate`、`process-latency-avg`、`commit-rate`、`task-count`、`record-lateness`、RocksDB 指标（见第 6.8 节）。

### 8.4 Schema Registry（生态补充）

- Apache Kafka 本身只传输字节，不校验 Schema；**Confluent Schema Registry** 是 Kafka 生态中最常用的 Schema 管理服务（不是 Apache Kafka 发行版组件）。
- 它存储 Avro/Protobuf/JSON Schema，每条消息带 schema ID（magic byte + 4 字节 ID + 数据），消费者按 ID 取 schema 反序列化。
- 兼容性模式：`BACKWARD`（默认，新 schema 能读旧数据）、`FORWARD`、`FULL`、`NONE`；升级前用兼容性检查避免下游崩溃。
- 替代方案：Protobuf 的 `.proto` 文件随代码仓库版本化、Apicurio Registry 等；不管理 Schema 的项目至少要做到“字段只增不删、新增字段可选”。

### 8.5 安全：Listener、认证、加密与授权

#### 8.5.1 Listener 配置

- 每个 server 必须至少定义一个 listener，格式 `{LISTENER_NAME}://{hostname}:{port}`，例如 `listeners=CLIENT://localhost:9092`；每个 listener 的安全协议通过 `listener.security.protocol.map` 单独映射。

```properties
listeners=INTERNAL://:9092,CLIENT://:9094,CONTROLLER://:9093
listener.security.protocol.map=INTERNAL:PLAINTEXT,CLIENT:SASL_SSL,CONTROLLER:PLAINTEXT
inter.broker.listener.name=INTERNAL
controller.listener.names=CONTROLLER
advertised.listeners=INTERNAL://broker1:9092,CLIENT://broker1:9094,CONTROLLER://broker1:9093
```

- 支持的协议：`PLAINTEXT`、`SSL`、`SASL_PLAINTEXT`、`SASL_SSL`。
- 4.x KRaft 模式下 `controller.listener.names` 与 `inter.broker.listener.name` 都必须显式配置，且 `listener.security.protocol.map` 中必须包含对应协议。

#### 8.5.2 SASL 认证

支持的机制：`PLAIN`、`GSSAPI`（Kerberos）、`SCRAM-SHA-256`、`SCRAM-SHA-512`、`OAUTHBEARER`。

Broker 配置（以 `SASL_SSL` listener 为例）：

```properties
sasl.enabled.mechanisms=SCRAM-SHA-256,PLAIN
sasl.mechanism.inter.broker.protocol=SCRAM-SHA-256
# 每个 listener + 机制 的 JAAS 配置
listener.name.client.scram-sha-256.sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required \
  username="admin" password="admin-secret";
listener.name.client.plain.sasl.jaas.config=org.apache.kafka.common.security.plain.PlainLoginModule required \
  user_admin="admin-secret" user_alice="alice-secret";
```

- `listener.name.{listenerName}.{saslMechanism}.sasl.jaas.config` 中 listener 名用小写、机制名小写（如 `sasl_ssl.scram-sha-256`）；每个配置只能指定一个 login module。
- 客户端：`security.protocol=SASL_SSL`、`sasl.mechanism=SCRAM-SHA-256`、`sasl.jaas.config=...`（或 JAAS 文件）。

创建 SCRAM 凭证：

```bash
# 添加用户（SCRAM-SHA-256）
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --add-config 'SCRAM-SHA-256=[iterations=8192,password=alice-secret]' \
  --entity-type users --entity-name alice

# 或使用一行格式
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --add-scram 'SCRAM-SHA-256=[name="admin",password="admin-secret"]'

# 删除凭证
bin/kafka-configs.sh --bootstrap-server localhost:9092 --alter \
  --delete-config 'SCRAM-SHA-256' --entity-type users --entity-name alice
```

- `PLAIN` 明文传输密码，必须配合 SSL；`SCRAM` 基于盐值与迭代次数，凭证存在 `__cluster_metadata` 中；`GSSAPI` 用于 Kerberos 企业环境；`OAUTHBEARER` 用于 OIDC/OAuth2（生产需配置 `listener.name.<listener>.oauthbearer.sasl.server.callback.handler.class`、`sasl.oauthbearer.jwks.endpoint.url`、`expected.audience`、`expected.issuer` 以及客户端 JWT retriever）。
- 多机制：`sasl.enabled.mechanisms=GSSAPI,PLAIN,SCRAM-SHA-256,SCRAM-SHA-512,OAUTHBEARER`。

#### 8.5.3 SSL 加密与 mTLS

- Kafka 默认不启用 SSL；启用后 broker 与客户端通信加密，可选双向认证（mTLS）。
- 4.x 推荐 **PKCS12** 格式（JKS 已弃用，PKCS12 是 Java 9+ 默认 keystore 类型）；命令中显式指定 `-storetype pkcs12`。

```bash
# 1. 生成 broker keystore（含自签或 CA 签发证书）
keytool -keystore server.keystore.p12 -alias localhost -validity 365 \
  -genkey -keyalg RSA -storetype pkcs12

# 2. 生成 CSR（证书签名请求），SAN 必须包含 FQDN 与 IP
keytool -keystore server.keystore.p12 -alias localhost -certreq -file cert-file
openssl x509 -req -CA ca-cert -CAkey ca-key -in cert-file -out cert-signed \
  -days 365 -CAcreateserial -passin pass:<ca-password> \
  -ext SAN=DNS:broker1.example.com,IP:192.168.1.10

# 3. 将 CA 证书与签名证书导入 keystore（先导入 CA，再导入签名证书）
keytool -keystore server.keystore.p12 -alias CARoot -import -file ca-cert -storetype pkcs12
keytool -keystore server.keystore.p12 -alias localhost -import -file cert-signed -storetype pkcs12

# 4. 客户端 truststore 导入 CA 证书
keytool -keystore client.truststore.p12 -alias CARoot -import -file ca-cert -storetype pkcs12
```

Broker 配置：

```properties
listeners=CLIENT://:9093,INTERNAL://:9092
listener.security.protocol.map=CLIENT:SSL,INTERNAL:PLAINTEXT
inter.broker.listener.name=INTERNAL
ssl.keystore.location=/var/private/ssl/server.keystore.p12
ssl.keystore.password=changeit
ssl.key.password=changeit
ssl.keystore.type=PKCS12
ssl.truststore.location=/var/private/ssl/server.truststore.p12
ssl.truststore.password=changeit
ssl.truststore.type=PKCS12
ssl.client.auth=required          # none（默认）| requested（不推荐）| required
ssl.enabled.protocols=TLSv1.3,TLSv1.2
```

- **hostname verification**：自 2.0.0 起客户端与 broker 间默认启用，证书的 SAN 必须包含客户端连接使用的主机名/IP；临时关闭可用 `ssl.endpoint.identification.algorithm=`（空串，不推荐），也可用 `kafka-configs.sh` 对特定 listener 动态设置。
- `ssl.client.auth`：`none` 不校验客户端证书；`requested` 会请求但不强制（不推荐，给人虚假安全感）；`required` 强制双向认证，此时 broker 也需要 truststore。
- 客户端：`security.protocol=SSL`、`ssl.truststore.location`、`ssl.truststore.password`；需要 mTLS 时再加 `ssl.keystore.*`。
- 命令行工具带安全配置：`--command-config client-ssl.properties`（4.2 起也可 `--command-property` 传单个属性）。

```properties
# client-ssl.properties
security.protocol=SSL
ssl.truststore.location=/path/client.truststore.p12
ssl.truststore.password=changeit
ssl.truststore.type=PKCS12
```

```bash
bin/kafka-console-producer.sh --bootstrap-server broker1:9093 --topic test --command-config client-ssl.properties
bin/kafka-console-consumer.sh --bootstrap-server broker1:9093 --topic test --from-beginning --command-config client-ssl.properties
```

- 2.7.0 起支持 **PEM 直接配置**：`ssl.keystore.key`、`ssl.keystore.certificate.chain`、`ssl.truststore.certificates`（多行用 `\` 续行；PEM 不需要 `ssl.keystore.password`/`ssl.truststore.password`，加密私钥用 `ssl.key.password`）；中间 CA 需拼接完整证书链再导入。
- 性能：SSL 有 CPU 开销（握手与加解密），取决于 JVM 与硬件；`ssl.secure.random.implementation` 在 Linux 上默认 `NativePRNG` 有全局锁，重负载场景可考虑 `SHA1PRNG` 等非阻塞实现（需实测）。
- 证书轮换：keystore 支持配置多个条目并热加载（`ssl.keystore.location` 更新后 broker 可重新加载），滚动更换。

#### 8.5.4 授权与 ACL

启用授权（所有节点：broker、controller、combined）：

```properties
authorizer.class.name=org.apache.kafka.metadata.authorizer.StandardAuthorizer
# 超级用户，分号分隔，PrincipalType 默认 User（大小写敏感）
super.users=User:admin;User:kafka
# 没有任何 ACL 匹配时是否放行（默认 false；仅开发/测试/分阶段上线用）
allow.everyone.if.no.acl.found=false
```

- ACL 格式：`Principal {P} is [Allowed|Denied] Operation {O} From Host {H} on any Resource {R} matching ResourcePattern {RP}`（KIP-11、KIP-290）。
- **默认拒绝**：没有任何 ACL 匹配时，只有 `super.users` 能访问；`allow.everyone.if.no.acl.found=true` 仅在“没有任何 ACL 匹配”时放行（注意不是“没有配置任何 ACL”）。
- 常用操作（Operation）：`Read`、`Write`、`Create`、`Delete`、`Alter`、`Describe`、`ClusterAction`、`DescribeConfigs`、`AlterConfigs`、`IdempotentWrite`、`CreateTokens`、`DescribeTokens`、`All`。
- 常用资源（Resource）：`Topic`、`Group`、`Cluster`、`TransactionalId`、`DelegationToken`、`User`。
- 常用 CLI（`bin/kafka-acls.sh`）：

```bash
# 给 Bob 和 Alice 授予对 Test-topic 的读写权限（限定来源 IP）
bin/kafka-acls.sh --bootstrap-server localhost:9092 --add \
  --allow-principal User:Bob --allow-principal User:Alice \
  --allow-host 198.51.100.0 --allow-host 198.51.100.1 \
  --operation Read --operation Write --topic Test-topic

# 通配放行但拒绝特定用户/主机
bin/kafka-acls.sh --bootstrap-server localhost:9092 --add \
  --allow-principal User:'*' --allow-host '*' \
  --deny-principal User:BadBob --deny-host 198.51.100.3 \
  --operation Read --topic Test-topic

# 使用 --producer / --consumer 快捷方式
bin/kafka-acls.sh --bootstrap-server localhost:9092 --add \
  --allow-principal User:Peter --allow-host 198.51.200.1 --producer --topic '*'

# 消费组权限：Read on Group + Read on Topic
bin/kafka-acls.sh --bootstrap-server localhost:9092 --add \
  --allow-principal User:order-app --operation Read --group order-worker

# 查看与删除
bin/kafka-acls.sh --bootstrap-server localhost:9092 --list
bin/kafka-acls.sh --bootstrap-server localhost:9092 --remove \
  --allow-principal User:Bob --operation Read --topic Test-topic
```

- `--allow-host` / `--deny-host` 只支持 IP 地址（不支持主机名）；**4.4 起支持 CIDR**（如 `--allow-host 198.51.100.0/24`）。
- `--producer` 会授予 `Write`、`Describe`、`Create`（如适用）等；`--consumer` 需要同时指定 `--topic` 与 `--group`（授予 Topic 的 `Read`/`Describe` 与 Group 的 `Read`）。
- 消费组、事务 ID 也需要授权：`Read` on Group、`Write` on TransactionalId；IdempotentWrite 用于幂等生产者。
- 错误码：`TOPIC_AUTHORIZATION_FAILED`（29）、`GROUP_AUTHORIZATION_FAILED`（30）、`CLUSTER_AUTHORIZATION_FAILED`（31）、`TRANSACTIONAL_ID_AUTHORIZATION_FAILED`（53）。
- 4.x 中 `StandardAuthorizer` 将 ACL 存储在 KRaft 元数据中，`kafka-acls.sh --bootstrap-controller` 可直连 controller 管理 ACL；也支持 ACL 的 host 使用 CIDR 段。
- KRaft Principal Forwarding：broker 把客户端认证后的 Principal 通过内部 listener 转发给 controller 做授权检查；自定义 SSL/SASL 用户名可通过 `principal.builder.class` 或自定义 `KafkaPrincipalBuilder` 实现。

#### 8.5.5 安全基线清单

- [ ] 关闭 PLAINTEXT 对外端口，客户端 listener 使用 `SASL_SSL` 或 `SSL`。
- [ ] 开启 `authorizer.class.name=StandardAuthorizer`，`allow.everyone.if.no.acl.found=false`，`super.users` 只保留运维账号。
- [ ] 每个应用按最小权限授予 Topic/Group/TransactionalId 的 ACL。
- [ ] 证书使用 CA 签发、配置 SAN、开启主机名校验，定期轮换。
- [ ] SCRAM 凭证使用强密码与足够迭代次数；`PLAIN` 仅与 SSL 搭配或不用。
- [ ] 内部 listener（`INTERNAL`、`CONTROLLER`）与外部 listener 隔离，限制网络访问。
- [ ] Connect REST API 不直接暴露公网；开启 `connector.client.config.override.policy=Allowlist`。
- [ ] 审计日志与权限变更流程（谁在什么时候加了什么 ACL）。

### 8.6 自检清单

- [ ] 能说出 Connect 中 Connector、Task、Worker、Converter、SMT 的作用，以及 standalone 与 distributed 的区别。
- [ ] 能写出创建 connector 的 REST 请求，并说出 `config.storage.topic`、`offset.storage.topic`、`status.storage.topic` 的要求。
- [ ] 能配置 Connect 的错误容忍与死信队列，并说出 Sink/Source 的 Exactly-Once 配置。
- [ ] 能解释 KStream 与 KTable 的区别、窗口类型、co-partition 要求与状态存储的容错方式。
- [ ] 能说出 Streams 最大并行度由什么决定，以及 KIP-1071 的 `group.protocol=streams` 带来了什么变化。
- [ ] 能配置一个 SASL_SSL listener，完成 SCRAM 用户创建与客户端连接。
- [ ] 能生成 PKCS12 keystore/truststore，并说出 `ssl.client.auth` 三个取值。
- [ ] 能使用 `kafka-acls.sh` 授予/拒绝权限，并解释 `allow.everyone.if.no.acl.found` 与 `super.users` 的行为。

---

## 第 9 章 实战练习与面试高频问答

### 9.1 场景演练一：订单事件流（Topic 设计 + 生产者 + 消费者）

需求：电商系统把订单状态变更（CREATED → PAID → SHIPPED → COMPLETED/CANCELLED）以事件形式发布，库存、物流、积分三个下游各自消费，要求**同一订单的事件严格有序**、可重放。

```bash
# 1. 建 Topic：6 分区、3 副本、min.insync.replicas=2、保留 7 天
bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic order-events \
  --partitions 6 --replication-factor 3 \
  --config min.insync.replicas=2 \
  --config retention.ms=604800000 \
  --config compression.type=producer

# 2. 查看 Topic 详情（确认 Leader/Replicas/Isr）
bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic order-events
```

生产者配置要点：

```properties
bootstrap.servers=localhost:9092
acks=all
enable.idempotence=true
linger.ms=5
batch.size=32768
compression.type=lz4
key.serializer=org.apache.kafka.common.serialization.StringSerializer
value.serializer=org.apache.kafka.common.serialization.StringSerializer
```

- **key 用 `orderId`**：同一订单的 CREATED/PAID/SHIPPED 必然落在同一分区并按顺序被消费；
- 下游三个消费组分别用不同 `group.id`（如 `inventory-svc`、`logistics-svc`、`points-svc`），互不影响；
- 消费端关闭自动提交，处理成功后 `commitSync()`，并用 `orderId + status` 或事件 ID 做幂等。

```java
ProducerRecord<String, String> record = new ProducerRecord<>(
        "order-events", orderId,
        "{\"orderId\":\"" + orderId + "\",\"status\":\"PAID\",\"ts\":" + System.currentTimeMillis() + "}");
producer.send(record, (metadata, e) -> {
    if (e != null) {
        log.error("订单事件发送失败 orderId={}", orderId, e);
    } else {
        log.info("orderId={} -> partition={} offset={}", orderId, metadata.partition(), metadata.offset());
    }
});
```

练习：

1. 为什么用 `orderId` 作 key 就能保证有序？如果把分区数从 6 扩到 12 会发生什么？
2. 写出 `inventory-svc` 的消费循环，要求“至少一次 + 幂等”。
3. 如何用 `kafka-consumer-groups.sh` 验证三个消费组的 LAG 都为 0？

### 9.2 场景演练二：日志采集（高吞吐 + 批量 + 压缩）

需求：采集 500 台服务器的应用日志，峰值 200 MB/s，允许秒级延迟，保留 3 天，成本敏感。

```bash
bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic app-logs \
  --partitions 24 --replication-factor 3 \
  --config min.insync.replicas=2 \
  --config retention.ms=259200000 \
  --config max.message.bytes=2097152
```

```properties
# 生产者：吞吐优先
linger.ms=50
batch.size=131072
compression.type=lz4
buffer.memory=134217728
acks=all
enable.idempotence=true
```

```properties
# 消费者：按批处理并落盘
fetch.min.bytes=1048576
fetch.max.wait.ms=500
max.partition.fetch.bytes=10485760
max.poll.records=2000
```

- 压缩放在生产者侧（lz4/zstd），broker 不解压直接存，节省磁盘与网络；
- 日志场景可接受重复，消费端写文件/ES 时按 `topic-partition-offset` 去重；
- 估算分区数：`200 MB/s / 单分区吞吐`；若单分区 10 MB/s，则至少 20 分区，取 24 留余量；消费者实例数 ≤ 24。

练习：写出 `kafka-producer-perf-test.sh` 的压测命令（提示：`--topic app-logs --num-records 1000000 --record-size 1024 --throughput -1 --producer-props bootstrap.servers=localhost:9092 acks=all compression.type=lz4`），并说明如何观察 `batch-size-avg` 与 `compression-rate-avg`。

### 9.3 场景演练三：CDC 与日志压缩（KTable 式状态同步）

需求：MySQL 用户表变更通过 CDC 写入 `user-changes` Topic，下游需要**每个用户的最新状态**用于实时查询，同时能恢复历史状态。

```bash
# 1. 压缩日志：每个 user_id 只保留最新记录
bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic user-changes \
  --partitions 6 --replication-factor 3 \
  --config cleanup.policy=compact \
  --config min.compaction.lag.ms=0 \
  --config max.compaction.lag.ms=604800000 \
  --config segment.ms=604800000
```

- 删除用户：发送 key=`userId`、value=`null` 的 tombstone，下游收到 null 表示删除；tombstone 在 `delete.retention.ms`（默认 24h）后被清理；
- 下游启动时从 offset 0 读 `user-changes`，可在内存/本地 RocksDB 重建全量用户表；
- 压缩只对**非活跃段**生效，所以段滚动参数（`segment.ms`、`segment.bytes`、`max.compaction.lag.ms`）决定了数据多久能被压缩。

练习：解释为什么 `cleanup.policy=compact` 的 Topic 里 offset 可能不连续；如果下游用 `offset` 作为“用户版本号”会有什么问题？

### 9.4 场景演练四：Exactly-Once 转账（Kafka 事务）

需求：`transfer-requests` 中每条请求代表一次转账，处理服务需要：扣减 A 账户余额（写 `account-debit`）、增加 B 账户余额（写 `account-credit`）、记录转账结果（写 `transfer-results`），三者必须原子生效，且消费位点与输出一起提交。

```java
// 生产者：事务 ID 每个实例唯一且稳定（例如 eos-transfer-1）
producerProps.put(ProducerConfig.TRANSACTIONAL_ID_CONFIG, "eos-transfer-1");
producerProps.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true); // 事务要求
producerProps.put(ProducerConfig.ACKS_CONFIG, "all");

// 消费者：只读已提交 + 手动提交
consumerProps.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");
consumerProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
```

```java
producer.initTransactions();
try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps)) {
    consumer.subscribe(List.of("transfer-requests"));
    while (running) {
        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
        if (records.isEmpty()) continue;
        producer.beginTransaction();
        try {
            for (ConsumerRecord<String, String> r : records) {
                Transfer t = parse(r.value());
                producer.send(new ProducerRecord<>("account-debit", t.fromAccount(), debitPayload(t)));
                producer.send(new ProducerRecord<>("account-credit", t.toAccount(), creditPayload(t)));
                producer.send(new ProducerRecord<>("transfer-results", t.transferId(), "SUCCESS"));
            }
            producer.sendOffsetsToTransaction(offsetsOf(records), consumer.groupMetadata());
            producer.commitTransaction();
        } catch (ProducerFencedException | OutOfOrderSequenceException | AuthorizationException e) {
            producer.close();
            break; // 不可恢复，交给监控告警与人工/其他实例接管
        } catch (KafkaException e) {
            producer.abortTransaction();
            // abort 后回退到上次已提交位点再继续
            records.partitions().forEach(tp -> {
                OffsetAndMetadata committed = consumer.committed(Set.of(tp)).get(tp);
                if (committed != null) consumer.seek(tp, committed.offset());
            });
        }
    }
}
```

- 下游若需要读取结果，必须设置 `isolation.level=read_committed`，否则会读到已中止事务的中间消息；
- 若转账涉及外部银行接口，Kafka 事务无法覆盖，需在外部系统做幂等（唯一转账单号）或 Outbox；
- 事务内批次不要太大，长事务会阻塞 `read_committed` 消费者的 LSO。

练习：为什么 `transactional.id` 必须每个实例唯一且稳定？如果两个实例用同一个 ID 会怎样？如果实例崩溃重启，用相同 ID 重建 producer 会发生什么？

### 9.5 场景演练五：消费积压排查与治理

现象：监控告警 `order-worker` 组 LAG 持续增长，从 1 万涨到 200 万，`records-lag-max` 很高，但 broker CPU 不高。

排查步骤：

```bash
# 1. 看消费组各分区 LAG 与消费者分配情况
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group order-worker

# 2. 看组成员与状态
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --members --verbose --group order-worker
bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --state --group order-worker

# 3. 看 Topic 分区与副本是否健康
bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic order-events
bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --under-replicated-partitions
```

常见原因与对策：

| 现象 | 可能原因 | 对策 |
|---|---|---|
| LAG 均匀增长，消费者 CPU 高 | 单条处理慢、同步调用外部系统 | 批量处理、异步化、优化慢 SQL；必要时扩容消费者（≤ 分区数） |
| LAG 集中在少数分区 | key 倾斜（热点 key） | 重新设计 key 或拆分热点 key |
| 消费者数量 > 分区数，部分实例空闲 | 并行度受分区数限制 | 增加分区数（注意 key 映射变化） |
| 频繁 Rebalance，消费时断时续 | `max.poll.interval.ms` 太小、处理超时、频繁发布 | 调大 `max.poll.interval.ms`、减小 `max.poll.records`、使用静态成员/CooperativeSticky/KIP-848 |
| 消费者反复重试同一消息 | 脏数据导致异常、没有 DLQ | 不可重试错误写 DLQ 并提交位点 |
| LAG 突然归零又增长 | 消费者被踢出/重启 | 查看日志中的 `CommitFailedException`、`Rebalance` 记录 |
| broker 端 `UnderReplicatedPartitions > 0` | broker 故障/磁盘满/网络抖动 | 先恢复副本，再处理消费 |

练习：假设 `order-worker` 有 6 个消费者、Topic 有 12 个分区，平均处理耗时 200ms/条，请估算单实例每秒能处理多少条、整组每秒多少条，并与生产速率比较判断是否需要扩容。

### 9.6 面试高频 20 问（速答版）

1. **Kafka 为什么快？** 顺序写磁盘 + 操作系统 page cache + 零拷贝（sendfile/transferTo）+ 批处理与压缩 + 分区并行。
2. **Kafka 如何保证消息不丢？** 生产者 `acks=all` + `enable.idempotence=true` + 合理重试；broker RF=3、`min.insync.replicas=2`、`unclean.leader.election.enable=false`、关闭非正常宕机丢数据的风险；消费者关闭自动提交、处理成功后提交位点。
3. **Kafka 如何保证消息不重复？** 生产者幂等（单分区单会话去重）+ 事务（跨分区、跨会话）；消费端幂等（唯一键/去重表/状态机）；Kafka→Kafka 可用 EOS。
4. **Kafka 如何保证顺序？** 同一 key 发往同一分区、分区内有序；单分区内按 offset 顺序消费；不要随意扩分区；消费端单分区串行处理。
5. **ISR 是什么？什么时候收缩/扩张？** In-Sync Replicas，与 leader 保持同步的副本集合；follower 超过 `replica.lag.time.max.ms` 未追上 leader 的 LEO 被移出，追上来重新加入；只有 ISR 成员可当选 leader（除非开启 unclean leader election）。
6. **acks=all 就一定不丢吗？** 不一定：若 ISR 只剩 leader 一个副本，`acks=all` 仍能写入；需要配合 `min.insync.replicas ≥ 2` 与 RF=3，才能在 ISR 不足时拒绝写入。
7. **HW 和 LEO 是什么？** LEO 是副本日志末尾的下一个 offset；HW 是 ISR 中所有副本都已复制的最大 offset，消费者只能读到 HW 之前；对 `read_committed` 消费者还有 LSO（未完成事务前的最大 offset）。
8. **Controller 的作用？KRaft 和 ZooKeeper 的区别？** Controller 管理元数据（broker 注册、分区分配、leader/ISR 变更、Topic 配置、ACL）；KRaft 用 Raft 共识的 controller quorum 维护 `__cluster_metadata` 日志，4.0 起彻底移除 ZooKeeper，元数据变更更快、controller 故障切换更简单。
9. **Consumer Group 的 Rebalance 何时发生？如何减少影响？** 成员加入/离开、心跳超时、`max.poll.interval.ms` 超时、分区或订阅变化；用静态成员（`group.instance.id`）、`CooperativeStickyAssignor`、KIP-848（`group.protocol=consumer`）、合理设置 `session.timeout.ms`/`heartbeat.interval.ms`/`max.poll.interval.ms`。
10. **自动提交和手动提交的区别？** 自动提交按间隔提交当前 position，可能在处理完成前提交导致丢消息或重复；手动提交在处理成功后调用 `commitSync`/`commitAsync`，语义可控，推荐“至少一次”。
11. **`auto.offset.reset` 什么时候生效？** 仅当分区没有已提交位点或位点越界时生效（`earliest`/`latest`/`by_duration:<duration>`/`none`），不会覆盖已有位点；分区扩容时 `latest` 可能漏消息，官方建议 `by_duration`。
12. **幂等生产者和事务的区别？** 幂等只保证单 producer 会话、单分区内不重复不乱序（`producerId + epoch + sequence`）；事务通过 `transactional.id`、`__transaction_state` 与 control record 实现跨分区多消息 + 消费位点的原子提交，并支持 fencing 旧实例。
13. **Exactly-Once 如何实现？** 幂等生产者 + 事务（`initTransactions`/`beginTransaction`/`sendOffsetsToTransaction`/`commitTransaction`）+ 消费者 `isolation.level=read_committed`；仅限 Kafka→Kafka，写外部系统需要幂等或两阶段提交/Outbox。
14. **日志压缩（compact）的原理和用途？** 按 key 保留最新记录，value=null 为 tombstone；只压缩非活跃段；用途是状态快照、changelog、CDC、`__consumer_offsets`。
15. **Kafka 的日志文件结构？** 分区目录下多个 segment，每个段有 `.log`、`.index`（稀疏 offset 索引）、`.timeindex`（时间索引）、`leader-epoch-checkpoint` 等；文件名是该段第一条消息的 offset。
16. **如何扩缩容？新增 broker 会自动均衡吗？** 不会自动迁移；用 `kafka-reassign-partitions.sh --generate` 生成计划、`--execute --throttle` 执行、`--verify` 验证并清除限速；下线 broker 先用 `cordoned.log.dirs="*"` 隔离、迁走分区、停进程后 `kafka-cluster.sh unregister`；分区只能增不能减。
17. **Kafka 的保留策略有哪些？** `delete`（按 `retention.ms`/`retention.bytes` 删除旧段）、`compact`（按 key 保留最新值）、`compact,delete` 组合；4.2 起空值表示无限保留。
18. **如何监控和排查消费积压？** `kafka-consumer-groups.sh --describe` 看 LAG；JMX 看 `records-lag-max`、`records-consumed-rate`、`fetch-latency-avg`；检查 Rebalance、处理耗时、key 倾斜、消费者数量是否 ≤ 分区数、是否频繁重试脏数据。
19. **Share Groups 与 Consumer Groups 的区别？** Consumer Group 分区独占、分区内有序；Share Group 分区可被多个消费者协作消费、逐条 ack、消费者数可超过分区数、有 acquisition lock（默认 30s）与投递次数/DLQ（4.4），适合任务队列式负载，不保证分区内顺序。
20. **Tiered Storage 是什么？** 把冷日志段卸载到远程对象存储（KIP-405），本地只留热数据，降低存储成本、支持更长保留；broker 开启 `remote.log.storage.system.enable=true`，Topic 设置 `remote.storage.enable=true` 与 `local.retention.ms`；4.4 新增 `remote.copy.lag.ms/bytes` 延迟上传。

### 9.7 进一步学习建议

- **动手**：用 Docker Compose 或 3 台虚机搭一个 3 broker + 3 controller 集群，练习建 Topic、压测、扩分区、重分配、滚动重启、JMX 监控。
- **源码/官方文档**：`design/design` 与 `implementation/*` 是理解 Kafka 设计取舍的最佳材料；`operations/monitoring` 是按组件查阅指标的手册。
- **生态**：用 Kafka Connect 的 JDBC/File connector 做一次端到端数据同步；用 Kafka Streams 写一个有状态窗口聚合并开启 `exactly_once_v2`。
- **安全**：在测试集群上完成一次 SASL_SSL + SCRAM + ACL 的端到端配置。
- **关注 KIP**：Share Groups（KIP-932）、KIP-848 消费者协议、KIP-1071 Streams 协议、KIP-966 ELR、Tiered Storage 演进。

---

## 第 10 章 官方文档索引

以下链接均为 Apache Kafka 4.4 官方文档（<https://kafka.apache.org/44/>），已验证可访问：

| 主题 | 官方页面 |
|---|---|
| 文档首页（Documentation） | <https://kafka.apache.org/documentation/> |
| 4.4 文档入口 | <https://kafka.apache.org/44/> |
| Introduction | <https://kafka.apache.org/44/getting-started/introduction/> |
| Quickstart | <https://kafka.apache.org/44/getting-started/quickstart/> |
| Docker | <https://kafka.apache.org/44/getting-started/docker/> |
| Upgrade（升级与版本变更） | <https://kafka.apache.org/44/getting-started/upgrade/> |
| Compatibility（兼容性） | <https://kafka.apache.org/44/getting-started/compatibility/> |
| Uses（典型用例） | <https://kafka.apache.org/44/getting-started/uses/> |
| Ecosystem（生态） | <https://kafka.apache.org/44/getting-started/ecosystem/> |
| Java Version（Java 版本要求） | <https://kafka.apache.org/44/operations/java-version/> |
| Design（设计总览：消息系统、存储、压缩、复制、交付语义、配额） | <https://kafka.apache.org/44/design/design/> |
| Protocol（协议设计） | <https://kafka.apache.org/44/design/protocol/> |
| Implementation：Messages | <https://kafka.apache.org/44/implementation/messages/> |
| Implementation：Message Format（RecordBatch） | <https://kafka.apache.org/44/implementation/message-format/> |
| Implementation：Log（日志、段、索引、清理） | <https://kafka.apache.org/44/implementation/log/> |
| Implementation：Network Layer | <https://kafka.apache.org/44/implementation/network-layer/> |
| Basic Kafka Operations | <https://kafka.apache.org/44/operations/basic-kafka-operations/> |
| Monitoring（JMX 指标大全） | <https://kafka.apache.org/44/operations/monitoring/> |
| KRaft（controller quorum、动态 quorum、格式化） | <https://kafka.apache.org/44/operations/kraft/> |
| Tiered Storage | <https://kafka.apache.org/44/operations/tiered-storage/> |
| Eligible Leader Replicas（ELR） | <https://kafka.apache.org/44/operations/eligible-leader-replicas/> |
| Consumer Rebalance Protocol（KIP-848） | <https://kafka.apache.org/44/operations/consumer-rebalance-protocol/> |
| Transaction Protocol | <https://kafka.apache.org/44/operations/transaction-protocol/> |
| Geo-Replication（MirrorMaker 2） | <https://kafka.apache.org/44/operations/geo-replication-cross-cluster-data-mirroring/> |
| Multi-Tenancy | <https://kafka.apache.org/44/operations/multi-tenancy/> |
| Hardware and OS | <https://kafka.apache.org/44/operations/hardware-and-os/> |
| Datacenters | <https://kafka.apache.org/44/operations/datacenters/> |
| Broker Configs | <https://kafka.apache.org/44/configuration/broker-configs/> |
| Topic Configs | <https://kafka.apache.org/44/configuration/topic-configs/> |
| Producer Configs | <https://kafka.apache.org/44/configuration/producer-configs/> |
| Consumer Configs | <https://kafka.apache.org/44/configuration/consumer-configs/> |
| Kafka Streams Configs | <https://kafka.apache.org/44/configuration/kafka-streams-configs/> |
| Kafka Connect Configs | <https://kafka.apache.org/44/configuration/kafka-connect-configs/> |
| Group Configs | <https://kafka.apache.org/44/configuration/group-configs/> |
| MirrorMaker Configs | <https://kafka.apache.org/44/configuration/mirrormaker-configs/> |
| Tiered Storage Configs | <https://kafka.apache.org/44/configuration/tiered-storage-configs/> |
| Security Overview | <https://kafka.apache.org/44/security/security-overview/> |
| Listener Configuration | <https://kafka.apache.org/44/security/listener-configuration/> |
| Authentication using SASL | <https://kafka.apache.org/44/security/authentication-using-sasl/> |
| Encryption and Authentication using SSL | <https://kafka.apache.org/44/security/encryption-and-authentication-using-ssl/> |
| Authorization and ACLs | <https://kafka.apache.org/44/security/authorization-and-acls/> |
| Kafka Connect Overview | <https://kafka.apache.org/44/kafka-connect/overview/> |
| Kafka Connect User Guide | <https://kafka.apache.org/44/kafka-connect/user-guide/> |
| Kafka Connect Administration | <https://kafka.apache.org/44/kafka-connect/administration/> |
| Connector Development Guide | <https://kafka.apache.org/44/kafka-connect/connector-development-guide/> |
| Kafka Streams Introduction | <https://kafka.apache.org/44/streams/introduction/> |
| Kafka Streams Core Concepts | <https://kafka.apache.org/44/streams/core-concepts/> |
| Kafka Streams Architecture | <https://kafka.apache.org/44/streams/architecture/> |
| Kafka Streams Tutorial | <https://kafka.apache.org/44/streams/tutorial/> |
| Kafka Streams Quickstart | <https://kafka.apache.org/44/streams/quickstart/> |
| Streams DSL API | <https://kafka.apache.org/44/streams/developer-guide/dsl-api/> |
| Streams Processor API | <https://kafka.apache.org/44/streams/developer-guide/processor-api/> |
| Streams Interactive Queries | <https://kafka.apache.org/44/streams/developer-guide/interactive-queries/> |
| Streams Testing | <https://kafka.apache.org/44/streams/developer-guide/testing/> |
| Streams Rebalance Protocol（KIP-1071） | <https://kafka.apache.org/44/streams/developer-guide/streams-rebalance-protocol/> |
| Streams Running Applications | <https://kafka.apache.org/44/streams/developer-guide/running-app/> |
| Streams Managing Topics | <https://kafka.apache.org/44/streams/developer-guide/manage-topics/> |
| Streams Application Reset Tool | <https://kafka.apache.org/44/streams/developer-guide/app-reset-tool/> |
| Streams Data Types & Serialization | <https://kafka.apache.org/44/streams/developer-guide/datatypes/> |
| Streams Memory Management | <https://kafka.apache.org/44/streams/developer-guide/memory-mgmt/> |

> 文档编写说明：本文档依据 Apache Kafka 官方文档（kafka.apache.org，4.4 版本主线，重点参考 Getting Started / Design / Implementation / Operations / Configuration / Security / Kafka Connect / Kafka Streams）与 Context7（`/apache/kafka`）整理编写，配置默认值取自官方 4.4 生成的配置表，示例命令、配置与 Java 代码均按官方 4.4 文档与源码语法书写；由于编写环境未安装 Kafka 服务与 Docker，**文中示例未在本机实测**，不同小版本（尤其是 4.2 之后新增的 Share Groups、Streams Rebalance Protocol 等特性）的行为差异请以对应版本官方页面的版本标注为准。与 Redis 学习指南（`redis-lab/docs/redis-learning-guide.md`）、MySQL 学习指南（`mysql-lab/docs/mysql-learning-guide.md`）配套使用。
