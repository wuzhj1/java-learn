package corelab;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;
/** ThreadLocal 隔离 + ReentrantLock/synchronized 对比。 */
public class LockThreadLocalDemo {
    static final int THREADS = 8;
    static final int OPS = 1_000_000;

    public static void main(String[] args) throws Exception {
        // 1) ThreadLocal 线程隔离
        System.out.println("=== 1. ThreadLocal 每个线程一份 ===");
        ThreadLocal<String> tl = ThreadLocal.withInitial(() -> "init");
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 1; i <= 3; i++) {
            final int id = i;
            new Thread(() -> {
                await(start);
                tl.set("thread-" + id);
                System.out.println("  " + Thread.currentThread().getName() + " 读到: " + tl.get());
            }, "T" + id).start();
        }
        start.countDown();
        Thread.sleep(100);

        // 2) ThreadLocal 内存泄漏: 线程池复用, key 强引用导致 value 泄漏
        System.out.println("\n=== 2. ThreadLocal 内存泄漏原理 ===");
        System.out.println("  ThreadLocal 内部: Thread 持有 ThreadLocalMap, key 是 ThreadLocal(弱引用), value 是强引用");
        System.out.println("  -> 线程池线程长期存活, 若 key 被 GC, value 无法访问但仍被线程引用 => 泄漏");
        System.out.println("  解决: 用完后 finally { tl.remove(); }");

        // 3) synchronized 与 ReentrantLock 吞吐对比
        System.out.println("\n=== 3. synchronized vs ReentrantLock (" + THREADS + "线程 x " + OPS + "次 ++) ===");
        Object lock = new Object();
        int[] syn = {0};
        CountDownLatch s1 = new CountDownLatch(1), d1 = new CountDownLatch(THREADS);
        long t0 = System.nanoTime();
        for (int i = 0; i < THREADS; i++) new Thread(() -> {
            await(s1);
            for (int j = 0; j < OPS; j++) synchronized (lock) { syn[0]++; }
            d1.countDown();
        }).start();
        s1.countDown(); d1.await();
        long synMs = (System.nanoTime() - t0) / 1_000_000;

        ReentrantLock rl = new ReentrantLock();
        int[] rel = {0};
        CountDownLatch s2 = new CountDownLatch(1), d2 = new CountDownLatch(THREADS);
        t0 = System.nanoTime();
        for (int i = 0; i < THREADS; i++) new Thread(() -> {
            await(s2);
            for (int j = 0; j < OPS; j++) { rl.lock(); try { rel[0]++; } finally { rl.unlock(); } }
            d2.countDown();
        }).start();
        s2.countDown(); d2.await();
        long relMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("  synchronized  : " + synMs + " ms, 值=" + syn[0]);
        System.out.println("  ReentrantLock : " + relMs + " ms, 值=" + rel[0]);

        // 4) 公平锁 vs 非公平锁 (观察获锁顺序)
        System.out.println("\n=== 4. 公平锁 vs 非公平锁 ===");
        ReentrantLock fair = new ReentrantLock(true);
        ReentrantLock unfair = new ReentrantLock(false);
        System.out.println("  公平锁 isFair=" + fair.isFair() + " 非公平锁 isFair=" + unfair.isFair());
        System.out.println("  公平锁: 等待线程按 FIFO 排队; 非公平锁: 新线程可插队(吞吐更高但可能饿死)");

        // 5) ReentrantLock 可重入
        System.out.println("\n=== 5. ReentrantLock 可重入 ===");
        ReentrantLock r = new ReentrantLock();
        r.lock();
        r.lock();
        System.out.println("  lock 两次, holdCount=" + r.getHoldCount() + ", 需 unlock " + r.getHoldCount() + " 次");
        r.unlock(); r.unlock();

        // 6) tryLock 超时
        System.out.println("\n=== 6. tryLock(timeout) 超时 ===");
        ReentrantLock busy = new ReentrantLock();
        Thread holder = new Thread(() -> {
            busy.lock();
            try { Thread.sleep(400); } catch (InterruptedException ignored) {}
            finally { busy.unlock(); }
        });
        holder.start();
        Thread.sleep(50); // 确保 holder 已持锁
        long st = System.nanoTime();
        boolean got = busy.tryLock(100, TimeUnit.MILLISECONDS);
        if (got) busy.unlock();
        System.out.println("  100ms 后 tryLock 返回 " + got + ", 耗时 " + (System.nanoTime() - st) / 1_000_000 + " ms (锁被另一线程持有, 预期 false)");
        holder.join();
    }

    static void await(CountDownLatch l) { try { l.await(); } catch (InterruptedException ignored) {} }
}
