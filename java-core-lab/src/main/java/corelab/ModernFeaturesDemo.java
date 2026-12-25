package corelab;

/** record / sealed / 模式匹配 switch / instanceof 模式 —— JDK 17+ 语言特性。 */
public class ModernFeaturesDemo {
    // sealed 层级: 只允许 Shape 的已知子类
    sealed interface Shape permits Circle, Rect, Point {}
    record Circle(double r) implements Shape {}
    record Rect(double w, double h) implements Shape {}
    record Point(double x, double y) implements Shape {}
    // 普通 record
    record User(String name, int age) {}

    public static void main(String[] args) {
        // 1) record: 自动生成构造器/accessor/equals/hashCode/toString
        System.out.println("=== 1. record ===");
        User u = new User("Alice", 30);
        User u2 = new User("Alice", 30);
        System.out.println("  " + u + ", name()=" + u.name() + ", age()=" + u.age());
        System.out.println("  equals=" + u.equals(u2) + ", hashCode=" + (u.hashCode() == u2.hashCode()));

        // 2) 模式匹配 instanceof
        System.out.println("\n=== 2. instanceof 模式匹配 ===");
        Object o = "hello";
        if (o instanceof String s && s.length() > 3) {
            System.out.println("  字符串长度>3: " + s);
        }

        // 3) 模式匹配 switch
        System.out.println("\n=== 3. switch 模式匹配(sealed) ===");
        Shape[] shapes = {new Circle(2), new Rect(3, 4), new Point(1, 1)};
        for (Shape s : shapes) System.out.println("  " + area(s));

        // 4) switch 表达式(非模式)
        System.out.println("\n=== 4. switch 表达式(箭头语法) ===");
        int day = 3;
        String name = switch (day) {
            case 1, 2, 3 -> "workday";
            case 6, 7 -> "weekend";
            default -> "unknown";
        };
        System.out.println("  day=" + day + " -> " + name);

        // 5) 文本块
        System.out.println("\n=== 5. 文本块 text block ===");
        String json = """
                {
                  "name": "java-core",
                  "version": 25
                }
                """;
        System.out.println(json.stripTrailing());
    }

    static double area(Shape s) {
        return switch (s) {
            case Circle c -> Math.PI * c.r() * c.r();
            case Rect r -> r.w() * r.h();
            case Point p -> 0.0;
        };
    }
}
