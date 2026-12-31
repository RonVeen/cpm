package com.ronveen.pipeline.api;

import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.category.Category;
import com.ronveen.pipeline.health.PipelineWarning;
import com.ronveen.pipeline.web.viewmodel.ArticleDetailView;
import com.ronveen.pipeline.web.viewmodel.DueSoonGroup;
import com.ronveen.pipeline.web.viewmodel.DueSoonItemView;
import com.ronveen.pipeline.web.viewmodel.DueSoonPageView;
import com.ronveen.pipeline.web.viewmodel.MatrixRowView;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PipelineApiModels {

    private PipelineApiModels() {
    }

    public record CategoryDto(Long id, String name, String colorHex) {
        public static CategoryDto from(Category category) {
            return new CategoryDto(category.id(), category.name(), category.colorHex());
        }
    }

    public record WarningDto(String code, String severity, String message, UUID artefactId) {
        public static WarningDto from(PipelineWarning warning) {
            return new WarningDto(
                    warning.code().name(),
                    warning.severity().name(),
                    warning.message(),
                    warning.artefactId()
            );
        }
    }

    public record DeliverableSummaryDto(
            UUID id,
            Long typeId,
            String typeCode,
            String typeName,
            String status,
            String statusDisplayName,
            LocalDate dueDate,
            boolean dateLocked,
            Instant completedAt,
            String externalUrl,
            boolean overdue
    ) {
        public static DeliverableSummaryDto from(
                ArticleArtefact artefact,
                ArtefactType type,
                boolean overdue
        ) {
            return new DeliverableSummaryDto(
                    artefact.id(),
                    type.id(),
                    type.code(),
                    type.name(),
                    artefact.status().name(),
                    artefact.status().displayName(),
                    artefact.dueDate(),
                    artefact.dateLocked(),
                    artefact.completedAt(),
                    artefact.externalUrl(),
                    overdue
            );
        }
    }

    public record DeliverableDetailDto(
            UUID id,
            Long typeId,
            String typeCode,
            String typeName,
            int defaultOffsetDays,
            String status,
            String statusDisplayName,
            LocalDate dueDate,
            boolean dateLocked,
            Instant completedAt,
            String externalUrl,
            String notes,
            boolean overdue
    ) {
        public static DeliverableDetailDto from(ArtefactWithType item, LocalDate today) {
            ArticleArtefact artefact = item.artefact();
            ArtefactType type = item.type();
            boolean overdue = artefact.status() != com.ronveen.pipeline.artefact.ArtefactStatus.DONE
                    && artefact.dueDate() != null
                    && artefact.dueDate().isBefore(today);
            return new DeliverableDetailDto(
                    artefact.id(),
                    type.id(),
                    type.code(),
                    type.name(),
                    type.defaultOffsetDays(),
                    artefact.status().name(),
                    artefact.status().displayName(),
                    artefact.dueDate(),
                    artefact.dateLocked(),
                    artefact.completedAt(),
                    artefact.externalUrl(),
                    artefact.notes(),
                    overdue
            );
        }
    }

    public record ContentSummaryDto(
            UUID id,
            String referenceKey,
            String title,
            String slug,
            String type,
            String typeDisplayName,
            String status,
            String statusDisplayName,
            LocalDate targetPublishDate,
            String canonicalUrl,
            boolean archived,
            List<CategoryDto> categories,
            List<DeliverableSummaryDto> deliverables,
            List<WarningDto> warnings
    ) {
        public static ContentSummaryDto from(
                MatrixRowView row,
                List<ArtefactType> columns,
                LocalDate today
        ) {
            Article article = row.article();
            List<DeliverableSummaryDto> deliverables = new ArrayList<>();
            for (ArtefactType column : columns) {
                ArticleArtefact artefact = row.artefactFor(column.id());
                if (artefact != null) {
                    deliverables.add(DeliverableSummaryDto.from(
                            artefact,
                            column,
                            row.isOverdue(artefact, today)
                    ));
                }
            }
            return new ContentSummaryDto(
                    article.id(),
                    article.referenceKey(),
                    article.title(),
                    article.slug(),
                    article.type().name(),
                    article.type().displayName(),
                    article.status().name(),
                    article.status().displayName(),
                    article.targetPublishDate(),
                    article.canonicalUrl(),
                    article.archived(),
                    row.categories().stream().map(CategoryDto::from).toList(),
                    List.copyOf(deliverables),
                    row.warnings().stream().map(WarningDto::from).toList()
            );
        }
    }

    public record ContentListResponse(
            LocalDate asOf,
            int totalCount,
            List<ContentSummaryDto> items
    ) {
    }

    public record ContentDetailDto(
            UUID id,
            String referenceKey,
            String title,
            String slug,
            String type,
            String typeDisplayName,
            String status,
            String statusDisplayName,
            LocalDate targetPublishDate,
            String canonicalUrl,
            String notes,
            boolean archived,
            Instant createdAt,
            Instant updatedAt,
            List<CategoryDto> categories,
            List<DeliverableDetailDto> deliverables,
            List<WarningDto> warnings
    ) {
        public static ContentDetailDto from(ArticleDetailView detail) {
            Article article = detail.article();
            return new ContentDetailDto(
                    article.id(),
                    article.referenceKey(),
                    article.title(),
                    article.slug(),
                    article.type().name(),
                    article.type().displayName(),
                    article.status().name(),
                    article.status().displayName(),
                    article.targetPublishDate(),
                    article.canonicalUrl(),
                    article.notes(),
                    article.archived(),
                    article.createdAt(),
                    article.updatedAt(),
                    detail.articleCategories().stream().map(CategoryDto::from).toList(),
                    detail.artefacts().stream()
                            .map(a -> DeliverableDetailDto.from(a, detail.today()))
                            .toList(),
                    detail.warnings().stream().map(WarningDto::from).toList()
            );
        }
    }

    public record DueSoonItemDto(
            UUID deliverableId,
            Long deliverableTypeId,
            String deliverableTypeCode,
            String deliverableTypeName,
            String status,
            String statusDisplayName,
            LocalDate dueDate,
            boolean dateLocked,
            boolean overdue,
            boolean dueToday,
            UUID contentId,
            String referenceKey,
            String contentTitle,
            String contentType,
            String contentTypeDisplayName,
            String contentStatus,
            LocalDate targetPublishDate,
            List<WarningDto> warnings
    ) {
        public static DueSoonItemDto from(DueSoonItemView item) {
            return new DueSoonItemDto(
                    item.artefact().id(),
                    item.artefactType().id(),
                    item.artefactType().code(),
                    item.artefactType().name(),
                    item.artefact().status().name(),
                    item.artefact().status().displayName(),
                    item.artefact().dueDate(),
                    item.artefact().dateLocked(),
                    item.isOverdue(),
                    item.isDueToday(),
                    item.article().id(),
                    item.article().referenceKey(),
                    item.article().title(),
                    item.article().type().name(),
                    item.article().type().displayName(),
                    item.article().status().name(),
                    item.article().targetPublishDate(),
                    item.warnings().stream().map(WarningDto::from).toList()
            );
        }
    }

    public record DueSoonGroupDto(
            String key,
            String label,
            int count,
            List<DueSoonItemDto> items
    ) {
        public static DueSoonGroupDto from(DueSoonGroup group) {
            List<DueSoonItemDto> items = group.items().stream()
                    .map(DueSoonItemDto::from)
                    .toList();
            return new DueSoonGroupDto(group.key(), group.title(), items.size(), items);
        }
    }

    public record DueSoonResponse(
            LocalDate asOf,
            int totalOpenCount,
            List<DueSoonGroupDto> groups
    ) {
        public static DueSoonResponse from(DueSoonPageView page) {
            List<DueSoonGroupDto> groups = page.groups().stream()
                    .map(DueSoonGroupDto::from)
                    .toList();
            return new DueSoonResponse(page.today(), page.totalOpenCount(), groups);
        }
    }

    public record ContentWarningItemDto(
            UUID contentId,
            String referenceKey,
            String contentTitle,
            String contentType,
            String contentStatus,
            LocalDate targetPublishDate,
            String code,
            String severity,
            String message,
            UUID artefactId
    ) {
    }

    public record WarningsResponse(
            LocalDate asOf,
            String minSeverity,
            int totalCount,
            List<ContentWarningItemDto> warnings
    ) {
    }

    public record DeliverableTypeDto(
            Long id,
            String code,
            String name,
            int defaultOffsetDays,
            int sortOrder,
            boolean active
    ) {
        public static DeliverableTypeDto from(ArtefactType type) {
            return new DeliverableTypeDto(
                    type.id(),
                    type.code(),
                    type.name(),
                    type.defaultOffsetDays(),
                    type.sortOrder(),
                    type.active()
            );
        }
    }

    public record ContentTypeMetadataDto(
            String type,
            String displayName,
            String keyPrefix,
            List<DeliverableTypeDto> defaultDeliverables
    ) {
        public static ContentTypeMetadataDto from(
                ArticleType articleType,
                List<DeliverableTypeDto> defaultDeliverables
        ) {
            return new ContentTypeMetadataDto(
                    articleType.name(),
                    articleType.displayName(),
                    articleType.keyPrefix(),
                    defaultDeliverables
            );
        }
    }

    public record MetadataResponse(
            List<CategoryDto> categories,
            List<DeliverableTypeDto> deliverableTypes,
            List<ContentTypeMetadataDto> contentTypes
    ) {
    }
}
