package io.netty.example.rpc;

public class RpcConstants {
    // Message types
    public static final byte MESSAGE_TYPE_REQUEST = 1;
    public static final byte MESSAGE_TYPE_RESPONSE = 2;
    public static final byte MESSAGE_TYPE_HEARTBEAT = 3;
    public static final byte MESSAGE_TYPE_ERROR = 4;

    // Codec types
    public static final byte CODEC_PROTOBUF = 1;
    public static final byte CODEC_THRIFT = 2;

    // Protocol types
    public static final String PROTOCOL_TCP = "tcp";
    public static final String PROTOCOL_HTTP = "http";

    // Default parameters
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 8888;
    public static final byte DEFAULT_CODEC = CODEC_PROTOBUF;
}
