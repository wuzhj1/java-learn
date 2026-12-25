package corelab;

import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** 非阻塞 NIO 回显服务器 + 客户端, 用同一个 Selector 在单线程内演示多路复用。 */
public class NioEchoDemo {
    public static void main(String[] args) throws Exception {
        int port = 19090;
        Selector selector = Selector.open();
        ServerSocketChannel server = ServerSocketChannel.open();
        server.bind(new InetSocketAddress(port));
        server.configureBlocking(false);
        server.register(selector, SelectionKey.OP_ACCEPT);
        System.out.println("=== 非阻塞 NIO 回显服务器: 端口 " + port + " ===");

        // 三个客户端线程, 各自发送一条消息
        Thread c1 = client(port, "hello-from-client-1");
        Thread c2 = client(port, "world-from-client-2");
        Thread c3 = client(port, "multi-plex-test-3");
        c1.start(); c2.start(); c3.start();

        long deadline = System.currentTimeMillis() + 3000;
        int echoCount = 0;
        ByteBuffer buf = ByteBuffer.allocate(1024);
        while (System.currentTimeMillis() < deadline) {
            int n = selector.select(200); // 阻塞直到至少一个 key 就绪或超时
            if (n == 0) continue;
            Iterator<SelectionKey> it = selector.selectedKeys().iterator();
            while (it.hasNext()) {
                SelectionKey key = it.next();
                it.remove();
                if (!key.isValid()) continue;
                if (key.isAcceptable()) {
                    ServerSocketChannel ssc = (ServerSocketChannel) key.channel();
                    SocketChannel sc = ssc.accept();
                    sc.configureBlocking(false);
                    sc.register(selector, SelectionKey.OP_READ);
                    System.out.println("  accept: " + sc.getRemoteAddress());
                } else if (key.isReadable()) {
                    SocketChannel sc = (SocketChannel) key.channel();
                    String remote = String.valueOf(sc.getRemoteAddress());
                    buf.clear();
                    int read = sc.read(buf);
                    if (read < 0) {
                        sc.close();
                        System.out.println("  close: " + remote);
                        continue;
                    }
                    if (read > 0) {
                        buf.flip();
                        String msg = StandardCharsets.UTF_8.decode(buf).toString();
                        System.out.println("  read(" + read + "B): " + msg);
                        // 回显
                        ByteBuffer out = ByteBuffer.wrap(("echo:" + msg).getBytes(StandardCharsets.UTF_8));
                        while (out.hasRemaining()) sc.write(out);
                        echoCount++;
                    }
                }
            }
        }
        server.close();
        selector.close();
        System.out.println("  服务器停止, 回显次数=" + echoCount);
    }

    static Thread client(int port, String msg) {
        return new Thread(() -> {
            try (SocketChannel sc = SocketChannel.open(new InetSocketAddress("127.0.0.1", port))) {
                ByteBuffer out = ByteBuffer.wrap(msg.getBytes(StandardCharsets.UTF_8));
                while (out.hasRemaining()) sc.write(out);
                // 等待回显
                ByteBuffer in = ByteBuffer.allocate(1024);
                sc.read(in);
                in.flip();
                System.out.println("  client got: " + StandardCharsets.UTF_8.decode(in).toString());
            } catch (Exception e) {
                System.out.println("  client err: " + e.getMessage());
            }
        });
    }
}
