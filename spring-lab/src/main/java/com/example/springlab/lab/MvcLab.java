package com.example.springlab.lab;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Spring MVC 实验：{@code DispatcherServlet} 前端控制器流程、
 * {@code @PathVariable}/{@code @RequestParam}/{@code @RequestBody}、
 * Bean Validation（{@code @Valid}）、{@code @ControllerAdvice}/{@code @ExceptionHandler}、
 * {@code @ResponseStatus}、{@code HandlerInterceptor}。
 *
 * <p>作为独立 Spring Boot 应用启动（Web，端口 18081），自带 {@code main}。
 * 用 {@link JdbcTemplate} 直接查询 H2 的 {@code account} 表（走自动配置 DataSource）。
 *
 * <p>和 BootLab 同理：不用 {@code @SpringBootApplication}（会 {@code @ComponentScan}
 * 扫到同包其它 lab 的 {@code dataSource} 冲突），而是 {@code @SpringBootConfiguration +
 * @EnableAutoConfiguration + @Import} 只导入本实验的控制器/配置/异常处理。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@Import({MvcLab.AccountController.class, MvcLab.WebConfig.class, MvcLab.GlobalExceptionHandler.class})
public class MvcLab {

    // ---------------- 请求/响应 DTO ----------------

    /** 创建账户请求（Bean Validation）。 */
    public record CreateAccountRequest(
            @NotBlank(message = "name must not be blank") String name,
            @DecimalMin(value = "0.0", message = "balance must be >= 0") BigDecimal balance) {
    }

    /** 账户视图对象。 */
    public record AccountView(Long id, String name, BigDecimal balance) {
    }

    public record ApiError(String code, String message, Map<String, String> fields) {
    }

    // ---------------- 异常 ----------------

    @ResponseStatus(HttpStatus.NOT_FOUND)
    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) { super(message); }
    }

    // ---------------- 拦截器 ----------------

    /** 请求日志拦截器：preHandle 记开始时间，afterCompletion 记耗时。 */
    public static class RequestLogInterceptor implements HandlerInterceptor {
        private static final String ATTR = "startTime";
        @Override
        public boolean preHandle(jakarta.servlet.http.HttpServletRequest request,
                                 jakarta.servlet.http.HttpServletResponse response, Object handler) {
            request.setAttribute(ATTR, System.nanoTime());
            return true;
        }
        @Override
        public void afterCompletion(jakarta.servlet.http.HttpServletRequest request,
                                    jakarta.servlet.http.HttpServletResponse response,
                                    Object handler, Exception ex) {
            Long start = (Long) request.getAttribute(ATTR);
            long ms = (System.nanoTime() - start) / 1_000_000;
            System.out.println("[interceptor] " + request.getMethod() + " "
                    + request.getRequestURI() + " -> " + response.getStatus()
                    + " (" + ms + "ms, handler=" + handler.getClass().getSimpleName() + ")");
        }
    }

    @Configuration
    static class WebConfig implements WebMvcConfigurer {
        @Override
        public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(new RequestLogInterceptor())
                    .addPathPatterns("/api/**");
        }
    }

    // ---------------- 控制器 ----------------

    @RestController
    static class AccountController {

        private final JdbcTemplate jdbc;

        AccountController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

        @GetMapping("/api/accounts")
        public List<AccountView> list() {
            return jdbc.query(
                    "SELECT id, name, balance FROM account WHERE deleted = 0 ORDER BY id",
                    (rs, i) -> new AccountView(rs.getLong("id"), rs.getString("name"),
                            rs.getBigDecimal("balance")));
        }

        @GetMapping("/api/accounts/{id}")
        public AccountView get(@PathVariable("id") Long id) {
            List<AccountView> rows = jdbc.query(
                    "SELECT id, name, balance FROM account WHERE id = ? AND deleted = 0",
                    (rs, i) -> new AccountView(rs.getLong("id"), rs.getString("name"),
                            rs.getBigDecimal("balance")), id);
            if (rows.isEmpty()) {
                throw new NotFoundException("account " + id + " not found");
            }
            return rows.get(0);
        }

        @GetMapping("/api/search")
        public List<AccountView> search(@RequestParam(value = "name", required = false) String name,
                                        @RequestParam(value = "min", required = false) BigDecimal min) {
            StringBuilder sql = new StringBuilder(
                    "SELECT id, name, balance FROM account WHERE deleted = 0");
            Object[] args = new Object[2];
            int n = 0;
            if (name != null && !name.isBlank()) { sql.append(" AND name = ?"); args[n++] = name; }
            if (min != null) { sql.append(" AND balance >= ?"); args[n++] = min; }
            sql.append(" ORDER BY id");
            Object[] use = java.util.Arrays.copyOf(args, n);
            return jdbc.query(sql.toString(),
                    (rs, i) -> new AccountView(rs.getLong("id"), rs.getString("name"),
                            rs.getBigDecimal("balance")), use);
        }

        @PostMapping("/api/accounts")
        public ResponseEntity<AccountView> create(@Valid @RequestBody CreateAccountRequest req) {
            jdbc.update("INSERT INTO account (name, balance, deleted, create_time) VALUES (?,?,0,CURRENT_TIMESTAMP)",
                    req.name(), req.balance());
            Long id = jdbc.queryForObject("SELECT MAX(id) FROM account", Long.class);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new AccountView(id, req.name(), req.balance()));
        }

        @GetMapping("/api/greet")
        public String greet(@RequestParam(value = "name", defaultValue = "world") String name) {
            return "hello, " + name;
        }
    }

    // ---------------- 全局异常处理 ----------------

    @RestControllerAdvice
    static class GlobalExceptionHandler {

        @ExceptionHandler(NotFoundException.class)
        public ResponseEntity<ApiError> notFound(NotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError("NOT_FOUND", ex.getMessage(), Map.of()));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
            Map<String, String> fields = ex.getBindingResult().getFieldErrors().stream()
                    .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage,
                            (a, b) -> a));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiError("VALIDATION", "validation failed", fields));
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiError> badRequest(IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiError("BAD_REQUEST", ex.getMessage(), Map.of()));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiError> generic(Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError("SERVER_ERROR", ex.getClass().getSimpleName(), Map.of()));
        }
    }

    // ---------------- 启动 ----------------

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(MvcLab.class);
        // 命令行 --server.port=18081 可覆盖
        app.setDefaultProperties(Map.of("server.port", "18081"));
        ServletWebServerApplicationContext ctx =
                (ServletWebServerApplicationContext) app.run(args);
        System.out.println("=== MVC-LAB started on port "
                + ctx.getWebServer().getPort() + " ===");
    }
}
