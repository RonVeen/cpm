package com.ronveen.pipeline.api;

import com.ronveen.pipeline.TestcontainersConfiguration;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactTypeRepository;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleRepository;
import com.ronveen.pipeline.article.ArticleService;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.category.Category;
import com.ronveen.pipeline.category.CategoryRepository;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@Import(TestcontainersConfiguration.class)
class PipelineApiControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private ArtefactTypeRepository artefactTypeRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private Clock clock;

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
    void listContentSupportsQueryStatusTypeCategoryAndArchivedFilters() throws Exception {
        Category javaCat = categoryRepository.findByNameIgnoreCase("Java").orElseThrow();
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        LocalDate today = LocalDate.now(clock);

        Article blog = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Java 25 Virtual Threads Deep Dive",
                "java-25-virtual-threads",
                ArticleType.BLOG,
                ArticleStatus.DRAFT,
                today.minusDays(1),
                "https://ronveen.com/blog/java-25-virtual-threads",
                "Cover pinning and structured concurrency",
                Set.of(javaCat.id()),
                Set.of(typesByCode.get("BLOG").id(), typesByCode.get("LINKEDIN").id())
        ));

        Article talk = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Spring AI MCP Talk",
                "spring-ai-mcp-talk",
                ArticleType.CONFERENCE_TALK,
                ArticleStatus.IDEA,
                today.plusDays(14),
                null,
                "Prepare live demo",
                Set.of(),
                Set.of(typesByCode.get("LINKEDIN").id())
        ));

        Article archived = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Old Archived Note",
                null,
                ArticleType.ARTICLE,
                ArticleStatus.PUBLISHED,
                today.minusDays(30),
                null,
                null,
                Set.of(),
                Set.of()
        ));
        articleService.toggleArchived(archived.id());

        // Default excludes archived
        mockMvc.perform(get("/api/v1/content"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount", is(2)))
                .andExpect(jsonPath("$.items[*].referenceKey", hasItem(blog.referenceKey())))
                .andExpect(jsonPath("$.items[*].referenceKey", hasItem(talk.referenceKey())));

        // Search by reference key (case-insensitive)
        mockMvc.perform(get("/api/v1/content").param("q", blog.referenceKey().toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount", is(1)))
                .andExpect(jsonPath("$.items[0].id", is(blog.id().toString())))
                .andExpect(jsonPath("$.items[0].referenceKey", is(blog.referenceKey())))
                .andExpect(jsonPath("$.items[0].categories[0].name", is("Java")))
                .andExpect(jsonPath("$.items[0].deliverables", hasSize(2)))
                .andExpect(jsonPath("$.items[0].warnings[*].code", hasItem("OVERDUE")));

        // Search by notes substring
        mockMvc.perform(get("/api/v1/content").param("q", "structured concurrency"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount", is(1)))
                .andExpect(jsonPath("$.items[0].referenceKey", is(blog.referenceKey())));

        // Filter by type & showArchived=true
        mockMvc.perform(get("/api/v1/content")
                        .param("type", "CONFERENCE_TALK")
                        .param("status", "IDEA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount", is(1)))
                .andExpect(jsonPath("$.items[0].referenceKey", is(talk.referenceKey())));

        mockMvc.perform(get("/api/v1/content").param("showArchived", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount", is(3)));
    }

    @Test
    void getContentDetailResolvesByReferenceKeyOrUuidAndReturns404JsonWhenMissing() throws Exception {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        LocalDate today = LocalDate.now(clock);

        Article video = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "MCP Server Demo Video",
                "mcp-server-demo",
                ArticleType.VIDEO,
                ArticleStatus.DRAFT,
                today.plusDays(5),
                null,
                "Detailed script notes here",
                Set.of(),
                Set.of(typesByCode.get("YOUTUBE").id())
        ));

        // Resolve by lowercase referenceKey
        mockMvc.perform(get("/api/v1/content/{idOrKey}", video.referenceKey().toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(video.id().toString())))
                .andExpect(jsonPath("$.referenceKey", is(video.referenceKey())))
                .andExpect(jsonPath("$.notes", is("Detailed script notes here")))
                .andExpect(jsonPath("$.deliverables", hasSize(1)))
                .andExpect(jsonPath("$.deliverables[0].typeCode", is("YOUTUBE")));

        // Resolve by UUID
        mockMvc.perform(get("/api/v1/content/{idOrKey}", video.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceKey", is(video.referenceKey())));

        // Missing key returns 404 JSON
        mockMvc.perform(get("/api/v1/content/{idOrKey}", "VID-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString("VID-9999")));
    }

    @Test
    void dueSoonWarningsAndMetadataEndpointsReturnStructuredData() throws Exception {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        LocalDate today = LocalDate.now(clock);

        // Overdue (HIGH) + Published with open deliverables (LOW)
        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Overdue Published Post",
                null,
                ArticleType.BLOG,
                ArticleStatus.PUBLISHED,
                today.minusDays(2),
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("BLOG").id())
        ));

        mockMvc.perform(get("/api/v1/due-soon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOpenCount", is(1)))
                .andExpect(jsonPath("$.groups[0].key", is("overdue")))
                .andExpect(jsonPath("$.groups[0].items[0].referenceKey", is(article.referenceKey())))
                .andExpect(jsonPath("$.groups[0].items[0].overdue", is(true)));

        // Warnings with minSeverity=LOW includes both HIGH and LOW
        mockMvc.perform(get("/api/v1/warnings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minSeverity", is("LOW")))
                .andExpect(jsonPath("$.totalCount", is(2)))
                .andExpect(jsonPath("$.warnings[0].severity", is("HIGH")))
                .andExpect(jsonPath("$.warnings[1].severity", is("LOW")));

        // Warnings with minSeverity=HIGH filters out LOW
        mockMvc.perform(get("/api/v1/warnings").param("minSeverity", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minSeverity", is("HIGH")))
                .andExpect(jsonPath("$.totalCount", is(1)))
                .andExpect(jsonPath("$.warnings[0].code", is("OVERDUE")))
                .andExpect(jsonPath("$.warnings[0].referenceKey", is(article.referenceKey())));

        // Metadata endpoint
        mockMvc.perform(get("/api/v1/metadata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[*].name", hasItem("Java")))
                .andExpect(jsonPath("$.deliverableTypes[*].code", hasItem("BLOG")))
                .andExpect(jsonPath("$.contentTypes[?(@.type=='VIDEO')].keyPrefix", hasItem("VID")))
                .andExpect(jsonPath("$.contentTypes[?(@.type=='BLOG')].keyPrefix", hasItem("BLOG")));
    }

    private Map<String, ArtefactType> artefactTypesByCode() {
        return artefactTypeRepository.findAll().stream()
                .filter(type -> type.code() != null)
                .collect(Collectors.toMap(ArtefactType::code, Function.identity()));
    }
}
