@import com.ronveen.pipeline.category.Category
@import java.util.List

@param List<Category> categories
@param String categorySuccess = null
@param String categoryError = null

<div id="settings-categories" class="space-y-3">
    @if(categorySuccess != null && !categorySuccess.isBlank())
        <div role="status" class="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs font-medium text-emerald-900">
            ${categorySuccess}
        </div>
    @endif
    @if(categoryError != null && !categoryError.isBlank())
        <div role="alert" class="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-900">
            ${categoryError}
        </div>
    @endif

    <ul class="divide-y divide-slate-200 rounded-lg border border-slate-200 bg-white">
        @for(Category cat : categories)
            <li class="flex items-center justify-between gap-3 px-4 py-2.5">
                <div class="flex items-center gap-2.5">
                    <span class="cat-dot h-3.5 w-3.5 rounded-full" style="--cat-color: ${cat.colorHex()};" aria-hidden="true"></span>
                    <span class="text-sm font-medium text-slate-900">${cat.name()}</span>
                    <code class="text-xs text-slate-400">${cat.colorHex()}</code>
                </div>
                <button type="button"
                        hx-delete="/settings/categories/${cat.id()}"
                        hx-target="#settings-categories"
                        hx-swap="outerHTML"
                        hx-confirm="Delete category ${cat.name()}?"
                        class="rounded-md px-2.5 py-1 text-xs font-medium text-red-600 hover:bg-red-50">
                    Delete
                </button>
            </li>
        @endfor
    </ul>
</div>
