# Additional native sources (candidate)

Two independently implemented English catalogue adapters: MangaKatana and MangaBall. Both join the regular source registry, with search, stable per-source series/chapter identities, ordered page URLs and the existing download/CBZ reader path. MangaBall preserves multiple English scanlation releases in one numbered chapter row.

Protocol references inspected for interoperability:
- https://github.com/keiyoushi/extensions-source/tree/main/src/en/mangakatana
- https://github.com/keiyoushi/extensions-source/tree/main/src/all/mangaball

No imported extension code, cookies, account tokens, script execution, proxy service, automatic mirror switching or access-control workarounds. The public read-only MangaBall JSON POST uses the same bounded HTTPS transport, rejects POST redirects and retains ordinary HTTP failure classification. Only known source/CDN hosts are accepted. MangaKatana recognizes plain reader string arrays and its own domain/subdomains; unsupported external CDN hosts or changed reader formats are refused pending independent verification. Neither source has been live-certified in Panelume yet.

Fixture tests exercise title search, numeric ordering, exact release selection, English filtering, page order, and rejection of off-site URLs and executable expressions. Before claiming live support: check an accessible title's search, feed, page metadata, one authorized public page and ordinary reader operation, separately on each source. Do not retry around an HTTP 403 or access gate. Add both source IDs to cross-source discovery after the overlapping chapter-alternatives PRs are reconciled. Existing source IDs, databases, archives and bookmarks must remain unchanged.
