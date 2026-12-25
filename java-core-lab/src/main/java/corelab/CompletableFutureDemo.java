package corelab;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class CompletableFutureDemo {
    public static void main(String[] args) throws Exception {
        // 串行 + 异常恢复
        System.out.println("=== 1. supplyAsync -> thenApply -> exceptionally ===");
        String r = CompletableFuture.supplyAsync(() -> {
            System.out.println("  阶段1 线程 " + Thread.currentThread().getName());
            return 20;
        }).thenApply(x -> {
            System.out.println("  阶段2 线程 " + Thread.currentThread().getName());
            return x * 2;
        }).thenApply(x -> {
            System.out.println("  阶段3 线程 " + Thread.currentThread().getName());
            return "结果=" + x;
        }).exceptionally(e -> "异常: " + e.getMessage()).join();
        System.out.println("  最终: " + r);

        // 异步编排：两个任务并行后合并
        System.out.println("\n=== 2. thenCombine 两个异步任务合并 ===");
        CompletableFuture<Integer> a = CompletableFuture.supplyAsync(() -> { sleep(100); return 10; });
        CompletableFuture<Integer> b = CompletableFuture.supplyAsync(() -> { sleep(200); return 20; });
        int sum = a.thenCombine(b, Integer::sum).join();
        System.out.println("  a+b = " + sum);

        // 所有任务完成 allOf
        System.out.println("\n=== 3. allOf 等待全部 ===");
        CompletableFuture<Integer> f1 = CompletableFuture.supplyAsync(() -> { sleep(120); return 1; });
        CompletableFuture<Integer> f2 = CompletableFuture.supplyAsync(() -> { sleep(80); return 2; });
        CompletableFuture<Integer> f3 = CompletableFuture.supplyAsync(() -> { sleep(60); return 3; });
        CompletableFuture.allOf(f1, f2, f3).join();
        System.out.println("  f1=" + f1.join() + " f2=" + f2.join() + " f3=" + f3.join());

        // 任一完成 anyOf
        System.out.println("\n=== 4. anyOf 任一完成 ===");
        CompletableFuture<Object> any = CompletableFuture.anyOf(
                CompletableFuture.supplyAsync(() -> { sleep(150); return "slow"; }),
                CompletableFuture.supplyAsync(() -> { sleep(50); return "fast"; }));
        System.out.println("  先返回: " + any.join());

        // 自定义线程池
        System.out.println("\n=== 5. 自定义线程池 thenApplyAsync ===");
        ExecutorService pool = Executors.newFixedThreadPool(2, task -> new Thread(task, "cf-pool"));
        try {
            CompletableFuture<String> cf = CompletableFuture.supplyAsync(() -> {
                System.out.println("  源线程 " + Thread.currentThread().getName());
                return "x";
            }, pool).thenApplyAsync(v -> {
                System.out.println("  后续线程 " + Thread.currentThread().getName());
                return v + "y";
            }, pool);
            System.out.println("  结果: " + cf.join());
        } finally { pool.shutdown(); }

        // 超时 orTimeout
        System.out.println("\n=== 6. orTimeout 超时 ===");
        try {
            CompletableFuture.supplyAsync(() -> { sleep(3000); return "done"; })
                    .orTimeout(500, TimeUnit.MILLISECONDS).join();
        } catch (CompletionException e) {
            System.out.println("  预期超时: " + e.getCause());
        }
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
