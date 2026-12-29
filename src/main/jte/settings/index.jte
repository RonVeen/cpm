@import com.ronveen.pipeline.web.viewmodel.SettingsPageView

@param SettingsPageView page
@param String flashSuccess = null
@param String flashError = null
@param String csrfToken = null
@param String csrfHeaderName = null
@param String csrfParameterName = null

@template.layout.main(
    title = "Settings",
    activeNav = "settings",
    flashSuccess = flashSuccess,
    flashError = flashError,
    csrfToken = csrfToken,
    csrfHeaderName = csrfHeaderName,
    content = @`
        <div class="mx-auto max-w-5xl space-y-8">
            <div>
                <h1 class="text-2xl font-bold tracking-tight text-slate-900">Pipeline Settings</h1>
                <p class="mt-0.5 text-sm text-slate-500">
                    Manage dynamic categories and deliverable types used across the publishing matrix.
                </p>
            </div>

            <section class="grid grid-cols-1 gap-6 lg:grid-cols-12">
                <div class="space-y-4 lg:col-span-5">
                    <h2 class="text-lg font-semibold text-slate-900">Categories</h2>
                    @template.settings._categories(categories = page.categories())

                    <form method="post" action="/settings/categories"
                          class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                        @template.layout._csrf(csrfParameterName = csrfParameterName, csrfToken = csrfToken)
                        <h3 class="text-sm font-semibold text-slate-800">Add Category</h3>
                        <div class="mt-3 flex flex-wrap items-end gap-2.5">
                            <div class="flex-1 min-w-[140px]">
                                <label for="new-cat-name" class="block text-xs font-medium text-slate-600">Name</label>
                                <input id="new-cat-name" name="name" type="text" required maxlength="100"
                                       placeholder="e.g., Architecture"
                                       class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm text-slate-900">
                            </div>
                            <div>
                                <label for="new-cat-color" class="block text-xs font-medium text-slate-600">Color</label>
                                <input id="new-cat-color" name="colorHex" type="color" value="#6366f1"
                                       class="mt-1 block h-9 w-12 cursor-pointer rounded-lg border border-slate-300 bg-white p-0.5">
                            </div>
                            <button type="submit"
                                    class="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500">
                                Add
                            </button>
                        </div>
                    </form>
                </div>

                <div class="space-y-4 lg:col-span-7">
                    <h2 class="text-lg font-semibold text-slate-900">Artefact Types</h2>
                    @template.settings._artefact_types(artefactTypes = page.artefactTypes())

                    <form method="post" action="/settings/artefact-types"
                          class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                        @template.layout._csrf(csrfParameterName = csrfParameterName, csrfToken = csrfToken)
                        <h3 class="text-sm font-semibold text-slate-800">Add Custom Artefact Type</h3>
                        <p class="mt-0.5 text-xs text-slate-500">
                            The code is automatically generated from the name in uppercase without spaces or punctuation.
                        </p>
                        <div class="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-12">
                            <div class="sm:col-span-5">
                                <label for="new-at-name" class="block text-xs font-medium text-slate-600">Name</label>
                                <input id="new-at-name" name="name" type="text" required maxlength="100"
                                       placeholder="e.g., Bluesky"
                                       class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm text-slate-900">
                            </div>
                            <div class="sm:col-span-3">
                                <label for="new-at-offset" class="block text-xs font-medium text-slate-600">Offset Days</label>
                                <input id="new-at-offset" name="defaultOffsetDays" type="number" value="0" required
                                       class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm text-slate-900">
                            </div>
                            <div class="sm:col-span-2">
                                <label for="new-at-sort" class="block text-xs font-medium text-slate-600">Sort</label>
                                <input id="new-at-sort" name="sortOrder" type="number" value="100" required
                                       class="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm text-slate-900">
                            </div>
                            <div class="flex items-end sm:col-span-2">
                                <button type="submit"
                                        class="w-full rounded-lg bg-indigo-600 px-3 py-2 text-sm font-semibold text-white hover:bg-indigo-500">
                                    Add
                                </button>
                            </div>
                        </div>
                    </form>
                </div>
            </section>

            <section class="space-y-4">
                <div>
                    <h2 class="text-lg font-semibold text-slate-900">Content Type Deliverables</h2>
                    <p class="mt-0.5 text-sm text-slate-500">
                        Choose which deliverables (including custom artefact types) are required and pre-selected for each content type.
                    </p>
                </div>
                @template.settings._content_type_artefacts(
                    artefactTypes = page.activeArtefactTypes(),
                    contentTypeArtefacts = page.contentTypeArtefacts()
                )
            </section>
        </div>
    `
)
