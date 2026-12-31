package com.ronveen.pipeline.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Configuration
@Profile("!local")
public class ApiSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            @Value("${app.api.token:}") String configuredApiToken
    ) throws Exception {
        return http
                .securityMatcher("/api/v1/**")
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(RequestCacheConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"error\":\"Unauthorized\"}");
                }))
                .addFilterBefore(
                        new BearerTokenAuthenticationFilter(configuredApiToken),
                        UsernamePasswordAuthenticationFilter.class
                )
                .build();
    }

    static final class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

        private static final String BEARER_PREFIX = "Bearer ";

        private final byte[] expectedTokenBytes;
        private final boolean enabled;

        BearerTokenAuthenticationFilter(String configuredApiToken) {
            if (configuredApiToken == null || configuredApiToken.isBlank()) {
                this.expectedTokenBytes = new byte[0];
                this.enabled = false;
            } else {
                this.expectedTokenBytes = configuredApiToken.trim().getBytes(StandardCharsets.UTF_8);
                this.enabled = true;
            }
        }

        @Override
        protected void doFilterInternal(
                HttpServletRequest request,
                HttpServletResponse response,
                FilterChain filterChain
        ) throws ServletException, IOException {
            if (enabled) {
                String header = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (header != null && header.length() > BEARER_PREFIX.length()
                        && header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
                    String provided = header.substring(BEARER_PREFIX.length()).trim();
                    byte[] providedBytes = provided.getBytes(StandardCharsets.UTF_8);
                    if (MessageDigest.isEqual(expectedTokenBytes, providedBytes)) {
                        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                                "api-client",
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_API"))
                        );
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                }
            }
            filterChain.doFilter(request, response);
        }
    }
}
