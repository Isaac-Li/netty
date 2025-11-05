package io.netty.example.rpc;

public interface HelloService {
    String sayHello(String name);
    int add(int a, int b);
}
