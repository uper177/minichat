package com.example.minichat.endpoint;

import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@ServerEndpoint("/test")
public class TestEndpoint {

    private static final Logger logger = LoggerFactory.getLogger(TestEndpoint.class);

    @OnOpen
    public void onOpen(Session session) {
        logger.info("测试WebSocket连接打开: {}", session.getId());
        try {
            session.getBasicRemote().sendText("{\"type\":\"TEST\",\"message\":\"连接成功\"}");
        } catch (IOException e) {
            logger.error("发送消息失败", e);
        }
    }

    @OnMessage
    public void onMessage(Session session, String message) {
        logger.info("收到测试消息: {}", message);
        try {
            session.getBasicRemote().sendText("{\"type\":\"TEST_RESPONSE\",\"message\":\"收到: " + message + "\"}");
        } catch (IOException e) {
            logger.error("发送消息失败", e);
        }
    }

    @OnClose
    public void onClose(Session session) {
        logger.info("测试WebSocket连接关闭: {}", session.getId());
    }

    @OnError
    public void onError(Session session, Throwable error) {
        logger.error("测试WebSocket错误: {}", error.getMessage());
    }
}