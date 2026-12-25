package corelab;

import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;

/** 文件 IO: 传统 BIO 拷贝 vs NIO transferTo(零拷贝) 实测。 */
public class FileIoDemo {
    public static void main(String[] args) throws Exception {
        Path src = Path.of("logs", "big.dat");
        // 生成约 50MB 测试文件
        try (FileChannel ch = FileChannel.open(src, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            ByteBuffer b = ByteBuffer.allocate(1024 * 1024);
            for (int i = 0; i < 50; i++) {
                b.clear();
                for (int j = 0; j < b.capacity(); j++) b.put((byte) (i + j));
                b.flip();
                ch.write(b);
            }
        }
        System.out.println("=== 生成测试文件 50MB: " + Files.size(src) / 1024 / 1024 + " MB ===");

        // BIO 拷贝
        Path bioDst = Path.of("logs", "bio-copy.dat");
        long t0 = System.nanoTime();
        try (InputStream in = Files.newInputStream(src); OutputStream out = Files.newOutputStream(bioDst)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
        }
        long bioMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("  BIO  拷贝(8KB 缓冲区): " + bioMs + " ms, 大小 " + Files.size(bioDst) / 1024 / 1024 + " MB");

        // NIO transferTo (零拷贝)
        Path nioDst = Path.of("logs", "nio-copy.dat");
        t0 = System.nanoTime();
        try (FileChannel in = FileChannel.open(src); FileChannel out = FileChannel.open(nioDst,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            long pos = 0, size = in.size();
            while (pos < size) pos += in.transferTo(pos, size - pos, out);
        }
        long nioMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("  NIO  transferTo(零拷贝): " + nioMs + " ms, 大小 " + Files.size(nioDst) / 1024 / 1024 + " MB");

        // Buffer 基础
        System.out.println("\n=== 2. ByteBuffer 基础(filp/clear/compact) ===");
        ByteBuffer buf = ByteBuffer.allocate(10);
        buf.put((byte) 'a'); buf.put((byte) 'b'); buf.put((byte) 'c');
        System.out.println("  写入3字节: pos=" + buf.position() + " limit=" + buf.limit() + " cap=" + buf.capacity());
        buf.flip();
        System.out.println("  flip 后: pos=" + buf.position() + " limit=" + buf.limit() + " (读模式)");
        System.out.print("  读取: ");
        while (buf.hasRemaining()) System.out.print((char) buf.get() + " ");
        System.out.println();
        buf.clear();
        System.out.println("  clear 后: pos=" + buf.position() + " limit=" + buf.limit() + " (复位为写模式)");

        // 清理
        Files.deleteIfExists(src); Files.deleteIfExists(bioDst); Files.deleteIfExists(nioDst);
    }
}
