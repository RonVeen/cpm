package com.ronveen.pipeline.web;

import com.ronveen.pipeline.TestcontainersConfiguration;
import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactTypeRepository;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleRepository;
import com.ronveen.pipeline.article.ArticleService;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.article.ContentTypeArtefactRepository;
import com.ronveen.pipeline.category.Category;
import com.ronveen.pipeline.category.CategoryRepository;
import com.ronveen.pipeline.category.CategoryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@Import(TestcontainersConfiguration.class)
class MatrixControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private ArtefactTypeRepository artefactTypeRepository;

    @Autowired
    private ContentTypeArtefactRepository contentTypeArtefactRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private Clock clock;

    private MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    @AfterEach
    void cleanup() {
        articleRepository.deleteAll();
    }

    @Test
    void rootRedirectsToMatrix() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/matrix"));
    }

    @Test
    void cycleStatusUpdatesDatabaseAndReturnsRenderedMatrixRowWithRecalculatedWarnings() throws Exception {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        LocalDate futureTarget = LocalDate.now(clock).plusDays(5);

        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Spring AI Structured Outputs",
                "spring-ai-structured-outputs",
                ArticleType.ARTICLE,
                ArticleStatus.REVIEW,
                futureTarget,
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("BLOG").id(), typesByCode.get("LINKEDIN").id())
        ));

        Map<String, ArticleArtefact> byCode = articleService.findArtefactsWithType(article.id()).stream()
                .collect(Collectors.toMap(a -> a.type().code(), ArtefactWithType::artefact));

        // Move BLOG to REVIEW (not live yet) and LINKEDIN to IN_PROGRESS
        ArticleArtefact blog = byCode.get("BLOG");
        articleService.cycleArtefactStatus(blog.id()); // IN_PROGRESS
        articleService.cycleArtefactStatus(blog.id()); // REVIEW

        ArticleArtefact linkedin = byCode.get("LINKEDIN");
        linkedin = articleService.cycleArtefactStatus(linkedin.id()); // IN_PROGRESS

        // Cycle LINKEDIN via HTMX -> REVIEW (should trigger CANONICAL_NOT_LIVE warning!)
        mockMvc.perform(patch("/artefacts/{id}/cycle-status", linkedin.id())
                        .header("HX-Request", "true")
                        .header("HX-Target", "article-row-" + article.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<tr id=\"article-row-" + article.id() + "\"")))
                .andExpect(content().string(containsString("Review")))
                .andExpect(content().string(containsString("LinkedIn is marked REVIEW, but the canonical Blog post is not live yet.")));

        ArticleArtefact reloadedAfterReview = articleService.findArtefact(linkedin.id());
        assertThat(reloadedAfterReview.status()).isEqualTo(ArtefactStatus.REVIEW);
        assertThat(reloadedAfterReview.completedAt()).isNull();

        // Cycle LINKEDIN again -> DONE (sets completedAt)
        mockMvc.perform(patch("/artefacts/{id}/cycle-status", linkedin.id())
                        .header("HX-Request", "true")
                        .header("HX-Target", "article-row-" + article.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Done")))
                .andExpect(content().string(containsString("LinkedIn is marked DONE, but the canonical Blog post is not live yet.")));

        ArticleArtefact reloadedAfterDone = articleService.findArtefact(linkedin.id());
        assertThat(reloadedAfterDone.status()).isEqualTo(ArtefactStatus.DONE);
        assertThat(reloadedAfterDone.completedAt()).isNotNull();
    }

    @Test
    void cycleStatusFromDueSoonReturnsRenderedItemFragment() throws Exception {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Mobile Quick Action",
                null,
                ArticleType.SOCIAL,
                ArticleStatus.DRAFT,
                LocalDate.now(clock),
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("LINKEDIN").id())
        ));
        ArticleArtefact artefact = articleService.findArtefactsWithType(article.id()).getFirst().artefact();

        mockMvc.perform(patch("/artefacts/{id}/cycle-status", artefact.id())
                        .param("view", "duesoon")
                        .header("HX-Request", "true")
                        .header("HX-Target", "due-soon-item-" + artefact.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<article id=\"due-soon-item-" + artefact.id() + "\"")))
                .andExpect(content().string(containsString("In Progress")));
    }

    @Test
    void addAndRemoveArtefactViaHtmxReturnUpdatedMatrixRow() throws Exception {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Dynamic Cell Test",
                null,
                ArticleType.SOCIAL,
                ArticleStatus.IDEA,
                LocalDate.now(clock).plusDays(10),
                null,
                null,
                Set.of(),
                Set.of()
        ));

        Long youtubeTypeId = typesByCode.get("YOUTUBE").id();

        mockMvc.perform(post("/articles/{articleId}/artefacts/{typeId}", article.id(), youtubeTypeId)
                        .header("HX-Request", "true")
                        .header("HX-Target", "article-row-" + article.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<tr id=\"article-row-" + article.id() + "\"")))
                .andExpect(content().string(containsString("Not Started")));

        ArticleArtefact created = articleService.findArtefactsWithType(article.id()).getFirst().artefact();

        mockMvc.perform(delete("/artefacts/{id}", created.id())
                        .header("HX-Request", "true")
                        .header("HX-Target", "article-row-" + article.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<tr id=\"article-row-" + article.id() + "\"")))
                .andExpect(content().string(not(containsString("Not Started"))));

        assertThat(articleService.findArtefactsWithType(article.id())).isEmpty();
    }

    @Test
    void matrixFiltersAndDueSoonGroupingRenderCorrectly() throws Exception {
        Category javaCat = categoryRepository.findByNameIgnoreCase("Java").orElseThrow();
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        LocalDate today = LocalDate.now(clock);

        Article overdueArticle = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Overdue Java Post",
                null,
                ArticleType.ARTICLE,
                ArticleStatus.DRAFT,
                today.minusDays(2),
                null,
                null,
                Set.of(javaCat.id()),
                Set.of(typesByCode.get("BLOG").id())
        ));

        Article upcomingVideo = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Upcoming Video",
                null,
                ArticleType.VIDEO,
                ArticleStatus.IDEA,
                today.plusDays(3),
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("YOUTUBE").id())
        ));

        mockMvc.perform(get("/matrix").param("categoryId", javaCat.id().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(overdueArticle.referenceKey())))
                .andExpect(content().string(containsString("Overdue Java Post")))
                .andExpect(content().string(not(containsString("Upcoming Video"))));

        mockMvc.perform(get("/matrix").param("q", upcomingVideo.referenceKey()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(upcomingVideo.referenceKey())))
                .andExpect(content().string(containsString("Upcoming Video")))
                .andExpect(content().string(not(containsString("Overdue Java Post"))));

        mockMvc.perform(get("/due-soon"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Overdue")))
                .andExpect(content().string(containsString("Next 7 Days")))
                .andExpect(content().string(containsString(overdueArticle.referenceKey())))
                .andExpect(content().string(containsString(upcomingVideo.referenceKey())))
                .andExpect(content().string(containsString("Overdue Java Post")))
                .andExpect(content().string(containsString("Upcoming Video")));
    }

    @Test
    void articleFormCreateDetailAndSettingsCrudWorkEndToEnd() throws Exception {
        Category javaCat = categoryRepository.findByNameIgnoreCase("Java").orElseThrow();
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();

        mockMvc.perform(get("/articles/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("New Content Item")));

        mockMvc.perform(post("/articles")
                        .param("title", "JTE + HTMX in Spring Boot 4")
                        .param("type", "ARTICLE")
                        .param("status", "DRAFT")
                        .param("targetPublishDate", "2027-01-15")
                        .param("categoryIds", javaCat.id().toString())
                        .param("artefactSelectionSubmitted", "true")
                        .param("artefactTypeIds", typesByCode.get("BLOG").id().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/matrix"));

        Article created = articleRepository.findAll().getFirst();
        assertThat(created.referenceKey()).matches("ART-\\d{4}");
        mockMvc.perform(get("/articles/{id}", created.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(created.referenceKey())))
                .andExpect(content().string(containsString("JTE + HTMX in Spring Boot 4")))
                .andExpect(content().string(containsString("Deliverables (1)")));

        // Settings page + HTMX category delete protection
        mockMvc.perform(get("/settings"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pipeline Settings")));

        Category tempCat = categoryService.create("Temp Web Cat", "#112233");
        try {
            mockMvc.perform(delete("/settings/categories/{id}", tempCat.id())
                            .header("HX-Request", "true"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Category deleted.")));
            assertThat(categoryRepository.existsById(tempCat.id())).isFalse();
        } finally {
            if (categoryRepository.existsById(tempCat.id())) {
                categoryRepository.deleteById(tempCat.id());
            }
        }

        // Referenced category returns friendly error
        mockMvc.perform(delete("/settings/categories/{id}", javaCat.id())
                        .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cannot be deleted")));
    }

    @Test
    void settingsGeneratesUppercaseArtefactCodeAndSavesContentTypeDeliverables() throws Exception {
        Set<Long> originalVideoDefaults = contentTypeArtefactRepository.findActiveArtefactTypeIds(ArticleType.VIDEO);
        ArtefactType createdCustom = null;
        try {
            mockMvc.perform(post("/settings/artefact-types")
                            .param("name", "Bluesky Thread!")
                            .param("defaultOffsetDays", "1")
                            .param("sortOrder", "90"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/settings"));

            createdCustom = artefactTypeRepository.findByCode("BLUESKYTHREAD").orElseThrow();
            assertThat(createdCustom.name()).isEqualTo("Bluesky Thread!");

            mockMvc.perform(get("/settings"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("BLUESKYTHREAD")))
                    .andExpect(content().string(containsString("Content Type Deliverables")))
                    .andExpect(content().string(containsString("Bluesky Thread!")));

            Long youtubeId = artefactTypesByCode().get("YOUTUBE").id();
            mockMvc.perform(put("/settings/content-types/VIDEO/artefacts")
                            .header("HX-Request", "true")
                            .param("artefactTypeIds", youtubeId.toString(), createdCustom.id().toString()))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Updated required deliverables for Video.")));

            assertThat(contentTypeArtefactRepository.findActiveArtefactTypeIds(ArticleType.VIDEO))
                    .containsExactlyInAnyOrder(youtubeId, createdCustom.id());

            mockMvc.perform(get("/articles/new"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Bluesky Thread!")))
                    .andExpect(content().string(containsString("\"VIDEO\": [" + youtubeId + ", " + createdCustom.id() + "]")));

            // Create an article with an overdue custom artefact so Matrix table & Due Soon are populated
            articleService.createArticle(new ArticleService.CreateArticleRequest(
                    "Active vs Inactive Matrix Test",
                    null,
                    ArticleType.VIDEO,
                    ArticleStatus.DRAFT,
                    LocalDate.now(clock).minusDays(3),
                    null,
                    null,
                    Set.of(),
                    Set.of(youtubeId, createdCustom.id())
            ));

            mockMvc.perform(get("/matrix"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Bluesky Thread!")));

            // Deactivate the custom artefact type via Settings PATCH (omitting active checkbox)
            mockMvc.perform(patch("/settings/artefact-types/{id}", createdCustom.id())
                            .header("HX-Request", "true")
                            .param("name", "Bluesky Thread!")
                            .param("defaultOffsetDays", "1")
                            .param("sortOrder", "90"))
                    .andExpect(status().isOk());

            ArtefactType reloaded = artefactTypeRepository.findById(createdCustom.id()).orElseThrow();
            assertThat(reloaded.active()).isFalse();

            // Inactive artefact type must NOT appear in Matrix view (columns or warnings), New Article, or Due Soon
            mockMvc.perform(get("/matrix"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Active vs Inactive Matrix Test")))
                    .andExpect(content().string(containsString("YouTube")))
                    .andExpect(content().string(not(containsString("Bluesky Thread!"))));

            mockMvc.perform(get("/articles/new"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("YouTube")))
                    .andExpect(content().string(not(containsString("Bluesky Thread!"))))
                    .andExpect(content().string(containsString("\"VIDEO\": [" + youtubeId + "]")));

            mockMvc.perform(get("/due-soon"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("YouTube")))
                    .andExpect(content().string(not(containsString("Bluesky Thread!"))));

            mockMvc.perform(get("/settings/content-types"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("YouTube")))
                    .andExpect(content().string(not(containsString("Bluesky Thread!"))));
        } finally {
            articleRepository.deleteAll();
            contentTypeArtefactRepository.replaceArtefactTypes(ArticleType.VIDEO, originalVideoDefaults);
            if (createdCustom != null && artefactTypeRepository.existsById(createdCustom.id())) {
                artefactTypeRepository.deleteById(createdCustom.id());
            }
        }
    }

    private Map<String, ArtefactType> artefactTypesByCode() {
        return artefactTypeRepository.findAll().stream()
                .filter(type -> type.code() != null)
                .collect(Collectors.toMap(ArtefactType::code, Function.identity()));
    }
}
