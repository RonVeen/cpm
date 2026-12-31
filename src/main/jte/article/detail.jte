@import com.ronveen.pipeline.article.ArticleStatus
@import com.ronveen.pipeline.article.ArticleType
@import com.ronveen.pipeline.category.Category
@import com.ronveen.pipeline.web.UiFormatters
@import com.ronveen.pipeline.web.viewmodel.ArticleDetailView

@param ArticleDetailView detail
@param String flashSuccess = null
@param String flashError = null
@param String csrfToken = null
@param String csrfHeaderName = null
@param String csrfParameterName = null

@template.layout.main(
    title = detail.article().title(),
    activeNav = "matrix",
    flashSuccess = flashSuccess,
    flashError = flashError,
    csrfToken = csrfToken,
    csrfHeaderName = csrfHeaderName,
    content = @`
        <div class="mx-auto max-w-5xl space-y-6">
            <div class="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <a href="/matrix" class="text-sm font-medium text-indigo-600 hover:text-indigo-500">&larr; Back to Matrix</a>
                    <div class="mt-2 flex flex-wrap items-center gap-2">
                        <span class="inline-flex items-center rounded-md bg-indigo-50 px-2 py-0.5 font-mono text-xs font-semibold tracking-tight text-indigo-700 ring-1 ring-inset ring-indigo-200">
                            ${detail.article().referenceKey()}
                        </span>
                        <h1 class="text-2xl font-bold tracking-tight text-slate-900">${detail.article().title()}</h1>
                        <span class="inline-flex items-center rounded-md px-2.5 py-0.5 text-xs font-semibold ${UiFormatters.articleStatusBadgeClasses(detail.article().status())}">
                            ${detail.article().status().displayName()}
                        </span>
                        @if(detail.article().archived())
                            <span class="inline-flex items-center rounded-md bg-slate-200 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                                Archived
                            </span>
                        @endif
                    </div>
                </div>

                <div class="flex items-center gap-2">
                    <form method="post" action="/articles/${detail.article().id().toString()}/archive">
                        @template.layout._csrf(csrfParameterName = csrfParameterName, csrfToken = csrfToken)
                        <button type="submit"
                                class="rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">
                            ${detail.article().archived() ? "Unarchive" : "Archive"}
                        </button>
                    </form>
                    <form id="delete-article-form" method="post" action="/articles/${detail.article().id().toString()}/delete">
                        @template.layout._csrf(csrfParameterName = csrfParameterName, csrfToken = csrfToken)
                        <button type="submit"
                                class="rounded-lg border border-red-200 bg-white px-3.5 py-2 text-sm font-medium text-red-600 hover:bg-red-50">
                            Delete
                        </button>
                    </form>
                </div>
            </div>

            <div class="grid grid-cols-1 gap-6 lg:grid-cols-12">
                <section class="lg:col-span-5">
                    <form method="post" action="/articles/${detail.article().id().toString()}"
                          class="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
                        @template.layout._csrf(csrfParameterName = csrfParameterName, csrfToken = csrfToken)
                        <h2 class="text-lg font-semibold text-slate-900">Article Details</h2>

                        <div>
                            <label for="edit-title" class="block text-sm font-medium text-slate-700">Title *</label>
                            <input id="edit-title" name="title" type="text" required maxlength="255"
                                   value="${detail.article().title()}"
                                   class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                        </div>

                        <div class="grid grid-cols-2 gap-3">
                            <div>
                                <label for="edit-type" class="block text-sm font-medium text-slate-700">Type</label>
                                <select id="edit-type" name="type"
                                        class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-sm text-slate-900">
                                    @for(ArticleType t : ArticleType.values())
                                        <option value="${t.name()}" selected="${t == detail.article().type()}">${t.displayName()}</option>
                                    @endfor
                                </select>
                            </div>

                            <div>
                                <label for="edit-status" class="block text-sm font-medium text-slate-700">Status</label>
                                <select id="edit-status" name="status"
                                        class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-sm text-slate-900">
                                    @for(ArticleStatus st : ArticleStatus.values())
                                        <option value="${st.name()}" selected="${st == detail.article().status()}">${st.displayName()}</option>
                                    @endfor
                                </select>
                            </div>
                        </div>

                        <div>
                            <label for="edit-target-date" class="block text-sm font-medium text-slate-700">Target Publish Date (T+0)</label>
                            <p class="text-xs text-slate-500">Changing this cascades to all open, unlocked deliverables.</p>
                            <input id="edit-target-date" name="targetPublishDate" type="date"
                                   value="${UiFormatters.isoDate(detail.article().targetPublishDate())}"
                                   class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900">
                        </div>

                        <div>
                            <label for="edit-slug" class="block text-sm font-medium text-slate-700">Slug</label>
                            <input id="edit-slug" name="slug" type="text" maxlength="255"
                                   value="${detail.article().slug() != null ? detail.article().slug() : ""}"
                                   class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900">
                        </div>

                        <div>
                            <label for="edit-canonical-url" class="block text-sm font-medium text-slate-700">Canonical URL</label>
                            <input id="edit-canonical-url" name="canonicalUrl" type="url" maxlength="500"
                                   value="${detail.article().canonicalUrl() != null ? detail.article().canonicalUrl() : ""}"
                                   placeholder="https://ronveen.com/blog/..."
                                   class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900">
                        </div>

                        <fieldset>
                            <legend class="text-sm font-medium text-slate-700">Categories</legend>
                            <div class="mt-2 flex flex-wrap gap-1.5">
                                @for(Category cat : detail.allCategories())
                                    <label class="inline-flex cursor-pointer items-center gap-1.5 rounded-full border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100">
                                        <input type="checkbox" name="categoryIds" value="${cat.id()}"
                                               checked="${detail.article().categoryIds().contains(cat.id())}"
                                               class="h-3.5 w-3.5 rounded border-slate-300 text-indigo-600">
                                        <span class="cat-dot h-2 w-2 rounded-full" style="--cat-color: ${cat.colorHex()};" aria-hidden="true"></span>
                                        <span>${cat.name()}</span>
                                    </label>
                                @endfor
                            </div>
                        </fieldset>

                        <div>
                            <label for="edit-notes" class="block text-sm font-medium text-slate-700">Notes</label>
                            <textarea id="edit-notes" name="notes" rows="5"
                                      class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900">${detail.article().notes() != null ? detail.article().notes() : ""}</textarea>
                        </div>

                        <div class="pt-2">
                            <button type="submit"
                                    class="w-full rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-500">
                                Save Changes
                            </button>
                        </div>
                    </form>
                </section>

                <div class="lg:col-span-7">
                    @template.article._artefacts_section(detail = detail)
                </div>
            </div>

            <script>
                document.getElementById('delete-article-form')?.addEventListener('submit', (event) => {
                    if (!window.confirm('Delete this article and all its deliverables?')) {
                        event.preventDefault();
                    }
                });
            </script>
        </div>
    `
)
