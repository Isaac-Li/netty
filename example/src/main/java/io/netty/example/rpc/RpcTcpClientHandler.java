package io.netty.example.rpc;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;

import java.util.Map;

public class RpcTcpClientHandler extends SimpleChannelInboundHandler<RpcMessage> {
    private final Map<String, RpcClient.RpcResponseFuture> futureMap;
    private final Codec codec;

    public RpcTcpClientHandler(Map<String, RpcClient.RpcResponseFuture> futureMap, byte codecType) {
        this.futureMap = futureMap;
        this.codec = createCodec(codecType);
    }

    private Codec createCodec(byte codecType) {
        if (codecType == RpcConstants.CODEC_PROTOBUF) {
            return new ProtobufCodec(RpcResponse.class);
        } else if (codecType == RpcConstants.CODEC_THRIFT) {
            return new ThriftCodec();
        } else {
            throw new IllegalArgumentException("Unsupported codec type: " + codecType);
        }
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, RpcMessage msg) throws Exception {
        System.out.println("Received RPC message: " + msg);

        // Handle different message types
        if (msg.getMessageType() == RpcConstants.MESSAGE_TYPE_RESPONSE) {
            RpcResponse response = (RpcResponse) msg.getData();
            RpcClient.RpcResponseFuture future = futureMap.remove(msg.getRequestId());
            if (future != null) {
                future.setResponse(response);
            }
        } else if (msg.getMessageType() == RpcConstants.MESSAGE_TYPE_HEARTBEAT) {
            // Handle heartbeat
            System.out.println("Received heartbeat from server");
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
