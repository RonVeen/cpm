@import com.ronveen.pipeline.artefact.ArtefactStatus
@import com.ronveen.pipeline.health.PipelineWarning
@import com.ronveen.pipeline.web.UiFormatters
@import com.ronveen.pipeline.web.viewmodel.DueSoonItemView

@param DueSoonItemView item

!{String artefactId = item.artefact().id().toString();}
!{String articleId = item.article().id().toString();}
<article id="due-soon-item-${artefactId}"
         class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm transition ${item.artefact().status() == ArtefactStatus.DONE ? "opacity-65" : ""}">
    <div class="flex items-start justify-between gap-3">
        <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2">
                <span class="inline-flex items-center rounded-md bg-slate-900 px-2 py-0.5 text-xs font-semibold text-white">
                    ${item.artefactType().name()}
                </span>
                <span class="inline-flex items-center rounded bg-indigo-50 px-1.5 py-0.5 font-mono text-[11px] font-semibold tracking-tight text-indigo-700 ring-1 ring-inset ring-indigo-200/80">
                    ${item.article().referenceKey()}
                </span>
                @if(item.artefact().dueDate() != null)
                    <time datetime="${UiFormatters.isoDate(item.artefact().dueDate())}"
                          class="text-xs font-semibold ${item.isOverdue() ? "text-red-600" : (item.isDueToday() ? "text-amber-700" : "text-slate-600")}">
                        @if(item.isOverdue())
                            Overdue · ${UiFormatters.shortDate(item.artefact().dueDate())}
                        @elseif(item.isDueToday())
                            Due Today · ${UiFormatters.shortDate(item.artefact().dueDate())}
                        @else
                            Due ${UiFormatters.shortDate(item.artefact().dueDate())}
                        @endif
                    </time>
                @else
                    <span class="text-xs font-medium text-slate-400">Unscheduled</span>
                @endif
                @if(item.artefact().dateLocked())
                    <span class="inline-flex items-center gap-0.5 text-[11px] text-slate-400">
                        <svg class="h-3 w-3" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                            <rect x="5" y="11" width="14" height="10" rx="2"/>
                            <path d="M8 11V7a4 4 0 0 1 8 0v4"/>
                        </svg>
                        <span>Locked</span>
                    </span>
                @endif
            </div>

            <h3 class="mt-1.5 text-base font-semibold leading-snug text-slate-900">
                <a href="/articles/${articleId}" class="hover:text-indigo-600">
                    ${item.article().title()}
                </a>
            </h3>

            <p class="mt-0.5 text-xs text-slate-500">
                ${item.article().type().displayName()} · ${item.article().status().displayName()}
                @if(item.article().targetPublishDate() != null)
                    · Target ${UiFormatters.shortDate(item.article().targetPublishDate())}
                @endif
            </p>
        </div>

        <button type="button"
                hx-patch="/artefacts/${artefactId}/cycle-status?view=duesoon"
                hx-target="#due-soon-item-${artefactId}"
                hx-swap="outerHTML"
                aria-label="Advance ${item.artefactType().name()} status for ${item.article().title()}, currently ${item.artefact().status().displayName()}"
                class="shrink-0 inline-flex min-h-[44px] min-w-[116px] items-center justify-center rounded-xl px-3.5 py-2 text-sm font-semibold transition cursor-pointer ${UiFormatters.artefactStatusPillClasses(item.artefact().status())}">
            ${item.artefact().status().displayName()}
        </button>
    </div>

    @if(!item.warnings().isEmpty())
        <ul class="mt-3 space-y-1.5">
            @for(PipelineWarning warning : item.warnings())
                <li class="rounded-lg px-2.5 py-1.5 text-xs ${UiFormatters.warningItemBorderClasses(warning.severity())}">
                    <span class="font-semibold">${warning.severity()}</span>
                    <span class="mx-1 opacity-50">·</span>
                    <span>${warning.message()}</span>
                </li>
            @endfor
        </ul>
    @endif
</article>
