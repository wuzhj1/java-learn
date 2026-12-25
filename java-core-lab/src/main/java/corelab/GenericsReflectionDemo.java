package corelab;

import java.lang.reflect.*;
import java.lang.annotation.*;
import java.util.*;

/** 泛型擦除 + 反射 + 动态代理 实测。 */
public class GenericsReflectionDemo {
    // 带泛型的类型, 用于演示擦除
    static class Box<T> {}
    static class IntBox extends Box<Integer> {}
    static class StrBox extends Box<String> {}

    // 需要类型信息的接口
    interface Named { String name(); }

    // 自定义注解 (运行期保留, 可用反射读取)
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Column {
        String name() default "";
        int scale() default 0;
    }

    static class Money {
        @Column(name = "amount") double amount;
        @Column(name = "currency") String currency;
    }

    public static void main(String[] args) throws Exception {
        // 1) 泛型擦除: 运行期类型相同
        System.out.println("=== 1. 泛型擦除 ===");
        System.out.println("  IntBox.class == StrBox.class.getGenericSuperclass()? 对比:");
        System.out.println("  IntBox 的原始超类: " + IntBox.class.getSuperclass());
        System.out.println("  StrBox 的原始超类: " + StrBox.class.getSuperclass());
        System.out.println("  IntBox.getGenericSuperclass(): " + IntBox.class.getGenericSuperclass());
        System.out.println("  StrBox.getGenericSuperclass(): " + StrBox.class.getGenericSuperclass());
        System.out.println("  -> 原始超类都是 Box (无类型参数), 只有 getGenericSuperclass 保留 Integer/String");

        // 2) 擦除导致运行时异常
        System.out.println("\n=== 2. 擦除导致的运行时限制 ===");
        try {
            List<Integer> li = new ArrayList<>();
            li.getClass().getMethod("add", Object.class).invoke(li, "not-an-int"); // 绕过编译期检查
            System.out.println("  add 成功, 列表: " + li);
            int i = li.get(0); // 编译期是 Integer, 运行期其实是 String -> 抛 ClassCastException
        } catch (ClassCastException e) {
            System.out.println("  运行期抛异常: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("  运行期抛异常: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }

        // 3) 反射读取注解
        System.out.println("\n=== 3. 反射读取 @Column 注解 ===");
        for (Field f : Money.class.getDeclaredFields()) {
            Column c = f.getAnnotation(Column.class);
            System.out.println("  字段 " + f.getName() + " -> @Column(name=\"" + c.name() + "\", scale=" + c.scale() + ")");
        }

        // 4) 动态代理: JDK 动态代理只能代理接口
        System.out.println("\n=== 4. JDK 动态代理(仅接口) ===");
        Named proxy = (Named) Proxy.newProxyInstance(
                Named.class.getClassLoader(),
                new Class[]{Named.class},
                (p, method, a) -> "proxy-of-" + method.getName());
        System.out.println("  proxy.name() = " + proxy.name());
        System.out.println("  proxy 类型: " + proxy.getClass().getName());

        // 5) 动态代理对非接口类会失败
        System.out.println("\n=== 5. 动态代理不能代理具体类 ===");
        try {
            Proxy.newProxyInstance(Money.class.getClassLoader(), new Class[]{Money.class},
                    (p, m, a) -> null);
        } catch (IllegalArgumentException e) {
            System.out.println("  IllegalArgumentException: " + e.getMessage());
        }
    }
}
