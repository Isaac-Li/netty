package io.netty.example.rpc;

import java.util.UUID;

public class RpcMessage {
    private String requestId;
    private byte messageType;
    private byte codecType;
    private Object data;

    public RpcMessage() {
        this.requestId = UUID.randomUUID().toString();
    }

    // Getters and setters
    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public byte getMessageType() {
        return messageType;
    }

    public void setMessageType(byte messageType) {
        this.messageType = messageType;
    }

    public byte getCodecType() {
        return codecType;
    }

    public void setCodecType(byte codecType) {
        this.codecType = codecType;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "RpcMessage{" +
                "requestId='" + requestId + '\'' +
                ", messageType=" + messageType +
                ", codecType=" + codecType +
                ", data=" + data +
                '}';
    }
}