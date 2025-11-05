package io.netty.example.rpc;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.*;

import java.lang.reflect.Method;
import java.util.Map;

public class RpcHttpServerHandler extends SimpleChannelInboundHandler<FullHttpRequest> {
    private final Map<String, Object> serviceMap;
    private final Codec codec;

    public RpcHttpServerHandler(Map<String, Object> serviceMap, byte codecType) {
        this.serviceMap = serviceMap;
        this.codec = createCodec(codecType);
    }

    private Codec createCodec(byte codecType) {
        if (codecType == RpcConstants.CODEC_PROTOBUF) {
            return new ProtobufCodec(RpcRequest.class);
        } else if (codecType == RpcConstants.CODEC_THRIFT) {
            return new ThriftCodec();
        } else {
            throw new IllegalArgumentException("Unsupported codec type: " + codecType);
        }
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest request) throws Exception {
        // Only handle POST requests
        if (!request.method().equals(HttpMethod.POST)) {
            sendError(ctx, HttpResponseStatus.METHOD_NOT_ALLOWED);
            return;
        }

        // Read request content
        byte[] content = new byte[request.content().readableBytes()];
        request.content().readBytes(content);

        // Decode RPC message
        RpcMessage msg = new RpcMessage();
        msg.setData(new String(content)); // Simple text format for HTTP
        RpcRequest rpcRequest = parseRequest(msg);

        // Handle request
        RpcResponse response = handleRequest(rpcRequest);

        // Encode response
        FullHttpResponse httpResponse = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1,
                HttpResponseStatus.OK,
                Unpooled.wrappedBuffer(response.toString().getBytes())
        );
        httpResponse.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/plain");
        httpResponse.headers().set(HttpHeaderNames.CONTENT_LENGTH, httpResponse.content().readableBytes());

        // Send response
        ctx.writeAndFlush(httpResponse);
    }

    private RpcRequest parseRequest(RpcMessage msg) {
        // Simple text format: serviceName:methodName:param1:param2...
        String[] parts = msg.getData().toString().split(":");
        RpcRequest request = new RpcRequest();
        request.setServiceName(parts[0]);
        request.setMethodName(parts[1]);
        request.setParameterTypes(new Class<?>[]{String.class});
        request.setParameters(new Object[]{parts[2]});
        return request;
    }

    private RpcResponse handleRequest(RpcRequest request) {
        RpcResponse response = new RpcResponse();
        try {
            Object service = serviceMap.get(request.getServiceName());
            if (service == null) {
                response.setSuccess(false);
                response.setErrorMessage("Service not found: " + request.getServiceName());
                return response;
            }

            Method method = service.getClass().getMethod(request.getMethodName(), request.getParameterTypes());
            Object result = method.invoke(service, request.getParameters());

            response.setSuccess(true);
            response.setResult(result);
        } catch (Exception e) {
            response.setSuccess(false);
            response.setErrorMessage("Error handling request: " + e.getMessage());
            e.printStackTrace();
        }
        return response;
    }

    private void sendError(ChannelHandlerContext ctx, HttpResponseStatus status) {
        FullHttpResponse response = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1, status, Unpooled.copiedBuffer("Failure: " + status.toString() + "\r\n", io.netty.util.CharsetUtil.UTF_8));
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/plain; charset=UTF-8");
        ctx.writeAndFlush(response);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
