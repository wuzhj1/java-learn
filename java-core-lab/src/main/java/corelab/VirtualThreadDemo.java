package corelab;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.lang.management.ManagementFactory;

/** 虚拟线程 (JEP 444) 与平台线程对比。 */
public class VirtualThreadDemo {
    public static void main(String[] args) throws Exception {
        // 1) 大量虚拟线程: 每个任务模拟 100ms IO 等待
        System.out.println("=== 1. 10000 个虚拟线程, 每个模拟 100ms IO ===");
        int n = 10_000;
        long t0 = System.nanoTime();
        AtomicInteger done = new AtomicInteger();
        try (var ex = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> fs = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                fs.add(ex.submit(() -> {
                    try { Thread.sleep(Duration.ofMillis(100)); } catch (InterruptedException ignored) {}
                    done.incrementAndGet();
                    return null;
                }));
            }
            for (Future<?> f : fs) f.get(30, TimeUnit.SECONDS);
        }
        System.out.println("  完成=" + done.get() + ", 耗时 " + (System.nanoTime() - t0) / 1_000_000 + " ms");
        System.out.println("  JVM 当前线程总数(含 carrier+平台): " + ManagementFactory.getThreadMXBean().getThreadCount());

        // 2) 同一规模用平台线程池会怎样? (演示排队, 不真跑)
        System.out.println("\n=== 2. 对比: 固定线程池的线程数上限 ===");
        System.out.println("  10000 个任务若用 newFixedThreadPool(200), 至少需要 " + (n / 200) + " 轮, 单轮 100ms -> 约 5 秒+");
        System.out.println("  虚拟线程由 JVM 调度到少量 carrier 线程上, 阻塞时让出, 因此能同时跑 10000 个");

        // 3) 虚拟线程阻塞时 carrier 释放
        System.out.println("\n=== 3. 虚拟线程调度器状态 ===");
        try (var ex = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 100; i++) ex.submit(() -> { Thread.sleep(Duration.ofSeconds(2)); return null; });
            Thread.sleep(500);
            System.out.println("  100 个虚拟线程都在 sleep(2s), 但活跃 carrier 线程极少");
            System.out.println("  (用 jcmd <pid> Thread.vthread_scheduler 可看到虚拟线程调度器统计)");
        }
    }

    static void sleepNoop() {}
}
