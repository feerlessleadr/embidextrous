# Embidextrous: status

Snapshot written 2026-11-03 (overwrite, do not append). Detailed history: `docs/status.md` (dated log), `docs/HANDOFF.md` (consolidated picture).

## State
- Latest release: **v0.16.1** (2026-12-22, toast fix and square cover art; APK 2573030 bytes, sha256 d144b271...860e; tag on f4dcb15; CodeQL failed on the plugin-download flake and could not be re-run). Before it: v0.16.0 (2026-12-21, redesign v2; APK 2576294 bytes, sha256 774561a6...a5a6; tag on 0168108). Before it: v0.15.0 (2026-12-21, UX reorganisation; APK 2641835 bytes, sha256 234dc014...6847). Before it: v0.14.0 (2026-12-19, limit off for the rest of the day). Before it: **v0.13.0** (2026-12-18, the redesign and Label Maker destination folders; APK 2,625,446 bytes, sha256 49ce9e8a...1fc4). Before it: v0.12.1 (2026-11-27, no bottom message or Undo when Hall Monitor time is added or taken away). Before it: v0.12.0 (2026-11-03, the Label Maker tab). Signed APK `Embidextrous-0.12.0.apk` (2,625,446 bytes) on GitHub releases, installed with Obtainium. Before it: v0.11.0 (reasons for time changes).
- `main` holds everything (v0.12.0 is tagged on 16165e3; a later docs-only commit records the release). The branch `feat/label-maker-tab` was merged and then deleted (local and origin).
- Tools in the working tree (v2, unreleased): Hall Monitor, Tracearr, Smart Lists, Label Maker, Hall Pass, Plugins, Settings (flat left menu, Right now panel). Shipped 0.15.0 still has Home, Watching, Library and Server.
- Unit tests: all pass (`./gradlew.bat test --offline`), including 12 in `LabelMakerTest`.
- **Redesign phases 0-3, sign-in and the screen restyles shipped in 0.13.0; see docs/redesign-build-plan.md.**
- **UX reorganisation (docs/ux-reorg-plan.md): all five phases built and the limit on/off notification added (2026-12-20), RELEASED as 0.15.0.**
- **Redesign v2 (docs/redesign-v2.md): ALL NINE STEPS BUILT AND RELEASED as 0.16.0 (2026-12-21)** (flat menu, Hall Monitor first, Right now panel, Plugins tool, Tracearr tabs, images on a new Smart List, old Home and Server screens deleted). Build and unit tests pass; checked on the emulator: menu, Hall Monitor, panel with a live session, Plugins, Smart Lists editor, Hall Pass, Settings in light and dark. NOT checked: Tracearr tabs, Hall Monitor card with Stop button, creating a list with a picture through the UI, the Plugins restart banner, Label Maker (no plugin on the test server). Next: owner tries it, then "publish it" for 0.16.0 (needs release notes, README and HANDOFF rows).
- **v0.16.1 (2026-12-22, released):** bottom message replaced by in-card notes with Undo (Hall Monitor) and a touch-through pill (everything else); square cover art for music in the Right now panel and on Hall Monitor cards. Build and unit tests pass; the in-card note and its Undo were checked on the emulator. NOT checked: the pill on a device, Bedtime and End all time-outs notes, the other screens.
- **"Limit off for the rest of the day" (plugin 2.6.0.0) built 2026-12-18, RELEASED as 0.14.0**: card chip + menu action with confirmation, live panel button, Home at-limit button, percent alerts quiet while suspended, `SuspendLimitsTest`. Checked on a private emulator against the REAL plugin 2.6.0.0 on the test server (turn off, chip, live panel, turn back on, server state read back). NOT checked: the websocket push updating a second phone, the Home status-card button, real playback being allowed past a used-up limit, a time-out or window still blocking while suspended, widgets and notifications while suspended, an older plugin (ApiLevel below 8) hiding the actions (covered by a unit test only). Next: owner reviews, then "publish it" (release 0.14.0).
- **Redesign phases 0-2 built 2026-12-17, uncommitted, not released**: per-service colours (Settings), light/dark follows the phone, floating pill nav (4 tabs), left navigation flyout and right live panel opened by swipe or buttons, shared components (`ui/Components.kt`). Checked on a private emulator in light and dark (flyouts, Library > Label Maker, Settings colours); unit tests pass. NOT checked: on a real phone, Hall Monitor data in the right panel (mock had none), swipe conflicts with the Hall Pass card swipe, widgets in the new colour. Plan: `docs/redesign-build-plan.md`. Next: phase 3 (Home rebuild with source cards), then per-screen restyles and per-section search. Owner: look at the screenshots, say what to change, then "publish it" when happy.
- Label Maker destination folders (plugin 0.1.13.0) built 2026-12-17, uncommitted: "Goes to" picker with audience line in the album sheet, "Goes to" on album cards, long-press bulk "Send toâ€¦", `DestinationId` on Preview and Apply, help text for the two new review reasons. Gated on `Info.Features` having `destinations`. Builds and unit tests pass; Checked 2026-12-17 on a private emulator against a mock server that follows the 0.1.13.0 contract (picker, audience lines incl. unknown, DestinationId on Preview, bulk Send to with a refusal, list labels, review-reason help); NOT against the real plugin or on a phone.

## Done this session
- README status line fixed (0.11.0, then a Label Maker row).
- Label Maker tab (Library > Label Maker): status card with dry run, Pause and Check inbox now; state and lane filters; album list; review sheet (best match, editions, search by hand, pasted link, preview, duplicate choices, file, Keep my tags, Skip, Check again, Discard/Restore, Undo, Split). Live status by the plugin's status channel (push topic `LabelMakerStatus`), 20 s polling for a plugin without `statuspush`. Gate: plugin 0.1.8.0. Decisions: `DECISIONS.md`.
- Checked on a private emulator against the real plugin v0.1.11.0: worked, with four small UI problems that were fixed afterwards.
- Released as 0.12.0: merged straight to `main` (no `gh` for a pull request), CI and both CodeQL jobs green on 16165e3, then tagged.

## In progress
Nothing. The working tree has only this uncommitted STATUS.md edit (branch deletion note). Open question for the owner: whether the two stray root files (see Known issues) may be removed.

## Next steps
1. Run the new destination UI on the emulator against plugin 0.1.13.0 (needs two or more destinations), then commit and release when the owner says so.
1. Owner: update the app with Obtainium and the Label Maker plugin to 0.1.11.0; try the tab against the real inbox (dry run is on by default) and report what looks wrong.
2. Owner: tell the Label Maker session that the app now uses its status channel (`NOTIFICATIONS.md` section 13) and that the tab is released.
3. Re-run an emulator check of the four post-check UI fixes and the unchecked items (below).
4. Later: manual track mapping in the review sheet (plugin `Mapping` field), a Home card for albums needing review.

## Known issues
- Two stray tracked files in the repo root, `gqfs3jwdpc` and `xv0zkbd91n` (about 100 bytes each, only a scratchpad path). Ask the owner before removing them.
- Old commits contain a Windows user name in a path (CLAUDE.md used to). Rewriting public history is the owner's call.
- `SendMessageToAdminSessions`-based refresh code in the plugin manager and Smart lists screens is stale: those pushes never reach the header-authenticated socket. The timers do the work.
- The README and HANDOFF still point at `C:\dev\watching-eye` as the Hall Monitor reference. That folder is deprecated: the live plugin source is `C:\dev\hall-monitor-emby`.

## Not verified
- The four Label Maker UI fixes (snackbar inside the sheet, "not matched yet" wording, stale search results cleared, release id on editions) on any device: built and unit tested only.
- Label Maker: the "not installed" and "too old" cards, the 20 s polling fallback, whether the push topic is released when leaving the tab, Replace and File only the new files, Skip, a notification tap opening the tab.
- The release APK's SHA-256 is GitHub's recorded digest; the file was not downloaded and re-hashed.
- Anything on a real phone: lock screen alerts, quiet hours, the backup poll job, weekly or monthly limit alerts, dark theme of newer screens, swipe-review feel, Apply with dry run off, the reason texts, the whole Label Maker tab. Also Tracearr alerts against a real Tracearr and the "Smart lists timer stopped" alert.

## Manual steps for the owner
- Release signing key lives on the owner's other machine (see `C:\dev\embidextrous-keys\CLAUDE.md`). GitHub secrets `SIGNING_*` are the owner's.
- Say "publish it" to release.
