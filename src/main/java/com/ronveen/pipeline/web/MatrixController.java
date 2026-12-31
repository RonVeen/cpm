package com.ronveen.pipeline.web;

import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.ArticleService;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.web.viewmodel.MatrixPageView;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.UUID;

@Controller
public class MatrixController {

    private final ArticleService articleService;
    private final PipelineViewAssembler viewAssembler;

    public MatrixController(ArticleService articleService, PipelineViewAssembler viewAssembler) {
        this.articleService = articleService;
        this.viewAssembler = viewAssembler;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/matrix";
    }

    @GetMapping("/matrix")
    public String matrix(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ArticleStatus status,
            @RequestParam(required = false) ArticleType type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean showArchived,
            Model model
    ) {
        MatrixPageView page = viewAssembler.buildMatrixPage(q, status, type, categoryId, showArchived);
        model.addAttribute("page", page);
        return "matrix/index";
    }

    @PatchMapping("/artefacts/{id}/cycle-status")
    public String cycleArtefactStatus(
            @PathVariable UUID id,
            @RequestHeader(value = "HX-Target", required = false) String hxTarget,
            @RequestParam(required = false) String view,
            Model model
    ) {
        ArticleArtefact updated = articleService.cycleArtefactStatus(id);

        if ("duesoon".equals(view) || (hxTarget != null && hxTarget.startsWith("due-soon-item-"))) {
            model.addAttribute("item", viewAssembler.buildDueSoonItem(updated.id()));
            return "duesoon/_item";
        }
        if ("detail".equals(view) || "article-artefacts-section".equals(hxTarget)) {
            model.addAttribute("detail", viewAssembler.buildArticleDetail(updated.articleId()));
            return "article/_artefacts_section";
        }

        populateMatrixRowModel(updated.articleId(), model);
        return "matrix/_row";
    }

    @PatchMapping("/artefacts/{id}")
    public String updateArtefact(
            @PathVariable UUID id,
            @RequestParam(required = false) ArtefactStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
            @RequestParam(defaultValue = "false") boolean dueDateProvided,
            @RequestParam(required = false) Boolean dateLocked,
            @RequestParam(required = false) String externalUrl,
            @RequestParam(required = false) String notes,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            @RequestHeader(value = "HX-Target", required = false) String hxTarget,
            @RequestParam(required = false) String view,
            Model model
    ) {
        ArticleArtefact existing = articleService.findArtefact(id);
        boolean effectiveDueDateProvided = dueDateProvided || dueDate != null;
        String effectiveExternalUrl = (externalUrl != null) ? externalUrl : existing.externalUrl();
        String effectiveNotes = (notes != null) ? notes : existing.notes();

        ArticleArtefact updated = articleService.updateArtefact(id, new ArticleService.UpdateArtefactRequest(
                status,
                dueDate,
                effectiveDueDateProvided,
                dateLocked,
                effectiveExternalUrl,
                effectiveNotes
        ));

        if (!"true".equalsIgnoreCase(hxRequest)) {
            return "redirect:/articles/" + updated.articleId();
        }
        if ("duesoon".equals(view) || (hxTarget != null && hxTarget.startsWith("due-soon-item-"))) {
            model.addAttribute("item", viewAssembler.buildDueSoonItem(updated.id()));
            return "duesoon/_item";
        }
        if ("detail".equals(view) || "article-artefacts-section".equals(hxTarget)) {
            model.addAttribute("detail", viewAssembler.buildArticleDetail(updated.articleId()));
            return "article/_artefacts_section";
        }

        populateMatrixRowModel(updated.articleId(), model);
        return "matrix/_row";
    }

    @PostMapping("/articles/{articleId}/artefacts/{artefactTypeId}")
    public String addArtefact(
            @PathVariable UUID articleId,
            @PathVariable Long artefactTypeId,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            @RequestHeader(value = "HX-Target", required = false) String hxTarget,
            @RequestParam(required = false) String view,
            Model model
    ) {
        articleService.addArtefact(articleId, artefactTypeId);

        if (!"true".equalsIgnoreCase(hxRequest)) {
            return "redirect:/articles/" + articleId;
        }
        if ("detail".equals(view) || "article-artefacts-section".equals(hxTarget)) {
            model.addAttribute("detail", viewAssembler.buildArticleDetail(articleId));
            return "article/_artefacts_section";
        }

        populateMatrixRowModel(articleId, model);
        return "matrix/_row";
    }

    @DeleteMapping("/artefacts/{id}")
    public String removeArtefact(
            @PathVariable UUID id,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            @RequestHeader(value = "HX-Target", required = false) String hxTarget,
            @RequestParam(required = false) String view,
            Model model
    ) {
        ArticleArtefact existing = articleService.findArtefact(id);
        UUID articleId = existing.articleId();
        articleService.removeArtefact(id);

        if (!"true".equalsIgnoreCase(hxRequest)) {
            return "redirect:/articles/" + articleId;
        }
        if ("detail".equals(view) || "article-artefacts-section".equals(hxTarget)) {
            model.addAttribute("detail", viewAssembler.buildArticleDetail(articleId));
            return "article/_artefacts_section";
        }

        populateMatrixRowModel(articleId, model);
        return "matrix/_row";
    }

    private void populateMatrixRowModel(UUID articleId, Model model) {
        model.addAttribute("row", viewAssembler.buildMatrixRow(articleId));
        model.addAttribute("columns", viewAssembler.activeColumns());
        model.addAttribute("today", viewAssembler.today());
    }
}
