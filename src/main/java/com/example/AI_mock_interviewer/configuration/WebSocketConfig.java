package com.example.AI_mock_interviewer.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final CustomJwtDecoder customJwtDecoder;

    public WebSocketConfig(CustomJwtDecoder customJwtDecoder) {
        this.customJwtDecoder = customJwtDecoder;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Điểm mù (Endpoint) để FE gọi tới lúc khởi tạo kết nối
        registry.addEndpoint("/ws-chat")
                .setAllowedOriginPatterns("*") // Xử lý CORS cho FE gọi khác domain
                .withSockJS(); // Fallback nếu trình duyệt/mạng không hỗ trợ WebSocket thuần
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Prefix cho các kênh mà Server sẽ đẩy tin nhắn về cho Client
        registry.enableSimpleBroker("/topic");

        // Prefix cho các endpoint trên Controller mà Client sẽ gửi tin nhắn lên
        registry.setApplicationDestinationPrefixes("/app");
    }

    // JWT được gửi kèm ở native header "Authorization" trên từng frame (CONNECT/SEND).
    // Decode token và set SecurityContext để SecurityUtils.getCurrentUserId()
    // hoạt động trong các @MessageMapping handler.
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor =
                        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    return message;
                }

                String auth = accessor.getFirstNativeHeader("Authorization");
                if (auth != null && auth.startsWith("Bearer ")) {
                    try {
                        Jwt jwt = customJwtDecoder.decode(auth.substring(7));
                        SecurityContextHolder.getContext().setAuthentication(
                                new JwtAuthenticationToken(jwt, List.of()));
                    } catch (JwtException e) {
                        // Token sai/hết hạn -> bỏ qua, handler sẽ tự ném UNAUTHORIZED
                    }
                }
                return message;
            }

            @Override
            public void afterSendCompletion(Message<?> message, MessageChannel channel,
                                            boolean sent, Exception ex) {
                SecurityContextHolder.clearContext();
            }
        });

        // Truyền SecurityContext từ thread chạy preSend sang thread xử lý @MessageMapping:
        // mỗi task được bọc DelegatingSecurityContextRunnable để context theo task qua pool thread
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor() {
            @Override
            public void execute(Runnable task) {
                super.execute(new DelegatingSecurityContextRunnable(task));
            }
        };
        executor.setCorePoolSize(8);
        executor.setMaxPoolSize(16);
        executor.setThreadNamePrefix("ws-inbound-");
        executor.initialize();
        registration.taskExecutor(executor);
    }
}
