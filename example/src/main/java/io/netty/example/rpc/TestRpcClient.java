package io.netty.example.rpc;

import java.util.concurrent.TimeUnit;

public class TestRpcClient {
    public static void main(String[] args) throws InterruptedException {
        // 创建RPC客户端，连接到服务器，使用TCP协议，Protobuf编码
        RpcClient client = new RpcClient(RpcConstants.DEFAULT_HOST, 8888, RpcConstants.PROTOCOL_TCP, RpcConstants.CODEC_PROTOBUF);

        // 创建RPC请求
        RpcRequest request = new RpcRequest();
        request.setServiceName(HelloService.class.getName());
        request.setMethodName("sayHello");
        request.setParameterTypes(new Class<?>[]{String.class});
        request.setParameters(new Object[]{"World"});

        // 发送异步请求
        RpcClient.RpcResponseFuture future = client.sendRequest(request);

        // 等待响应
        RpcResponse response = future.get(5, TimeUnit.SECONDS);

        // 处理响应
        if (response != null && response.isSuccess()) {
            System.out.println("Response: " + response.getResult());
        } else {
            System.err.println("Error: " + (response != null ? response.getErrorMessage() : "Timeout"));
        }

        // 测试第二个请求
        RpcRequest request2 = new RpcRequest();
        request2.setServiceName(HelloService.class.getName());
        request2.setMethodName("add");
        request2.setParameterTypes(new Class<?>[]{int.class, int.class});
        request2.setParameters(new Object[]{10, 20});

        RpcClient.RpcResponseFuture future2 = client.sendRequest(request2);
        RpcResponse response2 = future2.get(5, TimeUnit.SECONDS);

        if (response2 != null && response2.isSuccess()) {
            System.out.println("Response: " + response2.getResult());
        } else {
            System.err.println("Error: " + (response2 != null ? response2.getErrorMessage() : "Timeout"));
        }
    }
}
