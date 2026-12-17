package com.ronveen.pipeline.health;

import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
public class PipelineHealthEvaluator {

    private static final String CODE_BLOG = "BLOG";
    private static final Set<String> SYNDICATION_CODES = Set.of("MEDIUM", "SUBSTACK");
    private static final Set<String> PROMOTION_AND_SYNDICATION_CODES = Set.of("MEDIUM", "SUBSTACK", "LINKEDIN");
    private static final Set<String> UPSTREAM_CODES = Set.of("IMAGES", "YOUTUBE");
    private static final Duration SEO_BUFFER_DURATION = Duration.ofHours(24);

    public List<PipelineWarning> evaluate(
            Article article,
            List<ArtefactWithType> artefacts,
            LocalDate today
    ) {
        Objects.requireNonNull(article, "article must not be null");
        Objects.requireNonNull(today, "today must not be null");

        List<ArtefactWithType> safeArtefacts = (artefacts == null) ? List.of() : artefacts;
        List<PipelineWarning> warnings = new ArrayList<>();

        Optional<ArtefactWithType> blogOpt = findByCode(safeArtefacts, CODE_BLOG);

        evaluateSeoBufferViolations(blogOpt, safeArtefacts, warnings);
        evaluateCanonicalNotLive(article, blogOpt, safeArtefacts, warnings);
        evaluateUpstreamBlockers(article, safeArtefacts, today, warnings);
        evaluateOverdue(safeArtefacts, today, warnings);
        evaluateStatusMismatch(article, safeArtefacts, warnings);

        warnings.sort(Comparator.comparing(PipelineWarning::severity));
        return List.copyOf(warnings);
    }

    private void evaluateSeoBufferViolations(
            Optional<ArtefactWithType> blogOpt,
            List<ArtefactWithType> artefacts,
            List<PipelineWarning> warnings
    ) {
        if (blogOpt.isEmpty()) {
            return;
        }
        ArtefactWithType blog = blogOpt.get();
        ArticleArtefact blogArtefact = blog.artefact();

        for (ArtefactWithType item : artefacts) {
            String code = item.type().code();
            if (code == null || !SYNDICATION_CODES.contains(code)) {
                continue;
            }
            ArticleArtefact syndication = item.artefact();

            boolean completedViolation = blogArtefact.completedAt() != null
                    && syndication.completedAt() != null
                    && syndication.completedAt().isBefore(blogArtefact.completedAt().plus(SEO_BUFFER_DURATION));

            boolean dueDateViolation = blogArtefact.dueDate() != null
                    && syndication.dueDate() != null
                    && syndication.dueDate().isBefore(blogArtefact.dueDate().plusDays(1));

            if (completedViolation) {
                warnings.add(new PipelineWarning(
                        WarningCode.SEO_BUFFER_VIOLATION,
                        WarningSeverity.HIGH,
                        "%s was completed less than 24 hours after %s (SEO duplicate content risk)."
                                .formatted(item.type().name(), blog.type().name()),
                        syndication.id()
                ));
            } else if (dueDateViolation) {
                warnings.add(new PipelineWarning(
                        WarningCode.SEO_BUFFER_VIOLATION,
                        WarningSeverity.HIGH,
                        "%s is scheduled less than 1 day after %s (SEO duplicate content risk)."
                                .formatted(item.type().name(), blog.type().name()),
                        syndication.id()
                ));
            }
        }
    }

    private void evaluateCanonicalNotLive(
            Article article,
            Optional<ArtefactWithType> blogOpt,
            List<ArtefactWithType> artefacts,
            List<PipelineWarning> warnings
    ) {
        if (blogOpt.isEmpty()) {
            return;
        }
        ArtefactWithType blog = blogOpt.get();
        boolean canonicalIsLive = article.status() == ArticleStatus.PUBLISHED
                && blog.artefact().status() == ArtefactStatus.DONE;
        if (canonicalIsLive) {
            return;
        }

        for (ArtefactWithType item : artefacts) {
            String code = item.type().code();
            if (code == null || !PROMOTION_AND_SYNDICATION_CODES.contains(code)) {
                continue;
            }
            ArtefactStatus status = item.artefact().status();
            if (status == ArtefactStatus.REVIEW || status == ArtefactStatus.DONE) {
                warnings.add(new PipelineWarning(
                        WarningCode.CANONICAL_NOT_LIVE,
                        WarningSeverity.MEDIUM,
                        "%s is marked %s, but the canonical %s post is not live yet."
                                .formatted(item.type().name(), status.name(), blog.type().name()),
                        item.artefact().id()
                ));
            }
        }
    }

    private void evaluateUpstreamBlockers(
            Article article,
            List<ArtefactWithType> artefacts,
            LocalDate today,
            List<PipelineWarning> warnings
    ) {
        LocalDate targetPublishDate = article.targetPublishDate();
        if (targetPublishDate == null || today.isBefore(targetPublishDate.minusDays(1))) {
            return;
        }

        for (ArtefactWithType item : artefacts) {
            String code = item.type().code();
            if (code == null || !UPSTREAM_CODES.contains(code)) {
                continue;
            }
            ArtefactStatus status = item.artefact().status();
            if (status == ArtefactStatus.NOT_STARTED || status == ArtefactStatus.IN_PROGRESS) {
                String timing;
                if (today.equals(targetPublishDate.minusDays(1))) {
                    timing = "with target publish date tomorrow";
                } else if (today.equals(targetPublishDate)) {
                    timing = "with target publish date today";
                } else {
                    timing = "past target publish date (%s)".formatted(targetPublishDate);
                }
                warnings.add(new PipelineWarning(
                        WarningCode.UPSTREAM_BLOCKER,
                        WarningSeverity.MEDIUM,
                        "%s is still %s %s.".formatted(item.type().name(), status.displayName(), timing),
                        item.artefact().id()
                ));
            }
        }
    }

    private void evaluateOverdue(
            List<ArtefactWithType> artefacts,
            LocalDate today,
            List<PipelineWarning> warnings
    ) {
        for (ArtefactWithType item : artefacts) {
            ArticleArtefact artefact = item.artefact();
            if (artefact.status() != ArtefactStatus.DONE
                    && artefact.dueDate() != null
                    && artefact.dueDate().isBefore(today)) {
                warnings.add(new PipelineWarning(
                        WarningCode.OVERDUE,
                        WarningSeverity.HIGH,
                        "%s is overdue (due %s).".formatted(item.type().name(), artefact.dueDate()),
                        artefact.id()
                ));
            }
        }
    }

    private void evaluateStatusMismatch(
            Article article,
            List<ArtefactWithType> artefacts,
            List<PipelineWarning> warnings
    ) {
        if (artefacts.isEmpty()) {
            return;
        }

        long openCount = artefacts.stream()
                .filter(item -> item.artefact().status() != ArtefactStatus.DONE)
                .count();

        if (article.status() == ArticleStatus.PUBLISHED && openCount > 0) {
            String noun = (openCount == 1) ? "artefact is" : "artefacts are";
            warnings.add(new PipelineWarning(
                    WarningCode.STATUS_MISMATCH,
                    WarningSeverity.LOW,
                    "Article is marked Published, but %d %s not Done yet.".formatted(openCount, noun)
            ));
        } else if (openCount == 0 && article.status() != ArticleStatus.PUBLISHED) {
            warnings.add(new PipelineWarning(
                    WarningCode.STATUS_MISMATCH,
                    WarningSeverity.LOW,
                    "All artefacts are Done, but the article status is still %s."
                            .formatted(article.status().displayName())
            ));
        }
    }

    private static Optional<ArtefactWithType> findByCode(List<ArtefactWithType> artefacts, String code) {
        return artefacts.stream()
                .filter(item -> item.hasCode(code))
                .findFirst();
    }
}
