# spring-lab

> Spring 全家桶：Core/Boot/MVC/事务/MyBatis
> 优先级：必学　|　规划依据：ROADMAP.md（整体规划）
> 基准：Spring Boot 4.1.0 / Spring Framework 7.0.x（本机 JDK 25.0.2 + Maven 3.9.9）

## 状态

- [x] 学习指南 [docs/spring-learning-guide.md](docs/spring-learning-guide.md)（已编写并校验）
- [x] 实验代码与实测数据（6 个实验，见下表）
- [x] 提交到 GitHub

## 实验清单

| 实验 | 入口（`com.example.springlab.lab`） | 主题 | 实测输出 |
|---|---|---|---|
| IoC | `IocLab` | @Bean/@Component、作用域、@Primary/@Qualifier、@Value+SpEL、生命周期、循环依赖、@Lazy | `logs/ioc.out` |
| AOP | `AopLab` | JDK proxy vs CGLIB、@Before/@Around/@AfterReturning/@AfterThrowing、execution/@annotation 切点、self-invocation 失效 | `logs/aop.out` |
| 事务 | `TxLab` | @Transactional 默认/传播/回滚规则、REQUIRES_NEW、NESTED、UnexpectedRollbackException、@TransactionalEventListener | `logs/tx.out` |
| MyBatis | `MybatisLab` | @Mapper/#{} vs ${}/动态 SQL/resultMap/useGeneratedKeys/一级+二级缓存 | `logs/mybatis.out` |
| Boot | `BootLab` | @SpringBootApplication 组合、@ConditionalOn*、@ConfigurationProperties、配置优先级、@Order | `logs/boot.out`、`boot-env.out`、`boot-envonly.out` |
| MVC | `MvcLab` | @RestController、@PathVariable/@RequestParam/@RequestBody、@Valid、@RestControllerAdvice、HandlerInterceptor | `logs/mvc.out` |

## 目录说明

- `docs/`：学习指南（spring-learning-guide.md）
- `src/main/java/com/example/springlab/`：实验入口与源码
- `src/main/resources/`：`application.yml`、`schema.sql`、`data.sql`、`mapper/AccountMapper.xml`
- `scripts/`：`run-lab.ps1`（编译 + 运行）
- `logs/`：运行时日志（已 .gitignore）

## 运行方式

```powershell
cd spring-lab
.\scripts\run-lab.ps1 -Lab Tx        # 运行事务实验
.\scripts\run-lab.ps1 -All           # 编译并逐个运行全部实验
```

- 需要先设置 `JAVA_HOME`（脚本内已自动设 `D:\soft\.jdks\openjdk-25.0.2`）。
- 首次运行会生成 `cp.txt`（Maven 依赖 classpath，已 .gitignore，机器相关）。
