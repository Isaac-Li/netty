package io.netty.example.rpc;

public class TestRpcServer {
    public static void main(String[] args) throws InterruptedException {
        // 创建RPC服务器，监听端口8888，使用TCP协议，Protobuf编码
        RpcServer server = new RpcServer(8888, RpcConstants.PROTOCOL_TCP, RpcConstants.CODEC_PROTOBUF);
        // 注册服务
        server.registerService(HelloService.class.getName(), new HelloServiceImpl());
        // 启动服务器
        server.start();
    }
}
