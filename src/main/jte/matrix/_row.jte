@import com.ronveen.pipeline.artefact.ArtefactType
@import com.ronveen.pipeline.artefact.ArticleArtefact
@import com.ronveen.pipeline.category.Category
@import com.ronveen.pipeline.health.PipelineWarning
@import com.ronveen.pipeline.web.UiFormatters
@import com.ronveen.pipeline.web.viewmodel.MatrixRowView
@import java.time.LocalDate
@import java.util.List

@param MatrixRowView row
@param List<ArtefactType> columns
@param LocalDate today

!{String articleId = row.article().id().toString();}
<tr id="article-row-${articleId}" class="group border-b border-slate-200 bg-white hover:bg-slate-50/70 ${row.article().archived() ? "opacity-65" : ""}">
    <td class="sticky left-0 z-10 min-w-[280px] max-w-[340px] border-r border-slate-200 bg-white px-4 py-3 align-top group-hover:bg-slate-50">
        <div class="flex items-start justify-between gap-2">
            <div class="min-w-0">
                <div class="flex items-center gap-1.5 min-w-0">
                    <span class="shrink-0 inline-flex items-center rounded bg-indigo-50 px-1.5 py-0.5 font-mono text-[11px] font-semibold tracking-tight text-indigo-700 ring-1 ring-inset ring-indigo-200/80">
                        ${row.article().referenceKey()}
                    </span>
                    <a href="/articles/${articleId}"
                       class="block truncate text-sm font-semibold text-slate-900 hover:text-indigo-600">
                        ${row.article().title()}
                    </a>
                </div>
                <div class="mt-1 flex flex-wrap items-center gap-1.5 text-xs">
                    <span class="inline-flex items-center rounded-md bg-slate-100 px-2 py-0.5 font-medium text-slate-700">
                        ${row.article().type().displayName()}
                    </span>
                    <span class="inline-flex items-center rounded-md px-2 py-0.5 font-medium ${UiFormatters.articleStatusBadgeClasses(row.article().status())}">
                        ${row.article().status().displayName()}
                    </span>
                    @if(row.article().archived())
                        <span class="inline-flex items-center rounded-md bg-slate-200 px-2 py-0.5 font-medium text-slate-600">
                            Archived
                        </span>
                    @endif
                </div>
            </div>

            @if(row.hasWarnings())
                <div class="shrink-0">
                    <button type="button"
                            popovertarget="warnings-${articleId}"
                            aria-label="${row.warningCount()} pipeline warnings for ${row.article().title()}"
                            class="inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-semibold transition ${UiFormatters.warningBadgeClasses(row.highestSeverity())}">
                        <span aria-hidden="true">!</span>
                        <span>${row.warningCount()}</span>
                    </button>
                    <div id="warnings-${articleId}" popover="auto" class="warning-popover text-left">
                        <div class="mb-2 flex items-center justify-between gap-4 border-b border-slate-100 pb-2">
                            <h3 class="text-sm font-semibold text-slate-900">
                                Pipeline Warnings (${row.warningCount()})
                            </h3>
                            <button type="button"
                                    popovertarget="warnings-${articleId}"
                                    popovertargetaction="hide"
                                    class="rounded px-2 py-0.5 text-xs font-medium text-slate-500 hover:bg-slate-100 hover:text-slate-800">
                                Close
                            </button>
                        </div>
                        <ul class="space-y-2 text-xs">
                            @for(PipelineWarning warning : row.warnings())
                                <li class="rounded-md px-2.5 py-2 ${UiFormatters.warningItemBorderClasses(warning.severity())}">
                                    <span class="font-semibold uppercase tracking-wide">${warning.severity()}</span>
                                    <span class="mx-1 text-slate-400">·</span>
                                    <span>${warning.message()}</span>
                                </li>
                            @endfor
                        </ul>
                    </div>
                </div>
            @endif
        </div>

        <div class="mt-2 flex flex-wrap items-center justify-between gap-2">
            <div class="flex flex-wrap gap-1">
                @for(Category category : row.categories())
                    <span class="cat-pill inline-flex items-center rounded-full px-2 py-0.5 text-[11px] font-medium"
                          style="--cat-color: ${category.colorHex()};">
                        ${category.name()}
                    </span>
                @endfor
            </div>
            <span class="text-xs font-medium text-slate-500">
                @if(row.article().targetPublishDate() != null)
                    Target: <time datetime="${UiFormatters.isoDate(row.article().targetPublishDate())}" class="text-slate-700">${UiFormatters.shortDate(row.article().targetPublishDate())}</time>
                @else
                    Unscheduled
                @endif
            </span>
        </div>
    </td>

    @for(ArtefactType col : columns)
        !{ArticleArtefact artefact = row.artefactFor(col.id());}
        <td class="min-w-[136px] px-3 py-3 text-center align-middle">
            @if(artefact != null)
                <div class="flex flex-col items-center gap-1">
                    <button type="button"
                            hx-patch="/artefacts/${artefact.id().toString()}/cycle-status"
                            hx-target="#article-row-${articleId}"
                            hx-swap="outerHTML"
                            aria-label="Cycle ${col.name()} status for ${row.article().title()}, currently ${artefact.status().displayName()}"
                            class="inline-flex min-h-[30px] w-full max-w-[120px] items-center justify-center rounded-full px-2.5 py-1 text-xs font-semibold transition cursor-pointer ${UiFormatters.artefactStatusPillClasses(artefact.status())}">
                        ${artefact.status().displayName()}
                    </button>
                    <div class="flex items-center justify-center gap-1 text-[11px] ${row.isOverdue(artefact, today) ? "font-semibold text-red-600" : "text-slate-500"}">
                        @if(artefact.dueDate() != null)
                            <time datetime="${UiFormatters.isoDate(artefact.dueDate())}">${UiFormatters.shortDate(artefact.dueDate())}</time>
                        @else
                            <span>No date</span>
                        @endif
                        @if(artefact.dateLocked())
                            <span class="inline-flex items-center text-slate-400" title="Due date locked">
                                <svg class="h-3 w-3" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                                    <rect x="5" y="11" width="14" height="10" rx="2"/>
                                    <path d="M8 11V7a4 4 0 0 1 8 0v4"/>
                                </svg>
                                <span class="sr-only">Date locked</span>
                            </span>
                        @endif
                    </div>
                </div>
            @else
                <button type="button"
                        hx-post="/articles/${articleId}/artefacts/${col.id()}"
                        hx-target="#article-row-${articleId}"
                        hx-swap="outerHTML"
                        aria-label="Add ${col.name()} to ${row.article().title()}"
                        class="inline-flex h-8 w-8 items-center justify-center rounded-full border border-dashed border-slate-300 text-slate-400 transition hover:border-indigo-400 hover:bg-indigo-50 hover:text-indigo-600">
                    <span aria-hidden="true">+</span>
                </button>
            @endif
        </td>
    @endfor
</tr>
