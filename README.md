# java-learn

Java 后端 + AI 应用工程学习仓库。

## 学习路线

完整规划见 [`ROADMAP.md`](ROADMAP.md)（精简版）与规划文档（本地 `C:\Users\wzj00\.opencode\plan\java-backend-learning-roadmap.md`，不入库）。

## Lab 索引

| Lab | 主题 | 指南 | 状态 |
|---|---|---|---|
| `jvm-lab` | JVM 运行时数据区/类加载/字节码/GC/诊断/JMM | [jvm-learning-guide.md](jvm-lab/docs/jvm-learning-guide.md) | ✅ |
| `mysql-lab` | MySQL 基础 | [mysql-learning-guide.md](mysql-lab/docs/mysql-learning-guide.md) | ✅ |
| `redis-lab` | Redis 基础 | [redis-learning-guide.md](redis-lab/docs/redis-learning-guide.md) | ✅ |
| `kafka-lab` | Kafka 基础 | [kafka-learning-guide.md](kafka-lab/docs/kafka-learning-guide.md) | ✅ |
| `rabbitmq-lab` | RabbitMQ 基础 | — | ✅ |
| `java-core-lab` | JUC 并发/IO/NIO/集合/反射/代理 | [java-core-learning-guide.md](java-core-lab/docs/java-core-learning-guide.md) | ✅ |
| `spring-lab` | Spring Core/Boot/MVC/事务/MyBatis | [spring-learning-guide.md](spring-lab/docs/spring-learning-guide.md) | ✅ |
| `db-lab` | 索引/EXPLAIN/MVCC/锁/分库分表/Seata | — | [ ] |
| `redis-advance-lab` | 缓存三大问题/分布式锁/一致性 | — | [ ] |
| `mq-advance-lab` | Kafka 幂等/顺序/积压、MQ 可靠性 | — | [ ] |
| `auth-lab` | JWT/Spring Security/OAuth2 | — | [ ] |
| `microservice-lab` | Nacos/Gateway/Feign/Sentinel/Seata | — | [ ] |
| `ai-lab` | Spring AI/LangChain4j、RAG、MCP、Agent | — | [ ] |
| `devops-lab` | Linux/Docker/CI-CD/Prometheus | — | [ ] |
| `elasticsearch-lab` | 倒排索引/DSL/聚合/Canal | — | [ ] |
| `netty-lab` | NIO/Netty/ByteBuf | — | [ ] |
| `scheduled-lab` | @Scheduled/Quartz/XXL-Job | — | [ ] |
| `vector-db-lab` | Milvus/Qdrant/PGVector | — | [ ] |
| `project-lab` | 综合企业级 Demo | — | [ ] |

## 约定

- 每个 lab 的指南：**结论要点 → 命令/代码 → 实测输出 → 自检清单 → 官方文档索引**。
- `logs/`、`*.hprof`、`*.jfr`、`target/`、`out/`、`.idea/`、模型权重与向量产物 不入库（见 `.gitignore`）。
- 实验数据以本机实测为准（Windows 11 + JDK 25），未实测内容在指南中逐处注明。
