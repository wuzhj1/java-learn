package corelab;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

public class ConcurrentCollectionsDemo {
    static final int THREADS = 8;
    static final int OPS = 1_000_000;

    public static void main(String[] args) throws Exception {
        // 1) ConcurrentHashMap.computeIfAbsent 原子性
        System.out.println("=== 1. ConcurrentHashMap.computeIfAbsent 原子性 ===");
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        AtomicLong fnCalls = new AtomicLong();
        CountDownLatch start1 = new CountDownLatch(1);
        CountDownLatch done1 = new CountDownLatch(THREADS);
        for (int i = 0; i < THREADS; i++) {
            new Thread(() -> {
                await(start1);
                map.computeIfAbsent("key", k -> {
                    fnCalls.incrementAndGet();
                    sleep(20);
                    return 1;
                });
                done1.countDown();
            }).start();
        }
        start1.countDown();
        done1.await();
        System.out.println("  参与线程=" + THREADS + ", map.size=" + map.size() + ", 映射函数实际调用次数=" + fnCalls.get());

        // 2) 多线程并发累加正确性 + 三种方案对比
        System.out.println("\n=== 2. " + THREADS + " 线程 x " + OPS + " 次累加: 正确性核对 ===");
        ConcurrentHashMap<Integer, Integer> cmap = new ConcurrentHashMap<>();
        CountDownLatch start2 = new CountDownLatch(1);
        CountDownLatch done2 = new CountDownLatch(THREADS);
        long t0 = System.nanoTime();
        for (int i = 0; i < THREADS; i++) new Thread(() -> {
            await(start2);
            for (int j = 0; j < OPS; j++) cmap.merge(1, 1, Integer::sum);
            done2.countDown();
        }).start();
        start2.countDown(); done2.await();
        System.out.println("  ConcurrentHashMap.merge: " + (System.nanoTime() - t0) / 1_000_000 + " ms, 结果=" + cmap.get(1));

        Object lock = new Object();
        HashMap<Integer, Integer> hmap = new HashMap<>();
        CountDownLatch start3 = new CountDownLatch(1);
        CountDownLatch done3 = new CountDownLatch(THREADS);
        t0 = System.nanoTime();
        for (int i = 0; i < THREADS; i++) new Thread(() -> {
            await(start3);
            for (int j = 0; j < OPS; j++) synchronized (lock) { hmap.merge(1, 1, Integer::sum); }
            done3.countDown();
        }).start();
        start3.countDown(); done3.await();
        System.out.println("  synchronized + HashMap : " + (System.nanoTime() - t0) / 1_000_000 + " ms, 结果=" + hmap.get(1));

        // 3) CopyOnWriteArrayList 写时复制
        System.out.println("\n=== 3. CopyOnWriteArrayList 写时复制 ===");
        CopyOnWriteArrayList<Integer> cow = new CopyOnWriteArrayList<>();
        cow.add(1); cow.add(2);
        Iterator<Integer> it = cow.iterator();
        cow.add(3); // 迭代期间修改
        StringBuilder sb = new StringBuilder();
        while (it.hasNext()) sb.append(it.next()).append(' ');
        System.out.println("  迭代器可见: " + sb + "| 实际列表: " + cow);

        // 4) LongAdder vs AtomicLong 吞吐对比
        System.out.println("\n=== 4. LongAdder vs AtomicLong (" + THREADS + " 线程 x " + OPS + ") ===");
        LongAdder adder = new LongAdder();
        CountDownLatch start4 = new CountDownLatch(1);
        CountDownLatch done4 = new CountDownLatch(THREADS);
        t0 = System.nanoTime();
        for (int i = 0; i < THREADS; i++) new Thread(() -> {
            await(start4);
            for (int j = 0; j < OPS; j++) adder.increment();
            done4.countDown();
        }).start();
        start4.countDown(); done4.await();
        long lAdderMs = (System.nanoTime() - t0) / 1_000_000;

        AtomicLong atomic = new AtomicLong();
        CountDownLatch start5 = new CountDownLatch(1);
        CountDownLatch done5 = new CountDownLatch(THREADS);
        t0 = System.nanoTime();
        for (int i = 0; i < THREADS; i++) new Thread(() -> {
            await(start5);
            for (int j = 0; j < OPS; j++) atomic.incrementAndGet();
            done5.countDown();
        }).start();
        start5.countDown(); done5.await();
        long atomicMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("  LongAdder : " + lAdderMs + " ms, sum=" + adder.sum());
        System.out.println("  AtomicLong: " + atomicMs + " ms, sum=" + atomic.get());
    }

    static void await(CountDownLatch l) { try { l.await(); } catch (InterruptedException ignored) {} }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) {} }
}
