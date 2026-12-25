package com.example.springlab.lab;

/**
 * Calculator 的业务接口：让 Spring AOP 对该 bean 使用 JDK 动态代理。
 */
public interface Calculator {
    int add(int a, int b);

    int slowAdd(int a, int b) throws InterruptedException;

    int divide(int a, int b);
}
