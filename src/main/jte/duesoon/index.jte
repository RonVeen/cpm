@import com.ronveen.pipeline.web.viewmodel.DueSoonGroup
@import com.ronveen.pipeline.web.viewmodel.DueSoonItemView
@import com.ronveen.pipeline.web.viewmodel.DueSoonPageView

@param DueSoonPageView page
@param String flashSuccess = null
@param String flashError = null
@param String csrfToken = null
@param String csrfHeaderName = null

@template.layout.main(
    title = "Due Soon",
    activeNav = "duesoon",
    flashSuccess = flashSuccess,
    flashError = flashError,
    csrfToken = csrfToken,
    csrfHeaderName = csrfHeaderName,
    content = @`
        <div class="mx-auto max-w-2xl">
            <div class="mb-5 flex items-center justify-between gap-3">
                <div>
                    <h1 class="text-2xl font-bold tracking-tight text-slate-900">Due Soon</h1>
                    <p class="mt-0.5 text-sm text-slate-500">
                        ${page.totalOpenCount()} open deliverables across active articles. Tap a status button to advance it.
                    </p>
                </div>
                <a href="/matrix"
                   class="hidden sm:inline-flex items-center rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">
                    Matrix View
                </a>
            </div>

            @if(page.groups().isEmpty())
                <div class="rounded-xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
                    <h2 class="text-base font-semibold text-slate-900">All caught up</h2>
                    <p class="mt-1 text-sm text-slate-500">
                        There are no open deliverables on active articles right now.
                    </p>
                    <a href="/articles/new"
                       class="mt-4 inline-flex min-h-[44px] items-center justify-center rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500">
                        + Plan Next Article
                    </a>
                </div>
            @else
                <div class="space-y-6">
                    @for(DueSoonGroup group : page.groups())
                        <section aria-labelledby="group-${group.key()}">
                            <div class="mb-2.5 flex items-center justify-between">
                                <h2 id="group-${group.key()}" class="text-sm font-bold uppercase tracking-wider text-slate-600">
                                    ${group.title()}
                                </h2>
                                <span class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ${group.badgeClasses()}">
                                    ${group.items().size()}
                                </span>
                            </div>
                            <div class="space-y-3">
                                @for(DueSoonItemView item : group.items())
                                    @template.duesoon._item(item = item)
                                @endfor
                            </div>
                        </section>
                    @endfor
                </div>
            @endif
        </div>
    `
)
