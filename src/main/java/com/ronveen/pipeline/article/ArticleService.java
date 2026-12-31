package com.ronveen.pipeline.article;

import com.ronveen.pipeline.artefact.ArtefactRepository;
import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactTypeRepository;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final ArtefactRepository artefactRepository;
    private final ArtefactTypeRepository artefactTypeRepository;
    private final ContentTypeArtefactRepository contentTypeArtefactRepository;
    private final ReferenceKeyGenerator referenceKeyGenerator;
    private final Clock clock;

    public ArticleService(
            ArticleRepository articleRepository,
            ArtefactRepository artefactRepository,
            ArtefactTypeRepository artefactTypeRepository,
            ContentTypeArtefactRepository contentTypeArtefactRepository,
            ReferenceKeyGenerator referenceKeyGenerator,
            Clock clock
    ) {
        this.articleRepository = articleRepository;
        this.artefactRepository = artefactRepository;
        this.artefactTypeRepository = artefactTypeRepository;
        this.contentTypeArtefactRepository = contentTypeArtefactRepository;
        this.referenceKeyGenerator = referenceKeyGenerator;
        this.clock = clock;
    }

    public record CreateArticleRequest(
            String title,
            String slug,
            ArticleType type,
            ArticleStatus status,
            LocalDate targetPublishDate,
            String canonicalUrl,
            String notes,
            Set<Long> categoryIds,
            Set<Long> artefactTypeIds
    ) {
    }

    public record UpdateArticleRequest(
            String title,
            String slug,
            ArticleType type,
            ArticleStatus status,
            LocalDate targetPublishDate,
            String canonicalUrl,
            String notes,
            Set<Long> categoryIds
    ) {
    }

    public record UpdateArtefactRequest(
            ArtefactStatus status,
            LocalDate dueDate,
            boolean dueDateProvided,
            Boolean dateLocked,
            String externalUrl,
            String notes
    ) {
    }

    @Transactional(readOnly = true)
    public Set<Long> defaultArtefactTypeIds(ArticleType articleType) {
        return contentTypeArtefactRepository.findActiveArtefactTypeIds(articleType);
    }

    @Transactional
    public Article createArticle(CreateArticleRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        Instant now = Instant.now(clock);
        String referenceKey = referenceKeyGenerator.nextKey(request.type());

        Article toSave = Article.create(
                referenceKey,
                request.title(),
                request.slug(),
                request.type(),
                request.status(),
                request.targetPublishDate(),
                request.canonicalUrl(),
                request.notes(),
                request.categoryIds(),
                now
        );
        Article savedArticle = articleRepository.save(toSave);

        Set<Long> selectedTypeIds = (request.artefactTypeIds() == null)
                ? defaultArtefactTypeIds(request.type())
                : new LinkedHashSet<>(request.artefactTypeIds());

        if (!selectedTypeIds.isEmpty()) {
            Map<Long, ArtefactType> typesById = loadArtefactTypesById(selectedTypeIds);
            List<ArticleArtefact> toCreate = new ArrayList<>(selectedTypeIds.size());
            for (Long typeId : selectedTypeIds) {
                ArtefactType artefactType = typesById.get(typeId);
                if (artefactType == null) {
                    throw new NoSuchElementException("ArtefactType not found: " + typeId);
                }
                LocalDate dueDate = calculateDueDate(savedArticle.targetPublishDate(), artefactType);
                toCreate.add(ArticleArtefact.create(savedArticle.id(), artefactType.id(), dueDate, now));
            }
            artefactRepository.saveAll(toCreate);
        }

        return savedArticle;
    }

    @Transactional
    public Article updateArticle(UUID articleId, UpdateArticleRequest request) {
        Objects.requireNonNull(articleId, "articleId must not be null");
        Objects.requireNonNull(request, "request must not be null");

        Article existing = findArticle(articleId);
        Instant now = Instant.now(clock);

        Article updated = existing.withUpdated(
                request.title(),
                request.slug(),
                request.type(),
                request.status(),
                request.targetPublishDate(),
                request.canonicalUrl(),
                request.notes(),
                request.categoryIds(),
                now
        );
        Article saved = articleRepository.save(updated);

        if (!Objects.equals(existing.targetPublishDate(), saved.targetPublishDate())) {
            cascadeTargetPublishDate(saved, now);
        }

        return saved;
    }

    @Transactional
    public Article toggleArchived(UUID articleId) {
        Article existing = findArticle(articleId);
        Instant now = Instant.now(clock);
        return articleRepository.save(existing.withArchived(!existing.archived(), now));
    }

    @Transactional
    public void deleteArticle(UUID articleId) {
        if (!articleRepository.existsById(articleId)) {
            throw new NoSuchElementException("Article not found: " + articleId);
        }
        articleRepository.deleteById(articleId);
    }

    @Transactional(readOnly = true)
    public Article findArticle(UUID articleId) {
        return articleRepository.findById(articleId)
                .orElseThrow(() -> new NoSuchElementException("Article not found: " + articleId));
    }

    @Transactional(readOnly = true)
    public Article findArticleByIdOrKey(String idOrKey) {
        if (idOrKey == null || idOrKey.isBlank()) {
            throw new NoSuchElementException("Article not found: " + idOrKey);
        }
        String trimmed = idOrKey.trim();
        try {
            UUID articleId = UUID.fromString(trimmed);
            return findArticle(articleId);
        } catch (IllegalArgumentException ignored) {
            return articleRepository.findByReferenceKeyIgnoreCase(trimmed)
                    .orElseThrow(() -> new NoSuchElementException("Article not found: " + trimmed));
        }
    }

    @Transactional(readOnly = true)
    public List<Article> findArticles(boolean includeArchived) {
        return includeArchived
                ? articleRepository.findAllByOrderByTargetPublishDateAscCreatedAtDesc()
                : articleRepository.findByArchivedFalseOrderByTargetPublishDateAscCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<ArtefactWithType> findArtefactsWithType(UUID articleId) {
        List<ArticleArtefact> artefacts = artefactRepository.findByArticleId(articleId);
        if (artefacts.isEmpty()) {
            return List.of();
        }
        Set<Long> typeIds = artefacts.stream()
                .map(ArticleArtefact::artefactTypeId)
                .collect(Collectors.toSet());
        Map<Long, ArtefactType> typesById = loadArtefactTypesById(typeIds);

        return artefacts.stream()
                .map(artefact -> {
                    ArtefactType type = typesById.get(artefact.artefactTypeId());
                    if (type == null) {
                        throw new IllegalStateException("Missing ArtefactType: " + artefact.artefactTypeId());
                    }
                    return new ArtefactWithType(artefact, type);
                })
                .sorted(Comparator
                        .comparingInt((ArtefactWithType a) -> a.type().sortOrder())
                        .thenComparing(a -> a.type().name()))
                .toList();
    }

    @Transactional
    public ArticleArtefact addArtefact(UUID articleId, Long artefactTypeId) {
        Article article = findArticle(articleId);
        ArtefactType artefactType = artefactTypeRepository.findById(artefactTypeId)
                .orElseThrow(() -> new NoSuchElementException("ArtefactType not found: " + artefactTypeId));

        return artefactRepository.findByArticleIdAndArtefactTypeId(articleId, artefactTypeId)
                .orElseGet(() -> {
                    Instant now = Instant.now(clock);
                    LocalDate dueDate = calculateDueDate(article.targetPublishDate(), artefactType);
                    return artefactRepository.save(ArticleArtefact.create(articleId, artefactTypeId, dueDate, now));
                });
    }

    @Transactional
    public ArticleArtefact cycleArtefactStatus(UUID artefactId) {
        ArticleArtefact existing = findArtefact(artefactId);
        Instant now = Instant.now(clock);
        return artefactRepository.save(existing.cycleStatus(now));
    }

    @Transactional
    public ArticleArtefact updateArtefactDueDate(UUID artefactId, LocalDate newDueDate) {
        ArticleArtefact existing = findArtefact(artefactId);
        Instant now = Instant.now(clock);
        return artefactRepository.save(existing.withManualDueDate(newDueDate, now));
    }

    @Transactional
    public ArticleArtefact setArtefactDateLocked(UUID artefactId, boolean locked) {
        ArticleArtefact existing = findArtefact(artefactId);
        Instant now = Instant.now(clock);
        return artefactRepository.save(existing.withDateLocked(locked, now));
    }

    @Transactional
    public ArticleArtefact updateArtefact(UUID artefactId, UpdateArtefactRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        ArticleArtefact existing = findArtefact(artefactId);
        Instant now = Instant.now(clock);

        LocalDate effectiveDueDate = existing.dueDate();
        boolean effectiveLocked = existing.dateLocked();

        if (request.dueDateProvided() && !Objects.equals(existing.dueDate(), request.dueDate())) {
            effectiveDueDate = request.dueDate();
            effectiveLocked = true;
        } else if (request.dateLocked() != null) {
            effectiveLocked = request.dateLocked();
        }

        String normalizedExternalUrl = normalizeOptional(request.externalUrl());
        String normalizedNotes = normalizeOptional(request.notes());

        ArticleArtefact updated = existing.withUpdatedFields(
                request.status(),
                effectiveDueDate,
                effectiveLocked,
                normalizedExternalUrl,
                normalizedNotes,
                now
        );
        return artefactRepository.save(updated);
    }

    @Transactional
    public void removeArtefact(UUID artefactId) {
        if (!artefactRepository.existsById(artefactId)) {
            throw new NoSuchElementException("ArticleArtefact not found: " + artefactId);
        }
        artefactRepository.deleteById(artefactId);
    }

    @Transactional(readOnly = true)
    public ArticleArtefact findArtefact(UUID artefactId) {
        return artefactRepository.findById(artefactId)
                .orElseThrow(() -> new NoSuchElementException("ArticleArtefact not found: " + artefactId));
    }

    private void cascadeTargetPublishDate(Article article, Instant now) {
        List<ArticleArtefact> artefacts = artefactRepository.findByArticleId(article.id());
        if (artefacts.isEmpty()) {
            return;
        }
        Set<Long> typeIds = artefacts.stream()
                .map(ArticleArtefact::artefactTypeId)
                .collect(Collectors.toSet());
        Map<Long, ArtefactType> typesById = loadArtefactTypesById(typeIds);

        List<ArticleArtefact> updatedArtefacts = new ArrayList<>();
        for (ArticleArtefact artefact : artefacts) {
            if (artefact.status() == ArtefactStatus.DONE || artefact.dateLocked()) {
                continue;
            }
            ArtefactType artefactType = typesById.get(artefact.artefactTypeId());
            if (artefactType == null) {
                continue;
            }
            LocalDate recalculatedDueDate = calculateDueDate(article.targetPublishDate(), artefactType);
            updatedArtefacts.add(artefact.withCascadedDueDate(recalculatedDueDate, now));
        }

        if (!updatedArtefacts.isEmpty()) {
            artefactRepository.saveAll(updatedArtefacts);
        }
    }

    private Map<Long, ArtefactType> loadArtefactTypesById(Collection<Long> typeIds) {
        return artefactTypeRepository.findAllById(typeIds).stream()
                .collect(Collectors.toMap(ArtefactType::id, Function.identity()));
    }

    private static LocalDate calculateDueDate(LocalDate targetPublishDate, ArtefactType artefactType) {
        return (targetPublishDate == null)
                ? null
                : targetPublishDate.plusDays(artefactType.defaultOffsetDays());
    }

    private static String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
