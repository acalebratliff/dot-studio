# Decisions

Product Owner rulings are quoted verbatim. Lead calls are marked **Lead** and can be overruled.

| Date | Decision | By |
|---|---|---|
| 2026-10-02 | Build the free DOT plugin as a distribution probe. "A. And let's keep an eye on differentiation if another copy or paid plugin shows up in the interim." | Product Owner |
| 2026-10-02 | Public repo under `acalebratliff`; CI on GitHub-hosted runners, not the homelab runner ("A") | Product Owner |
| 2026-10-02 | "adhere to coding standards. I don't want any AI sloppiness in the thing we build. If we're going to build it, we'll build it correctly." This became `CODING-STANDARDS.md` | Product Owner |
| 2026-10-02 | Licence: Apache-2.0 ("A") | Product Owner |
| 2026-10-02 | Marketplace trader status: "For our purposes, we will identify as a non trader." | Product Owner |
| 2026-10-02 | Team structure in `CLAUDE.md`, approved as proposed | Product Owner |
| 2026-10-02 | Gradle 9.8.0 (wrapper with checksum); IntelliJ Platform Gradle Plugin 2.19.0; compile against IntelliJ IDEA 2025.2.6.3 (build 252); verify up to 2026.2 (262) | Lead |
| 2026-10-02 | Plugin ID `io.github.acalebratliff.dotstudio`. It's permanent after the first upload, so the Product Owner confirms it before upload | Lead |
| 2026-10-02 | Gradle dependency-verification file comes in its own reviewed PR once scaffold dependencies settle, not on day one | Lead |
| 2026-10-02 | No release or publish workflows until the release PR. Version 1.0 is uploaded by hand by the Product Owner | Lead |
| 2026-10-02 | Day-1 preview spike: **GO** (see vault `dot-plugin/preview-spike-findings.md`). Renders run in a Web Worker with a timeout, cancelled by `terminate()`; JCEF is an optional dependency on `com.intellij.modules.jcef` for 2026.2 | Lead |
| 2026-10-02 | Standards amended from the scaffold review (A–E): Grammar-Kit subplugin instead of the archived plugin; Kotlin `apiVersion`/`languageVersion` 2.1 to match 2025.2's stdlib; a single source for plugin metadata; grep checks that fail closed and are proven by a bad sample; no per-file licence headers | Lead |
| 2026-10-02 | First change split into two PRs: `docs/process` (process docs and standards) and `feat/scaffold` (build and CI) | Lead |
| 2026-10-02 | No Claude session URLs in commits or PRs (Product Owner's global CLAUDE.md rule; the scaffold commits are reworded before the first push) | Lead |
| 2026-10-02 | JCEF availability: preview registrations go in the main plugin.xml (252 has no jcef module). The optional jcef dependency only provides classes on 262. JCEF code is isolated behind a class-availability check plus `isSupported()`, and the fallback is a notice | Lead |
| 2026-10-02 | Release name: "DOT Studio" | Product Owner |
| 2026-10-02 | Plugin ID `io.github.acalebratliff.dotstudio`, permanent once uploaded | Product Owner |
| 2026-10-02 | Vendor email: contact@mendworks.dev (domain mendworks.dev, with Cloudflare Email Routing) | Product Owner |
| 2026-10-02 | "Build zoom/pan; drop picker." Zoom and pan are in v1.0 (#27); the layout engine picker is dropped, and engines are chosen with `layout=` in the DOT | Product Owner |
| 2026-10-02 | 2025.2 unload: "Accept as known limitation". The leaks were proven platform-side (#26, #33); standards §1.4 records the exception and requires runtime unload proof | Product Owner |
| 2026-10-02 | Branch sync: "Merge main in, never rebase" | Product Owner |
| 2026-10-02 | Zoom: fit never goes above 100%, small graphs are centred, no default shortcuts (Ctrl+= and Ctrl+Minus already fold in the editor) | Lead |
| 2026-10-02 | Preview graphs keep Graphviz's own colours and background in dark themes (a white card), so explicit DOT colours are respected | Lead |
| 2026-10-02 | DOT files closed on unload reopen whenever the plugin loads again in the same session (262 passes `isUpdate=false` on update) | Lead |
| 2026-10-02 | The JCEF first-init SEVERE (#20) is a confirmed platform bug, already tracked as IJPL-212214. No new report is filed; the workaround from #24 stays | Lead |
| 2026-10-02 | Umbrella brand and vendor name: Mendworks. "I'm fine with Mendworks" (name check in vault `brand-name-check.md`) | Product Owner |
| 2026-12-02 | "Narrow exception": keep `FileEditorManager.openFile(VirtualFile, boolean)` in `DotUnloadListener.pluginLoaded`, which 2026.3 deprecates. The replacement it names (`requestOpenFile`) is Experimental. Revisit when the replacement is stable (#51) | Product Owner |
| 2026-12-02 | "Small allow-list check": the verifier no longer fails on deprecated usages, and `checkDeprecatedUsages` fails on any usage other than that one. The verifier's ignore file does not cover deprecated usages (#51) | Product Owner |
| 2026-12-02 | `DotStudioBundle` uses `DynamicBundle(Class, String)`; the `DynamicBundle(String)` constructor is deprecated in 2026.3 and the new one exists in 2025.2 (#51) | Lead |
| 2026-12-02 | "Keep, fix wording": `OpenFileDescriptor(project, file).navigate(false)` is not deprecated, but it can open the file somewhere other than the editor and would need runtime unload proof, so `openFile` stays (review of #51) | Product Owner |
