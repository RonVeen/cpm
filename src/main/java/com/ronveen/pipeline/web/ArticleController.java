package com.ronveen.pipeline.web;

import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleService;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Controller
@RequestMapping("/articles")
public class ArticleController {

    private final ArticleService articleService;
    private final PipelineViewAssembler viewAssembler;

    public ArticleController(ArticleService articleService, PipelineViewAssembler viewAssembler) {
        this.articleService = articleService;
        this.viewAssembler = viewAssembler;
    }

    @GetMapping("/new")
    public String newArticleForm(Model model) {
        model.addAttribute("form", viewAssembler.buildNewArticleForm());
        return "article/form";
    }

    @PostMapping
    public String createArticle(
            @RequestParam String title,
            @RequestParam(required = false) String slug,
            @RequestParam ArticleType type,
            @RequestParam(defaultValue = "IDEA") ArticleStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetPublishDate,
            @RequestParam(required = false) String canonicalUrl,
            @RequestParam(required = false) String notes,
            @RequestParam(required = false) List<Long> categoryIds,
            @RequestParam(required = false) List<Long> artefactTypeIds,
            @RequestParam(defaultValue = "false") boolean artefactSelectionSubmitted,
            RedirectAttributes redirectAttributes
    ) {
        Set<Long> resolvedCategories = (categoryIds == null) ? Set.of() : new LinkedHashSet<>(categoryIds);
        Set<Long> resolvedArtefactTypes;
        if (artefactTypeIds != null) {
            resolvedArtefactTypes = new LinkedHashSet<>(artefactTypeIds);
        } else if (artefactSelectionSubmitted) {
            resolvedArtefactTypes = Set.of();
        } else {
            resolvedArtefactTypes = null;
        }

        Article created = articleService.createArticle(new ArticleService.CreateArticleRequest(
                title,
                slug,
                type,
                status,
                targetPublishDate,
                canonicalUrl,
                notes,
                resolvedCategories,
                resolvedArtefactTypes
        ));
        redirectAttributes.addFlashAttribute(
                "flashSuccess",
                "Created " + created.referenceKey() + " — \"" + created.title() + "\"."
        );
        return "redirect:/matrix";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable UUID id, Model model) {
        model.addAttribute("detail", viewAssembler.buildArticleDetail(id));
        return "article/detail";
    }

    @PostMapping("/{id}")
    public String updateArticlePost(
            @PathVariable UUID id,
            @RequestParam String title,
            @RequestParam(required = false) String slug,
            @RequestParam ArticleType type,
            @RequestParam ArticleStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetPublishDate,
            @RequestParam(required = false) String canonicalUrl,
            @RequestParam(required = false) String notes,
            @RequestParam(required = false) List<Long> categoryIds,
            RedirectAttributes redirectAttributes
    ) {
        return doUpdateArticle(id, title, slug, type, status, targetPublishDate, canonicalUrl, notes, categoryIds, redirectAttributes);
    }

    @PutMapping("/{id}")
    public String updateArticlePut(
            @PathVariable UUID id,
            @RequestParam String title,
            @RequestParam(required = false) String slug,
            @RequestParam ArticleType type,
            @RequestParam ArticleStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetPublishDate,
            @RequestParam(required = false) String canonicalUrl,
            @RequestParam(required = false) String notes,
            @RequestParam(required = false) List<Long> categoryIds,
            RedirectAttributes redirectAttributes
    ) {
        return doUpdateArticle(id, title, slug, type, status, targetPublishDate, canonicalUrl, notes, categoryIds, redirectAttributes);
    }

    @PostMapping("/{id}/archive")
    public String toggleArchive(
            @PathVariable UUID id,
            @RequestParam(required = false) String returnTo,
            RedirectAttributes redirectAttributes
    ) {
        Article updated = articleService.toggleArchived(id);
        String msg = updated.archived() ? "Archived \"" + updated.title() + "\"." : "Restored \"" + updated.title() + "\".";
        redirectAttributes.addFlashAttribute("flashSuccess", msg);
        if ("matrix".equals(returnTo)) {
            return "redirect:/matrix";
        }
        return "redirect:/articles/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteArticlePost(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        articleService.deleteArticle(id);
        redirectAttributes.addFlashAttribute("flashSuccess", "Article deleted.");
        return "redirect:/matrix";
    }

    @DeleteMapping("/{id}")
    public String deleteArticle(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        articleService.deleteArticle(id);
        redirectAttributes.addFlashAttribute("flashSuccess", "Article deleted.");
        return "redirect:/matrix";
    }

    private String doUpdateArticle(
            UUID id,
            String title,
            String slug,
            ArticleType type,
            ArticleStatus status,
            LocalDate targetPublishDate,
            String canonicalUrl,
            String notes,
            List<Long> categoryIds,
            RedirectAttributes redirectAttributes
    ) {
        Set<Long> resolvedCategories = (categoryIds == null) ? Set.of() : new LinkedHashSet<>(categoryIds);
        articleService.updateArticle(id, new ArticleService.UpdateArticleRequest(
                title,
                slug,
                type,
                status,
                targetPublishDate,
                canonicalUrl,
                notes,
                resolvedCategories
        ));
        redirectAttributes.addFlashAttribute("flashSuccess", "Article saved.");
        return "redirect:/articles/" + id;
    }
}
