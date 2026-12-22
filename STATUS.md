# Embidextrous: status

Snapshot written 2026-11-03 (overwrite, do not append). Detailed history: `docs/status.md` (dated log), `docs/HANDOFF.md` (consolidated picture).

## State
- Latest release: **v0.16.2** (2026-12-22, Tracearr fixes; APK 2573030 bytes, sha256 cc577a69...5c60; tag on 8f4410c; CI and CodeQL green). Not checked on a device: the Tracearr changes.
- `main` holds everything (v0.12.0 is tagged on 16165e3; a later docs-only commit records the release). The branch `feat/label-maker-tab` was merged and then deleted (local and origin).
- Tools in the working tree (v2, unreleased): Hall Monitor, Tracearr, Smart Lists, Label Maker, Hall Pass, Plugins, Settings (flat left menu, Right now panel). Shipped 0.15.0 still has Home, Watching, Library and Server.
- Unit tests: all pass (`./gradlew.bat test --offline`), including 12 in `LabelMakerTest`.
- **Redesign phases 0-3, sign-in and the screen restyles shipped in 0.13.0; see docs/redesign-build-plan.md.**
- **UX reorganisation (docs/ux-reorg-plan.md): all five phases built and the limit on/off notification added (2026-12-20), RELEASED as 0.15.0.**
- **Redesign v2 (docs/redesign-v2.md): ALL NINE STEPS BUILT AND RELEASED as 0.16.0 (2026-12-21)** (flat menu, Hall Monitor first, Right now panel, Plugins tool, Tracearr tabs, images on a new Smart List, old Home and Server screens deleted). Build and unit tests pass; checked on the emulator: menu, Hall Monitor, panel with a live session, Plugins, Smart Lists editor, Hall Pass, Settings in light and dark. NOT checked: Tracearr tabs, Hall Monitor card with Stop button, creating a list with a picture through the UI, the Plugins restart banner, Label Maker (no plugin on the test server). Next: owner tries it, then "publish it" for 0.16.0 (needs release notes, README and HANDOFF rows).
- **v0.16.2 (2026-12-22, released):** Tracearr: user chips scroll, Emby avatars on People, Emby listed first, server filter chips (All/Emby/Jellyfin)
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
Nothing. Everything is committed and pushed; 0.16.2 is released.

## Next steps
1. Owner: update with Obtainium to 0.16.2 and check the Tracearr tabs on the real server (chip scrolling, Emby avatars, Emby first, All/Emby/Jellyfin filter chips) and the 0.16.1 in-card notes and pill.
2. Filter chips only hide loaded rows; if that feels wrong, filter server-side or load more pages.
3. Later: manual track mapping in the Label Maker review sheet, a card for albums needing review.

## Known issues
- Two stray tracked files in the repo root, `gqfs3jwdpc` and `xv0zkbd91n`. Ask the owner before removing them.
- Old commits contain a Windows user name in a path. Rewriting public history is the owner's call.
- Stale `SendMessageToAdminSessions`-based refresh code in the plugin manager and Smart lists screens; timers do the work.
- CodeQL can fail on a transient Gradle plugin download; the token cannot re-run workflows.
- README and HANDOFF still point at `C:\dev\watching-eye`; the live Hall Monitor source is `C:\dev\hall-monitor-emby`.

## Not verified
- Tracearr changes of 0.16.2 on any device (no Tracearr server in the test setup).
- 0.16.1: the bottom pill was never seen on screen; Bedtime and End-all card notes, other screens' messages and square cover with music playing were not checked.
- Release APK hashes are GitHub's recorded digests; files were not re-downloaded.
- Anything on a real phone: lock screen alerts, quiet hours, backup poll job, weekly or monthly limit alerts, Label Maker flows with dry run off.

## Manual steps for the owner
- Release signing key lives on the owner's other machine (see `C:\dev\embidextrous-keys\CLAUDE.md`). GitHub secrets `SIGNING_*` are the owner's.
- Say "publish it" to release.
