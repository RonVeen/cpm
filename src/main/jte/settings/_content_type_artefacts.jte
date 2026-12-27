@import com.ronveen.pipeline.artefact.ArtefactType
@import com.ronveen.pipeline.article.ArticleType
@import java.util.List
@import java.util.Map
@import java.util.Set

@param List<ArtefactType> artefactTypes
@param Map<ArticleType, Set<Long>> contentTypeArtefacts
@param String contentTypeSuccess = null
@param String contentTypeError = null

<div id="settings-content-type-artefacts"
     hx-get="/settings/content-types"
     hx-trigger="artefactTypesChanged from:body"
     hx-swap="outerHTML"
     class="space-y-3">
    @if(contentTypeSuccess != null && !contentTypeSuccess.isBlank())
        <div role="status" class="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs font-medium text-emerald-900">
            ${contentTypeSuccess}
        </div>
    @endif
    @if(contentTypeError != null && !contentTypeError.isBlank())
        <div role="alert" class="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-900">
            ${contentTypeError}
        </div>
    @endif

    <div class="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
        <table class="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead class="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                    <th scope="col" class="px-4 py-3">Content Type</th>
                    <th scope="col" class="px-4 py-3">Required Deliverables</th>
                    <th scope="col" class="px-4 py-3 text-right">Action</th>
                </tr>
            </thead>
            <tbody class="divide-y divide-slate-200">
                @for(ArticleType articleType : ArticleType.values())
                    !{Set<Long> selectedIds = contentTypeArtefacts.getOrDefault(articleType, Set.of());}
                    <tr>
                        <td class="whitespace-nowrap px-4 py-3 align-top">
                            <span class="font-semibold text-slate-900">${articleType.displayName()}</span>
                            <span class="mt-0.5 block text-[11px] text-slate-400">
                                <code>${articleType.name()}</code>
                            </span>
                        </td>
                        <td class="px-4 py-3">
                            <div class="flex flex-wrap gap-2">
                                @for(ArtefactType artefactType : artefactTypes)
                                    <label class="inline-flex min-h-[34px] cursor-pointer items-center gap-1.5 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium transition hover:bg-slate-50 ${artefactType.active() ? "bg-white text-slate-800" : "bg-slate-50 text-slate-400"}">
                                        <input type="checkbox"
                                               name="artefactTypeIds"
                                               value="${artefactType.id()}"
                                               checked="${selectedIds.contains(artefactType.id())}"
                                               form="ct-form-${articleType.name()}"
                                               class="h-3.5 w-3.5 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500">
                                        <span>${artefactType.name()}</span>
                                        @if(!artefactType.active())
                                            <span class="rounded bg-slate-200 px-1 py-0.5 text-[10px] text-slate-500">Inactive</span>
                                        @endif
                                    </label>
                                @endfor
                            </div>
                        </td>
                        <td class="whitespace-nowrap px-4 py-3 text-right align-top">
                            <form id="ct-form-${articleType.name()}"
                                  hx-put="/settings/content-types/${articleType.name()}/artefacts"
                                  hx-target="#settings-content-type-artefacts"
                                  hx-swap="outerHTML">
                                <button type="submit"
                                        class="rounded-md bg-slate-900 px-3 py-1.5 text-xs font-semibold text-white hover:bg-slate-800">
                                    Save
                                </button>
                            </form>
                        </td>
                    </tr>
                @endfor
            </tbody>
        </table>
    </div>
</div>
