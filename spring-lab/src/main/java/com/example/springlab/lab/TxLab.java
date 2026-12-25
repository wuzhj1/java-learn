package com.example.springlab.lab;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;

/**
 * 事务实验：@Transactional 默认行为、回滚规则、传播行为、自调用失效、UnexpectedRollbackException。
 *
 * <p>运行：{@code java -cp <classpath> com.example.springlab.lab.TxLab}
 */
public class TxLab {

    static String lastEvent = "(none)";
    static int eventCount = 0;

    /** 事务监听器：@TransactionalEventListener 在 afterCommit 阶段才触发。 */
    public static class AuditLogger {
        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        public void onCommit(Object event) {
            eventCount++;
            lastEvent = "afterCommit@" + System.nanoTime();
        }
    }

    @Configuration
    @EnableTransactionManagement
    @EnableAspectJAutoProxy
    @Import(AuditLogger.class)
    public static class Config {
        @Bean
        public DataSource dataSource() {
            return new EmbeddedDatabaseBuilder()
                    .setType(EmbeddedDatabaseType.H2)
                    .addScript("classpath:schema.sql")
                    .addScript("classpath:data.sql")
                    .build();
        }

        @Bean
        public JdbcTemplate jdbcTemplate(DataSource ds) {
            return new JdbcTemplate(ds);
        }

        @Bean
        public PlatformTransactionManager txManager(DataSource ds) {
            return new DataSourceTransactionManager(ds);
        }

        @Bean
        public AccountsService accountsService(JdbcTemplate jt, org.springframework.context.ApplicationEventPublisher publisher) {
            return new AccountsService(jt, publisher);
        }

        @Bean
        public TransferService transferService(AccountsService accounts, JdbcTemplate jt) {
            return new TransferService(accounts, jt);
        }
    }

    /** 账户服务：读写余额，演示回滚规则。 */
    public static class AccountsService {

        private final JdbcTemplate jt;
        private final ApplicationEventPublisher publisher;

        AccountsService(JdbcTemplate jt, ApplicationEventPublisher publisher) {
            this.jt = jt;
            this.publisher = publisher;
        }

        public BigDecimal balance(Long userId) {
            return jt.queryForObject("SELECT balance FROM account WHERE id = ?", BigDecimal.class, userId);
        }

        /** 正常提交，并发布领域事件（供 AFTER_COMMIT 监听器观察）。 */
        @Transactional
        public BigDecimal deposit(Long userId, BigDecimal amount) {
            jt.update("UPDATE account SET balance = balance + ? WHERE id = ?", amount, userId);
            publisher.publishEvent("deposit:" + userId + ":" + amount);
            return balance(userId);
        }

        /** 抛 RuntimeException → 自动回滚。 */
        @Transactional
        public BigDecimal depositAndFail(Long userId, BigDecimal amount) {
            jt.update("UPDATE account SET balance = balance + ? WHERE id = ?", amount, userId);
            throw new IllegalStateException("boom");
        }

        /** 抛受检异常 → 默认不回滚。 */
        @Transactional
        public BigDecimal depositAndFailChecked(Long userId, BigDecimal amount) throws Exception {
            jt.update("UPDATE account SET balance = balance + ? WHERE id = ?", amount, userId);
            throw new Exception("checked");
        }

        /** rollbackFor：受检异常也回滚。 */
        @Transactional(rollbackFor = Exception.class)
        public BigDecimal depositRollbackFor(Long userId, BigDecimal amount) throws Exception {
            jt.update("UPDATE account SET balance = balance + ? WHERE id = ?", amount, userId);
            throw new Exception("checked-rollback");
        }

        /** 只读事务（H2 下仅语义提示）。 */
        @Transactional(readOnly = true)
        public BigDecimal readBalance(Long userId) {
            return balance(userId);
        }

        /**
         * self-invocation：同类内部调用 deposit 不经代理，deposit 的 @Transactional 不生效
         * （外层无事务时 deposit 的写直接自动提交）。
         */
        @Transactional
        public BigDecimal depositViaSelf(Long userId, BigDecimal amount) {
            return deposit(userId, amount);
        }

        /** 内层标记 rollback-only（REQUIRED 参与外层事务）。 */
        @Transactional
        public void markRollbackOnly() {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }

        /** REQUIRES_NEW：独立物理事务，内层提交不影响外层。 */
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public BigDecimal requiresNewDeposit(Long userId, BigDecimal amount) {
            jt.update("UPDATE account SET balance = balance + ? WHERE id = ?", amount, userId);
            return balance(userId);
        }

        /** NESTED：基于 savepoint 的嵌套事务。 */
        @Transactional(propagation = Propagation.NESTED)
        public BigDecimal nestedDeposit(Long userId, BigDecimal amount) {
            jt.update("UPDATE account SET balance = balance + ? WHERE id = ?", amount, userId);
            return balance(userId);
        }

        /** 外层回滚时内层 savepoint 一起回滚。 */
        @Transactional
        public BigDecimal nestedThenFail(Long userId, BigDecimal amount) {
            nestedDeposit(userId, amount);
            throw new IllegalStateException("outer fail");
        }
    }

    /** 转账服务：模拟跨账户转账 + self-invocation。 */
    public static class TransferService {

        private final AccountsService accounts;
        private final JdbcTemplate jt;

        TransferService(AccountsService accounts, JdbcTemplate jt) {
            this.accounts = accounts;
            this.jt = jt;
        }

        @Transactional
        public BigDecimal transfer(Long from, Long to, BigDecimal amount) {
            accounts.deposit(from, amount.negate());
            accounts.deposit(to, amount);
            return accounts.balance(from);
        }

        /** REQUIRED 内层 rollback-only → 外层提交时抛 UnexpectedRollbackException。 */
        @Transactional
        public BigDecimal outerWithInnerRollbackOnly(Long userId) {
            accounts.deposit(userId, BigDecimal.ONE);
            accounts.markRollbackOnly();
            return accounts.balance(userId);
        }

        /** 外层回滚时内层 savepoint 一起回滚（跨 bean 调 acc.nestedDeposit，NESTED 生效）。 */
        @Transactional
        public BigDecimal nestedThenFail(Long userId, BigDecimal amount) {
            accounts.nestedDeposit(userId, amount);
            throw new IllegalStateException("outer fail");
        }

        /** 只读事务。 */
        @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
        public BigDecimal sumAll() {
            return jt.queryForObject("SELECT COALESCE(SUM(balance),0) FROM account", BigDecimal.class);
        }
    }

    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(Config.class)) {
            AccountsService acc = ctx.getBean(AccountsService.class);
            TransferService tr = ctx.getBean(TransferService.class);
            JdbcTemplate jt = ctx.getBean(JdbcTemplate.class);
            TransactionTemplate tt = new TransactionTemplate(ctx.getBean(PlatformTransactionManager.class));

            System.out.println("=== A. @Transactional 正常提交 ===");
            System.out.println("Alice 初始=" + acc.balance(1L));
            System.out.println("deposit 50 → " + acc.deposit(1L, new BigDecimal("50")));

            System.out.println("=== B. RuntimeException 自动回滚 ===");
            System.out.println("deposit 前=" + acc.balance(2L));
            try {
                acc.depositAndFail(2L, new BigDecimal("30"));
            } catch (IllegalStateException e) {
                System.out.println("caught " + e.getClass().getSimpleName() + ":" + e.getMessage());
            }
            System.out.println("deposit 后(已回滚)=" + acc.balance(2L));

            System.out.println("=== C. 受检异常默认不回滚 ===");
            System.out.println("deposit 前=" + acc.balance(3L));
            try {
                acc.depositAndFailChecked(3L, new BigDecimal("20"));
            } catch (Exception e) {
                System.out.println("caught " + e.getClass().getSimpleName());
            }
            System.out.println("deposit 后(未回滚)=" + acc.balance(3L));

            System.out.println("=== D. rollbackFor 受检异常也回滚 ===");
            System.out.println("deposit 前=" + acc.balance(3L));
            try {
                acc.depositRollbackFor(3L, new BigDecimal("20"));
            } catch (Exception e) {
                System.out.println("caught " + e.getClass().getSimpleName());
            }
            System.out.println("deposit 后(已回滚)=" + acc.balance(3L));

            System.out.println("=== E. 跨账户转账（REQUIRED 参与外层事务）===");
            System.out.println("transfer 前 Alice=" + acc.balance(1L) + " Bob=" + acc.balance(2L));
            System.out.println("transfer 50 → Alice 余额=" + tr.transfer(1L, 2L, new BigDecimal("50")));
            System.out.println("transfer 后 Alice=" + acc.balance(1L) + " Bob=" + acc.balance(2L));

            System.out.println("=== F. REQUIRES_NEW 独立事务 ===");
            System.out.println("before=" + acc.balance(3L));
            System.out.println("REQUIRES_NEW deposit 10 → " + acc.requiresNewDeposit(3L, new BigDecimal("10")));

            System.out.println("=== G. NESTED savepoint ===");
            System.out.println("nested deposit 5 → " + acc.nestedDeposit(1L, new BigDecimal("5")));
            System.out.println("before nested-then-fail Alice=" + acc.balance(1L));
            try {
                tr.nestedThenFail(1L, new BigDecimal("5"));
            } catch (IllegalStateException e) {
                System.out.println("caught outer fail");
            }
            System.out.println("after nested-then-fail Alice(已回滚)=" + acc.balance(1L));

            System.out.println("=== H. rollback-only 导致 UnexpectedRollbackException ===");
            System.out.println("before=" + acc.balance(2L));
            try {
                tr.outerWithInnerRollbackOnly(2L);
            } catch (Exception e) {
                System.out.println("caught " + e.getClass().getName() + ": " + e.getMessage());
            }
            System.out.println("after=" + acc.balance(2L));

            System.out.println("=== I. TransactionTemplate 编程式事务 ===");
            BigDecimal before = acc.balance(2L);
            BigDecimal v = tt.execute((TransactionCallback<BigDecimal>) status -> {
                acc.deposit(2L, new BigDecimal("7"));
                return acc.balance(2L);
            });
            System.out.println("编程式: before=" + before + " after=" + v);

            System.out.println("=== I2. self-invocation 事务失效 ===");
            System.out.println("before=" + acc.balance(1L));
            // 外层 @Transactional 生效，但内部 deposit 的 @Transactional 被绕过（同类内部调用不经代理）
            System.out.println("depositViaSelf +1 → " + acc.depositViaSelf(1L, new BigDecimal("1")));
            System.out.println("after=" + acc.balance(1L));

            System.out.println("=== J. @TransactionalEventListener AFTER_COMMIT ===");
            System.out.println("before eventCount=" + eventCount + " lastEvent=" + lastEvent);
            acc.deposit(1L, new BigDecimal("1"));
            System.out.println("after eventCount=" + eventCount + " lastEvent=" + lastEvent);

            System.out.println("=== K. readOnly 与汇总 ===");
            System.out.println("Alice 只读余额=" + acc.readBalance(1L));
            System.out.println("全部用户汇总=" + tr.sumAll());
            List<java.util.Map<String, Object>> rows = jt.queryForList("SELECT id, name, balance FROM account ORDER BY id");
            rows.forEach(r -> System.out.println("  row=" + r));
        }
    }
}
