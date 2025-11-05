package io.netty.example.rpc;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;

import java.lang.reflect.Method;
import java.util.Map;

public class RpcTcpServerHandler extends SimpleChannelInboundHandler<RpcMessage> {
    private final Map<String, Object> serviceMap;
    private final Codec codec;

    public RpcTcpServerHandler(Map<String, Object> serviceMap, byte codecType) {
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
    protected void channelRead0(ChannelHandlerContext ctx, RpcMessage msg) throws Exception {
        System.out.println("Received RPC message: " + msg);

        // Handle different message types
        if (msg.getMessageType() == RpcConstants.MESSAGE_TYPE_REQUEST) {
            RpcRequest request = (RpcRequest) msg.getData();
            RpcResponse response = handleRequest(request);
            response.setRequestId(msg.getRequestId());

            RpcMessage responseMsg = new RpcMessage();
            responseMsg.setRequestId(msg.getRequestId());
            responseMsg.setMessageType(RpcConstants.MESSAGE_TYPE_RESPONSE);
            responseMsg.setCodecType(msg.getCodecType());
            responseMsg.setData(response);

            ctx.writeAndFlush(responseMsg);
        } else if (msg.getMessageType() == RpcConstants.MESSAGE_TYPE_HEARTBEAT) {
            // Handle heartbeat
            System.out.println("Received heartbeat from client");
        }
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

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
