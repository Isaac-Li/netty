package io.netty.example.rpc;

import com.google.protobuf.ByteString;
import io.netty.buffer.ByteBuf;
import io.netty.example.rpc.protobuf.RpcProto;

public class ProtobufCodec implements Codec {

    public ProtobufCodec(Class<?> clazz) {
        // No need to store anything for now
    }

    @Override
    public <T> void encode(ByteBuf out, T message) {
        if (message instanceof RpcRequest) {
            RpcRequest request = (RpcRequest) message;
            RpcProto.RpcRequest.Builder protoRequest = RpcProto.RpcRequest.newBuilder();
            protoRequest.setServiceName(request.getServiceName());
            protoRequest.setMethodName(request.getMethodName());
            for (Class<?> paramType : request.getParameterTypes()) {
                protoRequest.addParameterTypes(paramType.getName());
            }
            // Serialize parameters as bytes
            if (request.getParameters() != null) {
                for (Object param : request.getParameters()) {
                    if (param instanceof String) {
                        protoRequest.addParameters(ByteString.copyFromUtf8((String) param));
                    } else if (param instanceof Integer) {
                        protoRequest.addParameters(ByteString.copyFrom(new byte[]{(byte) ((Integer) param >> 24), (byte) ((Integer) param >> 16), (byte) ((Integer) param >> 8), (byte) (Integer) param}));
                    } else {
                        // For simplicity, we'll just convert to string for other types
                        protoRequest.addParameters(ByteString.copyFromUtf8(param.toString()));
                    }
                }
            }
            byte[] bytes = protoRequest.build().toByteArray();
            out.writeBytes(bytes);
        } else if (message instanceof RpcResponse) {
            RpcResponse response = (RpcResponse) message;
            RpcProto.RpcResponse.Builder protoResponse = RpcProto.RpcResponse.newBuilder();
            protoResponse.setRequestId(response.getRequestId());
            protoResponse.setSuccess(response.isSuccess());
            if (response.getResult() != null) {
                protoResponse.setResult(ByteString.copyFromUtf8(response.getResult().toString()));
            }
            if (response.getErrorMessage() != null) {
                protoResponse.setErrorMessage(response.getErrorMessage());
            }
            byte[] bytes = protoResponse.build().toByteArray();
            out.writeBytes(bytes);
        } else if (message instanceof RpcMessage) {
            RpcMessage rpcMessage = (RpcMessage) message;
            RpcProto.RpcMessage.Builder protoMessage = RpcProto.RpcMessage.newBuilder();
            protoMessage.setRequestId(rpcMessage.getRequestId());
            protoMessage.setMessageType(RpcProto.MessageType.forNumber(rpcMessage.getMessageType()));
            protoMessage.setCodecType(RpcProto.CodecType.forNumber(rpcMessage.getCodecType()));
            // Encode the data separately
            if (rpcMessage.getData() != null) {
                ByteBuf dataBuf = out.alloc().buffer();
                encode(dataBuf, rpcMessage.getData());
                protoMessage.setData(ByteString.copyFrom(dataBuf.array(), 0, dataBuf.readableBytes()));
                dataBuf.release();
            }
            byte[] bytes = protoMessage.build().toByteArray();
            out.writeBytes(bytes);
        } else {
            throw new IllegalArgumentException("Unsupported message type: " + message.getClass().getName());
        }
    }

    @Override
    public <T> T decode(ByteBuf in, Class<T> clazz) {
        try {
            byte[] bytes = new byte[in.readableBytes()];
            in.readBytes(bytes);
            if (clazz == RpcMessage.class) {
                RpcProto.RpcMessage protoMessage = RpcProto.RpcMessage.parseFrom(bytes);
                RpcMessage rpcMessage = new RpcMessage();
                rpcMessage.setRequestId(protoMessage.getRequestId());
                rpcMessage.setMessageType((byte) protoMessage.getMessageType().getNumber());
                rpcMessage.setCodecType((byte) protoMessage.getCodecType().getNumber());
                // Decode the data separately
                if (protoMessage.hasData()) {
                    ByteBuf dataBuf = in.alloc().buffer(protoMessage.getData().size());
                    dataBuf.writeBytes(protoMessage.getData().toByteArray());
                    if (rpcMessage.getMessageType() == RpcConstants.MESSAGE_TYPE_REQUEST) {
                        RpcRequest request = decode(dataBuf, RpcRequest.class);
                        rpcMessage.setData(request);
                    } else if (rpcMessage.getMessageType() == RpcConstants.MESSAGE_TYPE_RESPONSE) {
                        RpcResponse response = decode(dataBuf, RpcResponse.class);
                        rpcMessage.setData(response);
                    }
                    dataBuf.release();
                }
                return clazz.cast(rpcMessage);
            } else if (clazz == RpcRequest.class) {
                RpcProto.RpcRequest protoRequest = RpcProto.RpcRequest.parseFrom(bytes);
                RpcRequest request = new RpcRequest();
                request.setServiceName(protoRequest.getServiceName());
                request.setMethodName(protoRequest.getMethodName());
                // Decode parameter types
                int paramCount = protoRequest.getParameterTypesCount();
                Class<?>[] paramTypes = new Class<?>[paramCount];
                for (int i = 0; i < paramCount; i++) {
                    try {
                        paramTypes[i] = Class.forName(protoRequest.getParameterTypes(i));
                    } catch (ClassNotFoundException e) {
                        // Fall back to String if class not found
                        paramTypes[i] = String.class;
                    }
                }
                request.setParameterTypes(paramTypes);
                // Decode parameters
                Object[] params = new Object[paramCount];
                for (int i = 0; i < paramCount; i++) {
                    ByteString paramBytes = protoRequest.getParameters(i);
                    if (paramTypes[i] == String.class) {
                        params[i] = paramBytes.toStringUtf8();
                    } else if (paramTypes[i] == int.class || paramTypes[i] == Integer.class) {
                        if (paramBytes.size() == 4) {
                            byte[] bytes = paramBytes.toByteArray();
                            params[i] = ((bytes[0] & 0xFF) << 24) | ((bytes[1] & 0xFF) << 16) | ((bytes[2] & 0xFF) << 8) | (bytes[3] & 0xFF);
                        } else {
                            params[i] = Integer.parseInt(paramBytes.toStringUtf8());
                        }
                    } else {
                        // For simplicity, we'll just convert to string for other types
                        params[i] = paramBytes.toStringUtf8();
                    }
                }
                request.setParameters(params);
                return clazz.cast(request);
            } else if (clazz == RpcResponse.class) {
                RpcProto.RpcResponse protoResponse = RpcProto.RpcResponse.parseFrom(bytes);
                RpcResponse response = new RpcResponse();
                response.setRequestId(protoResponse.getRequestId());
                response.setSuccess(protoResponse.getSuccess());
                if (protoResponse.hasResult()) {
                    response.setResult(protoResponse.getResult().toStringUtf8());
                }
                if (protoResponse.hasErrorMessage()) {
                    response.setErrorMessage(protoResponse.getErrorMessage());
                }
                return clazz.cast(response);
            } else {
                throw new IllegalArgumentException("Unsupported class type: " + clazz.getName());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to decode Protobuf message", e);
        }
    }

    @Override
    public byte getCodecType() {
        return RpcConstants.CODEC_PROTOBUF;
    }
}
