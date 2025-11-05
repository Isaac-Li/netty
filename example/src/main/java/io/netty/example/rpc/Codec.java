package io.netty.example.rpc;

import io.netty.buffer.ByteBuf;

public interface Codec {
    /**
     * Encode an object to ByteBuf
     */
    <T> void encode(ByteBuf out, T message);

    /**
     * Decode ByteBuf to an object
     */
    <T> T decode(ByteBuf in, Class<T> clazz);

    /**
     * Get codec type
     */
    byte getCodecType();
}
