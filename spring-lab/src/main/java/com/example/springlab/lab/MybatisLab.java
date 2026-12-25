package com.example.springlab.lab;

import com.example.springlab.domain.Account;
import com.example.springlab.mapper.AccountMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MyBatis 实验：{@code #{} vs ${}}、动态 SQL、resultMap、useGeneratedKeys、
 * 一级/二级缓存、批量插入。
 *
 * <p>独立 {@link AnnotationConfigApplicationContext}，自带 {@code main}。
 * 用 {@code @MapperScan} + 手写 {@link SqlSessionFactory}（mapper XML 在
 * {@code classpath:mapper/*.xml}），H2 内存库执行 {@code schema.sql/data.sql}。
 */
public class MybatisLab {

    @Configuration
    @MapperScan("com.example.springlab.mapper")
    public static class Config {

        @Bean
        public DataSource dataSource() {
            return new EmbeddedDatabaseBuilder()
                    .setType(EmbeddedDatabaseType.H2)
                    .setName("mybatislab")
                    .addScript("classpath:schema.sql")
                    .addScript("classpath:data.sql")
                    .build();
        }

        @Bean
        public SqlSessionFactory sqlSessionFactory(DataSource ds) throws Exception {
            SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
            factory.setDataSource(ds);
            factory.setTypeAliasesPackage("com.example.springlab.domain");
            factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                    .getResources("classpath:mapper/*.xml"));
            org.apache.ibatis.session.Configuration cfg = new org.apache.ibatis.session.Configuration();
            cfg.setMapUnderscoreToCamelCase(true);
            cfg.setCacheEnabled(true);
            cfg.setLocalCacheScope(org.apache.ibatis.session.LocalCacheScope.SESSION);
            factory.setConfiguration(cfg);
            return factory.getObject();
        }
    }

    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext ctx =
                     new AnnotationConfigApplicationContext(Config.class)) {
            AccountMapper mapper = ctx.getBean(AccountMapper.class);

            // 1. findAll 走二级缓存（首次查询进缓存）
            System.out.println("=== 1. findAll (二级缓存, 首次) ===");
            List<Account> all = mapper.findAll();
            System.out.println("rows=" + all.size() + " -> " + all);

            // 2. resultType 自动映射（map-underscore-to-camel-case）
            System.out.println("=== 2. findById(1) resultType ===");
            System.out.println(mapper.findById(1L));

            // 3. #{} 参数占位符（防注入）
            System.out.println("=== 3. findByName #{name} ===");
            System.out.println(mapper.findByName("Alice"));

            // 4. ${} 字符串拼接（注入风险演示：传入 "' OR 1=1 --" 会查出全部行）
            System.out.println("=== 4. findByNameLikeInject ${name} ===");
            System.out.println("normal -> " + mapper.findByNameLikeInject("li"));
            try {
                List<Account> injected = mapper.findByNameLikeInject("' OR '1'='1");
                System.out.println("injected -> " + injected.size() + " rows (SQL 注入生效, 仅教学)");
            } catch (Exception e) {
                System.out.println("injected failed: " + e.getMessage());
            }

            // 5. 动态 SQL if + where（去前导 AND）
            System.out.println("=== 5. search if/where ===");
            System.out.println("name=Bob -> " + mapper.search("Bob", null));
            System.out.println("min=150 -> " + mapper.search(null, new BigDecimal("150")));
            System.out.println("both null -> " + mapper.search(null, null));

            // 6. choose/when/otherwise
            System.out.println("=== 6. searchByOrder choose ===");
            System.out.println("byIdDesc -> " + mapper.searchByOrder("byIdDesc"));
            System.out.println("byBalance -> " + mapper.searchByOrder("byBalance"));
            System.out.println("other -> " + mapper.searchByOrder("other"));

            // 7. foreach 批量 IN
            System.out.println("=== 7. findByIds foreach ===");
            System.out.println(mapper.findByIds(Arrays.asList(1L, 3L)));

            // 8. useGeneratedKeys 回填主键
            System.out.println("=== 8. insert useGeneratedKeys ===");
            Account dave = new Account("Dave", new BigDecimal("400.00"));
            int ins = mapper.insert(dave);
            System.out.println("insert rows=" + ins + ", generated id=" + dave.getId());

            // 9. 批量插入 foreach
            System.out.println("=== 9. insertBatch ===");
            List<Account> batch = new ArrayList<>();
            for (int i = 1; i <= 3; i++) {
                batch.add(new Account("Batch" + i, new BigDecimal("1000").add(BigDecimal.valueOf(i))));
            }
            System.out.println("insertBatch rows=" + mapper.insertBatch(batch));

            // 10. 一级缓存（localCacheScope=SESSION）
            System.out.println("=== 10. 一级缓存 SESSION ===");
            Account c1 = mapper.findById(2L);
            Account c2 = mapper.findById(2L);
            System.out.println("two findById(2) same object=" + (c1 == c2)
                    + ", balance=" + c2.getBalance());
            mapper.updateBalance(2L, new BigDecimal("999.99"));
            Account c3 = mapper.findById(2L);
            System.out.println("after update, findById(2) again balance=" + c3.getBalance());

            // 11. 二级缓存跨会话：两个独立 SqlSession 都命中（同 Mapper 实例共享）
            System.out.println("=== 11. 二级缓存跨会话 ===");
            List<Account> s1 = mapper.findAll();
            List<Account> s2 = mapper.findAll();
            System.out.println("findAll twice rows=" + s1.size() + "/" + s2.size()
                    + " (第二次从二级缓存读)");

            // 12. 总数
            System.out.println("=== 12. total after insert ===");
            System.out.println("rows=" + mapper.findAll().size());

            System.out.println("MYBATIS-LAB-DONE");
        }
    }
}
