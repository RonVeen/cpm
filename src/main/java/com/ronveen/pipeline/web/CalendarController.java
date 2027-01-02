package com.ronveen.pipeline.web;

import com.ronveen.pipeline.web.viewmodel.CalendarPageView;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@Controller
public class CalendarController {

    private final PipelineViewAssembler viewAssembler;

    public CalendarController(PipelineViewAssembler viewAssembler) {
        this.viewAssembler = viewAssembler;
    }

    @GetMapping("/calendar")
    public String calendar(
            @RequestParam(required = false) String month,
            Model model
    ) {
        YearMonth targetMonth = parseMonthOrDefault(month);
        CalendarPageView page = viewAssembler.buildCalendarPage(targetMonth);
        model.addAttribute("page", page);
        return "calendar/index";
    }

    private YearMonth parseMonthOrDefault(String month) {
        if (month != null && !month.isBlank()) {
            try {
                return YearMonth.parse(month.trim());
            } catch (DateTimeParseException ignored) {
                // Fall back to current month on malformed query parameter
            }
        }
        return YearMonth.from(viewAssembler.today());
    }
}
