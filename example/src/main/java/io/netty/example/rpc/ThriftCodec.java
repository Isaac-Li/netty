package io.netty.example.rpc;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.apache.thrift.TBase;
import org.apache.thrift.TDeserializer;
import org.apache.thrift.TException;
import org.apache.thrift.TSerializer;
import org.apache.thrift.protocol.TBinaryProtocol;

public class ThriftCodec implements Codec {
    private final TSerializer serializer;
    private final TDeserializer deserializer;

    public ThriftCodec() {
        serializer = new TSerializer(new TBinaryProtocol.Factory());
        deserializer = new TDeserializer(new TBinaryProtocol.Factory());
    }

    @Override
    public <T> void encode(ByteBuf out, T message) {
        if (message instanceof TBase) {
            try {
                byte[] bytes = serializer.serialize((TBase<?, ?>) message);
                out.writeBytes(bytes);
            } catch (TException e) {
                throw new RuntimeException("Failed to serialize Thrift message", e);
            }
        } else {
            throw new IllegalArgumentException("Message must be a Thrift TBase");
        }
    }

    @Override
    public <T> T decode(ByteBuf in, Class<T> clazz) {
        try {
            byte[] bytes = new byte[in.readableBytes()];
            in.readBytes(bytes);
            TBase<?, ?> message = (TBase<?, ?>) clazz.newInstance();
            deserializer.deserialize(message, bytes);
            return clazz.cast(message);
        } catch (InstantiationException | IllegalAccessException | TException e) {
            throw new RuntimeException("Failed to deserialize Thrift message", e);
        }
    }

    @Override
    public byte getCodecType() {
        return RpcConstants.CODEC_THRIFT;
    }
}
