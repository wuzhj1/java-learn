package corelab;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ThreadPoolDemo {
    public static void main(String[] args) throws Exception {
        // 1) 提交顺序与拒绝策略
        System.out.println("=== 1. corePoolSize=2 max=4 queue=2, 提交 8 个任务 ===");
        AtomicInteger seq = new AtomicInteger();
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                2, 4, 60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(2),
                r -> new Thread(r, "worker-" + seq.incrementAndGet()),
                new ThreadPoolExecutor.AbortPolicy());
        try {
            for (int i = 1; i <= 8; i++) {
                final int id = i;
                try {
                    pool.execute(() -> {
                        try { Thread.sleep(200); } catch (InterruptedException ignored) {}
                        System.out.println("  任务 " + id + " 在 " + Thread.currentThread().getName() + " 执行, poolSize=" + pool.getPoolSize());
                    });
                    System.out.println("  提交任务 " + id + " -> poolSize=" + pool.getPoolSize() + " queue=" + pool.getQueue().size());
                } catch (RejectedExecutionException e) {
                    System.out.println("  提交任务 " + id + " -> 被拒绝(RejectedExecutionException), poolSize=" + pool.getPoolSize() + " queue=" + pool.getQueue().size());
                }
            }
        } finally {
            pool.shutdown();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
        System.out.println("=== 1 结束 ===");

        // 2) allowCoreThreadTimeOut 与非核心线程回收
        System.out.println("\n=== 2. allowCoreThreadTimeOut(true), keepAlive=1s ===");
        ThreadPoolExecutor pool2 = new ThreadPoolExecutor(2, 4, 1, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>());
        pool2.allowCoreThreadTimeOut(true);
        for (int i = 0; i < 4; i++) pool2.execute(() -> {
            try { Thread.sleep(50); } catch (InterruptedException ignored) {}
        });
        System.out.println("  提交后 poolSize=" + pool2.getPoolSize());
        Thread.sleep(2500);
        System.out.println("  空闲 2.5s 后 poolSize=" + pool2.getPoolSize() + " (核心线程也超时回收)");
        pool2.shutdown();

        // 3) 固定大小 newFixedThreadPool 与无界队列（对比）
        System.out.println("\n=== 3. Executors.newFixedThreadPool(3), 无界队列 ===");
        ExecutorService fixed = Executors.newFixedThreadPool(3);
        try {
            for (int i = 0; i < 10; i++) fixed.execute(() -> System.out.println("  " + Thread.currentThread().getName()));
        } finally { fixed.shutdown(); }

        // 4) 单线程顺序执行
        System.out.println("\n=== 4. newSingleThreadExecutor 顺序执行 ===");
        ExecutorService single = Executors.newSingleThreadExecutor();
        try {
            for (int i = 0; i < 5; i++) single.execute(() -> System.out.println("  " + Thread.currentThread().getName()));
        } finally { single.shutdown(); }
    }
}
