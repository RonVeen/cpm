package com.ronveen.pipeline.config;

import com.ronveen.pipeline.TestcontainersConfiguration;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactTypeRepository;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleRepository;
import com.ronveen.pipeline.article.ArticleService;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.web.WebAttributes;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SecurityConfigTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private ArtefactTypeRepository artefactTypeRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    @AfterEach
    void cleanup() {
        articleRepository.deleteAll();
    }

    @Test
    void publicPwaAndHealthEndpointsAreAccessibleWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/manifest.json"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"start_url\": \"/due-soon\"")));

        mockMvc.perform(get("/sw.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fetch")));

        mockMvc.perform(get("/icons/icon-192.png"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/icons/icon-512.png"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign in with GitHub")))
                .andExpect(content().string(containsString("/oauth2/authorization/github")));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedRoutesRedirectToLoginWhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/matrix"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/due-soon"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/calendar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/articles/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/settings"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void authenticatedUserGetsCsrfHeadersAndPwaTagsAndHtmxRequiresCsrf() throws Exception {
        mockMvc.perform(get("/matrix").with(oauth2Login()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"csrf-token\"")))
                .andExpect(content().string(containsString("hx-headers=")))
                .andExpect(content().string(containsString("rel=\"manifest\" href=\"/manifest.json\"")))
                .andExpect(content().string(containsString("apple-mobile-web-app-capable")));

        ArtefactType blogType = artefactTypeRepository.findByCode("BLOG").orElseThrow();
        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "CSRF Protected Article",
                null,
                ArticleType.ARTICLE,
                ArticleStatus.DRAFT,
                LocalDate.of(2027, 2, 1),
                null,
                null,
                Set.of(),
                Set.of(blogType.id())
        ));
        ArticleArtefact artefact = articleService.findArtefactsWithType(article.id()).getFirst().artefact();

        // Missing CSRF token must be rejected with 403
        mockMvc.perform(patch("/artefacts/{id}/cycle-status", artefact.id())
                        .with(oauth2Login())
                        .header("HX-Request", "true"))
                .andExpect(status().isForbidden());

        // Valid CSRF token succeeds with updated matrix row
        mockMvc.perform(patch("/artefacts/{id}/cycle-status", artefact.id())
                        .with(oauth2Login())
                        .with(csrf())
                        .header("HX-Request", "true")
                        .header("HX-Target", "article-row-" + article.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("In Progress")));
    }

    @Test
    void apiFailsClosedWhenApiTokenIsNotConfigured() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/content")
                        .header("Authorization", "Bearer anything"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Unauthorized")))
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void oauth2FailureRedirectsToLoginErrorWithoutStoringExceptionInSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/login/oauth2/code/github")
                        .param("error", "access_denied"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andReturn();

        var session = result.getRequest().getSession(false);
        if (session != null) {
            assertThat(session.getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION)).isNull();
        }
    }
}
