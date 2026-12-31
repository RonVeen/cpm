package com.ronveen.pipeline.config;

import com.ronveen.pipeline.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.api.token=test-secret-api-token-123")
@Import(TestcontainersConfiguration.class)
class ApiSecurityConfigTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    void apiRejectsMissingAndInvalidBearerTokensWith401JsonAndNoSession() throws Exception {
        MvcResult missingHeader = mockMvc.perform(get("/api/v1/content"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Unauthorized")))
                .andReturn();
        assertThat(missingHeader.getRequest().getSession(false)).isNull();

        MvcResult wrongToken = mockMvc.perform(get("/api/v1/content")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer wrong-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Unauthorized")))
                .andReturn();
        assertThat(wrongToken.getRequest().getSession(false)).isNull();
    }

    @Test
    void apiAcceptsValidBearerTokenStatelesslyWhileBrowserRoutesStillRequireOAuthLogin() throws Exception {
        MvcResult valid = mockMvc.perform(get("/api/v1/content")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer test-secret-api-token-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount", is(0)))
                .andReturn();
        assertThat(valid.getRequest().getSession(false)).isNull();

        mockMvc.perform(get("/api/v1/metadata")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer test-secret-api-token-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentTypes").isArray());

        // Browser UI routes remain protected by GitHub OAuth2 login
        mockMvc.perform(get("/matrix"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
