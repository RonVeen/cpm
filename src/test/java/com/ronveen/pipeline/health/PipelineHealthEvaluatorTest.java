package com.ronveen.pipeline.health;

import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PipelineHealthEvaluatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);
    private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");

    private static final ArtefactType IMAGES = new ArtefactType(1L, "IMAGES", "Images", -3, 10, true);
    private static final ArtefactType YOUTUBE = new ArtefactType(2L, "YOUTUBE", "YouTube", -1, 20, true);
    private static final ArtefactType BLOG = new ArtefactType(3L, "BLOG", "Blog", 0, 30, true);
    private static final ArtefactType LINKEDIN = new ArtefactType(4L, "LINKEDIN", "LinkedIn", 0, 40, true);
    private static final ArtefactType MEDIUM = new ArtefactType(5L, "MEDIUM", "Medium", 1, 50, true);
    private static final ArtefactType SUBSTACK = new ArtefactType(6L, "SUBSTACK", "Substack", 1, 60, true);
    private static final ArtefactType CUSTOM = new ArtefactType(7L, null, "Bluesky Thread", 0, 70, true);

    private final PipelineHealthEvaluator evaluator = new PipelineHealthEvaluator();

    @Test
    void seoBufferViolationTriggersWhenMediumOrSubstackScheduledSameDayAsBlog() {
        LocalDate target = TODAY.plusDays(5);
        Article article = article(ArticleStatus.DRAFT, target);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.IN_PROGRESS, target, null),
                artefact(MEDIUM, ArtefactStatus.NOT_STARTED, target, null),
                artefact(SUBSTACK, ArtefactStatus.NOT_STARTED, target, null)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .filteredOn(w -> w.code() == WarningCode.SEO_BUFFER_VIOLATION)
                .hasSize(2)
                .allSatisfy(w -> assertThat(w.severity()).isEqualTo(WarningSeverity.HIGH));
    }

    @Test
    void seoBufferViolationDoesNotTriggerWhenScheduledOneDayAfterBlog() {
        LocalDate target = TODAY.plusDays(5);
        Article article = article(ArticleStatus.DRAFT, target);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.IN_PROGRESS, target, null),
                artefact(MEDIUM, ArtefactStatus.NOT_STARTED, target.plusDays(1), null),
                artefact(SUBSTACK, ArtefactStatus.NOT_STARTED, target.plusDays(1), null)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings).isEmpty();
    }

    @Test
    void seoBufferViolationTriggersWhenMediumCompleted12HoursAfterBlog() {
        LocalDate target = TODAY.minusDays(2);
        Article article = article(ArticleStatus.PUBLISHED, target);
        Instant blogDoneAt = NOW.minus(48, ChronoUnit.HOURS);
        Instant mediumDoneAt = blogDoneAt.plus(12, ChronoUnit.HOURS);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.DONE, target, blogDoneAt),
                artefact(MEDIUM, ArtefactStatus.DONE, target.plusDays(1), mediumDoneAt)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .extracting(PipelineWarning::code, PipelineWarning::severity)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        WarningCode.SEO_BUFFER_VIOLATION, WarningSeverity.HIGH));
    }

    @Test
    void seoBufferViolationDoesNotTriggerWhenMediumCompleted25HoursAfterBlog() {
        LocalDate target = TODAY.minusDays(2);
        Article article = article(ArticleStatus.PUBLISHED, target);
        Instant blogDoneAt = NOW.minus(48, ChronoUnit.HOURS);
        Instant mediumDoneAt = blogDoneAt.plus(25, ChronoUnit.HOURS);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.DONE, target, blogDoneAt),
                artefact(MEDIUM, ArtefactStatus.DONE, target.plusDays(1), mediumDoneAt)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings).isEmpty();
    }

    @Test
    void canonicalNotLiveTriggersWhenLinkedInDoneWhileBlogInReview() {
        LocalDate target = TODAY.plusDays(2);
        Article article = article(ArticleStatus.REVIEW, target);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.REVIEW, target, null),
                artefact(LINKEDIN, ArtefactStatus.DONE, target, NOW)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .filteredOn(w -> w.code() == WarningCode.CANONICAL_NOT_LIVE)
                .hasSize(1)
                .first()
                .satisfies(w -> {
                    assertThat(w.severity()).isEqualTo(WarningSeverity.MEDIUM);
                    assertThat(w.message()).contains("LinkedIn").contains("Blog");
                });
    }

    @Test
    void canonicalNotLiveTriggersWhenBlogDoneButArticleNotPublished() {
        LocalDate target = TODAY.plusDays(1);
        Article article = article(ArticleStatus.REVIEW, target);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.DONE, target, NOW.minus(30, ChronoUnit.HOURS)),
                artefact(SUBSTACK, ArtefactStatus.REVIEW, target.plusDays(1), null)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .filteredOn(w -> w.code() == WarningCode.CANONICAL_NOT_LIVE)
                .hasSize(1);
    }

    @Test
    void canonicalNotLiveClearsWhenArticlePublishedAndBlogDone() {
        LocalDate target = TODAY;
        Article article = article(ArticleStatus.PUBLISHED, target);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.DONE, target, NOW.minus(30, ChronoUnit.HOURS)),
                artefact(LINKEDIN, ArtefactStatus.DONE, target, NOW),
                artefact(SUBSTACK, ArtefactStatus.REVIEW, target.plusDays(1), null)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .extracting(PipelineWarning::code)
                .doesNotContain(WarningCode.CANONICAL_NOT_LIVE);
    }

    @Test
    void upstreamBlockerTriggersAtTMinusOneWhenNotStartedOrInProgress() {
        LocalDate targetTomorrow = TODAY.plusDays(1);
        Article article = article(ArticleStatus.DRAFT, targetTomorrow);

        List<ArtefactWithType> artefacts = List.of(
                artefact(IMAGES, ArtefactStatus.NOT_STARTED, TODAY, null),
                artefact(YOUTUBE, ArtefactStatus.IN_PROGRESS, TODAY, null)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .filteredOn(w -> w.code() == WarningCode.UPSTREAM_BLOCKER)
                .hasSize(2)
                .allSatisfy(w -> assertThat(w.severity()).isEqualTo(WarningSeverity.MEDIUM));
    }

    @Test
    void upstreamBlockerDoesNotTriggerAtTMinusTwoAndClearsInReviewOrDone() {
        LocalDate targetInTwoDays = TODAY.plusDays(2);
        Article articleAtTMinusTwo = article(ArticleStatus.DRAFT, targetInTwoDays);
        List<ArtefactWithType> blockedAtTMinusTwo = List.of(
                artefact(IMAGES, ArtefactStatus.NOT_STARTED, TODAY, null),
                artefact(YOUTUBE, ArtefactStatus.IN_PROGRESS, TODAY.plusDays(1), null)
        );

        assertThat(evaluator.evaluate(articleAtTMinusTwo, blockedAtTMinusTwo, TODAY))
                .extracting(PipelineWarning::code)
                .doesNotContain(WarningCode.UPSTREAM_BLOCKER);

        LocalDate targetTomorrow = TODAY.plusDays(1);
        Article articleAtTMinusOne = article(ArticleStatus.REVIEW, targetTomorrow);
        List<ArtefactWithType> clearedAtTMinusOne = List.of(
                artefact(IMAGES, ArtefactStatus.REVIEW, TODAY, null),
                artefact(YOUTUBE, ArtefactStatus.DONE, TODAY, NOW)
        );

        assertThat(evaluator.evaluate(articleAtTMinusOne, clearedAtTMinusOne, TODAY))
                .extracting(PipelineWarning::code)
                .doesNotContain(WarningCode.UPSTREAM_BLOCKER);
    }

    @Test
    void overdueTriggersWhenDueDateBeforeTodayAndNotDone() {
        LocalDate target = TODAY.plusDays(2);
        Article article = article(ArticleStatus.DRAFT, target);

        List<ArtefactWithType> artefacts = List.of(
                artefact(YOUTUBE, ArtefactStatus.IN_PROGRESS, TODAY.minusDays(3), null),
                artefact(BLOG, ArtefactStatus.NOT_STARTED, TODAY, null),
                artefact(IMAGES, ArtefactStatus.DONE, TODAY.minusDays(5), NOW)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .filteredOn(w -> w.code() == WarningCode.OVERDUE)
                .hasSize(1)
                .first()
                .satisfies(w -> {
                    assertThat(w.severity()).isEqualTo(WarningSeverity.HIGH);
                    assertThat(w.message()).contains("YouTube").contains(TODAY.minusDays(3).toString());
                });
    }

    @Test
    void statusMismatchTriggersWhenArticlePublishedWithOpenArtefacts() {
        Article article = article(ArticleStatus.PUBLISHED, TODAY);

        List<ArtefactWithType> artefacts = List.of(
                artefact(BLOG, ArtefactStatus.DONE, TODAY, NOW),
                artefact(MEDIUM, ArtefactStatus.NOT_STARTED, TODAY.plusDays(1), null)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .filteredOn(w -> w.code() == WarningCode.STATUS_MISMATCH)
                .hasSize(1)
                .first()
                .satisfies(w -> assertThat(w.severity()).isEqualTo(WarningSeverity.LOW));
    }

    @ParameterizedTest
    @EnumSource(value = ArticleStatus.class, names = {"IDEA", "DRAFT", "REVIEW"})
    void statusMismatchTriggersWhenAllArtefactsDoneButArticleNotPublished(ArticleStatus nonPublishedStatus) {
        Article article = article(nonPublishedStatus, TODAY.plusDays(3));

        List<ArtefactWithType> artefacts = List.of(
                artefact(LINKEDIN, ArtefactStatus.DONE, TODAY.plusDays(3), NOW)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .filteredOn(w -> w.code() == WarningCode.STATUS_MISMATCH)
                .hasSize(1)
                .first()
                .satisfies(w -> assertThat(w.severity()).isEqualTo(WarningSeverity.LOW));
    }

    @Test
    void customArtefactTypeWithNullCodeTriggersOverdueAndStatusMismatchWithoutNpe() {
        Article article = article(ArticleStatus.PUBLISHED, TODAY);
        List<ArtefactWithType> artefacts = List.of(
                artefact(CUSTOM, ArtefactStatus.IN_PROGRESS, TODAY.minusDays(1), null)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .extracting(PipelineWarning::code, PipelineWarning::severity)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(WarningCode.OVERDUE, WarningSeverity.HIGH),
                        org.assertj.core.groups.Tuple.tuple(WarningCode.STATUS_MISMATCH, WarningSeverity.LOW)
                );
    }

    @Test
    void warningsAreSortedBySeverityHighThenMediumThenLow() {
        LocalDate targetTomorrow = TODAY.plusDays(1);
        Article article = article(ArticleStatus.PUBLISHED, targetTomorrow);

        List<ArtefactWithType> artefacts = List.of(
                artefact(IMAGES, ArtefactStatus.NOT_STARTED, TODAY.minusDays(2), null),
                artefact(BLOG, ArtefactStatus.REVIEW, targetTomorrow, null),
                artefact(LINKEDIN, ArtefactStatus.DONE, targetTomorrow, NOW)
        );

        List<PipelineWarning> warnings = evaluator.evaluate(article, artefacts, TODAY);

        assertThat(warnings)
                .extracting(PipelineWarning::severity)
                .isSorted();
        assertThat(warnings)
                .extracting(PipelineWarning::code)
                .contains(WarningCode.OVERDUE, WarningCode.UPSTREAM_BLOCKER, WarningCode.CANONICAL_NOT_LIVE, WarningCode.STATUS_MISMATCH);
    }

    private static Article article(ArticleStatus status, LocalDate targetPublishDate) {
        return new Article(
                UUID.randomUUID(),
                "ART-0001",
                "Test Article",
                "test-article",
                ArticleType.ARTICLE,
                status,
                targetPublishDate,
                null,
                null,
                false,
                NOW,
                NOW,
                Set.of()
        );
    }

    private static ArtefactWithType artefact(
            ArtefactType type,
            ArtefactStatus status,
            LocalDate dueDate,
            Instant completedAt
    ) {
        ArticleArtefact artefact = new ArticleArtefact(
                UUID.randomUUID(),
                UUID.randomUUID(),
                type.id(),
                status,
                dueDate,
                false,
                completedAt,
                null,
                null,
                NOW,
                NOW
        );
        return new ArtefactWithType(artefact, type);
    }
}
