@import com.ronveen.pipeline.web.UiFormatters
@import com.ronveen.pipeline.web.viewmodel.CalendarContentItemView
@import com.ronveen.pipeline.web.viewmodel.CalendarDayView
@import com.ronveen.pipeline.web.viewmodel.CalendarDeliverableItemView
@import com.ronveen.pipeline.web.viewmodel.CalendarPageView
@import java.util.List

@param CalendarPageView page
@param String flashSuccess = null
@param String flashError = null
@param String csrfToken = null
@param String csrfHeaderName = null

@template.layout.main(
    title = "Calendar — " + page.monthLabel(),
    activeNav = "calendar",
    flashSuccess = flashSuccess,
    flashError = flashError,
    csrfToken = csrfToken,
    csrfHeaderName = csrfHeaderName,
    content = @`
        <div class="mb-5 flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
            <div class="flex flex-wrap items-center gap-3">
                <div class="flex items-center gap-1.5">
                    <a href="/calendar"
                       class="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 shadow-xs transition hover:bg-slate-50 ${page.isCurrentMonth() ? "ring-1 ring-indigo-200 text-indigo-700" : ""}">
                        Today
                    </a>
                    <div class="inline-flex items-center rounded-lg border border-slate-300 bg-white shadow-xs">
                        <a href="/calendar?month=${page.previousMonth().toString()}"
                           aria-label="Previous month (${page.previousMonth().toString()})"
                           class="inline-flex h-8 w-8 items-center justify-center rounded-l-lg text-slate-600 transition hover:bg-slate-100 hover:text-slate-900">
                            <svg class="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                                <path d="M15 18l-6-6 6-6"/>
                            </svg>
                        </a>
                        <a href="/calendar?month=${page.nextMonth().toString()}"
                           aria-label="Next month (${page.nextMonth().toString()})"
                           class="inline-flex h-8 w-8 items-center justify-center rounded-r-lg border-l border-slate-200 text-slate-600 transition hover:bg-slate-100 hover:text-slate-900">
                            <svg class="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                                <path d="M9 18l6-6-6-6"/>
                            </svg>
                        </a>
                    </div>
                </div>

                <div>
                    <h1 class="text-2xl font-bold tracking-tight text-slate-900">${page.monthLabel()}</h1>
                </div>
            </div>

            <div class="flex flex-wrap items-center gap-3 text-xs">
                <div class="flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white px-3 py-1.5 shadow-xs">
                    <span class="inline-flex items-center gap-1.5 font-medium text-purple-700">
                        <span class="h-2.5 w-2.5 rounded-full bg-purple-600" aria-hidden="true"></span>
                        <span>Content item</span>
                    </span>
                    <span class="inline-flex items-center gap-1.5 font-medium text-slate-900">
                        <span class="h-2.5 w-2.5 rounded-full bg-slate-900" aria-hidden="true"></span>
                        <span>Deliverable</span>
                    </span>
                    <span class="inline-flex items-center gap-1.5 font-medium text-red-600">
                        <span class="h-2.5 w-2.5 rounded-full bg-red-600" aria-hidden="true"></span>
                        <span>Overdue</span>
                    </span>
                    <span class="inline-flex items-center gap-1.5 font-medium text-slate-400">
                        <span aria-hidden="true">✓</span>
                        <span class="line-through">Done</span>
                    </span>
                </div>

                <a href="/articles/new"
                   class="inline-flex items-center justify-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-500">
                    <span aria-hidden="true">+</span>
                    <span>New</span>
                </a>
            </div>
        </div>

        <div class="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="min-w-[944px]">
                <div class="grid grid-cols-[2.75rem_repeat(7,minmax(0,1fr))] border-b border-slate-200 bg-slate-50 text-center text-xs font-semibold uppercase tracking-wide text-slate-500">
                    <div class="border-r border-slate-200 py-2.5 text-[11px] text-slate-400" title="ISO week number">Wk</div>
                    <div class="py-2.5">Mon</div>
                    <div class="py-2.5">Tue</div>
                    <div class="py-2.5">Wed</div>
                    <div class="py-2.5">Thu</div>
                    <div class="py-2.5">Fri</div>
                    <div class="py-2.5">Sat</div>
                    <div class="py-2.5">Sun</div>
                </div>

                <div class="divide-y divide-slate-200">
                    @for(List<CalendarDayView> week : page.weeks())
                        !{int weekNumber = week.getFirst().isoWeekNumber();}
                        <div class="grid grid-cols-[2.75rem_repeat(7,minmax(0,1fr))] divide-x divide-slate-200">
                            <div class="flex items-start justify-center bg-slate-50/70 pt-2.5 text-[11px] font-semibold tabular-nums text-slate-400"
                                 data-week="${weekNumber}"
                                 aria-label="Week ${weekNumber}"
                                 title="Week ${weekNumber}">
                                ${weekNumber}
                            </div>
                            @for(CalendarDayView day : week)
                                <section aria-label="${UiFormatters.fullDate(day.date())}"
                                         data-date="${UiFormatters.isoDate(day.date())}"
                                         class="min-h-[132px] p-2 flex flex-col gap-1.5 ${day.inCurrentMonth() ? "bg-white" : "bg-slate-50/75"}">
                                    <div class="flex items-center justify-between">
                                        @if(day.today())
                                            <time datetime="${UiFormatters.isoDate(day.date())}"
                                                  class="inline-flex h-6 min-w-6 items-center justify-center rounded-full bg-indigo-600 px-1.5 text-xs font-bold text-white">
                                                ${day.date().getDayOfMonth()}
                                            </time>
                                        @elseif(day.date().getDayOfMonth() == 1 || !day.inCurrentMonth())
                                            <time datetime="${UiFormatters.isoDate(day.date())}"
                                                  class="text-xs font-semibold ${day.inCurrentMonth() ? "text-slate-900" : "text-slate-400"}">
                                                ${UiFormatters.shortDate(day.date())}
                                            </time>
                                        @else
                                            <time datetime="${UiFormatters.isoDate(day.date())}"
                                                  class="text-xs font-medium text-slate-700">
                                                ${day.date().getDayOfMonth()}
                                            </time>
                                        @endif
                                    </div>

                                    @if(day.hasEntries())
                                        <div class="flex flex-col gap-1">
                                            @for(CalendarContentItemView item : day.contentItems())
                                                <a href="/articles/${item.article().id().toString()}"
                                                   title="${item.article().referenceKey()} — ${item.article().title()} (${item.article().status().displayName()})"
                                                   class="block rounded-md border px-2 py-1 text-xs leading-snug transition ${item.isPublished() ? "border-purple-200/70 bg-purple-50/45 text-purple-700/75 hover:border-purple-300 hover:bg-purple-50/80" : "border-purple-200 bg-purple-50/80 text-purple-700 hover:border-purple-300 hover:bg-purple-100/80"}">
                                                    <div class="flex flex-wrap items-baseline gap-x-1 gap-y-0.5 ${item.isPublished() ? "text-purple-700/75" : "text-purple-700"}">
                                                        @if(item.isPublished())
                                                            <span class="shrink-0 text-[11px] font-semibold text-purple-600" aria-hidden="true">✓</span>
                                                        @endif
                                                        <span class="shrink-0 font-mono text-[11px] font-semibold tracking-tight ${item.isPublished() ? "text-purple-700/75 line-through" : "text-purple-700"}">
                                                            ${item.article().referenceKey()}
                                                        </span>
                                                        <span class="font-semibold break-words ${item.isPublished() ? "text-purple-700/75 line-through" : "text-purple-700"}">
                                                            ${item.article().title()}
                                                        </span>
                                                    </div>
                                                    @if(item.hasOverdueDeliverable())
                                                        <div class="mt-1">
                                                            <span class="cat-pill inline-flex items-center rounded-full px-2 py-0.5 text-[11px] font-medium"
                                                                  style="--cat-color: #DC2626;">
                                                                Overdue
                                                            </span>
                                                        </div>
                                                    @endif
                                                </a>
                                            @endfor

                                            @for(CalendarDeliverableItemView deliv : day.deliverables())
                                                @if(deliv.overdue())
                                                    <a href="/articles/${deliv.article().id().toString()}"
                                                       title="${deliv.article().referenceKey()} · ${deliv.artefactType().name()} — ${deliv.article().title()} (${deliv.artefact().status().displayName()}, Overdue)"
                                                       class="flex items-baseline gap-1 rounded-md border border-red-200/80 bg-red-50/60 px-2 py-1 text-xs leading-snug font-medium text-red-600 transition hover:border-red-300 hover:bg-red-100/70">
                                                        <span class="shrink-0 font-mono text-[11px] font-semibold tracking-tight text-red-600">
                                                            ${deliv.article().referenceKey()}
                                                        </span>
                                                        <span class="truncate text-red-600">
                                                            ${deliv.artefactType().name()}
                                                        </span>
                                                    </a>
                                                @elseif(deliv.isDone())
                                                    <a href="/articles/${deliv.article().id().toString()}"
                                                       title="${deliv.article().referenceKey()} · ${deliv.artefactType().name()} — ${deliv.article().title()} (Done)"
                                                       class="flex items-baseline gap-1 rounded-md border border-slate-200/70 bg-slate-50/90 px-2 py-1 text-xs leading-snug text-slate-400 transition hover:border-slate-300 hover:bg-slate-100/80">
                                                        <span class="shrink-0 text-[11px] font-semibold text-emerald-600" aria-hidden="true">✓</span>
                                                        <span class="shrink-0 font-mono text-[11px] font-medium tracking-tight text-slate-400 line-through">
                                                            ${deliv.article().referenceKey()}
                                                        </span>
                                                        <span class="truncate text-slate-400 line-through">
                                                            ${deliv.artefactType().name()}
                                                        </span>
                                                    </a>
                                                @else
                                                    <a href="/articles/${deliv.article().id().toString()}"
                                                       title="${deliv.article().referenceKey()} · ${deliv.artefactType().name()} — ${deliv.article().title()} (${deliv.artefact().status().displayName()})"
                                                       class="flex items-baseline gap-1 rounded-md border border-slate-200 bg-white px-2 py-1 text-xs leading-snug text-slate-900 transition hover:border-slate-300 hover:bg-slate-50">
                                                        <span class="shrink-0 font-mono text-[11px] font-semibold tracking-tight text-slate-900">
                                                            ${deliv.article().referenceKey()}
                                                        </span>
                                                        <span class="truncate text-slate-900">
                                                            ${deliv.artefactType().name()}
                                                        </span>
                                                    </a>
                                                @endif
                                            @endfor
                                        </div>
                                    @endif
                                </section>
                            @endfor
                        </div>
                    @endfor
                </div>
            </div>
        </div>
    `
)
