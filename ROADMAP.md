# Java 后端学习路线图（ROADMAP）

> 本文件是 `C:\Users\wzj00\.opencode\plan\java-backend-learning-roadmap.md` 的精简版，随项目提交。
> 整体规划目标：在已有 `jvm-lab`/`mysql-lab`/`redis-lab`/`kafka-lab`/`rabbitmq-lab` 基础上，补齐 **Java 后端 + AI 应用工程** 全部知识面。
> 每完成一个 lab，把下方对应 `[ ]` 改为 `[x]` 并在 `README.md` 补链接。

## 1. Lab 全景（14 个，含 5 个已有）

| # | Lab | 优先级 | 层级 | 核心目标 | 状态 |
|---|---|---|---|---|---|
| 1 | `jvm-lab` | 🟢 | 底座 | JVM 运行时数据区/类加载/字节码/GC/诊断/JMM | ✅ 已有 |
| 2 | `mysql-lab` | 🟢 | 底座 | MySQL 基础 | ✅ 已有 |
| 3 | `redis-lab` | 🟢 | 底座 | Redis 基础 | ✅ 已有 |
| 4 | `kafka-lab` | 🟢 | 底座 | Kafka 基础 | ✅ 已有 |
| 5 | `rabbitmq-lab` | 🟢 | 底座 | RabbitMQ 基础 | ✅ 已有 |
| 6 | `java-core-lab` | 🟢 | 底座 | JUC 并发、IO/NIO、集合/反射/代理、JDK 新特性 | ✅ 已有 |
| 7 | `spring-lab` | 🟢 | 框架 | Spring Core/Boot/MVC/事务/MyBatis | ✅ 已有 |
| 8 | `db-lab` | 🟢 | 底座 | 索引/EXPLAIN/MVCC/锁/分库分表/Seata | [ ] |
| 9 | `redis-advance-lab` | 🟡 | 底座 | 缓存三大问题/分布式锁/一致性/集群 | [ ] |
| 10 | `mq-advance-lab` | 🟡 | 底座 | Kafka 幂等/顺序/积压、RabbitMQ 可靠性、事务消息 | [ ] |
| 11 | `auth-lab` | 🟢 | 框架 | JWT/Spring Security/OAuth2/Sa-Token | [ ] |
| 12 | `microservice-lab` | 🟡 | 架构 | Nacos/Gateway/Feign/Sentinel/Seata/SkyWalking | [ ] |
| 13 | `ai-lab` | 🟢 | AI | Spring AI/LangChain4j、RAG、MCP、Function Calling、Agent | [ ] |
| 14 | `devops-lab` | 🟢 | 工程化 | Linux/Docker/Compose/CI-CD/Prometheus+Grafana | [ ] |
| 15 | `elasticsearch-lab` | 🟠 | 底座 | 倒排索引/DSL/分片/聚合/Canal 同步 | [ ] |
| 16 | `netty-lab` | 🟠 | 底座 | NIO/Netty/ByteBuf/Pipeline | [ ] |
| 17 | `scheduled-lab` | 🟠 | 框架 | @Scheduled/Quartz/XXL-Job | [ ] |
| 18 | `vector-db-lab` | 🟠 | AI | Milvus/Qdrant/PGVector/Redis Stack | [ ] |
| 19 | `project-lab` | 🟢 | 综合 | 串联全部 lab 的企业级 Demo | [ ] |

## 2. 时间表（24 周，每周 10–15 小时）

| 周 | 内容 |
|---|---|
| 1–4 | `java-core-lab` |
| 5–9 | `spring-lab` |
| 10–12 | `db-lab` |
| 13 | `redis-advance-lab` |
| 14 | `mq-advance-lab` |
| 15–16 | `auth-lab` |
| 17–19 | `microservice-lab` |
| 20–22 | `ai-lab` |
| 23 | `devops-lab` |
| 24 | `project-lab` 综合串联 |

**裁剪**：时间紧先砍 `microservice-lab`、`mq-advance-lab`；必保 `java-core-lab`、`spring-lab`、`db-lab`、`ai-lab`。

## 3. AI 方向分层（`ai-lab`）

| 层 | 主题 | 状态 |
|---|---|---|
| L1 | 大模型 API 调用（SSE 流式、Function Calling、JSON mode） | 🟢 必学 |
| L2 | Spring AI / LangChain4j | 🟢 必学 |
| L3 | RAG 工程（切片/Embedding/向量库/混合检索/Rerank/评估） | 🟢 必学 |
| L4 | Agent 与 MCP（ReAct、多步工具调用、MCP 协议、A2A） | 🟢 必学 |
| L5 | 模型侧原理（vLLM/DJL/LoRA/KV Cache，只学概念） | 🟡 懂原理 |
| L6 | 可观测与治理（trace、token/cost、Guardrails、语义缓存） | 🟡 进阶 |

## 4. 目录规范

- 每个 lab：`docs/<name>-learning-guide.md`（必选）+ `src/`/`scripts/`/`logs/`/`docker-compose.yml`（按需）
- 指南统一结构：**结论要点 → 命令/代码 → 实测输出 → 自检清单 → 官方文档索引**
- `logs/`、`*.hprof`、`*.jfr`、`target/`、`out/`、`.idea/`、模型权重/向量产物 均由 `.gitignore` 排除，不入库
