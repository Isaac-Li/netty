package io.netty.example.rpc;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.codec.LengthFieldPrepender;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpObjectAggregator;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class RpcClient {
    private final String host;
    private final int port;
    private final String protocol;
    private final byte codecType;
    private final ConcurrentMap<String, RpcResponseFuture> futureMap = new ConcurrentHashMap<>();

    public RpcClient(String host, int port, String protocol, byte codecType) {
        this.host = host;
        this.port = port;
        this.protocol = protocol;
        this.codecType = codecType;
    }

    public RpcResponseFuture sendRequest(RpcRequest request) throws InterruptedException {
        EventLoopGroup workerGroup = new NioEventLoopGroup();

        try {
            Bootstrap b = new Bootstrap();
            b.group(workerGroup)
             .channel(NioSocketChannel.class)
             .option(ChannelOption.SO_KEEPALIVE, true)
             .handler(new ChannelInitializer<SocketChannel>() {
                 @Override
                 public void initChannel(SocketChannel ch) throws Exception {
                     if (RpcConstants.PROTOCOL_HTTP.equals(protocol)) {
                         // HTTP protocol pipeline
                         ch.pipeline().addLast(new HttpClientCodec());
                         ch.pipeline().addLast(new HttpObjectAggregator(65536));
                         ch.pipeline().addLast(new RpcHttpClientHandler(futureMap, codecType));
                     } else {
                         // TCP protocol pipeline
                         ch.pipeline().addLast(new LengthFieldBasedFrameDecoder(65536, 0, 4, 0, 4));
                         ch.pipeline().addLast(new LengthFieldPrepender(4));
                         ch.pipeline().addLast(new RpcTcpClientHandler(futureMap, codecType));
                     }
                 }
             });

            // Start the client.
            ChannelFuture f = b.connect(host, port).sync();

            // Create RPC message
            RpcMessage msg = new RpcMessage();
            msg.setMessageType(RpcConstants.MESSAGE_TYPE_REQUEST);
            msg.setCodecType(codecType);
            msg.setData(request);

            // Create future for response
            RpcResponseFuture future = new RpcResponseFuture(msg.getRequestId());
            futureMap.put(msg.getRequestId(), future);

            // Send the message
            f.channel().writeAndFlush(msg);

            return future;
        } finally {
            // workerGroup.shutdownGracefully();
        }
    }

    // Asynchronous response future
    public static class RpcResponseFuture {
        private final String requestId;
        private final CountDownLatch latch = new CountDownLatch(1);
        private RpcResponse response;

        public RpcResponseFuture(String requestId) {
            this.requestId = requestId;
        }

        public String getRequestId() {
            return requestId;
        }

        public RpcResponse get() throws InterruptedException {
            latch.await();
            return response;
        }

        public RpcResponse get(long timeout, TimeUnit unit) throws InterruptedException {
            if (latch.await(timeout, unit)) {
                return response;
            }
            return null;
        }

        public void setResponse(RpcResponse response) {
            this.response = response;
            latch.countDown();
        }
    }
}
