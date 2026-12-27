package com.ronveen.pipeline.web;

import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.health.WarningSeverity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class UiFormatters {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE_WITH_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

    private UiFormatters() {
    }

    public static String shortDate(LocalDate date) {
        return (date == null) ? "—" : SHORT_DATE.format(date);
    }

    public static String fullDate(LocalDate date) {
        return (date == null) ? "Unscheduled" : SHORT_DATE_WITH_YEAR.format(date);
    }

    public static String isoDate(LocalDate date) {
        return (date == null) ? "" : date.toString();
    }

    public static String offsetLabel(int offsetDays) {
        if (offsetDays > 0) {
            return "T+" + offsetDays;
        }
        if (offsetDays < 0) {
            return "T" + offsetDays;
        }
        return "T+0";
    }

    public static String artefactStatusPillClasses(ArtefactStatus status) {
        return switch (status) {
            case NOT_STARTED -> "bg-slate-100 text-slate-700 ring-1 ring-inset ring-slate-300 hover:bg-slate-200";
            case IN_PROGRESS -> "bg-blue-50 text-blue-700 ring-1 ring-inset ring-blue-300 hover:bg-blue-100";
            case REVIEW -> "bg-amber-50 text-amber-800 ring-1 ring-inset ring-amber-300 hover:bg-amber-100";
            case DONE -> "bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-300 hover:bg-emerald-100";
        };
    }

    public static String articleStatusBadgeClasses(ArticleStatus status) {
        return switch (status) {
            case IDEA -> "bg-slate-100 text-slate-700 ring-1 ring-inset ring-slate-300";
            case DRAFT -> "bg-blue-50 text-blue-700 ring-1 ring-inset ring-blue-200";
            case REVIEW -> "bg-amber-50 text-amber-800 ring-1 ring-inset ring-amber-200";
            case PUBLISHED -> "bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-200";
        };
    }

    public static String warningBadgeClasses(WarningSeverity severity) {
        return switch (severity) {
            case HIGH -> "bg-red-50 text-red-700 ring-1 ring-inset ring-red-300 hover:bg-red-100";
            case MEDIUM -> "bg-amber-50 text-amber-800 ring-1 ring-inset ring-amber-300 hover:bg-amber-100";
            case LOW -> "bg-sky-50 text-sky-700 ring-1 ring-inset ring-sky-200 hover:bg-sky-100";
        };
    }

    public static String warningItemBorderClasses(WarningSeverity severity) {
        return switch (severity) {
            case HIGH -> "border-l-4 border-red-500 bg-red-50/70 text-red-900";
            case MEDIUM -> "border-l-4 border-amber-500 bg-amber-50/70 text-amber-900";
            case LOW -> "border-l-4 border-sky-500 bg-sky-50/70 text-sky-900";
        };
    }
}
