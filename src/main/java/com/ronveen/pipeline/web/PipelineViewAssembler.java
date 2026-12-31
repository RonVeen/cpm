package com.ronveen.pipeline.web;

import com.ronveen.pipeline.artefact.ArtefactRepository;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactTypeRepository;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleRepository;
import com.ronveen.pipeline.article.ArticleService;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.category.Category;
import com.ronveen.pipeline.category.CategoryRepository;
import com.ronveen.pipeline.health.PipelineHealthEvaluator;
import com.ronveen.pipeline.health.PipelineWarning;
import com.ronveen.pipeline.web.viewmodel.ArticleDetailView;
import com.ronveen.pipeline.web.viewmodel.ArticleFormView;
import com.ronveen.pipeline.web.viewmodel.DueSoonGroup;
import com.ronveen.pipeline.web.viewmodel.DueSoonItemView;
import com.ronveen.pipeline.web.viewmodel.DueSoonPageView;
import com.ronveen.pipeline.web.viewmodel.MatrixPageView;
import com.ronveen.pipeline.web.viewmodel.MatrixRowView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PipelineViewAssembler {

    private final ArticleService articleService;
    private final ArticleRepository articleRepository;
    private final ArtefactRepository artefactRepository;
    private final ArtefactTypeRepository artefactTypeRepository;
    private final CategoryRepository categoryRepository;
    private final PipelineHealthEvaluator healthEvaluator;
    private final Clock clock;

    public PipelineViewAssembler(
            ArticleService articleService,
            ArticleRepository articleRepository,
            ArtefactRepository artefactRepository,
            ArtefactTypeRepository artefactTypeRepository,
            CategoryRepository categoryRepository,
            PipelineHealthEvaluator healthEvaluator,
            Clock clock
    ) {
        this.articleService = articleService;
        this.articleRepository = articleRepository;
        this.artefactRepository = artefactRepository;
        this.artefactTypeRepository = artefactTypeRepository;
        this.categoryRepository = categoryRepository;
        this.healthEvaluator = healthEvaluator;
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    @Transactional(readOnly = true)
    public List<ArtefactType> activeColumns() {
        return artefactTypeRepository.findByActiveTrueOrderBySortOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public MatrixPageView buildMatrixPage(
            String query,
            ArticleStatus statusFilter,
            ArticleType typeFilter,
            Long categoryIdFilter,
            boolean showArchived
    ) {
        LocalDate today = today();
        List<ArtefactType> activeColumns = activeColumns();
        List<Category> allCategories = categoryRepository.findAllByOrderByNameAsc();
        Map<Long, Category> categoriesById = allCategories.stream()
                .collect(Collectors.toMap(Category::id, Function.identity()));
        Map<Long, ArtefactType> activeTypesById = activeColumns.stream()
                .collect(Collectors.toMap(ArtefactType::id, Function.identity()));

        String normalizedQuery = (query == null || query.isBlank()) ? null : query.trim();

        List<Article> filteredArticles = articleService.findArticles(showArchived).stream()
                .filter(a -> matchesQuery(a, normalizedQuery))
                .filter(a -> statusFilter == null || a.status() == statusFilter)
                .filter(a -> typeFilter == null || a.type() == typeFilter)
                .filter(a -> categoryIdFilter == null || a.categoryIds().contains(categoryIdFilter))
                .sorted(Comparator
                        .comparing(Article::targetPublishDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Article::createdAt, Comparator.reverseOrder()))
                .toList();

        List<UUID> articleIds = filteredArticles.stream().map(Article::id).toList();
        Map<UUID, List<ArticleArtefact>> artefactsByArticleId = articleIds.isEmpty()
                ? Map.of()
                : artefactRepository.findByArticleIdIn(articleIds).stream()
                        .collect(Collectors.groupingBy(ArticleArtefact::articleId));

        List<MatrixRowView> rows = filteredArticles.stream()
                .map(article -> toMatrixRow(
                        article,
                        artefactsByArticleId.getOrDefault(article.id(), List.of()),
                        categoriesById,
                        activeTypesById,
                        today
                ))
                .toList();

        return new MatrixPageView(
                activeColumns,
                rows,
                allCategories,
                normalizedQuery,
                statusFilter,
                typeFilter,
                categoryIdFilter,
                showArchived,
                today
        );
    }

    public static boolean matchesQuery(Article article, String normalizedQuery) {
        if (normalizedQuery == null || normalizedQuery.isBlank()) {
            return true;
        }
        String needle = normalizedQuery.toLowerCase(java.util.Locale.ROOT);
        return containsIgnoreCase(article.referenceKey(), needle)
                || containsIgnoreCase(article.title(), needle)
                || containsIgnoreCase(article.slug(), needle)
                || containsIgnoreCase(article.notes(), needle);
    }

    private static boolean containsIgnoreCase(String field, String lowercaseNeedle) {
        return field != null && field.toLowerCase(java.util.Locale.ROOT).contains(lowercaseNeedle);
    }

    @Transactional(readOnly = true)
    public MatrixRowView buildMatrixRow(UUID articleId) {
        LocalDate today = today();
        Article article = articleService.findArticle(articleId);
        List<ArticleArtefact> artefacts = artefactRepository.findByArticleId(articleId);
        Map<Long, Category> categoriesById = categoryRepository.findAllByOrderByNameAsc().stream()
                .collect(Collectors.toMap(Category::id, Function.identity()));
        Map<Long, ArtefactType> activeTypesById = activeColumns().stream()
                .collect(Collectors.toMap(ArtefactType::id, Function.identity()));
        return toMatrixRow(article, artefacts, categoriesById, activeTypesById, today);
    }

    @Transactional(readOnly = true)
    public DueSoonPageView buildDueSoonPage() {
        LocalDate today = today();
        List<ArticleArtefact> openArtefacts = artefactRepository.findAllOpenForActiveArticles();
        if (openArtefacts.isEmpty()) {
            return new DueSoonPageView(List.of(), 0, today);
        }

        Set<UUID> articleIds = openArtefacts.stream()
                .map(ArticleArtefact::articleId)
                .collect(Collectors.toSet());
        Map<UUID, Article> articlesById = articleRepository.findAllById(articleIds).stream()
                .collect(Collectors.toMap(Article::id, Function.identity()));
        Map<Long, ArtefactType> activeTypesById = activeColumns().stream()
                .collect(Collectors.toMap(ArtefactType::id, Function.identity()));
        Map<UUID, List<ArticleArtefact>> allArtefactsByArticleId = artefactRepository.findByArticleIdIn(articleIds).stream()
                .collect(Collectors.groupingBy(ArticleArtefact::articleId));

        Map<UUID, List<PipelineWarning>> warningsByArticleId = new LinkedHashMap<>();
        for (Article article : articlesById.values()) {
            List<ArtefactWithType> withTypes = toArtefactWithTypes(
                    allArtefactsByArticleId.getOrDefault(article.id(), List.of()),
                    activeTypesById
            );
            warningsByArticleId.put(article.id(), healthEvaluator.evaluate(article, withTypes, today));
        }

        List<DueSoonItemView> overdue = new ArrayList<>();
        List<DueSoonItemView> dueToday = new ArrayList<>();
        List<DueSoonItemView> nextSevenDays = new ArrayList<>();
        List<DueSoonItemView> laterOrUnscheduled = new ArrayList<>();

        LocalDate sevenDaysOut = today.plusDays(7);
        for (ArticleArtefact artefact : openArtefacts) {
            Article article = articlesById.get(artefact.articleId());
            ArtefactType type = activeTypesById.get(artefact.artefactTypeId());
            if (article == null || type == null) {
                continue;
            }
            List<PipelineWarning> relevantWarnings = filterWarningsForArtefact(
                    warningsByArticleId.getOrDefault(article.id(), List.of()),
                    artefact.id()
            );
            DueSoonItemView item = new DueSoonItemView(artefact, type, article, relevantWarnings, today);

            LocalDate dueDate = artefact.dueDate();
            if (dueDate == null || dueDate.isAfter(sevenDaysOut)) {
                laterOrUnscheduled.add(item);
            } else if (dueDate.isBefore(today)) {
                overdue.add(item);
            } else if (dueDate.isEqual(today)) {
                dueToday.add(item);
            } else {
                nextSevenDays.add(item);
            }
        }

        List<DueSoonGroup> groups = new ArrayList<>();
        if (!overdue.isEmpty()) {
            groups.add(new DueSoonGroup("overdue", "Overdue", "bg-red-100 text-red-800", overdue));
        }
        if (!dueToday.isEmpty()) {
            groups.add(new DueSoonGroup("today", "Due Today", "bg-amber-100 text-amber-800", dueToday));
        }
        if (!nextSevenDays.isEmpty()) {
            groups.add(new DueSoonGroup("next-7-days", "Next 7 Days", "bg-blue-100 text-blue-800", nextSevenDays));
        }
        if (!laterOrUnscheduled.isEmpty()) {
            groups.add(new DueSoonGroup("later", "Later / Unscheduled", "bg-slate-100 text-slate-700", laterOrUnscheduled));
        }

        return new DueSoonPageView(groups, openArtefacts.size(), today);
    }

    @Transactional(readOnly = true)
    public DueSoonItemView buildDueSoonItem(UUID artefactId) {
        LocalDate today = today();
        ArticleArtefact artefact = articleService.findArtefact(artefactId);
        Article article = articleService.findArticle(artefact.articleId());
        List<ArtefactWithType> withTypes = articleService.findArtefactsWithType(article.id());
        ArtefactType type = withTypes.stream()
                .filter(a -> a.artefact().id().equals(artefactId))
                .map(ArtefactWithType::type)
                .findFirst()
                .orElseThrow();
        List<PipelineWarning> warnings = filterWarningsForArtefact(
                healthEvaluator.evaluate(article, withTypes, today),
                artefactId
        );
        return new DueSoonItemView(artefact, type, article, warnings, today);
    }

    @Transactional(readOnly = true)
    public ArticleFormView buildNewArticleForm() {
        List<Category> categories = categoryRepository.findAllByOrderByNameAsc();
        List<ArtefactType> activeTypes = activeColumns();
        ArticleType defaultType = ArticleType.ARTICLE;

        Map<String, List<Long>> defaultsByType = new LinkedHashMap<>();
        for (ArticleType type : ArticleType.values()) {
            defaultsByType.put(type.name(), List.copyOf(articleService.defaultArtefactTypeIds(type)));
        }

        return new ArticleFormView(
                categories,
                activeTypes,
                defaultType,
                Set.copyOf(defaultsByType.getOrDefault(defaultType.name(), List.of())),
                defaultsByType
        );
    }

    @Transactional(readOnly = true)
    public ArticleDetailView buildArticleDetail(UUID articleId) {
        LocalDate today = today();
        Article article = articleService.findArticle(articleId);
        List<Category> allCategories = categoryRepository.findAllByOrderByNameAsc();
        Set<Long> selectedCategoryIds = article.categoryIds();
        List<Category> articleCategories = allCategories.stream()
                .filter(c -> selectedCategoryIds.contains(c.id()))
                .toList();

        List<ArtefactWithType> artefacts = articleService.findArtefactsWithType(articleId);
        Set<Long> attachedTypeIds = artefacts.stream()
                .map(a -> a.type().id())
                .collect(Collectors.toSet());

        List<ArtefactType> availableToAdd = activeColumns().stream()
                .filter(type -> !attachedTypeIds.contains(type.id()))
                .toList();

        List<PipelineWarning> warnings = healthEvaluator.evaluate(article, artefacts, today);

        return new ArticleDetailView(
                article,
                articleCategories,
                allCategories,
                artefacts,
                availableToAdd,
                warnings,
                today
        );
    }

    private MatrixRowView toMatrixRow(
            Article article,
            List<ArticleArtefact> artefacts,
            Map<Long, Category> categoriesById,
            Map<Long, ArtefactType> activeTypesById,
            LocalDate today
    ) {
        List<Category> categories = article.categoryIds().stream()
                .map(categoriesById::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Category::name))
                .toList();

        Map<Long, ArticleArtefact> artefactsByTypeId = artefacts.stream()
                .filter(a -> activeTypesById.containsKey(a.artefactTypeId()))
                .collect(Collectors.toMap(ArticleArtefact::artefactTypeId, Function.identity(), (a, b) -> a));

        List<ArtefactWithType> withTypes = toArtefactWithTypes(artefacts, activeTypesById);
        List<PipelineWarning> warnings = healthEvaluator.evaluate(article, withTypes, today);

        return new MatrixRowView(article, categories, artefactsByTypeId, warnings);
    }

    private static List<ArtefactWithType> toArtefactWithTypes(
            List<ArticleArtefact> artefacts,
            Map<Long, ArtefactType> allTypesById
    ) {
        return artefacts.stream()
                .map(artefact -> {
                    ArtefactType type = allTypesById.get(artefact.artefactTypeId());
                    return (type == null) ? null : new ArtefactWithType(artefact, type);
                })
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<PipelineWarning> filterWarningsForArtefact(
            List<PipelineWarning> articleWarnings,
            UUID artefactId
    ) {
        return articleWarnings.stream()
                .filter(w -> w.artefactId() == null || w.artefactId().equals(artefactId))
                .toList();
    }
}
