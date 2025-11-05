package io.netty.example.rpc;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.FullHttpResponse;

import java.util.Map;

public class RpcHttpClientHandler extends SimpleChannelInboundHandler<FullHttpResponse> {
    private final Map<String, RpcClient.RpcResponseFuture> futureMap;
    private final Codec codec;

    public RpcHttpClientHandler(Map<String, RpcClient.RpcResponseFuture> futureMap, byte codecType) {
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
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpResponse response) throws Exception {
        // Read response content
        byte[] content = new byte[response.content().readableBytes()];
        response.content().readBytes(content);

        // Create a simple RPC response (HTTP uses plain text format in this implementation)
        RpcResponse rpcResponse = new RpcResponse();
        String responseStr = new String(content);
        if (responseStr.startsWith("Success: ")) {
            rpcResponse.setSuccess(true);
            rpcResponse.setResult(responseStr.substring(9));
        } else {
            rpcResponse.setSuccess(false);
            rpcResponse.setErrorMessage(responseStr);
        }

        // Notify the future (using a dummy request ID since HTTP is stateless in this implementation)
        RpcClient.RpcResponseFuture future = futureMap.values().iterator().next();
        future.setResponse(rpcResponse);
        futureMap.clear();
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
