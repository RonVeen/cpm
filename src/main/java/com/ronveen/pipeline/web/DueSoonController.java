package com.ronveen.pipeline.web;

import com.ronveen.pipeline.web.viewmodel.DueSoonPageView;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DueSoonController {

    private final PipelineViewAssembler viewAssembler;

    public DueSoonController(PipelineViewAssembler viewAssembler) {
        this.viewAssembler = viewAssembler;
    }

    @GetMapping("/due-soon")
    public String dueSoon(Model model) {
        DueSoonPageView page = viewAssembler.buildDueSoonPage();
        model.addAttribute("page", page);
        return "duesoon/index";
    }
}
