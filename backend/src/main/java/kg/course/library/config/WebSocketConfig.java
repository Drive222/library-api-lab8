package kg.course.library.config;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final JwtDecoder jwtDecoder;
    private final JwtAuthenticationConverter authenticationConverter;

    public WebSocketConfig(JwtDecoder jwtDecoder, JwtAuthenticationConverter authenticationConverter) {
        this.jwtDecoder = jwtDecoder;
        this.authenticationConverter = authenticationConverter;
    }

    @Override public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }
    @Override public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("http://localhost:*");
    }

    @Override public void configureClientInboundChannel(org.springframework.messaging.simp.config.ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor headers = StompHeaderAccessor.wrap(message);
                if (headers.getCommand() == StompCommand.CONNECT) {
                    String authorization = headers.getFirstNativeHeader("Authorization");
                    if (authorization != null && authorization.startsWith("Bearer ")) {
                        headers.setUser(authenticationConverter.convert(
                                jwtDecoder.decode(authorization.substring(7))));
                    } else if (headers.getUser() == null) {
                        throw new AccessDeniedException("Нужна авторизация");
                    }
                } else if (headers.getCommand() == StompCommand.SUBSCRIBE) {
                    if (!(headers.getUser() instanceof Authentication authentication)) {
                        throw new AccessDeniedException("Нужна авторизация");
                    }
                    String destination = headers.getDestination();
                    boolean staff = authentication.getAuthorities().stream()
                            .anyMatch(authority -> authority.getAuthority().equals("ROLE_LIBRARIAN")
                                    || authority.getAuthority().equals("ROLE_ADMIN"));
                    boolean reader = authentication.getAuthorities().stream()
                            .anyMatch(authority -> authority.getAuthority().equals("ROLE_READER"));

                    if ("/topic/loans".equals(destination) && !staff) {
                        throw new AccessDeniedException("Канал выдач доступен библиотекарю");
                    }
                    if ("/user/queue/notifications".equals(destination) && !reader) {
                        throw new AccessDeniedException("Личные напоминания доступны читателю");
                    }
                    if (!"/topic/loans".equals(destination)
                            && !"/user/queue/notifications".equals(destination)) {
                        throw new AccessDeniedException("Подписка на этот канал запрещена");
                    }
                } else if (headers.getCommand() == StompCommand.SEND) {
                    throw new AccessDeniedException("Клиент не может отправлять сообщения в брокер");
                }
                headers.setLeaveMutable(true);
                return MessageBuilder.createMessage(message.getPayload(), headers.getMessageHeaders());
            }
        });
    }
}
