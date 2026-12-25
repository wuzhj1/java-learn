package com.example.springlab.lab;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.aop.framework.Advised;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * AOP 实验：切点表达式、Advice 顺序、JDK 动态代理 vs CGLIB、self-invocation 失效。
 *
 * <p>运行：{@code java -cp <classpath> com.example.springlab.lab.AopLab}
 */
public class AopLab {

    static final List<String> LOG = new ArrayList<>();

    /** 切面：记录进入/返回/异常/环绕耗时。 */
    @Aspect
    public static class TimingAspect {

        // 命名切点：匹配 lab 包下所有公开方法（排除切面自身与配置类的 @Bean 工厂方法）
        @Pointcut("execution(public * com.example.springlab.lab..*(..)) && !within(com.example.springlab.lab.AopLab$TimingAspect) && !within(com.example.springlab.lab.AopLab$Config)")
        public void labMethods() {
        }

        // 另一切点：标注了 @MyTracable 的方法
        @Pointcut("@annotation(com.example.springlab.lab.MyTraceable)")
        public void traced() {
        }

        @Before("labMethods() && !traced()")
        public void before() {
            LOG.add("before");
        }

        @Around("traced()")
        public Object around(ProceedingJoinPoint pjp) throws Throwable {
            LOG.add("around:start:" + pjp.getSignature().getName());
            long t0 = System.nanoTime();
            try {
                Object r = pjp.proceed();
                LOG.add("around:end:" + pjp.getSignature().getName() + ":" + ((System.nanoTime() - t0) / 1_000_000) + "ms");
                return r;
            } catch (Throwable ex) {
                LOG.add("around:throw:" + ex.getClass().getSimpleName());
                throw ex;
            }
        }

        @AfterReturning(pointcut = "labMethods()", returning = "result")
        public void afterReturning(Object result) {
            LOG.add("afterReturning:" + result);
        }

        @AfterThrowing(pointcut = "labMethods()", throwing = "ex")
        public void afterThrowing(Exception ex) {
            LOG.add("afterThrowing:" + ex.getClass().getSimpleName());
        }
    }

    /** 业务组件：实现接口（AOP 走 JDK 动态代理）；两个方法都被切点命中。 */
    @Service
    public static class CalculatorImpl implements Calculator {
        public int add(int a, int b) {
            LOG.add("calc:add");
            return a + b;
        }

        @MyTraceable
        public int slowAdd(int a, int b) throws InterruptedException {
            LOG.add("calc:slowAdd");
            Thread.sleep(50);
            return a + b;
        }

        public int divide(int a, int b) {
            LOG.add("calc:divide");
            return a / b;
        }
    }

    /** 无接口的组件，验证 CGLIB 代理。 */
    @Service
    public static class Greeter {
        public String greet(String name) {
            LOG.add("greeter:greet");
            return "hello " + name;
        }
    }

    /** self-invocation：内部方法调用不走代理。 */
    @Service
    public static class SelfCaller {
        public String outer() {
            LOG.add("self:outer");
            return inner(); // 同类内部调用：不走代理，@MyTraceable 不生效
        }

        @MyTraceable
        public String inner() {
            LOG.add("self:inner");
            return "inner";
        }
    }

    @Configuration
    @EnableAspectJAutoProxy
    public static class Config {
        @Bean
        public TimingAspect timingAspect() {
            return new TimingAspect();
        }

        @Bean
        public Calculator calculator() {
            return new CalculatorImpl();
        }

        @Bean
        public Greeter greeter() {
            return new Greeter();
        }

        @Bean
        public SelfCaller selfCaller() {
            return new SelfCaller();
        }
    }

    public static void main(String[] args) throws Exception {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(Config.class)) {
            Calculator calc = ctx.getBean(Calculator.class);
            Greeter greeter = ctx.getBean(Greeter.class);
            SelfCaller self = ctx.getBean(SelfCaller.class);
            System.out.println("=== A. 代理类型 ===");
            // CalculatorImpl 实现了接口 → JDK 动态代理；Greeter 无接口 → CGLIB
            System.out.println("Calculator is JDK-proxy: " + (calc instanceof java.lang.reflect.Proxy));
            System.out.println("Calculator is Advised: " + (calc instanceof Advised));
            System.out.println("Calculator proxy class: " + calc.getClass().getSimpleName());
            System.out.println("Greeter is JDK-proxy: " + ((Object) greeter instanceof java.lang.reflect.Proxy));
            System.out.println("Greeter proxy class: " + greeter.getClass().getSimpleName());

            System.out.println("=== B. @Before + @AfterReturning 顺序 ===");
            LOG.clear();
            int r = calc.add(3, 4);
            System.out.println("add(3,4)=" + r);
            System.out.println("log=" + LOG);

            System.out.println("=== C. @Around + @MyTraceable 环绕 ===");
            LOG.clear();
            int s = calc.slowAdd(2, 5);
            System.out.println("slowAdd(2,5)=" + s);
            System.out.println("log=" + LOG);

            System.out.println("=== D. @AfterThrowing 异常切点 ===");
            LOG.clear();
            try {
                calc.divide(1, 0);
            } catch (ArithmeticException e) {
                System.out.println("caught ArithmeticException");
            }
            System.out.println("log=" + LOG);

            System.out.println("=== E. CGLIB 代理 ===");
            System.out.println("greeter.greet(\"world\")=" + greeter.greet("world"));

            System.out.println("=== F. self-invocation 失效 ===");
            LOG.clear();
            // outer() 被代理拦截，但内部 this.inner() 不走代理，@MyTraceable 不触发
            System.out.println("self.outer()=" + self.outer());
            System.out.println("log=" + LOG);
            LOG.clear();
            // 直接从代理调用 inner()，@MyTraceable 生效
            System.out.println("self.inner()=" + self.inner());
            System.out.println("log=" + LOG);

            System.out.println("=== G. 从上下文拿原始目标 ===");
            System.out.println("target class: " + ((Advised) calc).getTargetSource().getTarget().getClass().getSimpleName());
        }
    }
}
