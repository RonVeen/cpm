package com.ronveen.pipeline.web;

import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactTypeRepository;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.article.ContentTypeArtefactRepository;
import com.ronveen.pipeline.category.CategoryInUseException;
import com.ronveen.pipeline.category.CategoryService;
import com.ronveen.pipeline.web.viewmodel.SettingsPageView;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/settings")
public class SettingsController {

    private final CategoryService categoryService;
    private final ArtefactTypeRepository artefactTypeRepository;
    private final ContentTypeArtefactRepository contentTypeArtefactRepository;

    public SettingsController(
            CategoryService categoryService,
            ArtefactTypeRepository artefactTypeRepository,
            ContentTypeArtefactRepository contentTypeArtefactRepository
    ) {
        this.categoryService = categoryService;
        this.artefactTypeRepository = artefactTypeRepository;
        this.contentTypeArtefactRepository = contentTypeArtefactRepository;
    }

    @GetMapping
    public String settings(Model model) {
        model.addAttribute("page", new SettingsPageView(
                categoryService.findAll(),
                artefactTypeRepository.findAllByOrderBySortOrderAscNameAsc(),
                contentTypeArtefactRepository.findAllMappings()
        ));
        return "settings/index";
    }

    @PostMapping("/categories")
    public String addCategory(
            @RequestParam String name,
            @RequestParam(defaultValue = "#64748B") String colorHex,
            RedirectAttributes redirectAttributes
    ) {
        try {
            categoryService.create(name, colorHex);
            redirectAttributes.addFlashAttribute("flashSuccess", "Added category \"" + name.trim() + "\".");
        } catch (IllegalArgumentException | DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("flashError", "Could not add category \"" + name + "\": name may already exist.");
        }
        return "redirect:/settings";
    }

    @DeleteMapping("/categories/{id}")
    public String deleteCategory(
            @PathVariable Long id,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        String error = null;
        String success = null;
        try {
            categoryService.delete(id);
            success = "Category deleted.";
        } catch (CategoryInUseException ex) {
            error = ex.getMessage();
        } catch (NoSuchElementException ex) {
            error = "Category not found.";
        }

        if ("true".equalsIgnoreCase(hxRequest)) {
            model.addAttribute("categories", categoryService.findAll());
            model.addAttribute("categorySuccess", success);
            model.addAttribute("categoryError", error);
            return "settings/_categories";
        }

        if (error != null) {
            redirectAttributes.addFlashAttribute("flashError", error);
        } else {
            redirectAttributes.addFlashAttribute("flashSuccess", success);
        }
        return "redirect:/settings";
    }

    @PostMapping("/artefact-types")
    public String addArtefactType(
            @RequestParam String name,
            @RequestParam(defaultValue = "0") int defaultOffsetDays,
            @RequestParam(defaultValue = "100") int sortOrder,
            RedirectAttributes redirectAttributes
    ) {
        if (name == null || name.isBlank()) {
            redirectAttributes.addFlashAttribute("flashError", "Artefact type name must not be blank.");
            return "redirect:/settings";
        }
        try {
            ArtefactType candidate = ArtefactType.createCustom(name, defaultOffsetDays, sortOrder);
            String uniqueCode = resolveUniqueCode(candidate.code());
            ArtefactType saved = artefactTypeRepository.save(candidate.withCode(uniqueCode));
            redirectAttributes.addFlashAttribute(
                    "flashSuccess",
                    "Added artefact type \"" + saved.name() + "\" (" + saved.code() + ")."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("flashError", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("flashError", "Could not add artefact type \"" + name + "\": name or code may already exist.");
        }
        return "redirect:/settings";
    }

    @PatchMapping("/artefact-types/{id}")
    public String updateArtefactType(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam int defaultOffsetDays,
            @RequestParam int sortOrder,
            @RequestParam(defaultValue = "false") boolean active,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        String error = null;
        String success = null;
        try {
            ArtefactType existing = artefactTypeRepository.findById(id)
                    .orElseThrow(() -> new NoSuchElementException("Artefact type not found: " + id));
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Name must not be blank.");
            }
            artefactTypeRepository.save(existing.withUpdated(name, defaultOffsetDays, sortOrder, active));
            success = "Updated \"" + name.trim() + "\".";
        } catch (IllegalArgumentException | NoSuchElementException | DataIntegrityViolationException ex) {
            error = "Could not update artefact type: " + ex.getMessage();
        }

        if ("true".equalsIgnoreCase(hxRequest)) {
            if (error == null) {
                response.setHeader("HX-Trigger", "artefactTypesChanged");
            }
            model.addAttribute("artefactTypes", artefactTypeRepository.findAllByOrderBySortOrderAscNameAsc());
            model.addAttribute("artefactTypeSuccess", success);
            model.addAttribute("artefactTypeError", error);
            return "settings/_artefact_types";
        }

        if (error != null) {
            redirectAttributes.addFlashAttribute("flashError", error);
        } else {
            redirectAttributes.addFlashAttribute("flashSuccess", success);
        }
        return "redirect:/settings";
    }

    @GetMapping("/content-types")
    public String contentTypesFragment(Model model) {
        model.addAttribute("artefactTypes", artefactTypeRepository.findByActiveTrueOrderBySortOrderAscNameAsc());
        model.addAttribute("contentTypeArtefacts", contentTypeArtefactRepository.findAllMappings());
        return "settings/_content_type_artefacts";
    }

    @PutMapping("/content-types/{articleType}/artefacts")
    public String updateContentTypeArtefacts(
            @PathVariable ArticleType articleType,
            @RequestParam(required = false) List<Long> artefactTypeIds,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        String error = null;
        String success = null;
        try {
            contentTypeArtefactRepository.replaceArtefactTypes(
                    articleType,
                    artefactTypeIds == null ? List.of() : artefactTypeIds
            );
            success = "Updated required deliverables for " + articleType.displayName() + ".";
        } catch (DataIntegrityViolationException ex) {
            error = "Could not update deliverables for " + articleType.displayName() + ".";
        }

        if ("true".equalsIgnoreCase(hxRequest)) {
            model.addAttribute("artefactTypes", artefactTypeRepository.findByActiveTrueOrderBySortOrderAscNameAsc());
            model.addAttribute("contentTypeArtefacts", contentTypeArtefactRepository.findAllMappings());
            model.addAttribute("contentTypeSuccess", success);
            model.addAttribute("contentTypeError", error);
            return "settings/_content_type_artefacts";
        }

        if (error != null) {
            redirectAttributes.addFlashAttribute("flashError", error);
        } else {
            redirectAttributes.addFlashAttribute("flashSuccess", success);
        }
        return "redirect:/settings";
    }

    private String resolveUniqueCode(String baseCode) {
        if (!artefactTypeRepository.existsByCode(baseCode)) {
            return baseCode;
        }
        int suffix = 2;
        while (true) {
            String suffixStr = Integer.toString(suffix);
            int maxBaseLen = ArtefactType.MAX_CODE_LENGTH - suffixStr.length();
            String candidate = (baseCode.length() > maxBaseLen ? baseCode.substring(0, maxBaseLen) : baseCode) + suffixStr;
            if (!artefactTypeRepository.existsByCode(candidate)) {
                return candidate;
            }
            suffix++;
        }
    }
}
