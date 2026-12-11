# Feature Map

| Surface | User Action | Owning Module |
|---|---|---|
| Library | Browse public-domain catalog (Project Gutenberg / Standard Ebooks), download offline, import local EPUB/TXT | `:feature:library` |
| Reader | Read offline with saved progress, highlight word/phrase/sentence | `:feature:reader` |
| QuickLookupSheet | 5-second spoiler-free explanation card + optional "Ask follow-up" | `:feature:reader` + `:core:ai` |
| LookupHistory | Revisit auto-saved words, phrases, and sentences offline and continue follow-up Q&A | `:feature:lookup-history` |
| Design System | Liquid Glass + shadcn/ui (Vercel) Light & Dark theme and shared glass components | `:core:ui` |
| Domain & Invariants | Illegal-state-proof models, repository contracts, spoiler-cutoff & EPUB/catalog parsers | `:core:model`, `:core:reader`, `:core:ai` |
| Persistence | Local Room database for books, reading positions, and saved lookups | `:core:storage` |
