@import com.ronveen.pipeline.artefact.ArtefactType
@import com.ronveen.pipeline.article.ArticleStatus
@import com.ronveen.pipeline.article.ArticleType
@import com.ronveen.pipeline.category.Category
@import com.ronveen.pipeline.web.UiFormatters
@import com.ronveen.pipeline.web.viewmodel.MatrixPageView
@import com.ronveen.pipeline.web.viewmodel.MatrixRowView

@param MatrixPageView page
@param String flashSuccess = null
@param String flashError = null
@param String csrfToken = null
@param String csrfHeaderName = null

@template.layout.main(
    title = "Pipeline Matrix",
    activeNav = "matrix",
    flashSuccess = flashSuccess,
    flashError = flashError,
    csrfToken = csrfToken,
    csrfHeaderName = csrfHeaderName,
    content = @`
        <div class="mb-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
                <h1 class="text-2xl font-bold tracking-tight text-slate-900">Content Pipeline Matrix</h1>
                <p class="mt-0.5 text-sm text-slate-500">
                    Click any status pill to advance it; click a warning badge to inspect SEO or scheduling alerts.
                </p>
            </div>
            <a href="/articles/new"
               class="inline-flex items-center justify-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-500">
                <span aria-hidden="true">+</span>
                <span>New</span>
            </a>
        </div>

        <search class="mb-5 block rounded-xl border border-slate-200 bg-white p-3.5 shadow-sm">
            <form method="get" action="/matrix" class="flex flex-wrap items-end gap-3">
                <div class="min-w-[180px] flex-1 sm:max-w-[240px]">
                    <label for="filter-query" class="block text-xs font-semibold uppercase tracking-wide text-slate-500">Search</label>
                    <input id="filter-query" name="q" type="search"
                           value="${page.query() != null ? page.query() : ""}"
                           placeholder="Key (VID-0001) or title…"
                           class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                </div>

                <div class="min-w-[140px] flex-1 sm:flex-none">
                    <label for="filter-status" class="block text-xs font-semibold uppercase tracking-wide text-slate-500">Status</label>
                    <select id="filter-status" name="status"
                            class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                        <option value="">All statuses</option>
                        @for(ArticleStatus st : ArticleStatus.values())
                            <option value="${st.name()}" selected="${st == page.selectedStatus()}">${st.displayName()}</option>
                        @endfor
                    </select>
                </div>

                <div class="min-w-[160px] flex-1 sm:flex-none">
                    <label for="filter-type" class="block text-xs font-semibold uppercase tracking-wide text-slate-500">Type</label>
                    <select id="filter-type" name="type"
                            class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                        <option value="">All types</option>
                        @for(ArticleType t : ArticleType.values())
                            <option value="${t.name()}" selected="${t == page.selectedType()}">${t.displayName()}</option>
                        @endfor
                    </select>
                </div>

                <div class="min-w-[160px] flex-1 sm:flex-none">
                    <label for="filter-category" class="block text-xs font-semibold uppercase tracking-wide text-slate-500">Category</label>
                    <select id="filter-category" name="categoryId"
                            class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                        <option value="">All categories</option>
                        @for(Category cat : page.allCategories())
                            <option value="${cat.id()}" selected="${cat.id().equals(page.selectedCategoryId())}">${cat.name()}</option>
                        @endfor
                    </select>
                </div>

                <label class="inline-flex min-h-[36px] items-center gap-2 rounded-lg border border-slate-200 px-3 py-1.5 text-sm text-slate-700 cursor-pointer">
                    <input type="checkbox" name="showArchived" value="true" checked="${page.showArchived()}"
                           class="h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500">
                    <span>Show archived</span>
                </label>

                <div class="flex items-center gap-2">
                    <button type="submit"
                            class="rounded-lg bg-slate-900 px-3.5 py-1.5 text-sm font-semibold text-white hover:bg-slate-800">
                        Apply
                    </button>
                    @if(page.hasActiveFilters())
                        <a href="/matrix" class="rounded-lg px-2.5 py-1.5 text-sm font-medium text-slate-600 hover:bg-slate-100 hover:text-slate-900">
                            Reset
                        </a>
                    @endif
                </div>
            </form>
        </search>

        @if(page.rows().isEmpty())
            <div class="rounded-xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
                <h2 class="text-base font-semibold text-slate-900">No articles match your filters</h2>
                <p class="mt-1 text-sm text-slate-500">
                    Start planning your next post, talk, or video to populate the publishing matrix.
                </p>
                <a href="/articles/new"
                   class="mt-4 inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500">
                    <span aria-hidden="true">+</span>
                    <span>Create your first article</span>
                </a>
            </div>
        @else
            <div class="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
                <table class="min-w-full border-collapse text-left">
                    <thead>
                        <tr class="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                            <th scope="col" class="sticky left-0 z-20 min-w-[280px] border-r border-slate-200 bg-slate-50 px-4 py-3">
                                Content
                            </th>
                            @for(ArtefactType col : page.columns())
                                <th scope="col" class="min-w-[136px] px-3 py-3 text-center">
                                    <span class="block text-slate-800">${col.name()}</span>
                                    <span class="mt-0.5 block text-[10px] font-medium normal-case text-slate-400">
                                        ${UiFormatters.offsetLabel(col.defaultOffsetDays())}
                                    </span>
                                </th>
                            @endfor
                        </tr>
                    </thead>
                    <tbody>
                        @for(MatrixRowView row : page.rows())
                            @template.matrix._row(row = row, columns = page.columns(), today = page.today())
                        @endfor
                    </tbody>
                </table>
            </div>
        @endif
    `
)
