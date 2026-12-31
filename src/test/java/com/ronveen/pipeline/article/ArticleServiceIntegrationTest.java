package com.ronveen.pipeline.article;

import com.ronveen.pipeline.TestcontainersConfiguration;
import com.ronveen.pipeline.artefact.ArtefactRepository;
import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactTypeRepository;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.category.Category;
import com.ronveen.pipeline.category.CategoryInUseException;
import com.ronveen.pipeline.category.CategoryRepository;
import com.ronveen.pipeline.category.CategoryService;
import com.ronveen.pipeline.health.PipelineHealthEvaluator;
import com.ronveen.pipeline.health.PipelineWarning;
import com.ronveen.pipeline.health.WarningCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ArticleServiceIntegrationTest {

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private ArtefactRepository artefactRepository;

    @Autowired
    private ArtefactTypeRepository artefactTypeRepository;

    @Autowired
    private ContentTypeArtefactRepository contentTypeArtefactRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private PipelineHealthEvaluator healthEvaluator;

    @AfterEach
    void cleanupArticles() {
        articleRepository.deleteAll();
    }

    @Test
    void createArticleScaffoldsSelectedArtefactsWithBackwardSchedulingAndLinksMultipleCategories() {
        Category javaCategory = categoryRepository.findByNameIgnoreCase("Java").orElseThrow();
        Category aiCategory = categoryRepository.findByNameIgnoreCase("AI").orElseThrow();
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();

        LocalDate targetDate = LocalDate.of(2026, 12, 20);
        Set<Long> selectedTypeIds = Set.of(
                typesByCode.get("IMAGES").id(),
                typesByCode.get("YOUTUBE").id(),
                typesByCode.get("BLOG").id(),
                typesByCode.get("LINKEDIN").id(),
                typesByCode.get("MEDIUM").id(),
                typesByCode.get("SUBSTACK").id()
        );

        Article created = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Spring Boot 4 and Java 25",
                "spring-boot-4-java-25",
                ArticleType.ARTICLE,
                ArticleStatus.DRAFT,
                targetDate,
                "https://ronveen.com/blog/spring-boot-4-java-25",
                "Initial outline",
                Set.of(javaCategory.id(), aiCategory.id()),
                selectedTypeIds
        ));

        assertThat(created.id()).isNotNull();
        assertThat(created.referenceKey()).matches("ART-\\d{4}");

        Article reloaded = articleService.findArticle(created.id());
        assertThat(reloaded.referenceKey()).isEqualTo(created.referenceKey());
        assertThat(reloaded.title()).isEqualTo("Spring Boot 4 and Java 25");
        assertThat(reloaded.categoryIds()).containsExactlyInAnyOrder(javaCategory.id(), aiCategory.id());

        // Lookup by UUID and case-insensitive reference key preserves categories
        assertThat(articleService.findArticleByIdOrKey(created.id().toString()).referenceKey())
                .isEqualTo(created.referenceKey());
        Article foundByLowerKey = articleService.findArticleByIdOrKey(created.referenceKey().toLowerCase());
        assertThat(foundByLowerKey.id()).isEqualTo(created.id());
        assertThat(foundByLowerKey.categoryIds()).containsExactlyInAnyOrder(javaCategory.id(), aiCategory.id());

        List<ArtefactWithType> artefacts = articleService.findArtefactsWithType(created.id());
        assertThat(artefacts).hasSize(6);

        Map<String, LocalDate> dueDatesByCode = artefacts.stream()
                .collect(Collectors.toMap(a -> a.type().code(), a -> a.artefact().dueDate()));
        assertThat(dueDatesByCode)
                .containsEntry("IMAGES", targetDate.minusDays(3))
                .containsEntry("YOUTUBE", targetDate.minusDays(1))
                .containsEntry("BLOG", targetDate)
                .containsEntry("LINKEDIN", targetDate)
                .containsEntry("MEDIUM", targetDate.plusDays(1))
                .containsEntry("SUBSTACK", targetDate.plusDays(1));
        assertThat(artefacts)
                .allSatisfy(a -> {
                    assertThat(a.artefact().status()).isEqualTo(ArtefactStatus.NOT_STARTED);
                    assertThat(a.artefact().dateLocked()).isFalse();
                    assertThat(a.artefact().completedAt()).isNull();
                });
    }

    @Test
    void createArticleUsesDefaultTemplateArtefactsWhenSelectionOmitted() {
        LocalDate targetDate = LocalDate.of(2026, 12, 24);

        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Default Template Article",
                null,
                ArticleType.ARTICLE,
                ArticleStatus.IDEA,
                targetDate,
                null,
                null,
                Set.of(),
                null
        ));

        List<ArtefactWithType> artefacts = articleService.findArtefactsWithType(article.id());
        assertThat(artefacts)
                .extracting(a -> a.type().code())
                .containsExactly("BLOG", "LINKEDIN", "MEDIUM", "SUBSTACK");

        Article blog = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Default Blog Post",
                null,
                ArticleType.BLOG,
                ArticleStatus.IDEA,
                targetDate,
                null,
                null,
                Set.of(),
                null
        ));
        assertThat(articleService.findArticle(blog.id()).type()).isEqualTo(ArticleType.BLOG);
        assertThat(blog.referenceKey()).matches("BLOG-\\d{4}");
        assertThat(articleService.findArtefactsWithType(blog.id()))
                .extracting(a -> a.type().code())
                .containsExactly("BLOG", "LINKEDIN", "MEDIUM", "SUBSTACK");

        // Second blog gets sequential key; changing type later preserves referenceKey immutably
        Article secondBlog = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Second Blog Post",
                null,
                ArticleType.BLOG,
                ArticleStatus.IDEA,
                targetDate,
                null,
                null,
                Set.of(),
                null
        ));
        long firstNum = Long.parseLong(blog.referenceKey().substring("BLOG-".length()));
        long secondNum = Long.parseLong(secondBlog.referenceKey().substring("BLOG-".length()));
        assertThat(secondNum).isEqualTo(firstNum + 1);

        Article changedType = articleService.updateArticle(secondBlog.id(), new ArticleService.UpdateArticleRequest(
                secondBlog.title(),
                secondBlog.slug(),
                ArticleType.VIDEO,
                ArticleStatus.DRAFT,
                targetDate,
                null,
                null,
                Set.of()
        ));
        assertThat(changedType.type()).isEqualTo(ArticleType.VIDEO);
        assertThat(changedType.referenceKey()).isEqualTo(secondBlog.referenceKey());
    }

    @Test
    void shiftingTargetPublishDateCascadesToOpenUnlockedArtefactsAndSkipsDoneAndLocked() {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        LocalDate originalTarget = LocalDate.of(2026, 12, 20);
        LocalDate shiftedTarget = LocalDate.of(2026, 12, 28);

        Article created = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Cascading Reschedule Test",
                null,
                ArticleType.ARTICLE,
                ArticleStatus.DRAFT,
                originalTarget,
                null,
                null,
                Set.of(),
                Set.of(
                        typesByCode.get("IMAGES").id(),
                        typesByCode.get("BLOG").id(),
                        typesByCode.get("MEDIUM").id(),
                        typesByCode.get("SUBSTACK").id()
                )
        ));

        Map<String, ArticleArtefact> byCode = articleService.findArtefactsWithType(created.id()).stream()
                .collect(Collectors.toMap(a -> a.type().code(), ArtefactWithType::artefact));

        // Mark IMAGES as DONE (must NOT be shifted)
        ArticleArtefact images = byCode.get("IMAGES");
        images = articleService.cycleArtefactStatus(images.id()); // IN_PROGRESS
        images = articleService.cycleArtefactStatus(images.id()); // REVIEW
        images = articleService.cycleArtefactStatus(images.id()); // DONE
        assertThat(images.status()).isEqualTo(ArtefactStatus.DONE);
        assertThat(images.completedAt()).isNotNull();

        // Manually edit MEDIUM due date (auto-locks dateLocked=true; must NOT be shifted)
        LocalDate manualMediumDate = LocalDate.of(2026, 12, 23);
        ArticleArtefact medium = articleService.updateArtefactDueDate(byCode.get("MEDIUM").id(), manualMediumDate);
        assertThat(medium.dateLocked()).isTrue();
        assertThat(medium.dueDate()).isEqualTo(manualMediumDate);

        // Shift target publish date
        articleService.updateArticle(created.id(), new ArticleService.UpdateArticleRequest(
                created.title(),
                created.slug(),
                created.type(),
                created.status(),
                shiftedTarget,
                created.canonicalUrl(),
                created.notes(),
                created.categoryIds()
        ));

        Map<String, ArticleArtefact> afterShift = articleService.findArtefactsWithType(created.id()).stream()
                .collect(Collectors.toMap(a -> a.type().code(), ArtefactWithType::artefact));

        // Open unlocked artefacts shifted
        assertThat(afterShift.get("BLOG").dueDate()).isEqualTo(shiftedTarget);
        assertThat(afterShift.get("SUBSTACK").dueDate()).isEqualTo(shiftedTarget.plusDays(1));
        assertThat(afterShift.get("BLOG").dateLocked()).isFalse();

        // DONE artefact kept original due date
        assertThat(afterShift.get("IMAGES").dueDate()).isEqualTo(originalTarget.minusDays(3));
        assertThat(afterShift.get("IMAGES").status()).isEqualTo(ArtefactStatus.DONE);

        // Locked artefact kept manual due date
        assertThat(afterShift.get("MEDIUM").dueDate()).isEqualTo(manualMediumDate);
        assertThat(afterShift.get("MEDIUM").dateLocked()).isTrue();

        // Unlock MEDIUM and shift again -> now MEDIUM cascades too
        articleService.setArtefactDateLocked(medium.id(), false);
        LocalDate secondShift = LocalDate.of(2027, 1, 5);
        articleService.updateArticle(created.id(), new ArticleService.UpdateArticleRequest(
                created.title(),
                created.slug(),
                created.type(),
                created.status(),
                secondShift,
                created.canonicalUrl(),
                created.notes(),
                created.categoryIds()
        ));

        Map<String, ArticleArtefact> afterSecondShift = articleService.findArtefactsWithType(created.id()).stream()
                .collect(Collectors.toMap(a -> a.type().code(), ArtefactWithType::artefact));
        assertThat(afterSecondShift.get("MEDIUM").dueDate()).isEqualTo(secondShift.plusDays(1));
    }

    @Test
    void cyclingArtefactStatusUpdatesCompletedAtCorrectly() {
        Map<String, ArtefactType> typesByCode = artefactTypesByCode();
        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Status Cycle Test",
                null,
                ArticleType.SOCIAL,
                ArticleStatus.DRAFT,
                LocalDate.of(2026, 12, 22),
                null,
                null,
                Set.of(),
                Set.of(typesByCode.get("LINKEDIN").id())
        ));

        ArticleArtefact artefact = articleService.findArtefactsWithType(article.id()).getFirst().artefact();
        assertThat(artefact.status()).isEqualTo(ArtefactStatus.NOT_STARTED);
        assertThat(artefact.completedAt()).isNull();

        artefact = articleService.cycleArtefactStatus(artefact.id());
        assertThat(artefact.status()).isEqualTo(ArtefactStatus.IN_PROGRESS);
        assertThat(artefact.completedAt()).isNull();

        artefact = articleService.cycleArtefactStatus(artefact.id());
        assertThat(artefact.status()).isEqualTo(ArtefactStatus.REVIEW);
        assertThat(artefact.completedAt()).isNull();

        artefact = articleService.cycleArtefactStatus(artefact.id());
        assertThat(artefact.status()).isEqualTo(ArtefactStatus.DONE);
        assertThat(artefact.completedAt()).isNotNull();

        artefact = articleService.cycleArtefactStatus(artefact.id());
        assertThat(artefact.status()).isEqualTo(ArtefactStatus.NOT_STARTED);
        assertThat(artefact.completedAt()).isNull();
    }

    @Test
    void deletingReferencedCategoryFailsCleanlyWhileDeletingUnusedCategorySucceeds() {
        Category customCategory = categoryService.create("Temp Category", "#123456");

        Article article = articleService.createArticle(new ArticleService.CreateArticleRequest(
                "Category Integrity Test",
                null,
                ArticleType.SOCIAL,
                ArticleStatus.IDEA,
                null,
                null,
                null,
                Set.of(customCategory.id()),
                Set.of()
        ));

        // Service-level clean failure
        assertThatThrownBy(() -> categoryService.delete(customCategory.id()))
                .isInstanceOf(CategoryInUseException.class);

        // Database FK ON DELETE RESTRICT enforcement
        assertThatThrownBy(() -> categoryRepository.deleteById(customCategory.id()))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Once article is deleted, category can be deleted cleanly
        articleService.deleteArticle(article.id());
        categoryService.delete(customCategory.id());
        assertThat(categoryRepository.existsById(customCategory.id())).isFalse();
    }

    @Test
    void customArtefactTypeGeneratesUppercaseCodeAndCanBeAssignedToContentType() {
        ArtefactType newsletter = artefactTypeRepository.save(
                ArtefactType.createCustom("Newsletter Blurb!", 2, 80)
        );
        Set<Long> originalVideoDefaults = contentTypeArtefactRepository.findActiveArtefactTypeIds(ArticleType.VIDEO);
        try {
            assertThat(newsletter.code()).isEqualTo("NEWSLETTERBLURB");

            Map<String, ArtefactType> typesByCode = artefactTypesByCode();
            Long youtubeId = typesByCode.get("YOUTUBE").id();

            // Configure VIDEO to require YOUTUBE + custom NEWSLETTERBLURB
            contentTypeArtefactRepository.replaceArtefactTypes(
                    ArticleType.VIDEO,
                    List.of(youtubeId, newsletter.id())
            );

            LocalDate pastTarget = LocalDate.of(2026, 12, 10);
            Article video = articleService.createArticle(new ArticleService.CreateArticleRequest(
                    "Custom Content Type Deliverables Test",
                    null,
                    ArticleType.VIDEO,
                    ArticleStatus.DRAFT,
                    pastTarget,
                    null,
                    null,
                    Set.of(),
                    null
            ));

            List<ArtefactWithType> artefacts = articleService.findArtefactsWithType(video.id());
            assertThat(artefacts)
                    .extracting(a -> a.type().code())
                    .containsExactly("YOUTUBE", "NEWSLETTERBLURB");

            ArticleArtefact newsletterArtefact = artefacts.get(1).artefact();
            assertThat(newsletterArtefact.dueDate()).isEqualTo(pastTarget.plusDays(2));

            List<PipelineWarning> warnings = healthEvaluator.evaluate(
                    video,
                    artefacts,
                    LocalDate.of(2026, 12, 17)
            );
            assertThat(warnings)
                    .extracting(PipelineWarning::code)
                    .contains(WarningCode.OVERDUE);

            articleService.removeArtefact(newsletterArtefact.id());
            assertThat(artefactRepository.findByArticleId(video.id())).hasSize(1);
        } finally {
            contentTypeArtefactRepository.replaceArtefactTypes(ArticleType.VIDEO, originalVideoDefaults);
            articleRepository.deleteAll();
            artefactTypeRepository.deleteById(newsletter.id());
        }
    }

    private Map<String, ArtefactType> artefactTypesByCode() {
        return artefactTypeRepository.findAll().stream()
                .filter(type -> type.code() != null)
                .collect(Collectors.toMap(ArtefactType::code, Function.identity()));
    }
}
