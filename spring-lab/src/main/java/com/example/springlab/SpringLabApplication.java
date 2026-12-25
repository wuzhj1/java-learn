package com.example.springlab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * spring-lab 实验台入口。
 *
 * <p>等价于 {@code @SpringBootConfiguration + @EnableAutoConfiguration + @ComponentScan}。
 * 用 {@code --lab=xxx} 或环境变量 {@code LAB=xxx} 选择要运行的实验（见 {@code lab} 包），
 * 默认启动 Web 服务器（内嵌 Tomcat，端口见 application.yml 的 {@code server.port}）。
 */
@SpringBootApplication
public class SpringLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringLabApplication.class, args);
    }
}
