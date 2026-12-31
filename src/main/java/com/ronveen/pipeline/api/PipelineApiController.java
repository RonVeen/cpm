package com.ronveen.pipeline.api;

import com.ronveen.pipeline.api.PipelineApiModels.CategoryDto;
import com.ronveen.pipeline.api.PipelineApiModels.ContentDetailDto;
import com.ronveen.pipeline.api.PipelineApiModels.ContentListResponse;
import com.ronveen.pipeline.api.PipelineApiModels.ContentSummaryDto;
import com.ronveen.pipeline.api.PipelineApiModels.ContentTypeMetadataDto;
import com.ronveen.pipeline.api.PipelineApiModels.ContentWarningItemDto;
import com.ronveen.pipeline.api.PipelineApiModels.DeliverableTypeDto;
import com.ronveen.pipeline.api.PipelineApiModels.DueSoonResponse;
import com.ronveen.pipeline.api.PipelineApiModels.MetadataResponse;
import com.ronveen.pipeline.api.PipelineApiModels.WarningsResponse;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleService;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.article.ContentTypeArtefactRepository;
import com.ronveen.pipeline.category.CategoryService;
import com.ronveen.pipeline.health.PipelineWarning;
import com.ronveen.pipeline.health.WarningSeverity;
import com.ronveen.pipeline.web.PipelineViewAssembler;
import com.ronveen.pipeline.web.viewmodel.ArticleDetailView;
import com.ronveen.pipeline.web.viewmodel.MatrixPageView;
import com.ronveen.pipeline.web.viewmodel.MatrixRowView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class PipelineApiController {

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final ContentTypeArtefactRepository contentTypeArtefactRepository;
    private final PipelineViewAssembler viewAssembler;

    public PipelineApiController(
            ArticleService articleService,
            CategoryService categoryService,
            ContentTypeArtefactRepository contentTypeArtefactRepository,
            PipelineViewAssembler viewAssembler
    ) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.contentTypeArtefactRepository = contentTypeArtefactRepository;
        this.viewAssembler = viewAssembler;
    }

    @GetMapping("/content")
    public ContentListResponse listContent(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ArticleStatus status,
            @RequestParam(required = false) ArticleType type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean showArchived
    ) {
        MatrixPageView page = viewAssembler.buildMatrixPage(q, status, type, categoryId, showArchived);
        List<ContentSummaryDto> items = page.rows().stream()
                .map(row -> ContentSummaryDto.from(row, page.columns(), page.today()))
                .toList();
        return new ContentListResponse(page.today(), items.size(), items);
    }

    @GetMapping("/content/{idOrKey}")
    public ContentDetailDto getContentDetail(@PathVariable String idOrKey) {
        Article article = articleService.findArticleByIdOrKey(idOrKey);
        ArticleDetailView detail = viewAssembler.buildArticleDetail(article.id());
        return ContentDetailDto.from(detail);
    }

    @GetMapping("/due-soon")
    public DueSoonResponse getDueSoon() {
        return DueSoonResponse.from(viewAssembler.buildDueSoonPage());
    }

    @GetMapping("/warnings")
    public WarningsResponse listWarnings(
            @RequestParam(defaultValue = "LOW") WarningSeverity minSeverity
    ) {
        MatrixPageView page = viewAssembler.buildMatrixPage(null, null, null, null, false);
        List<ContentWarningItemDto> warnings = new ArrayList<>();

        for (MatrixRowView row : page.rows()) {
            Article article = row.article();
            for (PipelineWarning warning : row.warnings()) {
                if (warning.severity().ordinal() <= minSeverity.ordinal()) {
                    warnings.add(new ContentWarningItemDto(
                            article.id(),
                            article.referenceKey(),
                            article.title(),
                            article.type().name(),
                            article.status().name(),
                            article.targetPublishDate(),
                            warning.code().name(),
                            warning.severity().name(),
                            warning.message(),
                            warning.artefactId()
                    ));
                }
            }
        }

        warnings.sort(Comparator
                .comparing((ContentWarningItemDto w) -> WarningSeverity.valueOf(w.severity()))
                .thenComparing(ContentWarningItemDto::targetPublishDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ContentWarningItemDto::referenceKey));

        return new WarningsResponse(page.today(), minSeverity.name(), warnings.size(), List.copyOf(warnings));
    }

    @GetMapping("/metadata")
    public MetadataResponse getMetadata() {
        List<CategoryDto> categories = categoryService.findAll().stream()
                .map(CategoryDto::from)
                .toList();

        List<ArtefactType> activeTypes = viewAssembler.activeColumns();
        List<DeliverableTypeDto> deliverableTypes = activeTypes.stream()
                .map(DeliverableTypeDto::from)
                .toList();
        Map<Long, DeliverableTypeDto> activeDtosById = deliverableTypes.stream()
                .collect(Collectors.toMap(DeliverableTypeDto::id, Function.identity()));

        Map<ArticleType, Set<Long>> mappings = contentTypeArtefactRepository.findAllMappings();
        List<ContentTypeMetadataDto> contentTypes = new ArrayList<>();
        for (ArticleType articleType : ArticleType.values()) {
            Set<Long> typeIds = mappings.getOrDefault(articleType, Set.of());
            List<DeliverableTypeDto> defaults = typeIds.stream()
                    .map(activeDtosById::get)
                    .filter(Objects::nonNull)
                    .toList();
            contentTypes.add(ContentTypeMetadataDto.from(articleType, defaults));
        }

        return new MetadataResponse(categories, deliverableTypes, List.copyOf(contentTypes));
    }
}
