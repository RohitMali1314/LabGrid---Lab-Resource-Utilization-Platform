package com.project.Lab.Resource.Utilization.Platform.security;

import com.project.Lab.Resource.Utilization.Platform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import java.util.Arrays;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final JwtService jwt;
    private final CustomUserDetailsService details;
    private final UserRepository users;
    private final String[] origins;
    public WebSocketConfig(JwtService jwt, CustomUserDetailsService details, UserRepository users,
            @Value("${labgrid.cors.allowed-origins}") String origins) {
        this.jwt = jwt; this.details = details; this.users = users;
        this.origins = Arrays.stream(origins.split(",")).map(String::trim)
            .filter(s -> !s.isBlank() && !s.contains("*")).toArray(String[]::new);
    }
    @Override public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }
    @Override public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins(origins).withSockJS();
    }
    @Override public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null || accessor.getCommand() == null) return message;
                StompCommand command = accessor.getCommand();
                if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
                    try {
                        String header = accessor.getFirstNativeHeader("Authorization");
                        if (header == null || !header.startsWith("Bearer ")) throw new AccessDeniedException("Authentication required");
                        String token = header.substring(7);
                        String email = jwt.extractEmail(token);
                        var user = details.loadUserByUsername(email);
                        if (!user.isEnabled() || !jwt.isTokenValid(token, user.getUsername()) ||
                                user.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_" + jwt.extractRole(token)))) throw new AccessDeniedException("Authentication required");
                        accessor.setUser(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
                    } catch (RuntimeException ex) { throw new AccessDeniedException("Authentication required"); }
                } else if (command == StompCommand.SUBSCRIBE) {
                    if (accessor.getUser() == null) throw new AccessDeniedException("Authentication required");
                    var user = users.findByEmail(accessor.getUser().getName()).orElseThrow(() -> new AccessDeniedException("Authentication required"));
                    if (!Boolean.TRUE.equals(user.getIsActive()) ||
                            !("/topic/notifications/" + user.getUserId()).equals(accessor.getDestination())) {
                        throw new AccessDeniedException("Subscription not allowed");
                    }
                } else if (command == StompCommand.SEND) {
                    throw new AccessDeniedException("Client messages are not supported");
                }
                return message;
            }
        });
    }
}
