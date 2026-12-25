package corelab;

import java.util.*;
import java.util.stream.Stream;
import java.util.stream.IntStream;

public class CollectionsStreamDemo {
    public static void main(String[] args) {
        // 1) ArrayList 扩容规则（内部 Object[] 数组，默认初始容量 10）
        System.out.println("=== 1. ArrayList 扩容规则 ===");
        ArrayList<Integer> list = new ArrayList<>();
        System.out.println("  默认构造: 内部数组容量 0, 首次 add 扩容到 10, 之后按 1.5x 增长");
        System.out.println("  new ArrayList<>(n) 直接给容量 n (需手动确保不越界)");
        System.out.println("  扩容会 System.arraycopy 复制旧数组, 频繁扩容有代价 -> 预估容量 new ArrayList<>(1000)");

        // 2) HashMap 扩容与树化
        System.out.println("\n=== 2. HashMap 关键参数 ===");
        System.out.println("  默认初始容量 16, 默认负载因子 0.75, 阈值 = capacity * loadFactor");
        System.out.println("  new HashMap(initialCapacity) 会调用 tableSizeFor 取 >= cap 的 2 的幂");
        System.out.println("  链表节点 >= 8 且表长 >= 64 时树化; 树节点 <= 6 时还原为链表");
        System.out.println("  扩容时按 2x 翻倍, 元素要么留在原桶要么移到 oldCap+原位置");

        // 3) equals/hashCode 契约
        System.out.println("\n=== 3. equals 与 hashCode 契约 ===");
        Point p1 = new Point(1, 2), p2 = new Point(1, 2), p3 = new Point(3, 4);
        System.out.println("  p1.equals(p2)=" + p1.equals(p2) + " hashCode 相同=" + (p1.hashCode() == p2.hashCode())
                + " p1.equals(p3)=" + p1.equals(p3));
        PointRef ref = new PointRef(1, 2);
        System.out.println("  仅重写 equals 不改 hashCode: 放入 HashSet 后 contains 失败 -> " + containsBroken(ref));

        // 4) Stream 惰性求值
        System.out.println("\n=== 4. Stream 惰性求值 ===");
        List<Integer> nums = List.of(1, 2, 3, 4, 5, 6, 7, 8);
        Stream<Integer> s = nums.stream()
                .filter(n -> { System.out.println("  filter 处理 " + n); return n > 2; })
                .map(n -> n * n);
        System.out.println("  上面没有输出任何 filter 日志 -> 中间操作未执行");
        List<Integer> result = s.toList();
        System.out.println("  toList 后: " + result);

        // 5) Stream 短路
        System.out.println("\n=== 5. Stream 短路操作 ===");
        List<Integer> big = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        List<Integer> any = big.stream().filter(n -> {
            System.out.println("  filter 看 " + n); return n > 3;
        }).findAny().stream().toList();
        System.out.println("  findAny 结果: " + any + " (filter 未处理全部元素)");

        // 6) 并行流
        System.out.println("\n=== 6. 并行流 vs 顺序流 (1000万累加) ===");
        long t0 = System.nanoTime();
        long sum1 = IntStream.rangeClosed(1, 10_000_000).mapToLong(i -> i).sum();
        long t1 = System.nanoTime();
        long sum2 = IntStream.rangeClosed(1, 10_000_000).mapToLong(i -> i).parallel().sum();
        long t2 = System.nanoTime();
        System.out.println("  顺序流 " + (t1 - t0) / 1_000_000 + " ms, sum=" + sum1);
        System.out.println("  并行流 " + (t2 - t1) / 1_000_000 + " ms, sum=" + sum2);

        // 7) toMap 键冲突
        System.out.println("\n=== 7. toMap 键冲突必须用合并函数 ===");
        List<String> words = List.of("apple", "avocado", "banana");
        Map<Character, String> byFirst = words.stream().collect(
                java.util.stream.Collectors.toMap(w -> w.charAt(0), w -> w, (a, b) -> a));
        System.out.println("  " + byFirst);
    }

    static boolean containsBroken(PointRef p) {
        HashSet<PointRef> set = new HashSet<>();
        set.add(p);
        return set.contains(new PointRef(1, 2));
    }

    static class Point {
        final int x, y;
        Point(int x, int y) { this.x = x; this.y = y; }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Point p)) return false;
            return x == p.x && y == p.y;
        }
        @Override public int hashCode() { return Objects.hash(x, y); }
    }

    static class PointRef {
        final int x, y;
        PointRef(int x, int y) { this.x = x; this.y = y; }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PointRef p)) return false;
            return x == p.x && y == p.y;
        }
        // 故意不重写 hashCode
    }
}
