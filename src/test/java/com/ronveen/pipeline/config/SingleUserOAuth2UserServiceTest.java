package com.ronveen.pipeline.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class SingleUserOAuth2UserServiceTest {

    @Test
    void allowsMatchingNumericGithubUserId() {
        OAuth2User githubUser = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("id", 424242, "login", "ronveen"),
                "login"
        );
        SingleUserOAuth2UserService service = new SingleUserOAuth2UserService(
                "424242",
                request -> githubUser
        );

        OAuth2User loaded = service.loadUser(mock(OAuth2UserRequest.class));

        assertThat(loaded.getName()).isEqualTo("ronveen");
    }

    @Test
    void rejectsDifferentGithubUserIdWithAccessDeniedException() {
        OAuth2User otherUser = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("id", 999999, "login", "stranger"),
                "login"
        );
        SingleUserOAuth2UserService service = new SingleUserOAuth2UserService(
                "424242",
                request -> otherUser
        );

        assertThatThrownBy(() -> service.loadUser(mock(OAuth2UserRequest.class)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void failsClosedWhenAllowedGithubIdIsBlank() {
        OAuth2User githubUser = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("id", 424242, "login", "ronveen"),
                "login"
        );
        SingleUserOAuth2UserService service = new SingleUserOAuth2UserService(
                "   ",
                request -> githubUser
        );

        assertThatThrownBy(() -> service.loadUser(mock(OAuth2UserRequest.class)))
                .isInstanceOf(AccessDeniedException.class);
    }
}
