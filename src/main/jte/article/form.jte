@import com.ronveen.pipeline.artefact.ArtefactType
@import com.ronveen.pipeline.article.ArticleStatus
@import com.ronveen.pipeline.article.ArticleType
@import com.ronveen.pipeline.category.Category
@import com.ronveen.pipeline.web.UiFormatters
@import com.ronveen.pipeline.web.viewmodel.ArticleFormView
@import java.util.List
@import java.util.Map

@param ArticleFormView form
@param String flashSuccess = null
@param String flashError = null
@param String csrfToken = null
@param String csrfHeaderName = null
@param String csrfParameterName = null

@template.layout.main(
    title = "New Artefact",
    activeNav = "new",
    flashSuccess = flashSuccess,
    flashError = flashError,
    csrfToken = csrfToken,
    csrfHeaderName = csrfHeaderName,
    content = @`
        <div class="mx-auto max-w-3xl">
            <div class="mb-5">
                <a href="/matrix" class="text-sm font-medium text-indigo-600 hover:text-indigo-500">&larr; Back to Matrix</a>
                <h1 class="mt-2 text-2xl font-bold tracking-tight text-slate-900">New Content Item</h1>
                <p class="mt-0.5 text-sm text-slate-500">
                    Choose a target publish date and deliverables — due dates are automatically scheduled backward and forward from T+0.
                </p>
            </div>

            <form method="post" action="/articles" class="space-y-6 rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
                @template.layout._csrf(csrfParameterName = csrfParameterName, csrfToken = csrfToken)
                <input type="hidden" name="artefactSelectionSubmitted" value="true">

                <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
                    <div class="sm:col-span-2">
                        <label for="article-title" class="block text-sm font-semibold text-slate-800">Title *</label>
                        <input id="article-title" name="title" type="text" required maxlength="255"
                               placeholder="e.g., Building Agentic Apps with Spring AI 2"
                               class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 shadow-xs focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                    </div>

                    <div>
                        <label for="article-type" class="block text-sm font-semibold text-slate-800">Content Type</label>
                        <select id="article-type" name="type"
                                class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                            @for(ArticleType t : ArticleType.values())
                                <option value="${t.name()}" selected="${t == form.defaultArticleType()}">${t.displayName()}</option>
                            @endfor
                        </select>
                    </div>

                    <div>
                        <label for="article-status" class="block text-sm font-semibold text-slate-800">Status</label>
                        <select id="article-status" name="status"
                                class="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                            @for(ArticleStatus st : ArticleStatus.values())
                                <option value="${st.name()}" selected="${st == ArticleStatus.IDEA}">${st.displayName()}</option>
                            @endfor
                        </select>
                    </div>

                    <div>
                        <label for="article-target-date" class="block text-sm font-semibold text-slate-800">Target Publish Date (T+0)</label>
                        <input id="article-target-date" name="targetPublishDate" type="date"
                               class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                    </div>

                    <div>
                        <label for="article-slug" class="block text-sm font-semibold text-slate-800">Slug</label>
                        <input id="article-slug" name="slug" type="text" maxlength="255"
                               placeholder="spring-ai-agentic-apps"
                               class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                    </div>

                    <div class="sm:col-span-2">
                        <label for="article-canonical-url" class="block text-sm font-semibold text-slate-800">Canonical URL</label>
                        <input id="article-canonical-url" name="canonicalUrl" type="url" maxlength="500"
                               placeholder="https://ronveen.com/blog/..."
                               class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500">
                    </div>
                </div>

                <fieldset>
                    <legend class="text-sm font-semibold text-slate-800">Categories</legend>
                    <div class="mt-2 flex flex-wrap gap-2">
                        @for(Category cat : form.allCategories())
                            <label class="inline-flex min-h-[38px] cursor-pointer items-center gap-2 rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-sm text-slate-700 hover:bg-slate-100">
                                <input type="checkbox" name="categoryIds" value="${cat.id()}"
                                       class="h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500">
                                <span class="cat-dot h-2.5 w-2.5 rounded-full" style="--cat-color: ${cat.colorHex()};" aria-hidden="true"></span>
                                <span>${cat.name()}</span>
                            </label>
                        @endfor
                    </div>
                </fieldset>

                <fieldset id="artefact-types-fieldset">
                    <legend class="text-sm font-semibold text-slate-800">Deliverables to Scaffold</legend>
                    <p class="mt-0.5 text-xs text-slate-500">
                        Pre-selected based on content type. Check or uncheck any deliverables before saving.
                    </p>
                    <div class="mt-2.5 grid grid-cols-1 gap-2 sm:grid-cols-2">
                        @for(ArtefactType type : form.activeArtefactTypes())
                            <label class="flex min-h-[44px] cursor-pointer items-center justify-between gap-2 rounded-lg border border-slate-200 px-3 py-2 text-sm hover:bg-slate-50">
                                <span class="flex items-center gap-2.5">
                                    <input type="checkbox"
                                           name="artefactTypeIds"
                                           value="${type.id()}"
                                           checked="${form.defaultArtefactTypeIds().contains(type.id())}"
                                           class="artefact-type-checkbox h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500">
                                    <span class="font-medium text-slate-900">${type.name()}</span>
                                </span>
                                <span class="rounded bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-600">
                                    ${UiFormatters.offsetLabel(type.defaultOffsetDays())}
                                </span>
                            </label>
                        @endfor
                    </div>
                </fieldset>

                <div>
                    <label for="article-notes" class="block text-sm font-semibold text-slate-800">Notes</label>
                    <textarea id="article-notes" name="notes" rows="4"
                              placeholder="Outline, key points, demo links..."
                              class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"></textarea>
                </div>

                <div class="flex items-center justify-end gap-3 border-t border-slate-100 pt-4">
                    <a href="/matrix" class="rounded-lg px-4 py-2 text-sm font-medium text-slate-600 hover:bg-slate-100 hover:text-slate-900">
                        Cancel
                    </a>
                    <button type="submit"
                            class="inline-flex min-h-[42px] items-center rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-500">
                        Create Article
                    </button>
                </div>
            </form>

            <script>
                (() => {
                    const defaultsByType = {
                        @for(Map.Entry<String, List<Long>> entry : form.defaultTypeIdsByArticleType().entrySet())
                            "${entry.getKey()}": [@for(int i = 0; i < entry.getValue().size(); i++)${i > 0 ? ", " : ""}${entry.getValue().get(i)}@endfor],
                        @endfor
                    };
                    const typeSelect = document.getElementById('article-type');
                    const checkboxes = document.querySelectorAll('.artefact-type-checkbox');
                    let userCustomized = false;

                    checkboxes.forEach((cb) => {
                        cb.addEventListener('change', () => { userCustomized = true; });
                    });

                    typeSelect.addEventListener('change', () => {
                        if (userCustomized) return;
                        const defaults = new Set((defaultsByType[typeSelect.value] || []).map(String));
                        checkboxes.forEach((cb) => { cb.checked = defaults.has(cb.value); });
                    });
                })();
            </script>
        </div>
    `
)
