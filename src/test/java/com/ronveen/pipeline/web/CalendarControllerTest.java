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
import com.ronveen.pipeline.web.viewmodel.CalendarDayView;
import com.ronveen.pipeline.web.viewmodel.CalendarPageView;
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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@Import(TestcontainersConfiguration.class)
class CalendarControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private ArtefactTypeRepository artefactTypeRepository;

    @Autowired
    private PipelineViewAssembler viewAssembler;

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
    void calendarRendersMondayFirstMonthGridWithContentItemsDeliverablesAndOverdueIndicators() throws Exception {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        LocalDate today = LocalDate.now(clock);
        YearMonth currentMonth = YearMonth.from(today);

        // 1. Article targeting today+1 whose IMAGES deliverable (T-3 = today-2) is OVERDUE
        Article overdueBlog = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Java 25 Leyden Deep Dive",
                null,
                ArticleType.BLOG,
                ArticleStatus.DRAFT,
                today.plusDays(1),
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("IMAGES").id(), typesByCode.get("BLOG").id())
        ));

        // 2. Article targeting today-1 whose YOUTUBE deliverable (T-1 = today-2) is DONE (should NOT be overdue)
        Article doneVideo = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Completed Video Talk",
                null,
                ArticleType.VIDEO,
                ArticleStatus.PUBLISHED,
                today.minusDays(1),
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("YOUTUBE").id())
        ));
        ArticleArtefact doneYoutube = articleService.findArtefactsWithType(doneVideo.id()).getFirst().artefact();
        articleService.updateArtefact(doneYoutube.id(), new ArticleService.UpdateArtefactRequest(
                ArtefactStatus.DONE, null, false, null, null, null
        ));

        // 3. Archived article (must not appear)
        Article archived = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Hidden Archived Item",
                null,
                ArticleType.ARTICLE,
                ArticleStatus.IDEA,
                today,
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("LINKEDIN").id())
        ));
        articleService.toggleArchived(archived.id());

        // Verify assembler structure: Mon -> Sun weeks
        CalendarPageView page = viewAssembler.buildCalendarPage(currentMonth);
        assertThat(page.weeks()).isNotEmpty();
        assertThat(page.weeks()).allSatisfy(week -> {
            assertThat(week).hasSize(7);
            assertThat(week.getFirst().date().getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
            assertThat(week.getLast().date().getDayOfWeek()).isEqualTo(DayOfWeek.SUNDAY);
        });

        List<CalendarDayView> allDays = page.weeks().stream().flatMap(List::stream).toList();
        CalendarDayView overdueBlogDay = allDays.stream()
                .filter(d -> d.date().equals(today.plusDays(1)))
                .findFirst().orElseThrow();
        assertThat(overdueBlogDay.contentItems())
                .anySatisfy(item -> {
                    assertThat(item.article().id()).isEqualTo(overdueBlog.id());
                    assertThat(item.hasOverdueDeliverable()).isTrue();
                    assertThat(item.isPublished()).isFalse();
                });

        CalendarDayView doneVideoDay = allDays.stream()
                .filter(d -> d.date().equals(today.minusDays(1)))
                .findFirst().orElseThrow();
        assertThat(doneVideoDay.contentItems())
                .anySatisfy(item -> {
                    assertThat(item.article().id()).isEqualTo(doneVideo.id());
                    assertThat(item.hasOverdueDeliverable()).isFalse();
                    assertThat(item.isPublished()).isTrue();
                });

        CalendarDayView pastDeliverablesDay = allDays.stream()
                .filter(d -> d.date().equals(today.minusDays(2)))
                .findFirst().orElseThrow();
        assertThat(pastDeliverablesDay.deliverables())
                .anySatisfy(deliv -> {
                    assertThat(deliv.article().id()).isEqualTo(overdueBlog.id());
                    assertThat(deliv.artefactType().code()).isEqualTo("IMAGES");
                    assertThat(deliv.overdue()).isTrue();
                })
                .anySatisfy(deliv -> {
                    assertThat(deliv.article().id()).isEqualTo(doneVideo.id());
                    assertThat(deliv.artefactType().code()).isEqualTo("YOUTUBE");
                    assertThat(deliv.isDone()).isTrue();
                    assertThat(deliv.overdue()).isFalse();
                });

        // Verify rendered HTML via MockMvc
        int firstWeekNumber = page.weeks().getFirst().getFirst().isoWeekNumber();
        mockMvc.perform(get("/calendar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(page.monthLabel())))
                .andExpect(content().string(containsString("title=\"ISO week number\"")))
                .andExpect(content().string(containsString("data-week=\"" + firstWeekNumber + "\"")))
                .andExpect(content().string(containsString("aria-label=\"Week " + firstWeekNumber + "\"")))
                .andExpect(content().string(containsString("href=\"/calendar?month=" + currentMonth.minusMonths(1) + "\"")))
                .andExpect(content().string(containsString("href=\"/calendar?month=" + currentMonth.plusMonths(1) + "\"")))
                // Main content items in purple with referenceKey, title, and link to detail page
                .andExpect(content().string(containsString("href=\"/articles/" + overdueBlog.id() + "\"")))
                .andExpect(content().string(containsString("text-purple-700")))
                .andExpect(content().string(containsString(overdueBlog.referenceKey())))
                .andExpect(content().string(containsString("Java 25 Leyden Deep Dive")))
                // Published content item is struck through in purple
                .andExpect(content().string(containsString("text-purple-700/75 line-through")))
                .andExpect(content().string(containsString("Completed Video Talk")))
                // Red Matrix-category-style Overdue pill on content item with overdue deliverable
                .andExpect(content().string(containsString("style=\"--cat-color: #DC2626;\"")))
                .andExpect(content().string(containsString("Overdue")))
                // Deliverables: overdue red, open black, done muted/checked
                .andExpect(content().string(containsString("Images")))
                .andExpect(content().string(containsString("text-red-600")))
                .andExpect(content().string(containsString("text-slate-900")))
                .andExpect(content().string(containsString("YouTube")))
                .andExpect(content().string(containsString("line-through")))
                // Archived content is excluded
                .andExpect(content().string(not(containsString("Hidden Archived Item"))));
    }

    @Test
    void calendarNavigatesBetweenMonthsAndHandlesMalformedMonthGracefully() throws Exception {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        YearMonth nextMonth = YearMonth.from(LocalDate.now(clock)).plusMonths(2);
        LocalDate futurePublishDate = nextMonth.atDay(15);

        Article futureTalk = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Future Devoxx Talk",
                null,
                ArticleType.CONFERENCE_TALK,
                ArticleStatus.IDEA,
                futurePublishDate,
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("LINKEDIN").id())
        ));

        mockMvc.perform(get("/calendar").param("month", nextMonth.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(futureTalk.referenceKey())))
                .andExpect(content().string(containsString("Future Devoxx Talk")))
                .andExpect(content().string(containsString("LinkedIn")));

        // Malformed month parameter falls back to current month cleanly
        CalendarPageView currentPage = viewAssembler.buildCalendarPage(null);
        mockMvc.perform(get("/calendar").param("month", "not-a-month"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(currentPage.monthLabel())));
    }

    private Map<String, ArtefactType> artefactTypesByCode() {
        return artefactTypeRepository.findAll().stream()
                .filter(type -> type.code() != null)
                .collect(Collectors.toMap(ArtefactType::code, Function.identity()));
    }
}
