package com.example.minichat.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import jakarta.servlet.http.HttpSession;
import java.util.Map;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketConfig.class);
    
    private final com.example.minichat.handler.ChatWebSocketHandler chatWebSocketHandler;

    public WebSocketConfig(com.example.minichat.handler.ChatWebSocketHandler chatWebSocketHandler) {
        this.chatWebSocketHandler = chatWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(chatWebSocketHandler, "/chat")
                .addInterceptors(new HandshakeInterceptor() {
                    @Override
                    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, 
                                                  WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
                        logger.info("WebSocket握手请求: " + request.getURI());
                        String username = null;
                        
                        String query = request.getURI().getQuery();
                        logger.info("Query参数: " + query);
                        if (query != null) {
                            String[] params = query.split("&");
                            for (String param : params) {
                                if (param.startsWith("username=")) {
                                    username = java.net.URLDecoder.decode(param.substring(9), "UTF-8");
                                    logger.info("URL参数中的username: " + username);
                                    break;
                                }
                            }
                        }
                        
                        if (username == null && request instanceof ServletServerHttpRequest) {
                            ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;
                            HttpSession session = servletRequest.getServletRequest().getSession(false);
                            logger.info("Session: " + (session != null ? session.getId() : "null"));
                            if (session != null) {
                                username = (String) session.getAttribute("username");
                                logger.info("Session中的username: " + username);
                            }
                        }
                        
                        logger.info("最终username: " + username);
                        if (username != null) {
                            attributes.put("username", username);
                        }
                        return true;
                    }

                    @Override
                    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                               WebSocketHandler wsHandler, Exception exception) {
                    }
                })
                .setAllowedOrigins("*");
    }
}
