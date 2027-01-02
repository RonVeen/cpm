@import gg.jte.Content

@param String title
@param String activeNav = "matrix"
@param String flashSuccess = null
@param String flashError = null
@param String csrfToken = null
@param String csrfHeaderName = null
@param Content content

!{String hxHeaders = (csrfToken != null && csrfHeaderName != null) ? "{\"" + csrfHeaderName + "\": \"" + csrfToken + "\"}" : null;}

<!DOCTYPE html>
<html lang="en" class="h-full bg-slate-50 text-slate-900 antialiased">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
    <meta name="theme-color" content="#0f172a">
    <meta name="apple-mobile-web-app-capable" content="yes">
    <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
    <meta name="apple-mobile-web-app-title" content="Pipeline">
    <link rel="manifest" href="/manifest.json">
    <link rel="apple-touch-icon" href="/icons/icon-192.png">
    @if(csrfToken != null && csrfHeaderName != null)
        <meta name="csrf-token" content="${csrfToken}">
        <meta name="csrf-header" content="${csrfHeaderName}">
    @endif
    <title>${title} | Publishing Pipeline</title>
    <script src="https://cdn.tailwindcss.com"></script>
    <script src="https://unpkg.com/htmx.org@2.0.4" defer></script>
    <style>
        .cat-pill {
            background-color: color-mix(in srgb, var(--cat-color, #64748b) 14%, white);
            color: var(--cat-color, #475569);
            border: 1px solid color-mix(in srgb, var(--cat-color, #64748b) 35%, transparent);
        }
        .cat-dot {
            background-color: var(--cat-color, #64748b);
        }
        input:user-invalid, select:user-invalid, textarea:user-invalid {
            border-color: #dc2626;
            background-color: #fef2f2;
        }
        [popover].warning-popover {
            margin: auto;
            max-width: min(26rem, calc(100vw - 2rem));
            border-radius: 0.75rem;
            border: 1px solid #e2e8f0;
            background: #ffffff;
            padding: 1rem;
            box-shadow: 0 20px 25px -5px rgb(15 23 42 / 0.15), 0 8px 10px -6px rgb(15 23 42 / 0.1);
        }
        [popover].warning-popover::backdrop {
            background: rgb(15 23 42 / 0.25);
        }
        .htmx-request {
            opacity: 0.65;
            transition: opacity 150ms ease;
        }
    </style>
</head>
<body class="min-h-full flex flex-col pb-20 md:pb-0" hx-headers="${hxHeaders}">

<header class="sticky top-0 z-30 border-b border-slate-200 bg-slate-900 text-white">
    <div class="mx-auto flex max-w-[1600px] items-center justify-between px-4 py-3 sm:px-6">
        <a href="/matrix" class="flex items-center gap-2.5 font-semibold tracking-tight text-white hover:text-slate-200">
            <span class="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-500 text-sm font-bold text-white" aria-hidden="true">RV</span>
            <span class="text-base sm:text-lg">Publishing Pipeline</span>
        </a>

        <nav aria-label="Primary navigation" class="hidden md:flex items-center gap-1.5">
            <a href="/matrix"
               class="rounded-lg px-3.5 py-2 text-sm font-medium transition ${"matrix".equals(activeNav) ? "bg-slate-700 text-white" : "text-slate-300 hover:bg-slate-800 hover:text-white"}">
                Matrix
            </a>
            <a href="/due-soon"
               class="rounded-lg px-3.5 py-2 text-sm font-medium transition ${"duesoon".equals(activeNav) ? "bg-slate-700 text-white" : "text-slate-300 hover:bg-slate-800 hover:text-white"}">
                Due Soon
            </a>
            <a href="/calendar"
               class="rounded-lg px-3.5 py-2 text-sm font-medium transition ${"calendar".equals(activeNav) ? "bg-slate-700 text-white" : "text-slate-300 hover:bg-slate-800 hover:text-white"}">
                Calendar
            </a>
            <a href="/settings"
               class="rounded-lg px-3.5 py-2 text-sm font-medium transition ${"settings".equals(activeNav) ? "bg-slate-700 text-white" : "text-slate-300 hover:bg-slate-800 hover:text-white"}">
                Settings
            </a>
            <a href="/articles/new"
               class="ml-2 inline-flex items-center gap-1.5 rounded-lg bg-indigo-500 px-3.5 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-400">
                <span aria-hidden="true">+</span>
                <span>New</span>
            </a>
        </nav>

        <a href="/articles/new"
           class="md:hidden inline-flex items-center gap-1 rounded-lg bg-indigo-500 px-3 py-1.5 text-sm font-semibold text-white hover:bg-indigo-400">
            <span aria-hidden="true">+</span>
            <span>New</span>
        </a>
    </div>
</header>

<main class="mx-auto w-full max-w-[1600px] flex-1 px-4 py-5 sm:px-6">
    @if(flashSuccess != null && !flashSuccess.isBlank())
        <div role="status" class="mb-4 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-900">
            ${flashSuccess}
        </div>
    @endif
    @if(flashError != null && !flashError.isBlank())
        <div role="alert" class="mb-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-900">
            ${flashError}
        </div>
    @endif

    ${content}
</main>

<nav aria-label="Mobile navigation"
     class="md:hidden fixed inset-x-0 bottom-0 z-30 border-t border-slate-200 bg-white/95 backdrop-blur pb-[env(safe-area-inset-bottom)]">
    <div class="grid grid-cols-5 text-xs font-medium">
        <a href="/matrix"
           class="flex min-h-[52px] flex-col items-center justify-center gap-0.5 ${"matrix".equals(activeNav) ? "text-indigo-600 font-semibold" : "text-slate-600"}">
            <svg class="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <rect x="3" y="3" width="7" height="7" rx="1"/>
                <rect x="14" y="3" width="7" height="7" rx="1"/>
                <rect x="3" y="14" width="7" height="7" rx="1"/>
                <rect x="14" y="14" width="7" height="7" rx="1"/>
            </svg>
            <span>Matrix</span>
        </a>
        <a href="/due-soon"
           class="flex min-h-[52px] flex-col items-center justify-center gap-0.5 ${"duesoon".equals(activeNav) ? "text-indigo-600 font-semibold" : "text-slate-600"}">
            <svg class="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="12" cy="12" r="9"/>
                <path d="M12 7v5l3 3"/>
            </svg>
            <span>Due Soon</span>
        </a>
        <a href="/calendar"
           class="flex min-h-[52px] flex-col items-center justify-center gap-0.5 ${"calendar".equals(activeNav) ? "text-indigo-600 font-semibold" : "text-slate-600"}">
            <svg class="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <rect x="3" y="4" width="18" height="18" rx="2"/>
                <path d="M16 2v4M8 2v4M3 10h18"/>
            </svg>
            <span>Calendar</span>
        </a>
        <a href="/articles/new"
           class="flex min-h-[52px] flex-col items-center justify-center gap-0.5 ${"new".equals(activeNav) ? "text-indigo-600 font-semibold" : "text-slate-600"}">
            <svg class="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="12" cy="12" r="9"/>
                <path d="M12 8v8M8 12h8"/>
            </svg>
            <span>+ New</span>
        </a>
        <a href="/settings"
           class="flex min-h-[52px] flex-col items-center justify-center gap-0.5 ${"settings".equals(activeNav) ? "text-indigo-600 font-semibold" : "text-slate-600"}">
            <svg class="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="12" cy="12" r="3"/>
                <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.604.852.997 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>
            </svg>
            <span>Settings</span>
        </a>
    </div>
</nav>

<script>
    if ('serviceWorker' in navigator) {
        window.addEventListener('load', () => {
            navigator.serviceWorker.register('/sw.js').catch(() => {});
        });
    }
</script>
</body>
</html>
