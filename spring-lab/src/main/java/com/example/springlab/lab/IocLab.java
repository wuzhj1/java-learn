package com.example.springlab.lab;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Scope;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.beans.factory.config.BeanPostProcessor;

import java.util.Arrays;

/**
 * 实验 1：IoC 容器核心。
 *
 * <p>演示：Bean 定义（@Bean）、依赖注入（构造器/Setter/字段）、作用域（singleton/prototype）、
 * 生命周期回调（@PostConstruct/InitializingBean/@PreDestroy/DisposableBean）、BeanPostProcessor、
 * @Value + 属性源、@Primary、@Lazy、循环依赖（构造器注入失败 vs Setter 注入成功）、容器感知。
 *
 * <p>全部 Bean 通过 {@code @Bean} 显式注册（不用 {@code @ComponentScan}，避免扫描范围歧义）。
 */
public class IocLab {

    public static void main(String[] args) {
        System.out.println("========== spring-lab / IocLab ==========");

        // ---------- 1. Bean 定义与三种注入方式 ----------
        System.out.println("\n--- 1. Bean 定义与注入 ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(IocConfig.class)) {
            String[] names = Arrays.stream(ctx.getBeanDefinitionNames()).sorted().toArray(String[]::new);
            System.out.println("bean 定义数量: " + names.length);
            System.out.println("bean 名(排序): " + Arrays.toString(names));

            OrderService order = ctx.getBean(OrderService.class);
            System.out.println("OrderService(构造器注入) -> " + order.describe());

            CustomerService customer = ctx.getBean(CustomerService.class);
            System.out.println("CustomerService(Setter 注入) -> " + customer.describe());

            TagService tag = ctx.getBean(TagService.class);
            System.out.println("TagService(字段注入) -> " + tag.describe());

            // @Primary
            PaymentGateway primary = ctx.getBean(PaymentGateway.class);
            System.out.println("getBean(PaymentGateway) 命中 @Primary -> " + primary.name());
            System.out.println("同类型全部 Bean: " + Arrays.stream(ctx.getBeanNamesForType(PaymentGateway.class)).sorted().toList());
        }

        // ---------- 2. 作用域 ----------
        System.out.println("\n--- 2. 作用域 singleton vs prototype ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(IocConfig.class)) {
            Object s1 = ctx.getBean("widgetSingleton");
            Object s2 = ctx.getBean("widgetSingleton");
            System.out.println("singleton: 两次 getBean 同一实例? " + (s1 == s2));
            Object p1 = ctx.getBean("widgetPrototype");
            Object p2 = ctx.getBean("widgetPrototype");
            System.out.println("prototype: 两次 getBean 同一实例? " + (p1 == p2));
        }

        // ---------- 3. @Value 与属性源 ----------
        System.out.println("\n--- 3. @Value 与属性源 ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(IocConfig.class)) {
            AppInfo info = ctx.getBean(AppInfo.class);
            System.out.println("AppInfo: name=" + info.name() + ", port=" + info.port() + ", host=" + info.host());
        }

        // ---------- 4. 生命周期回调 ----------
        System.out.println("\n--- 4. 生命周期回调顺序 ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(IocConfig.class)) {
            System.out.println("LifecycleWidget 回调序列: " + LifecycleWidget.sequence());
        }
        System.out.println("(容器关闭后) LifecycleWidget 回调序列: " + LifecycleWidget.sequence());

        // ---------- 5. BeanPostProcessor ----------
        System.out.println("\n--- 5. BeanPostProcessor ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(IocConfig.class)) {
            System.out.println("PostProcessedWidget 就绪");
        }

        // ---------- 6. 循环依赖：构造器注入失败 ----------
        System.out.println("\n--- 6a. 循环依赖(构造器注入, 预期失败) ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(CircularCtorConfig.class)) {
            System.out.println("竟然成功? 不该发生");
        } catch (Exception e) {
            System.out.println("失败 -> " + rootMessage(e));
        }

        // ---------- 7. 循环依赖：Setter 注入成功 ----------
        System.out.println("\n--- 6b. 循环依赖(Setter 注入, 预期成功) ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(CircularSetterConfig.class)) {
            SetterA a = ctx.getBean(SetterA.class);
            System.out.println("A.b -> " + a.getB().getClass().getSimpleName()
                    + "; B.a -> " + a.getB().getA().getClass().getSimpleName());
        }

        // ---------- 8. @Lazy ----------
        System.out.println("\n--- 7. @Lazy ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(LazyConfig.class)) {
            System.out.println("容器创建完成，LazyWidget 尚未实例化");
            ctx.getBean("lazyWidget");
            System.out.println("显式 getBean 后完成");
        }

        // ---------- 9. 容器感知 ----------
        System.out.println("\n--- 8. 容器感知(ApplicationContextAware) ---");
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(IocConfig.class)) {
            AwareWidget aware = ctx.getBean(AwareWidget.class);
            System.out.println("拿到 ApplicationContext? " + (aware.getApplicationContext() != null)
                    + "; 与容器同源? " + (aware.getApplicationContext() == ctx));
        }
    }

    private static String rootMessage(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t.getClass().getSimpleName() + ": " + t.getMessage();
    }

    // ===================== 配置类 =====================

    @Configuration
    static class IocConfig {

        @Bean
        static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
            return new PropertySourcesPlaceholderConfigurer();
        }

        @Bean
        OrderService orderService(InventoryService inventory) {
            return new OrderService(inventory);
        }

        @Bean
        InventoryService inventoryService() {
            return new InventoryService();
        }

        @Bean
        CustomerService customerService(Notifier notifier) {
            CustomerService c = new CustomerService();
            c.setNotifier(notifier);
            return c;
        }

        @Bean
        Notifier notifier() {
            return new Notifier();
        }

        @Bean
        TagService tagService(RegionProvider region) {
            TagService t = new TagService();
            t.region = region;
            return t;
        }

        @Bean
        RegionProvider regionProvider() {
            return new RegionProvider("cn");
        }

        @Bean
        @Primary
        PaymentGateway alipayGateway() {
            return () -> "Alipay";
        }

        @Bean
        PaymentGateway wechatGateway() {
            return () -> "Wechat";
        }

        @Bean("widgetSingleton")
        @Scope("singleton")
        Widget widgetSingleton() {
            System.out.println("   [IocConfig.widgetSingleton()] 实例化");
            return new Widget("singleton");
        }

        @Bean("widgetPrototype")
        @Scope("prototype")
        Widget widgetPrototype() {
            System.out.println("   [IocConfig.widgetPrototype()] 实例化");
            return new Widget("prototype");
        }

        @Bean
        AppInfo appInfo() {
            return new AppInfo();
        }

        @Bean
        LifecycleWidget lifecycleWidget() {
            return new LifecycleWidget();
        }

        @Bean
        PostProcessedWidget postProcessedWidget() {
            return new PostProcessedWidget();
        }

        @Bean
        AwareWidget awareWidget() {
            return new AwareWidget();
        }

        @Bean
        static LifecycleLogBpp lifecycleLogBpp() {
            return new LifecycleLogBpp();
        }
    }

    @Configuration
    static class CircularCtorConfig {
        @Bean
        CircularA circularA(CircularB b) {
            return new CircularA(b);
        }

        @Bean
        CircularB circularB(CircularA a) {
            return new CircularB(a);
        }
    }

    @Configuration
    static class CircularSetterConfig {
        @Bean
        SetterA setterA() {
            return new SetterA();
        }

        @Bean
        SetterB setterB() {
            return new SetterB();
        }
    }

    @Configuration
    static class LazyConfig {
        @Bean("lazyWidget")
        @Lazy
        Widget lazyWidget() {
            System.out.println("   [LazyConfig.lazyWidget()] 实例化(真正发生)");
            return new Widget("lazy");
        }
    }

    // ===================== 业务类型 =====================

    static class OrderService {
        private final InventoryService inventory;

        OrderService(InventoryService inventory) {
            this.inventory = inventory;
        }

        String describe() {
            return "OrderService -> " + inventory.getClass().getSimpleName();
        }
    }

    static class InventoryService {
    }

    static class CustomerService {
        private Notifier notifier;

        void setNotifier(Notifier notifier) {
            this.notifier = notifier;
        }

        String describe() {
            return "CustomerService.notifier 已注入? " + (notifier != null);
        }
    }

    static class Notifier {
    }

    static class TagService {
        RegionProvider region;

        String describe() {
            return "TagService.region = " + (region != null ? region.code : "null");
        }
    }

    static class RegionProvider {
        final String code;

        RegionProvider(String code) {
            this.code = code;
        }
    }

    @FunctionalInterface
    interface PaymentGateway {
        String name();
    }

    static class Widget {
        final String kind;

        Widget(String kind) {
            this.kind = kind;
        }
    }

    static class AppInfo {
        @Value("${app.name:spring-lab}")
        String name;

        @Value("${server.port:8080}")
        String port;

        @Value("#{systemProperties['user.home']}")
        String host;

        String name() {
            return name;
        }

        String port() {
            return port;
        }

        String host() {
            return host;
        }
    }

    static class LifecycleWidget implements InitializingBean, DisposableBean {
        private static final java.util.List<String> LOG = new java.util.ArrayList<>();

        @PostConstruct
        void init() {
            LOG.add("@PostConstruct");
            System.out.println("   [LifecycleWidget] @PostConstruct");
        }

        @Override
        public void afterPropertiesSet() {
            LOG.add("InitializingBean.afterPropertiesSet");
            System.out.println("   [LifecycleWidget] afterPropertiesSet");
        }

        @PreDestroy
        void destroyHook() {
            LOG.add("@PreDestroy");
            System.out.println("   [LifecycleWidget] @PreDestroy");
        }

        @Override
        public void destroy() {
            LOG.add("DisposableBean.destroy");
            System.out.println("   [LifecycleWidget] destroy");
        }

        static java.util.List<String> sequence() {
            return java.util.List.copyOf(LOG);
        }
    }

    static class PostProcessedWidget {
        PostProcessedWidget() {
            System.out.println("   [PostProcessedWidget] 构造完成");
        }
    }

    static class LifecycleLogBpp implements BeanPostProcessor {
        @Override
        public Object postProcessBeforeInitialization(Object bean, String beanName) {
            if (bean instanceof PostProcessedWidget) {
                System.out.println("   [BeanPostProcessor] beforeInitialization: " + beanName);
            }
            return bean;
        }

        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) {
            if (bean instanceof PostProcessedWidget) {
                System.out.println("   [BeanPostProcessor] afterInitialization: " + beanName);
            }
            return bean;
        }
    }

    static class CircularA {
        final CircularB b;

        CircularA(CircularB b) {
            this.b = b;
        }
    }

    static class CircularB {
        final CircularA a;

        CircularB(CircularA a) {
            this.a = a;
        }
    }

    static class SetterA {
        private SetterB b;

        @Autowired
        void setB(SetterB b) {
            this.b = b;
        }

        SetterB getB() {
            return b;
        }
    }

    static class SetterB {
        private SetterA a;

        @Autowired
        void setA(SetterA a) {
            this.a = a;
        }

        SetterA getA() {
            return a;
        }
    }

    static class AwareWidget implements ApplicationContextAware {
        private ApplicationContext applicationContext;

        @Override
        public void setApplicationContext(ApplicationContext applicationContext) {
            this.applicationContext = applicationContext;
        }

        ApplicationContext getApplicationContext() {
            return applicationContext;
        }
    }

}
