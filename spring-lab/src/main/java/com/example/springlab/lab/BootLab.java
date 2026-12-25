package com.example.springlab.lab;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;

/**
 * Spring Boot 实验：自动配置、{@code @ConfigurationProperties} 绑定、条件装配、
 * 配置优先级、{@link CommandLineRunner} 执行顺序。
 *
 * <p>为了不和同包下其它 lab 的 {@code @Configuration}（如 TxLab/MybatisLab 都定义
 * {@code dataSource}）冲突，这里**不用** {@code @SpringBootApplication}（它带
 * {@code @ComponentScan} 会扫到整包），而是等价拆开：
 * {@code @SpringBootConfiguration + @EnableAutoConfiguration}，并只 {@code @Import}
 * 自身需要的配置。这样自动配置（H2/DataSource/JdbcTemplate）仍然生效，
 * 但不会把其它实验的 bean 扫进来。
 *
 * <p>{@code @SpringBootApplication} = {@code @SpringBootConfiguration +
 * @EnableAutoConfiguration + @ComponentScan}（官方 Spring Boot Reference 有说明），
 * 本类刻意用等价拆分形式来演示这三个注解的分工。
 * 通过 {@code --lab.demo=from-cmdline} 与外部环境变量 {@code LAB_DEMO} 演示配置优先级。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@EnableConfigurationProperties(BootLab.AppProps.class)
@Import(BootLab.ConditionalConfig.class)
public class BootLab {

    /** 绑定 {@code app.*} 前缀配置（见 application.yml）。 */
    @ConfigurationProperties(prefix = "app")
    public static class AppProps {
        private String profile;
        private int maxConnections = 10;
        private Server server = new Server();

        public static class Server {
            private int timeout = 3000;
            public int getTimeout() { return timeout; }
            public void setTimeout(int timeout) { this.timeout = timeout; }
        }

        public String getProfile() { return profile; }
        public void setProfile(String profile) { this.profile = profile; }
        public int getMaxConnections() { return maxConnections; }
        public void setMaxConnections(int maxConnections) { this.maxConnections = maxConnections; }
        public Server getServer() { return server; }
        public void setServer(Server server) { this.server = server; }
    }

    /** 条件装配示例：@ConditionalOnMissingBean / @ConditionalOnProperty。 */
    @Configuration(proxyBeanMethods = false)
    static class ConditionalConfig {

        @Bean
        @ConditionalOnMissingBean(name = "customGreeter")
        public String customGreeter() {
            return "fallback-greeter";
        }

        @Bean
        @ConditionalOnProperty(name = "app.feature-enabled", havingValue = "true")
        public String featureBean() {
            return "feature-enabled";
        }
    }

    @Bean
    @Order(2)
    public CommandLineRunner firstRunner() {
        return args -> System.out.println("runner: firstRunner (@Order(2)) ran, "
                + "args=" + String.join(",", args));
    }

    @Bean
    @Order(1)
    public CommandLineRunner secondRunner() {
        return args -> System.out.println("runner: secondRunner (@Order(1)) ran first");
    }

    @Bean
    public CommandLineRunner bootReporter(AppProps props, Environment env, ApplicationContext ctx) {
        return args -> {
            System.out.println("=== BootLab report ===");
            System.out.println("activeProfiles=" + String.join(",", env.getActiveProfiles())
                    + " (empty means 'default')");
            System.out.println("app.profile=" + props.getProfile());
            System.out.println("app.max-connections=" + props.getMaxConnections()
                    + " app.server.timeout=" + props.getServer().getTimeout());
            System.out.println("lab.demo(from cmdline/env/yml)=" + env.getProperty("lab.demo"));
            System.out.println("spring.application.name=" + env.getProperty("spring.application.name"));
            System.out.println("server.port=" + env.getProperty("server.port"));
            System.out.println("customGreeter=" + (ctx.containsBean("customGreeter")
                    ? ctx.getBean("customGreeter", String.class) : "absent"));
            System.out.println("featureBean present=" + ctx.containsBean("featureBean")
                    + " (app.feature-enabled=" + env.getProperty("app.feature-enabled", "(unset)") + ")");
            System.out.println("beanDefinitions=" + ctx.getBeanDefinitionCount());
            System.out.println("autoConfigured beans: DataSource=" + ctx.containsBean("dataSource")
                    + ", JdbcTemplate=" + ctx.containsBean("jdbcTemplate")
                    + ", sqlScriptExecutor=" + ctx.containsBean("sqlScriptExecutor"));
            System.out.println("webApplicationType=" + WebApplicationType.NONE);
        };
    }

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(BootLab.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.run(args);
    }
}
