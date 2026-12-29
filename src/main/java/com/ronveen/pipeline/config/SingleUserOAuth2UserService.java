package com.ronveen.pipeline.config;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Objects;

public class SingleUserOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final String allowedGithubId;
    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;

    public SingleUserOAuth2UserService(String allowedGithubId) {
        this(allowedGithubId, new DefaultOAuth2UserService());
    }

    public SingleUserOAuth2UserService(
            String allowedGithubId,
            OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate
    ) {
        this.allowedGithubId = (allowedGithubId == null) ? "" : allowedGithubId.trim();
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User user = delegate.loadUser(userRequest);
        Object rawId = user.getAttributes().get("id");
        String githubId = (rawId == null) ? "" : String.valueOf(rawId).trim();

        if (allowedGithubId.isEmpty() || !allowedGithubId.equals(githubId)) {
            throw new AccessDeniedException("GitHub user is not authorized to access this pipeline.");
        }
        return user;
    }
}
