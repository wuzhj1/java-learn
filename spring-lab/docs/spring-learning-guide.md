# Spring 全家桶由浅入深学习指南（基于 Spring Framework 7 / Spring Boot 4.1 官方文档）

> 参考来源：Spring Framework 官方参考文档 7.x（<https://docs.spring.io/spring-framework/reference/>，含 Core Beans/IoC、AOP、Transaction、Web MVC 章节）、Spring Boot 官方参考文档 4.2（<https://docs.spring.io/spring-boot/reference/>，含 Using、Core Features、Web、Data、Testing、Actuator 章节）、MyBatis 3.5.19 官方参考文档（<https://mybatis.org/mybatis-3/>）、MyBatis-Spring 官方文档（<https://mybatis.org/spring/>）、Jakarta Bean Validation 3.0 规范（<https://jakarta.ee/specifications/bean-validation/>）；写作时通过 Context7（`/spring-projects/spring-framework`、`/spring-projects/spring-boot`）核对了 Bean 生命周期、依赖解析、循环依赖、`@Transactional` 默认与传播、AOP 概念与切点指示符、Spring MVC 处理流程、Spring Boot 自动配置与配置优先级等关键章节。
> 定位：从“能用 Maven 建一个 Spring Boot 项目、会写 `@RestController`/`@Service`/`@Mapper`”到“能说清 IoC 容器与 Bean 生命周期、理解 AOP 代理与自调用失效、掌握 `@Transactional` 传播/回滚规则、会用 Spring MVC 统一异常处理、能调 Spring Boot 自动配置、能写出正确的 MyBatis 动态 SQL 与缓存策略”的渐进式学习路线。
> 风格约定：每章先给**结论要点**，再给**可运行的配置/Java 示例与实测输出**，最后给**自检清单**；所有命令以 Windows PowerShell 7 为主、附 Linux/macOS 等价写法；默认基准为 **Spring Boot 4.1.0 / Spring Framework 7.0.x（JDK 21+，本机实测 JDK 25.0.2）**，实验代码在 `spring-lab/` 下，全部为纯本地可运行（H2 内存库 + 内置 Tomcat），无外部中间件依赖。

## 目录

- [第 0 章 版本与学习路线](#第-0-章-版本与学习路线)
- [第 1 章 Spring 快速上手与实验台](#第-1-章-spring-快速上手与实验台)
- [第 2 章 IoC 容器与 Bean](#第-2-章-ioc-容器与-bean)
- [第 3 章 依赖注入与生命周期](#第-3-章-依赖注入与生命周期)
- [第 4 章 AOP 与动态代理](#第-4-章-aop-与动态代理)
- [第 5 章 事务管理](#第-5-章-事务管理)
- [第 6 章 Spring MVC](#第-6-章-spring-mvc)
- [第 7 章 Spring Boot 自动配置与配置](#第-7-章-spring-boot-自动配置与配置)
- [第 8 章 MyBatis 集成](#第-8-章-mybatis-集成)
- [第 9 章 实战练习与面试题](#第-9-章-实战练习与面试题)
- [第 10 章 官方文档索引](#第-10-章-官方文档索引)

---

## 第 0 章 版本与学习路线

### 0.1 结论要点

- **Spring 生态分层**：`Spring Framework`（核心，含 IoC/AOP/事务/MVC 等模块）→ `Spring Boot`（约定优于配置，内嵌服务器 + 自动配置 + starter 依赖管理）→ `Spring Cloud`（微服务，基于 Boot）。本指南聚焦 Framework + Boot + MyBatis 集成，这是 Java 后端工程师的主战场。
- **版本映射（重要）**：Spring Boot **4.x 对应 Spring Framework 7.x**；3.x 对应 6.x；2.7 对应 5.3。本机实测基准 **Spring Boot 4.1.0 / Spring Framework 7.0.6**（`mvn dependency:resolve` 确认），JDK 21+。
- **Spring Boot 4.x 相对 3.x 的破坏性变化（本机实测确认）**：
  - `spring-boot-starter-web` **改名 `spring-boot-starter-webmvc`**（4.x 无旧坐标）。
  - **`spring-boot-starter-aop` 已移除**（4.x 无此 starter），需直接引入 `org.aspectj:aspectjweaver`。
  - `ServletWebServerApplicationContext` 的包从 `org.springframework.boot.web.servlet.context` 移到 **`org.springframework.boot.web.server.servlet.context`**（在 `spring-boot-web-server` 模块，`jar tf` 实测确认）。
  - 其它如 `spring-boot-starter-validation`、`spring-boot-starter-jdbc`、`spring-boot-starter-test` 仍在；MyBatis 用 `org.mybatis.spring.boot:mybatis-spring-boot-starter:4.1.0`。
- **学习路径**：Maven 建项目 → IoC 容器 → Bean 生命周期 → 依赖注入 → AOP → 事务 → Spring MVC → Spring Boot 自动配置 → MyBatis → 综合实战。每步都有 `spring-lab` 里的可运行实验。
- **不要背 API**：Spring 的精髓是“容器管理对象 + 切面织入 + 约定配置”，理解 `BeanFactory` → `ApplicationContext`、代理何时生效、配置优先级这三条主线，其余按需查官方文档。

### 0.2 关键版本对照表

| 组件 | 本指南基准 | 说明 |
|---|---|---|
| Spring Framework | 7.0.x | IoC、AOP、事务、MVC、WebFlux 等模块 |
| Spring Boot | 4.1.0 | `spring-boot-starter-parent` 的 `<version>` |
| MyBatis | 3.5.19 | mybatis.org 当前稳定版 |
| MyBatis-Spring | 4.1.0 | `mybatis-spring-boot-starter` 对应版本 |
| H2 | 2.4.240 | 本机实测嵌入式内存库 |
| AspectJ | 1.9.24 | `aspectjweaver`（替代已移除的 starter-aop） |
| JDK | 21+（实测 25.0.2） | Spring Boot 4.x 最低要求 JDK 21 |

> `spring-boot-starter-parent` 会锁定几乎所有依赖版本（Spring Framework、Jackson、H2、Tomcat 等），因此**不要**在 `<dependencies>` 里手动写这些版本号，只需覆盖 `<properties>`（如 `<java.version>`）。这是 Spring Boot 依赖管理（BOM）的核心价值。

### 0.3 六周学习路线建议

| 周 | 内容 | 对应章节 | 完成标志 |
|---|---|---|---|
| 第 1 周 | Maven 建项目、`@SpringBootApplication`、`@RestController` 最小接口 | 第 1、6 章 | 能起一个 8080 端口服务 |
| 第 2 周 | IoC 容器、`@Bean`/`@Component`、作用域、`@Value`、生命周期 | 第 2、3 章 | 能解释 Bean 创建销毁顺序 |
| 第 3 周 | AOP、切点表达式、JDK 代理 vs CGLIB、自调用失效 | 第 4 章 | 能写日志/权限切面 |
| 第 4 周 | `@Transactional`、传播行为、回滚规则、REQUIRES_NEW/NESTED | 第 5 章 | 能解释 `UnexpectedRollbackException` |
| 第 5 周 | Spring MVC 参数绑定、`@Valid` 校验、全局异常、拦截器 | 第 6 章 | 能写统一返回体 + 异常处理 |
| 第 6 周 | Spring Boot 自动配置、配置优先级、MyBatis 动态 SQL/缓存 | 第 7、8 章 | 能写 `@Mapper` + XML + 二级缓存 |

### 0.4 本机环境与 `spring-lab` 实验台

- **环境**：Windows 11 / PowerShell 7；JDK 25.0.2（`D:\soft\.jdks\openjdk-25.0.2`）；Maven 3.9.9（`D:\soft\apache-maven-3.9.9`）。
- **spring-lab 结构**（全部为本地可运行实验，日志输出到 `spring-lab/logs/*.out`）：

```
spring-lab/
├── pom.xml                        # parent: spring-boot-starter-parent 4.1.0
├── src/main/java/com/example/springlab/
│   ├── SpringLabApplication.java  # 入口（可选 --lab=xxx 选择实验）
│   └── lab/
│       ├── IocLab.java            # 第 2、3 章：容器/Bean/注入/生命周期/循环依赖
│       ├── AopLab.java            # 第 4 章：切点/通知/JDK vs CGLIB/自调用
│       ├── TxLab.java             # 第 5 章：事务传播/回滚/事件
│       ├── MvcLab.java            # 第 6 章：REST/校验/全局异常/拦截器
│       ├── BootLab.java           # 第 7 章：自动配置/配置优先级/条件装配
│       ├── MybatisLab.java        # 第 8 章：Mapper/动态SQL/缓存
│       ├── Calculator.java        # AOP 用接口
│       └── MyTraceable.java       # 自定义注解（@annotation 切点）
├── src/main/resources/
│   ├── application.yml            # 数据源/MyBatis/端口等
│   ├── schema.sql / data.sql      # H2 建表与初始数据（account/ledger）
│   └── mapper/AccountMapper.xml   # MyBatis 映射文件
└── logs/                          # 各实验运行输出（.gitignore 已忽略）
```

- **Maven 依赖（pom.xml 核心）**：

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.1.0</version>
</parent>
<properties><java.version>21</java.version></properties>
<dependencies>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-jdbc</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
    <dependency><groupId>org.mybatis.spring.boot</groupId><artifactId>mybatis-spring-boot-starter</artifactId><version>4.1.0</version></dependency>
    <dependency><groupId>org.aspectj</groupId><artifactId>aspectjweaver</artifactId><version>1.9.24</version></dependency>
    <dependency><groupId>com.h2database</groupId><artifactId>h2</artifactId><scope>runtime</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-test</artifactId><scope>test</scope></dependency>
</dependencies>
```

> 注意：`spring-boot-starter-webmvc` 是 4.x 的新坐标；若是 3.x 项目请用 `spring-boot-starter-web`。`aspectjweaver` 版本由你自己定（starter-aop 已移除），1.9.24 是 2025 年稳定版。

- **编译与运行**（PowerShell，注意 `JAVA_HOME` 必须显式设置，否则 Maven 报错）：

```powershell
$env:JAVA_HOME='D:\soft\.jdks\openjdk-25.0.2'
$env:Path="$env:JAVA_HOME\bin;" + $env:Path
cd D:\ideaProject\java-learn\spring-lab
& 'D:\soft\apache-maven-3.9.9\bin\mvn.cmd' -q -DskipTests compile
# 运行时 classpath = target\classes; + cp.txt（dependency:build-classpath 生成）
$cp = "target\classes;" + [IO.File]::ReadAllText('cp.txt')
java "-Dfile.encoding=UTF-8" -cp $cp com.example.springlab.lab.IocLab *> logs\ioc.out
```

> 坑：PowerShell 中 `-Dfile.encoding=UTF-8` **必须加引号**，否则会被拆成 `/encoding=UTF-8` 导致 `ClassNotFoundException`。

---

## 第 1 章 Spring 快速上手与实验台

### 1.1 结论要点

- **Spring Boot 的价值**：自动配置（根据 classpath 依赖自动装配 DataSource、JdbcTemplate、Tomcat 等）+ starter（一组约定依赖）+ 内嵌服务器（无需外部 Tomcat）+ Actuator（生产监控端点）。
- **`@SpringBootApplication`** 是三个注解的组合：`@SpringBootConfiguration`（标注配置类）+ `@EnableAutoConfiguration`（开启自动配置）+ `@ComponentScan`（扫描当前包及其子包）。因此**主类要放在根包**，否则扫不到其它 `@Service`/`@Controller`。
- **最小可运行应用**（Spring Boot 4.1，JDK 21+）：

```java
package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);   // 启动内嵌 Tomcat
    }
}

@RestController
class HelloController {
    @GetMapping("/hello")
    String hello(@org.springframework.web.bind.annotation.RequestParam(defaultValue = "world") String name) {
        return "hello, " + name;   // 字符串直接作为响应体
    }
}
```

- **运行方式**：
  - IDE：直接 run 主类。
  - Maven：`mvn spring-boot:run`。
  - 打包：`mvn package` 生成可执行 fat jar，`java -jar target/xxx.jar`。
- **`spring-boot:run` 与 jar 的区别**：前者在开发环境用 classpath 直接跑（支持热重启配合 devtools），后者是打好的可执行 jar（含全部依赖 + `BOOT-INF/classes`）。
- **Spring Boot 4 启动日志**（本机实测，注意 `spring-lab` 应用名与端口来自 `application.yml`）：

```text
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/

 :: Spring Boot ::                (v4.1.0)

... INFO ... com.example.springlab.lab.MvcLab : Starting MvcLab using Java 25.0.2 with PID 27184 ...
... INFO ... o.s.boot.tomcat.TomcatWebServer : Tomcat initialized with port 18080 (http)
... INFO ... o.s.boot.tomcat.TomcatWebServer : Tomcat started on port 18080 (http) with context path '/'
... INFO ... com.example.springlab.lab.MvcLab : Started MvcLab in 3.72 seconds (process running for 4.242)
```

### 1.2 Spring 模块划分（一句话记忆）

| 模块 | 职责 | 核心包 |
|---|---|---|
| spring-core / spring-beans | IoC 容器、`BeanFactory`、`ApplicationContext` | `org.springframework.beans`、`.context` |
| spring-context | 资源加载、事件、国际化、校验 | `org.springframework.context` |
| spring-aop | AOP 代理、切面支持 | `org.springframework.aop` |
| spring-expression (SpEL) | 表达式求值 | `org.springframework.expression` |
| spring-jdbc / spring-tx | 数据访问、事务抽象 | `org.springframework.jdbc`、`.transaction` |
| spring-web / spring-webmvc | Web、Servlet MVC | `org.springframework.web`、`.web.servlet` |
| spring-boot / spring-boot-autoconfigure | 启动、自动配置 | `org.springframework.boot`、`.autoconfigure` |

### 1.3 自检清单

- [ ] 能说出 `@SpringBootApplication` 是哪三个注解的组合，以及主类为什么要放根包
- [ ] 能说出 Spring Boot 4.x 相对 3.x 的至少 3 个变化（starter-webmvc、starter-aop 移除、web server 包名）
- [ ] 能解释 starter 与自动配置的关系（starter 只是依赖集，自动配置类在 autoconfigure 模块）
- [ ] 会跑 `mvn spring-boot:run` 和 `java -jar` 两种方式

---

## 第 2 章 IoC 容器与 Bean

### 2.1 结论要点

- **IoC（控制反转）**：对象的创建、装配、生命周期交给容器管理。`BeanFactory` 是最基础容器，`ApplicationContext` 是面向应用的容器（支持国际化、事件、资源加载、AOP 集成），**默认预实例化单例**（`isSingleton`）。
- **两种 Bean 定义方式**：
  - 注解：`@Component`/`@Service`/`@Repository`/`@Controller` + `@ComponentScan`（类上）；`@Configuration` + `@Bean`（方法上，用于装配第三方对象如 `DataSource`、`SqlSessionFactory`）。
  - XML：`<bean id class scope init-method destroy-method>`、`<context:component-scan>`（老项目）。
- **`@Bean` 与 `@Component` 的区别**：`@Bean` 在配置类方法上，返回对象由你控制（适合第三方类）；`@Component` 在类上，由容器扫描并实例化（适合自己的类）。
- **Bean 名称规则**：`@Component("name")`/`@Bean("name")` 显式指定；否则默认——`@Component` 用**首字母小写类名**（如 `alipayGateway`），`@Bean` 用**方法名**。
- **作用域（`@Scope`）**：`singleton`（默认，整个容器一个实例）、`prototype`（每次 `getBean` 新实例）、`request`/`session`/`application`/`websocket`（Web 环境）、`@Scope(proxyMode = ScopedProxyMode.TARGET_CLASS)`（把短作用域注入单例的代理技巧）。
- **注册方式优先级**：显式 `@Bean` > `@Component` 扫描；重复定义会抛 `BeanDefinitionOverrideException`（Spring Boot 默认 `spring.main.allow-bean-definition-overriding=false`）。

### 2.2 用注解装配 Bean

`spring-lab/lab/IocLab.java` 中 `Config`（静态嵌套类，故用 `@Bean` 显式注册）：

```java
@Configuration
@EnableAspectJAutoProxy
@EnableTransactionManagement
@PropertySource(...)
static class Config {
    @Bean PaymentGateway alipayGateway() { return new AlipayGateway(); }   // 方法名 = bean 名
    @Bean @Primary PaymentGateway wechatGateway() { return new WechatGateway(); }
    @Bean Widget widget() { return new Widget("from-@Bean"); }
}
```

- **`@Primary`**：同类型多候选时标记优先，`getBean(PaymentGateway.class)` 命中它；`getBeanNamesForType` 返回全部候选名。
- **`@Qualifier`**：注入点精确指定 bean 名（配合多候选）。
- **`@Bean(autowireCandidate = false)`**：把该 bean 从自动注入候选中排除（仍可 `getBean(name)` 显式取）。

### 2.3 `ApplicationContext` 的常用能力（实测）

```java
AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(Config.class);
ctx.getBean(PaymentGateway.class);          // 按类型（@Primary 生效）
ctx.getBeanNamesForType(PaymentGateway.class); // [alipayGateway, wechatGateway]
ctx.getBean("alipayGateway");               // 按名称
ctx.getBeanDefinitionCount();               // 容器里 bean 定义总数（本机实测 22）
ctx.getBeanDefinition("alipayGateway").getScope(); // "singleton"
ctx.close();                                 // 触发所有单例的销毁回调
```

### 2.4 作用域实测

```java
Widget a = ctx.getBean("widget", Widget.class);   // singleton
Widget b = ctx.getBean("widget", Widget.class);
System.out.println("singleton 两次 getBean 同一实例 = " + (a == b));   // true

Widget p1 = ctx.getBean("proto", Widget.class);    // @Scope("prototype")
Widget p2 = ctx.getBean("proto", Widget.class);
System.out.println("prototype 两次 getBean 同一实例 = " + (p1 == p2)); // false
```

实测输出：

```text
singleton 两次 getBean 同一实例 = true
prototype 两次 getBean 同一实例 = false
```

### 2.5 `@Value` 与 SpEL 表达式

```java
@Component
class AppConfig {
    @Value("${app.name:spring-lab}")      String name;   // 属性占位符，带默认值
    @Value("#{systemProperties['user.home']}") String home; // SpEL
    @Value("${app.port:8080}")            int port;
}
```

实测（独立 `AnnotationConfigApplicationContext`，未加载 `application.yml`，故用默认值）：

```text
@Value name=spring-lab
@Value port=8080（默认）
@Value host=C:\Users\wzj00
```

> SpEL（`#{}`）与属性占位符（`${}`）的区别：`#{}` 是**表达式求值**（可调方法、访问属性），`${}` 是**属性占位符**（从 `Environment` 读取配置）。`@Value` 两者都能用。要解析 `${}` 需要 `PropertySourcesPlaceholderConfigurer`（`@PropertySource` + `@Configuration` 会由 Spring Boot 自动注册，纯注解上下文需手动注册）。

### 2.6 自检清单

- [ ] 能说出 `@Bean` 与 `@Component` 的区别及各自适用场景
- [ ] 能说出 singleton 与 prototype 的行为差异，以及 request/session 作用域的注入代理
- [ ] 能说出 bean 默认名称规则（@Component 首字母小写类名、@Bean 方法名）
- [ ] 能解释 `@Primary` 与 `@Qualifier` 的分工
- [ ] 能区分 SpEL（`#{}`）与属性占位符（`${}`）

---
## 第 3 章 依赖注入与生命周期

### 3.1 结论要点

- **三种注入方式**：构造器（推荐，字段 `final` 不可变、方便单测）、Setter、字段（`@Autowired` 私有字段）。Spring 官方推荐**构造器注入**（依赖不可变、可空性明确）；字段注入用反射，绕过构造器，且掩盖依赖（不推荐用于新代码）。
- **`@Autowired` 默认按类型装配**：类型唯一 → 直接注入；多个候选 → 需 `@Primary` 或 `@Qualifier`；找不到 → `NoSuchBeanDefinitionException`（除非 `required=false`）。`@Resource`（Jakarta）按名称优先。
- **依赖解析时机**：Spring **延迟到 bean 实际创建时才解析依赖**；`ApplicationContext` 默认预实例化单例，所以启动时就会创建并注入（提前暴露配置错误）。`@Lazy` 可让 bean 延迟到首次使用才创建。
- **无循环依赖时**：被注入的 bean 会先被**完全配置**（实例化 → 设依赖 → 执行 init 回调），然后才注入到调用方。
- **Bean 生命周期（单例）**：
  ```
  实例化 → 属性/依赖注入 → 各种 *Aware 回调 → BeanPostProcessor.postProcessBeforeInitialization
  → @PostConstruct → InitializingBean.afterPropertiesSet → init-method
  → BeanPostProcessor.postProcessAfterInitialization →（此时才是可用的代理）
  → 使用 → 容器关闭时：@PreDestroy → DisposableBean.destroy → destroy-method
  ```
  - **`@PostConstruct`/`@PreDestroy`（JSR-250）是现代推荐**，不耦合 Spring 接口。
  - `InitializingBean`/`DisposableBean`、`init-method`/`destroy-method`（XML/`@Bean(initMethod, destroyMethod)`）是备选。
  - `BeanPostProcessor` 在 `@PostConstruct` 前后都能介入（`postProcessBeforeInitialization` 在 `@PostConstruct` **之前**，`postProcessAfterInitialization` 在 init 回调**之后**）。AOP 代理就是在 `postProcessAfterInitialization` 里织入的。
- **循环依赖**：
  - 构造器注入循环 → 容器启动即抛 `BeanCurrentlyInCreationException`（**无法用三级缓存解决**，因为构造器还没执行完，连早期引用都没有）。
  - Setter/字段注入循环 → 可以解决（Spring 用三级缓存暴露早期引用）。
  - Spring Boot 2.6+ 默认**禁止**循环依赖（`spring.main.allow-circular-references=false`），开启需显式配置。官方建议重构：用 `@Lazy` 或 `ObjectProvider` 延迟访问。
- **`ApplicationContextAware`**：让 bean 拿到容器引用（反模式，优先用构造器注入 `ApplicationContext` 或 `ObjectProvider<T>`）。

### 3.2 生命周期实测（IocLab）

`spring-lab/lab/IocLab.java` 的 `LifecycleWidget`（用 `@Bean(initMethod="customInit", destroyMethod="customDestroy")` 注册，同时实现 `InitializingBean`/`DisposableBean` 并加 `@PostConstruct`/`@PreDestroy`），运行后打印调用顺序：

```text
[LifecycleWidget] constructor
[LifecycleWidget] @PostConstruct
[LifecycleWidget] InitializingBean.afterPropertiesSet
[LifecycleWidget] customInit (init-method)
[LifecycleWidget] @PreDestroy
[LifecycleWidget] DisposableBean.destroy
[LifecycleWidget] customDestroy (destroy-method)
```

> 注意顺序：`@PostConstruct` → `afterPropertiesSet` → `init-method`；销毁是 `@PreDestroy` → `destroy` → `destroy-method`。同一时刻只会有一个生效路径？**不**——如果同时定义，Spring 会按上述顺序都执行（实测就是 3 个都执行）。日常建议**只用一种**（推荐 `@PostConstruct`/`@PreDestroy`）。

### 3.3 循环依赖实测（IocLab）

```java
// 构造器注入循环
@Bean CircularA circularA(CircularB b) { return new CircularA(b); }  // A 需要 B
@Bean CircularB circularB(CircularA a) { return new CircularA(a); }  // B 需要 A
```

实测（容器启动即失败，WARN + 异常）：

```text
org.springframework.beans.factory.BeanCurrentlyInCreationException:
  Error creating bean with name 'circularA':
  Requested bean is currently in creation: Is there an unresolvable circular reference?
Caused by: org.springframework.beans.factory.UnsatisfiedDependencyException ...
```

Setter 注入循环（`A.setB(B); B.setA(A)`）则能成功创建并互相注入（实测通过）。

### 3.4 `@Lazy` 延迟初始化

```java
@Bean @Lazy Widget lazyWidget() { return new Widget("lazy"); }
```

实测：容器创建完成后 `lazyWidget` **未实例化**，`getBean("lazyWidget")` 时才实例化（构造器日志在 getBean 时打印）。

### 3.5 `BeanPostProcessor` 拦截（IocLab）

```java
static class LoggingBeanPostProcessor implements BeanPostProcessor {
    @Override public Object postProcessBeforeInitialization(Object bean, String name) {
        System.out.println("[BPP] before: " + name);
        return bean;
    }
    @Override public Object postProcessAfterInitialization(Object bean, String name) {
        System.out.println("[BPP] after: " + name);
        return bean;
    }
}
```

实测：对每个 bean 打印 `[BPP] before`（在 `@PostConstruct` 前）与 `[BPP] after`（在 init 回调后）。

### 3.6 自检清单

- [ ] 能画出单例 Bean 的完整生命周期，并标出 `@PostConstruct`、`afterPropertiesSet`、`init-method`、`@PreDestroy` 的位置
- [ ] 能解释为什么构造器注入循环依赖无法解决、Setter 注入可以解决
- [ ] 能说出 `@Autowired` 按类型装配的三种情况（唯一/多候选/缺失）
- [ ] 能说出 `BeanPostProcessor` 的 before/after 分别在哪一步执行

---

## 第 4 章 AOP 与动态代理

### 4.1 结论要点

- **AOP 核心概念**：
  - **Aspect（切面）**：`@Aspect` 类，横切逻辑的模块化（如日志、事务、权限）。
  - **Join point（连接点）**：可被拦截的位置。Spring AOP 的 join point **总是方法执行**（不支持字段/构造器织入）。
  - **Advice（通知）**：在连接点执行的动作。`@Before`（前）、`@After`（后，无论成败）、`@AfterReturning`（成功后）、`@AfterThrowing`（异常后）、`@Around`（环绕，最灵活）。
  - **Pointcut（切点）**：匹配连接点的表达式（AspectJ 表达式）。
  - **Introduction（引入）**：`@DeclareParents` 给目标加接口/方法。
  - **Target object（目标对象）**、**AOP proxy（代理）**、**Weaving（织入）**：运行时织入（Spring 默认）。
- **两种代理**：
  - **JDK 动态代理**：目标类**实现了接口**时使用，代理实现目标接口。
  - **CGLIB 代理**：目标类**无接口**时使用，代理是目标类的子类（`$$SpringCGLIB$$`）。
  - Spring Boot 默认 `spring.aop.proxy-target-class=true`（用 CGLIB）；纯 Spring 注解配置默认看接口。**注意**：CGLIB 代理不能代理 `final` 类/方法，也不能代理 `private` 方法。
- **Spring AOP 是“代理”而非“字节码织入”**：只有通过**容器代理对象**调用的方法才会被拦截。**同一个 bean 内部的方法调用（self-invocation）不会经过代理** → 事务/AOP 失效。解决办法：注入自身（`@Autowired self`）、拆到另一个 bean、或用 `AopContext.currentProxy()`（需 `exposeProxy=true`）。
- **切点指示符（PCD，Pointcut Designator）**：

| PCD | 匹配什么 | 示例 |
|---|---|---|
| `execution` | 方法执行签名（主用） | `execution(public * com.example.lab..*(..))` |
| `within` | 类型内的连接点 | `within(com.example.lab.*)` |
| `this` | 代理是指定类型 | `this(com.example.lab.Calculator)` |
| `target` | 目标对象是指定类型 | `target(com.example.lab.CalculatorImpl)` |
| `args` | 方法参数类型 | `args(java.lang.String)` |
| `@annotation` | 方法有指定注解 | `@annotation(com.example.lab.MyTraceable)` |
| `@within`/`@target` | 类型/目标有注解 | `@within(org.springframework.stereotype.Service)` |
| `@args` | 参数注解 | `@args(com.example.lab.Track)` |

可组合：`execution(...) && !within(...)`、`||`、`!`。命名切点用 `@Pointcut("...") void name() {}` 复用。

- **Advice 顺序**：同一连接点多个切面用 `@Order`；同一类里 `@Around` 与 `@Before` 对**同一方法**只会命中一个（`@Around` 优先，实测：带 `@MyTraceable` 的方法只走 `@Around`，用 `labMethods() && !traced()` 避开 `@Before`）。

### 4.2 AOP 实验（AopLab）

**切面与切点**：

```java
@Aspect
static class TimingAspect {
    @Pointcut("execution(public * com.example.springlab.lab..*(..)) && !within(com.example.springlab.lab.AopLab$TimingAspect) && !within(com.example.springlab.lab.AopLab$Config)")
    void labMethods() {}

    @Pointcut("@annotation(com.example.springlab.lab.MyTraceable)")
    void traced() {}

    @Before("labMethods() && !traced()")
    public void before(JoinPoint jp) { log.add("before"); }

    @Around("traced()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        log.add("around:start:" + pjp.getSignature().getName());
        long t = System.currentTimeMillis();
        Object r = pjp.proceed();
        log.add("around:end:" + pjp.getSignature().getName() + ":" + (System.currentTimeMillis() - t) + "ms");
        return r;
    }

    @AfterReturning(pointcut = "labMethods()", returning = "result")
    public void afterReturning(JoinPoint jp, Object result) { log.add("afterReturning:" + result); }

    @AfterThrowing(pointcut = "labMethods()", throwing = "ex")
    public void afterThrowing(JoinPoint jp, RuntimeException ex) { log.add("afterThrowing:" + ex.getClass().getSimpleName()); }
}
```

**目标对象**：`CalculatorImpl implements Calculator`（有接口，走 JDK 代理）；`Greeter`（无接口，走 CGLIB）；`SelfCaller`（`outer()` 内 `this.inner()` 自调用）。

### 4.3 实测：代理类型与通知顺序

```text
Calculator is JDK-proxy: true
proxy class: $Proxy22
is Advised: true
Greeter is JDK-proxy: false
proxy class: AopLab$Greeter$$SpringCGLIB$$0
add(3,4)=7
log=[before, calc:add, afterReturning:7]
slowAdd(2,5)=7
log=[around:start:slowAdd, calc:slowAdd, afterReturning:7, around:end:slowAdd:51ms]
divide(1,0) caught ArithmeticException
log=[before, calc:divide, afterThrowing:ArithmeticException]
```

- `CalculatorImpl` 实现了接口 → `$Proxy22`（JDK 动态代理），`is JDK-proxy=true`。
- `Greeter` 无接口 → `AopLab$Greeter$$SpringCGLIB$$0`（CGLIB），`is JDK-proxy=false`。
- `add` 走 `@Before` + `@AfterReturning`；`slowAdd`（带 `@MyTraceable`）走 `@Around`（互斥）；`divide` 抛异常走 `@AfterThrowing`。
- `@Around` 实测耗时 51ms（`slowAdd` 里 `Thread.sleep(50)`）。

### 4.4 实测：self-invocation 失效（关键）

```java
static class SelfCaller {
    @MyTraceable public void inner() { log.add("self:inner"); }
    public void outer() { log.add("self:outer"); this.inner(); }  // 自调用，不经代理
}
```

```text
self.outer() -> log=[before, self:outer, self:inner, afterReturning:inner]
self.inner() -> log=[around:start:inner, self:inner, afterReturning:inner, around:end:inner:0ms]
```

- `outer()` 里 `this.inner()` **没有** `around:start:inner`（`@MyTraceable` 失效）——因为 `this` 是原始对象，不是代理。
- 直接从容器取 `inner` 调 `inner()` 则有 `around`（走代理，注解生效）。

### 4.5 实测：拿到原始目标

```java
((org.springframework.aop.framework.Advised) calc).getTargetSource().getTarget().getClass();
// -> class com.example.springlab.lab.AopLab$CalculatorImpl
```

用 `Advised` 接口可拿到被代理的真实对象（调试、测试断言用）。

### 4.6 切面与 `Config` 的冲突（踩坑记录）

切点若写成 `execution(public * com.example.springlab.lab..*(..)) && !within(...$TimingAspect)`，会命中 `Config` 的 `@Bean` 工厂方法 → 容器试图代理 `Config` 自身 → `BeanCurrentlyInCreationException`。**必须**再排除 `...$Config`（`&& !within(com.example.springlab.lab.AopLab$Config)`）。这是“切面误伤配置类”的典型场景。

### 4.7 自检清单

- [ ] 能说出 Spring AOP 的 join point 是什么（方法执行）
- [ ] 能区分 JDK 动态代理与 CGLIB 的触发条件，以及各自不能代理什么（final/private）
- [ ] 能写出 `execution` 与 `@annotation` 切点表达式，并组合 `&&`/`!`
- [ ] 能解释 self-invocation 为何失效，并给出至少两种修复方案
- [ ] 能说出 `@Before`/`@Around`/`@AfterReturning`/`@AfterThrowing` 的执行时机

---
## 第 5 章 事务管理

### 5.1 结论要点

- **事务抽象**：`PlatformTransactionManager`（接口）→ `DataSourceTransactionManager`（JDBC/JdbcTemplate/MyBatis 用）、`JpaTransactionManager`、`JtaTransactionManager`。Spring 只提供**抽象与切面**，具体提交/回滚由底层数据源执行。
- **声明式事务 `@Transactional`**：默认 `propagation=REQUIRED`、`isolation=DEFAULT`（跟随数据库）、`readOnly=false`、`timeout=-1`（底层默认）、**`RuntimeException`/`Error` 回滚，受检异常（checked Exception）不回滚**。
- **传播行为（`propagation`）**：

| 传播 | 语义 |
|---|---|
| `REQUIRED`（默认） | 有事务就加入，无则新建。内层 `rollback-only` 标记会让外层提交时抛 `UnexpectedRollbackException` |
| `REQUIRES_NEW` | 总是新建独立物理事务（挂起外层）；内层回滚不影响外层，外层回滚不影响内层 |
| `NESTED` | 有事务则用 **savepoint** 嵌套（内层回滚只回滚到 savepoint），无则等同 REQUIRED |
| `SUPPORTS` | 有事务就加入，无则非事务执行 |
| `NOT_SUPPORTED` | 挂起外层，以非事务执行 |
| `MANDATORY` | 必须有事务，否则抛 `IllegalTransactionStateException` |
| `NEVER` | 必须无事务，否则抛异常 |

- **回滚规则**：`rollbackFor=Exception.class`（回滚受检异常）、`noRollbackFor=...`（不回滚某运行时异常）；`@EnableTransactionManagement(rollbackOn = ALL_EXCEPTIONS)`（Spring 6.2+）可全局改为“所有异常都回滚”。
- **事务代理与失效**：`@Transactional` 通过 AOP 代理生效，因此 **self-invocation 失效**（同 bean 内调用）、`private`/`final` 方法失效、`try-catch` 吞掉异常后**不会**回滚（除非重新抛或 `setRollbackOnly`）。
- **编程式事务**：`TransactionTemplate`（`execute` 回调，抛出异常自动回滚）适合需要精细控制、或无法用注解的代码。
- **`readOnly=true`**：对 JDBC 只是给连接打只读提示（`setReadOnly`），**不是**强制的 `SELECT` 只读；对 JPA 会禁用脏检查。不要依赖它保证“不写数据”。
- **事务事件**：`@TransactionalEventListener(phase = AFTER_COMMIT/BEFORE_COMMIT/AFTER_ROLLBACK/AFTER_COMPLETION)` 让事件在事务提交后才处理（本实验统计 `AFTER_COMMIT` 事件数），避免“事务没提交就发消息”的坑。
- **`setRollbackOnly`**：`TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()` 可在 catch 后强制标记回滚。

### 5.2 事务实验（TxLab）

**数据模型**（`schema.sql`，注意 `user` 是 H2 保留字，用 `account`）：

```sql
CREATE TABLE account (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(50) NOT NULL,
  balance NUMERIC(12,2) NOT NULL,
  deleted TINYINT DEFAULT 0,
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE ledger (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  amount NUMERIC(12,2) NOT NULL,
  note VARCHAR(100),
  create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

**服务**（`AccountsService`，`@Service`，注入 `JdbcTemplate` 与 `ApplicationEventPublisher`）：

```java
@Service
static class AccountsService {
    // deposit: @Transactional 正常提交 + publishEvent
    @Transactional
    public void deposit(String name, BigDecimal amount) { ...; publisher.publishEvent(new DepositEvent(name, amount)); }

    @Transactional
    public void depositAndFail(String name, BigDecimal amount) { deposit(name, amount); throw new IllegalStateException("boom"); } // RuntimeException -> 回滚

    @Transactional
    public void depositAndFailChecked(String name, BigDecimal amount) throws Exception { deposit(name, amount); throw new Exception("checked"); } // 受检异常 -> 不回滚

    @Transactional(rollbackFor = Exception.class)
    public void depositRollbackFor(String name, BigDecimal amount) throws Exception { ...; throw new Exception("rollbackFor"); } // 强制回滚

    @Transactional(readOnly = true)
    public BigDecimal readBalance(String name) { ... }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requiresNewDeposit(String name, BigDecimal amount) { ... }

    @Transactional(propagation = Propagation.NESTED)
    public void nestedDeposit(String name, BigDecimal amount) { ... }
}
```

`TransferService`（跨 bean 调用触发事务传播）：

```java
@Transactional
public void transfer(String from, String to, BigDecimal amount) { acc.withdraw(from, amount); acc.deposit(to, amount); }

@Transactional
public void outerWithInnerRollbackOnly(...) { acc.deposit(...); other.markRollbackOnly(); } // 内层标记 rollback-only

@Transactional
public void nestedThenFail(...) { acc.nestedDeposit("Alice", 5); throw new IllegalStateException("outer fail"); }
```

### 5.3 实测：回滚规则与传播（TxLab，logs/tx.out）

```text
A. Alice 初始 100.00 -> deposit 50 -> 150.00              （正常提交）
B. depositAndFail 抛 IllegalStateException:boom，余额仍 200.00   （RuntimeException 回滚）
C. depositAndFailChecked 抛 Exception，余额 300.00 -> 320.00     （受检异常默认不回滚！）
D. depositRollbackFor 余额仍 320.00                        （rollbackFor=Exception.class 生效）
E. transfer 50: Alice 150->100, Bob 200->250               （REQUIRED 参与外层事务）
F. REQUIRES_NEW deposit 10: Carol 320->330                 （独立事务提交）
G. nested deposit 5 -> 105.00; nestedThenFail 抛 outer fail 后余额仍 105.00 （savepoint + 外层回滚一起回滚）
H. outerWithInnerRollbackOnly 抛 UnexpectedRollbackException: 余额 250.00 未变
I. TransactionTemplate 编程式: Bob 250->257
J. @TransactionalEventListener AFTER_COMMIT: eventCount 4->5
K. 只读余额 106.00; SUM(balance)=693.00
```

**关键结论**：
- C 行是面试常考：`@Transactional` 默认**只回滚 RuntimeException/Error**，受检异常即使抛出也提交。
- G 行：`NESTED` 在**跨 bean** 调用时用 savepoint，内层回滚只撤销内层；但本例 `nestedThenFail` 在 `nestedDeposit` **之后**抛异常，外层整体回滚，所以 savepoint 的 5 元也一起没了（余额仍 105）。
- H 行：内层方法用 `setRollbackOnly()` 标记后，外层 `REQUIRED` 事务提交时检测到 `rollback-only` → 抛 `UnexpectedRollbackException`，外层也不会提交。
- J 行：`AFTER_COMMIT` 事件在事务提交后才回调，`eventCount` 随每次成功提交 +1（失败的 deposit 不触发）。

### 5.4 `@Transactional` 失效清单（背下来）

| 场景 | 原因 | 解决 |
|---|---|---|
| self-invocation（同类调用） | 不走代理 | 注入自身 / 拆 bean / `AopContext.currentProxy()` |
| `private` 方法 | CGLIB 不能代理 private | 改 `public` |
| `final` 方法/类 | CGLIB 不能继承 final | 去掉 final |
| `try-catch` 吞异常 | 事务切面看不到异常 | 重新抛出 / `setRollbackOnly` |
| 受检异常未 `rollbackFor` | 默认不回滚受检异常 | `rollbackFor = Exception.class` |
| 在 `@PostConstruct` 调用 | 代理还没织入 | 用 `ApplicationRunner`/`@EventListener(ApplicationReadyEvent)` |

### 5.5 自检清单

- [ ] 能说出 `@Transactional` 的默认传播、隔离、回滚规则
- [ ] 能背出 7 种传播行为各自语义
- [ ] 能解释 `REQUIRES_NEW` 与 `NESTED` 的区别（独立事务 vs savepoint）
- [ ] 能解释 `UnexpectedRollbackException` 的成因（内层 rollback-only 标记）
- [ ] 能说出至少 4 种 `@Transactional` 失效场景

---
## 第 6 章 Spring MVC

### 6.1 结论要点

- **`DispatcherServlet` 是前端控制器**，处理流程：
  1. 绑定 `WebApplicationContext`、locale resolver、theme、multipart；
  2. 用 `HandlerMapping` 找 handler（`@RequestMapping` → `RequestMappingHandlerMapping`；`SimpleUrlHandlerMapping`）；
  3. 用 `HandlerAdapter` 执行（适配 `@RequestMapping`/`HttpRequestHandler`/`Controller` 等）；
  4. 执行 `HandlerInterceptor` 链（preHandle → controller → postHandle → afterCompletion）；
  5. 返回 `ModelAndView` 或直接写响应体（`@ResponseBody`/`@RestController`）；
  6. 异常交给 `HandlerExceptionResolver` 链（`ExceptionHandlerExceptionResolver` 处理 `@ControllerAdvice`）。
- **`@RestController` = `@Controller` + `@ResponseBody`**，方法返回值直接序列化为 JSON（Jackson）。
- **常用注解**：

| 注解 | 作用 |
|---|---|
| `@GetMapping`/`@PostMapping`/`@PutMapping`/`@DeleteMapping`/`@RequestMapping` | 映射 HTTP 方法与路径 |
| `@PathVariable` | 路径变量 `/users/{id}` → `@PathVariable Long id` |
| `@RequestParam` | 查询参数/表单字段，可 `required=false`、`defaultValue` |
| `@RequestBody` | 请求体绑定（JSON → 对象），配合 `@Valid` 校验 |
| `@ResponseStatus` | 固定状态码（如 `@ResponseStatus(HttpStatus.NOT_FOUND)`） |
| `@RequestHeader`/`@CookieValue` | 请求头 / Cookie |
| `@Valid`/`@Validated` | 触发 JSR-380 校验 |
| `@ControllerAdvice`/`@RestControllerAdvice` | 全局异常处理（`@ExceptionHandler`） |
| `@ModelAttribute` | 表单对象绑定 / 供视图使用的模型属性 |
| `@SessionAttributes` | 存入 session 的模型属性 |

- **返回类型**：`String`（视图名或 `@ResponseBody` 文本）、对象（`@ResponseBody` JSON）、`ResponseEntity<T>`（可带状态码/头）、`ModelAndView`、`void`（直接写响应）、`DeferredResult`/`CompletableFuture`（异步）。
- **参数校验**：DTO 字段加 `@NotBlank`/`@NotNull`/`@Size`/`@DecimalMin` 等（jakarta.validation），controller 参数加 `@Valid`；校验失败抛 `MethodArgumentNotValidException`（`@RequestBody`）或 `BindException`（表单）。
- **拦截器 vs Filter**：`Filter` 是 Servlet 规范（对任何请求，含静态资源），`HandlerInterceptor` 是 Spring MVC（只对 handler，能拿到 handler 对象、可控制是否放行）。`HandlerInterceptor` 的 `preHandle` 返回 `false` 可中断请求。
- **统一返回/异常**：项目里通常用 `@RestControllerAdvice` + `@ExceptionHandler` 把 `MethodArgumentNotValidException`、自定义异常、兜底 `Exception` 转成统一 JSON（`ApiError`），避免在每个 controller 里 try-catch。

### 6.2 MVC 实验（MvcLab）

**Controller**（注入 `JdbcTemplate`，REST 风格）：

```java
@RestController
static class AccountController {
    private final JdbcTemplate jdbc;
    AccountController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/api/accounts")
    List<AccountView> list() { return jdbc.query("SELECT id,name,balance FROM account ORDER BY id", (rs, i) -> new AccountView(rs.getLong("id"), rs.getString("name"), rs.getBigDecimal("balance"))); }

    @GetMapping("/api/accounts/{id}")
    AccountView get(@PathVariable long id) {
        List<AccountView> rows = jdbc.query("SELECT id,name,balance FROM account WHERE id=?", (rs, i) -> new AccountView(...), id);
        if (rows.isEmpty()) throw new NotFoundException("account " + id + " not found");
        return rows.get(0);
    }

    @PostMapping("/api/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    AccountView create(@Valid @RequestBody CreateAccountRequest req) {
        jdbc.update("INSERT INTO account(name, balance) VALUES (?,?)", req.name(), req.balance());
        Long id = jdbc.queryForObject("SELECT MAX(id) FROM account", Long.class);
        return new AccountView(id, req.name(), req.balance());
    }
}
```

**DTO 与校验**：

```java
record CreateAccountRequest(@NotBlank String name, @DecimalMin("0.0") BigDecimal balance) {}
```

**全局异常处理**：

```java
@RestControllerAdvice
static class GlobalExceptionHandler {
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError notFound(NotFoundException e) { return new ApiError("NOT_FOUND", e.getMessage(), Map.of()); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError invalid(MethodArgumentNotValidException e) {
        Map<String, String> fields = e.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage));
        return new ApiError("VALIDATION", "validation failed", fields);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    ApiError server(Exception e) { return new ApiError("SERVER_ERROR", e.getMessage(), Map.of()); }
}
```

**拦截器**：

```java
static class RequestLogInterceptor implements HandlerInterceptor {
    public boolean preHandle(req, resp, handler) { req.setAttribute("start", System.currentTimeMillis()); return true; }
    public void afterCompletion(req, resp, handler, ex) {
        long ms = System.currentTimeMillis() - (long) req.getAttribute("start");
        System.out.println("[interceptor] " + req.getMethod() + " " + req.getRequestURI() + " -> " + resp.getStatus() + " (" + ms + "ms, handler=" + handler.getClass().getSimpleName() + ")");
    }
}
```

### 6.3 实测：接口响应（MvcLab，logs/mvc.out + curl）

```text
GET  /api/accounts              -> 200  [{"id":1,"name":"Alice","balance":100.00}, ... 3 行]
GET  /api/accounts/1            -> 200  {"id":1,"name":"Alice","balance":100.00}
GET  /api/accounts/999          -> 404  {"code":"NOT_FOUND","message":"account 999 not found","fields":{}}
GET  /api/search?name=Bob&min=150 -> 200 单行
GET  /api/greet?name=spring-lab -> 200  hello, spring-lab
POST /api/accounts {"name":"Dave","balance":55.5} -> 201 {"id":4,"name":"Dave","balance":55.5}
POST /api/accounts {"name":"","balance":100}     -> 400 {"code":"VALIDATION","message":"validation failed","fields":{"name":"name must not be blank"}}
POST /api/accounts {"name":"Eve","balance":-1}   -> 400 {"code":"VALIDATION","message":"validation failed","fields":{"balance":"balance must be >= 0"}}
```

拦截器日志（每个 /api/** 请求一条）：

```text
[interceptor] GET /api/accounts -> 200 (120ms, handler=HandlerMethod)
[interceptor] GET /api/accounts/999 -> 404 (12ms, handler=HandlerMethod)
```

### 6.4 自检清单

- [ ] 能说出 `DispatcherServlet` 处理请求的 5 个关键步骤
- [ ] 能区分 `@PathVariable`、`@RequestParam`、`@RequestBody`
- [ ] 能解释 `@Valid` 校验失败会抛什么异常，以及如何用 `@RestControllerAdvice` 统一处理
- [ ] 能说出 `Filter` 与 `HandlerInterceptor` 的区别
- [ ] 能说出 `@RestController` 与 `@Controller` 的区别

---
## 第 7 章 Spring Boot 自动配置与配置

### 7.1 结论要点

- **`@SpringBootApplication` = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`**。自动配置类在 classpath 上的 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 里列出（旧版是 `spring.factories`）。
- **自动配置原理**：`@EnableAutoConfiguration` 通过 `AutoConfigurationImportSelector` 读取 imports 文件，逐个评估 `@Conditional*` 条件，满足则注册为 bean。**用户自定义 bean 先注册，自动配置用 `@ConditionalOnMissingBean` 回退**（所以你的 `DataSource`/`JdbcTemplate` 能覆盖默认）。
- **`@Conditional*` 常用**：

| 条件 | 说明 |
|---|---|
| `@ConditionalOnClass` | classpath 有某类（决定是否装配某 starter） |
| `@ConditionalOnMissingBean` | 容器无某 bean（自动配置回退） |
| `@ConditionalOnBean` | 容器有某 bean |
| `@ConditionalOnProperty` | 配置属性匹配（`havingValue`/`matchIfMissing`） |
| `@ConditionalOnWebApplication` | 是否 Web 应用 |
| `@ConditionalOnExpression` | SpEL 表达式 |

- **配置属性绑定**：`@ConfigurationProperties(prefix = "app")` + `@EnableConfigurationProperties(AppProps.class)`（或 `@ConfigurationPropertiesScan`）把 `app.*` 绑定到 POJO；支持嵌套（`app.server.timeout`）。`@Value` 适合单个值，`@ConfigurationProperties` 适合成组配置（推荐）。
- **配置优先级（高 → 低）**：命令行参数（`--key=value`）> Java 系统属性（`-D`）> OS 环境变量（`ENV_VAR`）> jar 外的 `application-{profile}.properties/yml` > jar 内 `application-{profile}` > jar 外 `application` > jar 内 `application`。**同优先级下 `.properties` 优先于 `.yml`**。环境变量用**下划线 + 大写**（`LAB_DEMO` → `lab.demo`）。
- **Profile**：`spring.profiles.active` 指定；多文档 YAML 用 `#---` 分隔 + `spring.config.activate.on-profile`；`@Profile("prod")` 条件化 bean。未指定时 `spring.profiles.default`（默认 `default`）。
- **`SpringApplication` 定制**：`new SpringApplication(主类)`，`setWebApplicationType(NONE)`（非 Web 应用）、`setDefaultProperties(...)`（**优先级低于 application.yml**，实测）、`setBannerMode(OFF)`、`setProfiles(...)`、`addListeners(...)`。
- **Runner**：`CommandLineRunner`/`ApplicationRunner` 在 `ApplicationContext` 刷新后、`run` 返回前执行（拿 args / `ApplicationArguments`），适合初始化；`@Order` 控制执行顺序（数值小先执行）。
- **Actuator**：`spring-boot-starter-actuator` 提供 `/actuator/health`、`/actuator/env`、`/actuator/beans` 等端点（4.x 需 `spring-boot-starter-webmvc` 配合），生产暴露受限（`management.endpoints.web.exposure`）。

### 7.2 Boot 实验（BootLab）

```java
@SpringBootConfiguration
@EnableAutoConfiguration
@EnableConfigurationProperties(AppProps.class)
@Import(ConditionalConfig.class)
static class BootLabApp {
    @Bean @Order(2) CommandLineRunner firstRunner() { return args -> System.out.println("[runner] first (order 2)"); }
    @Bean @Order(1) CommandLineRunner secondRunner() { return args -> System.out.println("[runner] second (order 1)"); }
    @Bean CommandLineRunner bootReporter(AppProps props, Environment env, ObjectProvider<DataSource> ds, ObjectProvider<JdbcTemplate> jt, ObjectProvider<String> customGreeter, ObjectProvider<String> featureBean) {
        return args -> {
            System.out.println("activeProfiles=" + Arrays.toString(env.getActiveProfiles()));
            System.out.println("app.profile=" + props.profile());
            System.out.println("app.max-connections=" + props.maxConnections());
            System.out.println("app.server.timeout=" + props.server().timeout());
            System.out.println("lab.demo=" + env.getProperty("lab.demo"));
            System.out.println("spring.application.name=" + env.getProperty("spring.application.name"));
            System.out.println("server.port=" + env.getProperty("server.port"));
            System.out.println("customGreeter=" + customGreeter.getIfAvailable());
            System.out.println("featureBean present=" + featureBean.getIfAvailable());
        };
    }
}
```

`AppProps`：

```java
@ConfigurationProperties(prefix = "app")
record AppProps(String profile, int maxConnections, Server server) {
    record Server(int timeout) {}
}
```

`ConditionalConfig`（条件装配）：

```java
@Configuration
static class ConditionalConfig {
    @Bean @ConditionalOnMissingBean(name = "customGreeter")
    String customGreeter() { return "fallback-greeter"; }

    @Bean @ConditionalOnProperty(name = "app.feature-enabled", havingValue = "true")
    String featureBean() { return "feature-on"; }
}
```

### 7.3 实测：配置绑定与优先级（logs/boot.out、boot-env.out、boot-envonly.out）

`application.yml` 里 `app:` 段（`profile: default-profile`、`max-connections: 20`、`server.timeout: 5000`、`feature-enabled: false`）、`lab.demo: from-yml`。

```text
// 运行：set LAB_DEMO=from-env; java ... --lab.demo=from-cmdline
lab.demo=from-cmdline              // 命令行 > 环境变量 > yml

// 运行：set LAB_DEMO=from-env（无 --lab.demo）
lab.demo=from-env                  // 环境变量 > yml

// 运行：无环境变量、无命令行
lab.demo=from-yml                  // yml 兜底
```

其余（实测）：

```text
activeProfiles=[]                    // 未设 profile
app.profile=default-profile
app.max-connections=20
app.server.timeout=5000
spring.application.name=spring-lab
server.port=18080
customGreeter=fallback-greeter       // @ConditionalOnMissingBean 命中（未自定义）
featureBean present=false            // @ConditionalOnProperty havingValue=true 但配置为 false，不装配
beanDefinitions=131
webApplicationType=NONE              // setWebApplicationType(NONE)
```

Runner 顺序（`@Order` 小者先）：

```text
[runner] second (order 1)
[runner] first (order 2)
```

### 7.4 实测：`setDefaultProperties` 优先级低于 application.yml

MvcLab 里 `app.setDefaultProperties(Map.of("server.port","18081"))`，但实际 Tomcat 起在 **18080**（来自 `application.yml`）。结论：**`SpringApplication.setDefaultProperties` 是最低优先级，会被 `application.yml`/`application.properties` 覆盖**。若要让命令行能覆盖，用 `--server.port`（最高优先级）。

### 7.5 实测：`@SpringBootApplication` 组件扫描冲突

若用 `@SpringBootApplication`（含 `@ComponentScan`）启动 `BootLab`，会扫描到同包的 `TxLab$Config`/`MybatisLab$Config` 的 `@Bean dataSource`，与自动配置的 `DataSource` 冲突 → `BeanDefinitionOverrideException: The bean 'dataSource' ... overriding is disabled`。因此本实验用 `@SpringBootConfiguration + @EnableAutoConfiguration + @Import(...)` 显式装配，避免意外扫描。

### 7.6 自检清单

- [ ] 能说出 `@SpringBootApplication` 的三注解组合
- [ ] 能解释自动配置的 `@ConditionalOnMissingBean` 回退机制
- [ ] 能背出配置优先级（命令行 > 系统属性 > 环境变量 > jar 外 profile > jar 内 profile > jar 外 > jar 内）
- [ ] 能说出 `@ConfigurationProperties` 与 `@Value` 的适用场景
- [ ] 能说出 `CommandLineRunner`/`ApplicationRunner` 的执行时机与 `@Order`

---
## 第 8 章 MyBatis 集成

### 8.1 结论要点

- **MyBatis 定位**：半自动 ORM——SQL 由你写（XML 或注解），映射由框架做。`SqlSessionFactory` → `SqlSession` → `Mapper` 接口。Spring 集成：`SqlSessionFactoryBean`（`setMapperLocations`、`setDataSource`）+ `@MapperScan` 扫描 `@Mapper` 接口生成代理。
- **两种写 SQL 方式**：XML 映射文件（`<mapper namespace="com.xxx.AccountMapper">`，namespace 必须等于接口全限定名）与注解（`@Select`/`@Insert`...，适合简单 SQL）。推荐 XML（动态 SQL 更强）。
- **`#{}` vs `${}`（高频面试）**：
  - `#{}`：预编译参数占位符（`PreparedStatement` 的 `?`），**防 SQL 注入**，自动类型转换。
  - `${}`：字符串拼接（`Statement`），**有 SQL 注入风险**，只能用于表名/列名/`ORDER BY` 等无法参数化的位置，且值必须受控。
- **参数映射**：`#{property,javaType,jdbcType,typeHandler,mode,resultMap}`；null 值需显式 `jdbcType`（否则 JDBC 报错）；`HashMap` 参数需 `javaType`。
- **结果映射**：`resultType`（自动映射，集合时填**元素类型**）与 `resultMap`（手写列→属性，适合复杂/多表/`association`/`collection`）**二选一**。`mapUnderscoreToCamelCase=true` 让 `create_time` ↔ `createTime` 自动映射。
- **动态 SQL**：

| 标签 | 作用 |
|---|---|
| `<if test="...">` | 条件包含（`test` 用 OGNL 表达式） |
| `<where>` | 自动去掉第一个 `AND`/`OR` 前缀 |
| `<choose>/<when>/<otherwise>` | if-else 链（单选） |
| `<foreach collection list open close separator item>` | 遍历（`IN (...)`、批量插入） |
| `<set>` | 自动去掉最后一个逗号（update） |
| `<trim>` | 通用修剪 |

- **`@Param`**：多参数时给参数命名（否则用 `param1/param2`）。
- **`useGeneratedKeys`**：`<insert useGeneratedKeys="true" keyProperty="id">` 回填自增主键。
- **一级缓存（LocalCache，默认开启）**：`SqlSession` 作用域内缓存查询结果。默认 `localCacheScope=SESSION`（同一会话重复查询命中缓存，**同一次会话返回同一个对象引用**）；`STATEMENT` 则每次语句后清空。增删改/commit/rollback/close 会清空。**开启二级缓存后，MyBatis 对使用二级缓存的 statement 会关闭一级缓存**（实测：两次 `findById(2)` 返回**不同对象**）。
- **二级缓存（`<cache/>`，需手动开启）**：`namespace` 作用域，跨会话共享；`<cache eviction="LRU" size="1024" readOnly="false" flushInterval="60000">`。**默认 `SerializedCache`，缓存对象必须 `Serializable`**（否则 `NotSerializedException`）；增删改会 flush 本 namespace；`<cache-ref>` 可跨 namespace 共享。**注意**：返回的引用可被调用方修改并污染缓存（`readOnly=false` 时每次反序列化，安全但慢；`readOnly=true` 返回共享引用，快但有风险）。

### 8.2 MyBatis 实验（MybatisLab）

**Mapper 接口**（`@Mapper`）：

```java
@Mapper
public interface AccountMapper {
    List<Account> findAll();
    Account findById(long id);
    Account findByName(@Param("name") String name);
    List<Account> findByNameLikeInject(String keyword);      // ${} 注入演示
    List<Account> search(@Param("name") String name, @Param("min") BigDecimal min);
    List<Account> searchByOrder(@Param("column") String column, @Param("dir") String dir);
    List<Account> findByIds(@Param("ids") List<Long> ids);
    int insert(Account a);
    int insertBatch(@Param("list") List<Account> list);
    int updateBalance(@Param("id") long id, @Param("balance") BigDecimal balance);
    int deleteAll();
}
```

**XML 映射文件**（`src/main/resources/mapper/AccountMapper.xml`）：

```xml
<mapper namespace="com.example.springlab.mapper.AccountMapper">
    <cache eviction="LRU" size="1024" readOnly="false"/>

    <resultMap id="accountMap" type="com.example.springlab.domain.Account">
        <id property="id" column="id"/>
        <result property="name" column="name"/>
        <result property="balance" column="balance"/>
    </resultMap>

    <sql id="cols">id, name, balance</sql>

    <select id="findAll" resultType="com.example.springlab.domain.Account">
        SELECT <include refid="cols"/> FROM account ORDER BY id
    </select>

    <select id="findById" resultMap="accountMap" parameterType="long">
        SELECT id, name, balance FROM account WHERE id=#{id}
    </select>

    <select id="findByName" resultType="Account">
        SELECT id, name, balance FROM account WHERE name=#{name}
    </select>

    <select id="findByNameLikeInject" resultType="Account">
        SELECT id, name, balance FROM account WHERE name LIKE '%${keyword}%'   <!-- 注入 -->
    </select>

    <select id="search" resultType="Account">
        SELECT id, name, balance FROM account
        <where>
            <if test="name != null and name != ''">AND name = #{name}</if>
            <if test="min != null">AND balance >= #{min}</if>
        </where>
        ORDER BY id
    </select>

    <select id="searchByOrder" resultType="Account">
        SELECT id, name, balance FROM account ORDER BY ${column} ${dir}
    </select>

    <select id="findByIds" resultType="Account">
        SELECT id, name, balance FROM account
        <where>
            <foreach collection="ids" item="id" open="id IN (" separator="," close=")">#{id}</foreach>
        </where>
    </select>

    <insert id="insert" useGeneratedKeys="true" keyProperty="id">
        INSERT INTO account(name, balance) VALUES (#{name}, #{balance})
    </insert>

    <insert id="insertBatch">
        INSERT INTO account(name, balance) VALUES
        <foreach collection="list" item="a" separator=",">(#{a.name}, #{a.balance})</foreach>
    </insert>

    <update id="updateBalance">
        UPDATE account SET balance=#{balance} WHERE id=#{id}
    </update>
</mapper>
```

### 8.3 实测（logs/mybatis.out，关键数据）

```text
findAll rows=3
findById(1) -> {id=1, name=Alice, balance=100.00}       // resultMap 映射
findByName(#{name}=Alice) -> Alice
--- ${} 注入 ---
findByNameLikeInject('li') -> 1 行                        // 正常
findByNameLikeInject("' OR '1'='1") -> 3 行              // SQL 注入生效（仅教学）
--- 动态 SQL ---
search(name=Bob) -> 1 行
search(min=150) -> 2 行
search(both null) -> 3 行
searchByOrder(column=balance, dir=desc) -> 正确排序
findByIds([1,3]) -> 2 行
--- 主键回填与批量 ---
insert({name=Frank, balance=10}) -> generated id=4
insertBatch(3 rows) -> rows=3
--- 一级缓存（SESSION）---
findById(2) 两次 same object=false        // 关键：开启二级缓存后，该 statement 关闭一级缓存
updateBalance(2, 999.99); findById(2) -> 999.99   // 更新后重新查询，二级缓存被 flush
--- 二级缓存（跨会话）---
findAll 两次 -> 7/7（命中二级缓存）
```

**两个踩坑（重要）**：
1. mapper XML 注释里**不能包含 `--`**（XML 注释语法限制），否则 `SAXParseException: 注释中不允许字符串 "--"`。
2. 二级缓存默认 `SerializedCache`，缓存对象必须实现 `Serializable`，否则 `NotSerializableException`（给 `Account` 加 `implements Serializable` + `serialVersionUID`）。

### 8.4 自检清单

- [ ] 能说出 `#{}` 与 `${}` 的区别及各自适用场景
- [ ] 能写出 `<where>`/`<if>`/`<foreach>`/`<choose>` 动态 SQL
- [ ] 能说出 `resultType` 与 `resultMap` 的区别，集合查询时 resultType 填什么
- [ ] 能解释一级缓存与二级缓存的生效范围、失效时机，以及为何开启二级缓存后一级缓存会关闭
- [ ] 能说出 `@MapperScan` 与 `@Mapper` 的关系

---
## 第 9 章 实战练习与面试题

### 9.1 六个 spring-lab 实验（按由浅入深）

| 序号 | 实验 | 入口类 | 命令 | 对应章节 |
|---|---|---|---|---|
| 1 | IoC 容器与生命周期 | `IocLab` | `java -cp $cp com.example.springlab.lab.IocLab` | 第 2、3 章 |
| 2 | AOP 代理 | `AopLab` | `java -cp $cp com.example.springlab.lab.AopLab` | 第 4 章 |
| 3 | 事务传播与回滚 | `TxLab` | `java -cp $cp com.example.springlab.lab.TxLab` | 第 5 章 |
| 4 | REST API 与校验 | `MvcLab` | `java -cp $cp com.example.springlab.lab.MvcLab`（起 18080） | 第 6 章 |
| 5 | 自动配置与配置优先级 | `BootLab` | `java -cp $cp com.example.springlab.lab.BootLab` | 第 7 章 |
| 6 | MyBatis 动态 SQL 与缓存 | `MybatisLab` | `java -cp $cp com.example.springlab.lab.MybatisLab` | 第 8 章 |

### 9.2 动手练习（建议按周完成）

#### 练习 1：自定义一个 `@Component` 并观察生命周期
建一个带 `@PostConstruct`/`@PreDestroy`/`InitializingBean` 的 bean，跑 IocLab 观察顺序；再改成 `@Scope("prototype")` 观察每次 getBean 都走一遍初始化。

#### 练习 2：写一个日志切面
仿照 `TimingAspect`，用 `@Around` 统计 controller 每个方法的耗时并打印；用 `@annotation` 切点只拦截带自定义 `@TrackTime` 的方法。

#### 练习 3：复现事务失效
写一个 `@Transactional` 方法 `outer()`，内部直接调 `this.inner()`（同为 `@Transactional`），插入两条数据后抛异常，验证 inner 的 `@Transactional` 未生效（一条已插入、一条未回滚）。再用 `AopContext.currentProxy()` 或拆 bean 修复。

#### 练习 4：REST 接口 + 统一异常
仿照 MvcLab，写 `/api/users` CRUD + `@RestControllerAdvice`，验证 `@Valid` 校验、404 与 500 的统一 JSON 返回。

#### 练习 5：配置优先级
把 `server.port` 分别通过 `application.yml`、`--server.port=19000`、`SERVER_PORT=19001` 设置，观察实际生效值，写出优先级结论。

#### 练习 6：MyBatis 二级缓存
对 `AccountMapper` 开二级缓存，验证：① 需 `Serializable`；② 两次查询返回是否同一引用；③ 增删改后缓存是否失效。

### 9.3 高频面试题（20 题）

1. **IoC 是什么？** 控制反转：对象的创建、依赖注入、生命周期交由容器管理，业务代码只声明依赖，降低耦合。
2. **`@Bean` 与 `@Component` 的区别？** `@Component` 在类上由扫描装配（自己的类）；`@Bean` 在 `@Configuration` 方法上返回对象（第三方类/需自定义初始化的对象）。
3. **Bean 作用域有哪些？** singleton/prototype/request/session/application/websocket；单例默认，prototype 每次新实例。
4. **`@Autowired` 与 `@Resource` 的区别？** `@Autowired` 按类型（多候选需 `@Qualifier`），`@Resource` 按名称。
5. **Bean 生命周期？** 实例化→属性注入→`Aware` 回调→BPP before→`@PostConstruct`→`afterPropertiesSet`→`init-method`→BPP after→使用→`@PreDestroy`→`destroy`→`destroy-method`。
6. **循环依赖怎么解决？** 构造器注入无法解决（启动报 `BeanCurrentlyInCreationException`）；Setter/字段注入用三级缓存（早期引用）解决；推荐用 `@Lazy`/`ObjectProvider` 重构。Spring Boot 2.6+ 默认禁循环依赖。
7. **Spring AOP 与 AspectJ 区别？** Spring AOP 是运行时代理（JDK 动态代理/CGLIB），只支持方法级连接点；AspectJ 是编译期/加载期字节码织入，支持字段/构造器连接点、性能更好。
8. **JDK 动态代理与 CGLIB？** JDK 代理要求目标实现接口（实现接口的代理）；CGLIB 用子类继承（无接口类），不能代理 final 方法/类。Spring Boot 默认 CGLIB。
9. **切点表达式 `execution` 与 `@annotation`？** `execution(public * com.x.Service.*(..))` 按方法签名；`@annotation(com.x.Track)` 按方法上的注解。
10. **`@Transactional` 什么时候失效？** self-invocation、private/final 方法、try-catch 吞异常、受检异常未 `rollbackFor`、`@PostConstruct` 中调用。
11. **`@Transactional` 默认回滚规则？** RuntimeException/Error 回滚，受检异常不回滚；`rollbackFor=Exception.class` 覆盖。
12. **`REQUIRED` 与 `REQUIRES_NEW` 区别？** REQUIRED 加入外层或新建（一个物理事务）；REQUIRES_NEW 总是新建独立事务，内外隔离。
13. **`NESTED` 与 `REQUIRES_NEW`？** NESTED 用 savepoint（内层回滚只回滚到 savepoint，仍在外层事务里）；REQUIRES_NEW 是独立物理事务（内层提交/回滚不影响外层）。
14. **`UnexpectedRollbackException` 怎么来的？** 内层事务标记 `rollback-only`，外层提交时检测到 → 抛该异常，外层也不提交。
15. **`@RestController` 与 `@Controller`？** 前者是后者的 `@ResponseBody` 组合，方法返回值直接序列化为 JSON。
16. **`@PathVariable` 与 `@RequestParam`？** 路径变量 `/users/{id}` vs 查询参数 `?name=xx`。
17. **Spring MVC 异常处理？** `@RestControllerAdvice` + `@ExceptionHandler`；校验失败抛 `MethodArgumentNotValidException`，统一转 JSON。
18. **Spring Boot 自动配置原理？** `@EnableAutoConfiguration` 读 `AutoConfiguration.imports`，`@Conditional*` 按条件装配，用户 bean 用 `@ConditionalOnMissingBean` 回退。
19. **配置优先级？** 命令行 > 系统属性 > 环境变量 > jar 外 profile > jar 内 profile > jar 外 > jar 内；`setDefaultProperties` 最低。
20. **`#{}` 与 `${}` 在 MyBatis？** `#{}` 预编译参数防注入；`${}` 字符串拼接有注入风险，仅用于表名/列名/排序。

### 9.4 进一步学习建议

- **官方文档精读**：Spring Framework `core/beans.html`（IoC）、`core/aop.html`（AOP）、`data-access/transaction.html`（事务）、`web/webmvc.html`（MVC）；Spring Boot `using/auto-configuration.html`、`features/external-config.html`、`features/profiles.html`。
- **源码**：`DefaultListableBeanFactory`（bean 定义注册/依赖解析）、`AbstractAutowireCapableBeanFactory`（doCreateBean、三级缓存 `singletonFactories`）、`AbstractBeanFactory`、`AnnotationConfigApplicationContext`、`ConfigurationClassPostProcessor`（`@Configuration` 处理）、`AspectJAwareAdvisorAutoProxyCreator`（AOP）、`TransactionInterceptor`（事务）。
- **进阶**：`@ConfigurationProperties` 校验与宽松绑定、`@EnableConfigurationProperties`、`ObjectProvider`、`@Lazy` 代理、`TransactionSynchronizationManager`、`TransactionTemplate`、Spring Boot 自定义 starter（写 `AutoConfiguration.imports`）、`@ConditionalOnMissingBean` 写公共库。
- **实践**：用 `spring-boot-starter-actuator` 看 `/actuator/beans`、`/actuator/conditions`（看哪些自动配置生效/为什么没生效）、`/actuator/env`（配置来源），这是排查自动配置问题的最佳工具。

---

## 第 10 章 官方文档索引

以下链接均为官方文档（写作时已验证可访问，HEAD 200）：

| 主题 | 官方页面 |
|---|---|
| Spring Framework 参考文档 | <https://docs.spring.io/spring-framework/reference/> |
| Spring Framework：IoC 容器（Beans） | <https://docs.spring.io/spring-framework/reference/core/beans.html> |
| Spring Framework：AOP | <https://docs.spring.io/spring-framework/reference/core/aop.html> |
| Spring Framework：事务管理 | <https://docs.spring.io/spring-framework/reference/data-access/transaction.html> |
| Spring Framework：Web MVC | <https://docs.spring.io/spring-framework/reference/web/webmvc.html> |
| Spring Framework：SpEL | <https://docs.spring.io/spring-framework/reference/core/expressions.html> |
| Spring Boot 参考文档 | <https://docs.spring.io/spring-boot/reference/> |
| Spring Boot：依赖注入 | <https://docs.spring.io/spring-boot/reference/using/spring-beans-and-dependency-injection.html> |
| Spring Boot：自动配置 | <https://docs.spring.io/spring-boot/reference/using/auto-configuration.html> |
| Spring Boot：@SpringBootApplication | <https://docs.spring.io/spring-boot/reference/using/using-the-springbootapplication-annotation.html> |
| Spring Boot：SpringApplication | <https://docs.spring.io/spring-boot/reference/features/spring-application.html> |
| Spring Boot：外部化配置 | <https://docs.spring.io/spring-boot/reference/features/external-config.html> |
| Spring Boot：Profiles | <https://docs.spring.io/spring-boot/reference/features/profiles.html> |
| Spring Boot：AOP | <https://docs.spring.io/spring-boot/reference/features/aop.html> |
| Spring Boot：开发自动配置 | <https://docs.spring.io/spring-boot/reference/features/developing-auto-configuration.html> |
| Spring Boot：Web（Servlet） | <https://docs.spring.io/spring-boot/reference/web/servlet.html> |
| Spring Boot：校验 | <https://docs.spring.io/spring-boot/reference/io/validation.html> |
| Spring Boot：SQL 数据访问 | <https://docs.spring.io/spring-boot/reference/data/sql.html> |
| Spring Boot：测试 | <https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html> |
| Spring Boot：Actuator | <https://docs.spring.io/spring-boot/reference/actuator/enabling.html> |
| Spring Boot：应用属性清单 | <https://docs.spring.io/spring-boot/appendix/application-properties/index.html> |
| Spring Boot：自动配置类清单 | <https://docs.spring.io/spring-boot/appendix/auto-configuration-classes/index.html> |
| MyBatis 3 参考文档 | <https://mybatis.org/mybatis-3/> |
| MyBatis：快速入门 | <https://mybatis.org/mybatis-3/getting-started.html> |
| MyBatis：XML 映射器 | <https://mybatis.org/mybatis-3/sqlmap-xml.html> |
| MyBatis：动态 SQL | <https://mybatis.org/mybatis-3/dynamic-sql.html> |
| MyBatis：Java API | <https://mybatis.org/mybatis-3/java-api.html> |
| MyBatis：配置 | <https://mybatis.org/mybatis-3/configuration.html> |
| MyBatis：日志 | <https://mybatis.org/mybatis-3/logging.html> |
| MyBatis-Spring | <https://mybatis.org/spring/> |
| Jakarta Bean Validation 3.0 | <https://jakarta.ee/specifications/bean-validation/> |

> 文档编写说明：本文档依据 Spring Framework 7.x 与 Spring Boot 4.x 官方参考文档、MyBatis 3.5 官方参考文档、Jakarta Bean Validation 3.0 规范整理编写；写作时通过 Context7（`/spring-projects/spring-framework`、`/spring-projects/spring-boot`）核对了 IoC 注入与 Bean 生命周期、循环依赖、`@Transactional` 默认与传播、AOP 切点指示符、Spring MVC 处理流程、Spring Boot 自动配置与配置优先级等关键章节；所有示例代码、运行输出与实测数据（IoC 生命周期顺序、作用域、循环依赖、AOP 代理类型与自调用失效、事务回滚与传播、MVC 接口响应与校验、配置优先级、MyBatis 动态 SQL 与缓存）均来自**本机实测**（Windows 11，JDK 25.0.2，Spring Boot 4.1.0 / Spring Framework 7.0.6，H2 2.4.240，MyBatis-Spring 4.1.0，AspectJ 1.9.24），实验源码在 `spring-lab/` 下。**注意**：Spring Boot 官方文档站当前显示版本 4.2.0，本实验基于 4.1.0，两者 API 基本一致；`spring-boot-starter-web` 在 4.x 已改名 `spring-boot-starter-webmvc`，`spring-boot-starter-aop` 已移除（改用 `aspectjweaver`），`ServletWebServerApplicationContext` 包名已迁移到 `org.springframework.boot.web.server.servlet.context`。与 Java 核心指南（`java-core-lab/docs/java-core-learning-guide.md`）、JVM 指南（`jvm-lab/docs/jvm-learning-guide.md`）以及 Redis/MySQL/Kafka 指南配套使用。
