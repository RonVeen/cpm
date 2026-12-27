@import com.ronveen.pipeline.artefact.ArtefactStatus
@import com.ronveen.pipeline.artefact.ArtefactType
@import com.ronveen.pipeline.artefact.ArtefactWithType
@import com.ronveen.pipeline.artefact.ArticleArtefact
@import com.ronveen.pipeline.health.PipelineWarning
@import com.ronveen.pipeline.web.UiFormatters
@import com.ronveen.pipeline.web.viewmodel.ArticleDetailView

@param ArticleDetailView detail

<section id="article-artefacts-section" class="space-y-5">
    @if(!detail.warnings().isEmpty())
        <div class="rounded-xl border border-amber-200 bg-white p-4 shadow-sm">
            <h2 class="text-sm font-bold uppercase tracking-wide text-slate-700">
                Pipeline Warnings (${detail.warnings().size()})
            </h2>
            <ul class="mt-2.5 space-y-2">
                @for(PipelineWarning warning : detail.warnings())
                    <li class="rounded-lg px-3 py-2 text-sm ${UiFormatters.warningItemBorderClasses(warning.severity())}">
                        <span class="font-semibold">${warning.severity()}</span>
                        <span class="mx-1.5 opacity-50">·</span>
                        <span>${warning.message()}</span>
                    </li>
                @endfor
            </ul>
        </div>
    @else
        <div class="rounded-xl border border-emerald-200 bg-emerald-50/70 px-4 py-3 text-sm font-medium text-emerald-900">
            No pipeline warnings for this article.
        </div>
    @endif

    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
                <h2 class="text-lg font-semibold text-slate-900">Deliverables (${detail.artefacts().size()})</h2>
                <p class="text-xs text-slate-500">
                    Editing a due date automatically locks it so future target publish date shifts won't overwrite it.
                </p>
            </div>
        </div>

        @if(detail.artefacts().isEmpty())
            <p class="mt-4 rounded-lg border border-dashed border-slate-200 px-4 py-6 text-center text-sm text-slate-500">
                No deliverables attached yet. Add one below.
            </p>
        @else
            <div class="mt-4 space-y-4">
                @for(ArtefactWithType item : detail.artefacts())
                    !{ArticleArtefact artefact = item.artefact();}
                    !{String artefactId = artefact.id().toString();}
                    !{ArtefactType type = item.type();}
                    !{boolean overdue = artefact.status() != ArtefactStatus.DONE && artefact.dueDate() != null && artefact.dueDate().isBefore(detail.today());}
                    <div class="rounded-lg border border-slate-200 bg-slate-50/60 p-4">
                        <div class="flex flex-wrap items-center justify-between gap-2">
                            <div class="flex flex-wrap items-center gap-2">
                                <h3 class="text-sm font-bold text-slate-900">${type.name()}</h3>
                                <span class="rounded bg-slate-200/80 px-1.5 py-0.5 text-[11px] font-medium text-slate-600">
                                    ${UiFormatters.offsetLabel(type.defaultOffsetDays())}
                                </span>
                                @if(artefact.dateLocked())
                                    <span class="inline-flex items-center gap-1 rounded-full bg-slate-200 px-2 py-0.5 text-[11px] font-medium text-slate-700">
                                        Locked
                                    </span>
                                @endif
                                @if(overdue)
                                    <span class="inline-flex items-center rounded-full bg-red-100 px-2 py-0.5 text-[11px] font-semibold text-red-700">
                                        Overdue
                                    </span>
                                @endif
                            </div>

                            <div class="flex items-center gap-2">
                                <button type="button"
                                        hx-patch="/artefacts/${artefactId}/cycle-status?view=detail"
                                        hx-target="#article-artefacts-section"
                                        hx-swap="outerHTML"
                                        class="inline-flex min-h-[34px] items-center rounded-full px-3 py-1 text-xs font-semibold transition cursor-pointer ${UiFormatters.artefactStatusPillClasses(artefact.status())}">
                                    ${artefact.status().displayName()}
                                </button>
                                <button type="button"
                                        hx-delete="/artefacts/${artefactId}?view=detail"
                                        hx-target="#article-artefacts-section"
                                        hx-swap="outerHTML"
                                        hx-confirm="Remove ${type.name()} from this article?"
                                        class="rounded-lg px-2.5 py-1.5 text-xs font-medium text-red-600 hover:bg-red-50">
                                    Remove
                                </button>
                            </div>
                        </div>

                        <form hx-patch="/artefacts/${artefactId}?view=detail"
                              hx-target="#article-artefacts-section"
                              hx-swap="outerHTML"
                              class="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-12">
                            <input type="hidden" name="dueDateProvided" value="true">

                            <div class="sm:col-span-3">
                                <label for="status-${artefactId}" class="block text-xs font-medium text-slate-600">Status</label>
                                <select id="status-${artefactId}" name="status"
                                        class="mt-1 block w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900">
                                    @for(ArtefactStatus st : ArtefactStatus.values())
                                        <option value="${st.name()}" selected="${st == artefact.status()}">${st.displayName()}</option>
                                    @endfor
                                </select>
                            </div>

                            <div class="sm:col-span-3">
                                <label for="due-${artefactId}" class="block text-xs font-medium text-slate-600">Due Date</label>
                                <input id="due-${artefactId}" name="dueDate" type="date"
                                       value="${UiFormatters.isoDate(artefact.dueDate())}"
                                       class="mt-1 block w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900">
                            </div>

                            <div class="sm:col-span-6">
                                <label for="url-${artefactId}" class="block text-xs font-medium text-slate-600">External URL</label>
                                <input id="url-${artefactId}" name="externalUrl" type="url"
                                       value="${artefact.externalUrl() != null ? artefact.externalUrl() : ""}"
                                       placeholder="https://..."
                                       class="mt-1 block w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900">
                            </div>

                            <div class="sm:col-span-9">
                                <label for="notes-${artefactId}" class="block text-xs font-medium text-slate-600">Notes</label>
                                <input id="notes-${artefactId}" name="notes" type="text"
                                       value="${artefact.notes() != null ? artefact.notes() : ""}"
                                       placeholder="Deliverable notes..."
                                       class="mt-1 block w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900">
                            </div>

                            <div class="flex items-end justify-end gap-2 sm:col-span-3">
                                @if(artefact.dateLocked())
                                    <button type="button"
                                            hx-patch="/artefacts/${artefactId}?view=detail&dateLocked=false"
                                            hx-target="#article-artefacts-section"
                                            hx-swap="outerHTML"
                                            class="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100">
                                        Unlock Date
                                    </button>
                                @endif
                                <button type="submit"
                                        class="rounded-md bg-slate-900 px-3 py-1.5 text-xs font-semibold text-white hover:bg-slate-800">
                                    Save
                                </button>
                            </div>
                        </form>
                    </div>
                @endfor
            </div>
        @endif

        @if(!detail.availableToAdd().isEmpty())
            <div class="mt-5 border-t border-slate-200 pt-4">
                <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">Add Deliverable</p>
                <div class="mt-2 flex flex-wrap gap-2">
                    @for(ArtefactType type : detail.availableToAdd())
                        <button type="button"
                                hx-post="/articles/${detail.article().id().toString()}/artefacts/${type.id()}?view=detail"
                                hx-target="#article-artefacts-section"
                                hx-swap="outerHTML"
                                class="inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-dashed border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:border-indigo-400 hover:bg-indigo-50 hover:text-indigo-700">
                            <span aria-hidden="true">+</span>
                            <span>${type.name()}</span>
                            <span class="text-slate-400">(${UiFormatters.offsetLabel(type.defaultOffsetDays())})</span>
                        </button>
                    @endfor
                </div>
            </div>
        @endif
    </div>
</section>
