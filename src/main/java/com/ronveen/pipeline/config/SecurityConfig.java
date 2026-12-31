package com.ronveen.pipeline.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter;
import org.springframework.security.oauth2.core.endpoint.DefaultMapOAuth2AccessTokenResponseConverter;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestClient;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
@EnableWebSecurity
@Profile("!local")
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SingleUserOAuth2UserService singleUserOAuth2UserService(
            @Value("${app.security.allowed-github-id:}") String allowedGithubId
    ) {
        return new SingleUserOAuth2UserService(allowedGithubId);
    }

    @Bean
    @Order(2)
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SingleUserOAuth2UserService singleUserOAuth2UserService
    ) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/manifest.json",
                                "/sw.js",
                                "/icons/**",
                                "/login",
                                "/error",
                                "/actuator/health",
                                "/actuator/health/liveness"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/login")
                        .defaultSuccessUrl("/matrix", false)
                        .tokenEndpoint(token -> token.accessTokenResponseClient(accessTokenResponseClient()))
                        .userInfoEndpoint(userInfo -> userInfo.userService(singleUserOAuth2UserService))
                        .failureHandler((request, response, exception) -> {
                            Throwable root = exception;
                            while (root.getCause() != null) {
                                root = root.getCause();
                            }
                            log.warn(
                                    "GitHub OAuth2 login failed: {} | rootCause={}: {}",
                                    exception.getMessage(),
                                    root.getClass().getSimpleName(),
                                    root.getMessage()
                            );
                            response.sendRedirect("/login?error");
                        })
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                )
                .addFilterBefore(oauth2AccessDeniedFilter(), OAuth2LoginAuthenticationFilter.class)
                .build();
    }

    private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> accessTokenResponseClient() {
        var delegateConverter = new DefaultMapOAuth2AccessTokenResponseConverter();
        var tokenConverter = new OAuth2AccessTokenResponseHttpMessageConverter();
        tokenConverter.setAccessTokenResponseConverter(params -> {
            if (params.containsKey("error")) {
                throw new IllegalArgumentException(
                        "GitHub token error [%s]: %s"
                                .formatted(params.get("error"), params.get("error_description"))
                );
            }
            return delegateConverter.convert(params);
        });

        RestClient restClient = RestClient.builder()
                .configureMessageConverters(converters -> {
                    converters.addCustomConverter(new FormHttpMessageConverter());
                    converters.addCustomConverter(tokenConverter);
                })
                .defaultStatusHandler(new OAuth2ErrorResponseErrorHandler())
                .build();

        var client = new RestClientAuthorizationCodeTokenResponseClient();
        client.setRestClient(restClient);
        return client;
    }

    private OncePerRequestFilter oauth2AccessDeniedFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    FilterChain filterChain
            ) throws ServletException, IOException {
                try {
                    filterChain.doFilter(request, response);
                } catch (AccessDeniedException ex) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, ex.getMessage());
                }
            }
        };
    }
}
