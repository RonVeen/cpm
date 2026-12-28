@import com.ronveen.pipeline.artefact.ArtefactType
@import java.util.List

@param List<ArtefactType> artefactTypes
@param String artefactTypeSuccess = null
@param String artefactTypeError = null

<div id="settings-artefact-types" class="space-y-3">
    @if(artefactTypeSuccess != null && !artefactTypeSuccess.isBlank())
        <div role="status" class="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs font-medium text-emerald-900">
            ${artefactTypeSuccess}
        </div>
    @endif
    @if(artefactTypeError != null && !artefactTypeError.isBlank())
        <div role="alert" class="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-900">
            ${artefactTypeError}
        </div>
    @endif

    <div class="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table class="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead class="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                    <th scope="col" class="px-3 py-2.5">Code</th>
                    <th scope="col" class="px-3 py-2.5">Name</th>
                    <th scope="col" class="px-3 py-2.5">Offset (Days)</th>
                    <th scope="col" class="px-3 py-2.5">Sort</th>
                    <th scope="col" class="px-3 py-2.5">Active</th>
                    <th scope="col" class="px-3 py-2.5 text-right">Action</th>
                </tr>
            </thead>
            <tbody class="divide-y divide-slate-200">
                @for(ArtefactType type : artefactTypes)
                    <tr>
                        <td class="px-3 py-2 text-xs">
                            <code class="rounded bg-slate-100 px-1.5 py-0.5 font-semibold text-slate-700">${type.code() != null ? type.code() : "—"}</code>
                        </td>
                        <td class="px-3 py-2">
                            <input type="text" name="name" value="${type.name()}" required form="at-form-${type.id()}"
                                   aria-label="Name for ${type.name()}"
                                   class="w-36 rounded-md border border-slate-300 px-2 py-1 text-sm text-slate-900">
                        </td>
                        <td class="px-3 py-2">
                            <input type="number" name="defaultOffsetDays" value="${type.defaultOffsetDays()}" required form="at-form-${type.id()}"
                                   aria-label="Default offset days for ${type.name()}"
                                   class="w-20 rounded-md border border-slate-300 px-2 py-1 text-sm text-slate-900">
                        </td>
                        <td class="px-3 py-2">
                            <input type="number" name="sortOrder" value="${type.sortOrder()}" required form="at-form-${type.id()}"
                                   aria-label="Sort order for ${type.name()}"
                                   class="w-20 rounded-md border border-slate-300 px-2 py-1 text-sm text-slate-900">
                        </td>
                        <td class="px-3 py-2">
                            <input type="checkbox" name="active" value="true" checked="${type.active()}" form="at-form-${type.id()}"
                                   aria-label="Active status for ${type.name()}"
                                   class="h-4 w-4 rounded border-slate-300 text-indigo-600">
                        </td>
                        <td class="px-3 py-2 text-right">
                            <form id="at-form-${type.id()}"
                                  hx-patch="/settings/artefact-types/${type.id()}"
                                  hx-target="#settings-artefact-types"
                                  hx-swap="outerHTML">
                                <button type="submit"
                                        class="rounded-md bg-slate-900 px-3 py-1 text-xs font-semibold text-white hover:bg-slate-800">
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
