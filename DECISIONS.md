# Decisions (Embidextrous)

Append-only, newest at the bottom. Never rewrite an entry; to reverse one, add a new entry that references it.

**Existing detailed log:** `docs/decisions.md` holds every decision made so far with its reason (2026-10-10 onward), and `docs/push-contract.md` and `docs/notifications-plan.md` hold the notification decisions. Search them when a past decision matters. The entries below summarize the ones that shape the whole project, so a fresh session can find them quickly. New decisions go here (and may also be added to `docs/decisions.md`).

### 2026-10-10, One combined app named Embidextrous
- **Context:** The owner had two apps: SmartLists (Kotlin/Compose) and Watching Eye (Java/XML).
- **Options considered:** Keep two apps; add a Home screen to Watching Eye; build one new app on the SmartLists code.
- **Decision:** One new app, package `com.feerlessleadr.embidextrous`, base = SmartLists v0.4.1 code, Watching Eye ported to Kotlin/Compose. New signing key. Old apps stay untouched until this one replaces them.
- **Rationale:** The SmartLists stack is newer and already hardened. A new package installs beside the old apps, so a leak of one key affects one app. "Emby" is a trademark, so the name does not start with it.
- **Impact:** `emby.smartlists.android` and `watching-eye-android-app` become superseded. Settings are re-entered once on the phone.

### 2026-10-10, No app lock, no FLAG_SECURE
- **Context:** The owner decided this independently for both old apps, then again here.
- **Options considered:** In-app PIN or biometric lock.
- **Decision:** No app lock and no FLAG_SECURE. Rely on the phone's own screen lock. Notification action buttons need an unlocked phone.
- **Rationale:** Owner's choice (an in-app lock was added and removed at their request).
- **Impact:** Do not add a lock again without new evidence.

### 2026-10-10, Security baseline
- **Context:** Carried over from the security reviews of both old apps.
- **Decision:** HTTPS only in release, system CAs, no redirects, token only in `X-Emby-Token` (Keystore AES-GCM), password never stored, server-supplied ids validated through `ApiClient.seg`, bounded inbound sizes, Gradle refuses debug-signed releases.
- **Rationale:** Losing a phone should not hand over the server.
- **Impact:** All API code in `data/`; see `CLAUDE.md` foundations.

### 2026-10-11, Per-phone profiles and one sign-in
- **Context:** The owner and their partner share one Emby account; the partner only wants Hall Monitor.
- **Options considered:** A separate parent app; a Home screen in the old app.
- **Decision:** One app. First launch asks Parent, Administrator or Custom, stored on the phone. The account role still gates what works (SmartLists needs an administrator).
- **Rationale:** Two apps would mean maintaining three. The account cannot tell the two people apart.
- **Impact:** Tabs and Home cards follow the profile.

### 2026-10-12, Nothing is called Watching Eye any more
- **Context:** The original plugin's author re-released it as a closed-source app.
- **Options considered:** Keep old names for compatibility; clean break.
- **Decision:** Clean break to Hall Monitor: `HallMonitor.dll`, `/emby/HallMonitor/...`, `X-HallMonitor-Api-Key`, `HallMonitorStatus` messages. Old names are not answered. App 0.5+ needs plugin 2.0+.
- **Rationale:** Avoid confusion with the original. The plugin keeps its GUID and migrates settings once.
- **Impact:** Old Watching Eye app v1.6 stops working with plugin 2.0+. Hall Monitor plugin repo is `feerlessleadr/hall-monitor-emby`.

### 2026-10-14, Plugin pushes use a subscription with the token in the message body
- **Context:** Emby's `SendMessageToAdminSessions` reaches only sockets that carry the token in the address, and the app keeps its token in a header.
- **Options considered:** Put the token in `?api_key=` (leaks into server logs); polling only; a per-plugin subscription.
- **Decision:** Each plugin offers `<Plugin>EventsStart` with `0,30000,<afterSeq or empty>,<token>`, answered by `<Plugin>Events`. REST catch-up `GET .../Events?After=`. The app owns the shared shape (`docs/push-contract.md`).
- **Rationale:** Keeps the token out of URLs and logs. The plugin validates the token itself.
- **Impact:** Every plugin with alerts (Hall Pass, SmartLists, Label Maker, GitHub plugin manager) implements this. Changing a message name or field needs its catalog, samples and docs changed together.

### 2026-10-12, Release rule
- **Context:** Releases are signed and public.
- **Decision:** Tag and release only when the owner says "publish it". Order: release plugins first when the app depends on them, notes in `docs/releases/vX.Y.Z.md` committed first, CI and both CodeQL jobs green on that exact commit, then tag.
- **Rationale:** Owner control over public artifacts.
- **Impact:** Do not tag or push tags otherwise. Ordinary commits may be pushed (standing permission).

### 2026-11-03, Time-change notifications come from the plugin's change list, not from the credit total
- **Context:** The engine used to compare `creditSecondsDaily` between statuses and announce a rise of 60 s or more. The credit alone cannot say why it moved, and it also falls on resets, so a drop cannot be told from a take-away.
- **Options considered:** Keep diffing the credit and guess the cause; add a reason field per user; read an explicit change list from the plugin.
- **Decision:** Read `recentTimeChanges` (plugin 2.5.0.0, ApiLevel 7). The engine remembers the newest change id per user and announces each newer change. Take-aways are announced only from the list. Against an older plugin (list absent) the old credit-diff path stays for added time, without a reason. The first status after a start only records the newest id, so nothing old is replayed.
- **Rationale:** The app is push-based (the plugin pushes full status on every change), so the reason arrives with the new time and no polling was added. The app never receives "what changed" events, only successive full statuses.
- **Impact:** Needs plugin 2.5.0.0 for reasons and take-away alerts. Wording is in `HallMonitorEngine.kt` (`timeChangeTitle`, `timeChangeText`, `timeChangeLine`). Contract in `docs/push-contract.md` and `docs/decisions.md`. Tests: `HallMonitorEngineTest`, `LiveMessagesTest`, resource `hall-monitor-2.5-real-push.json` (a real push captured from plugin 2.5.0.0).

### 2026-11-03, One alert rule for added and taken-away time, new wording
- **Context:** The owner wanted reductions notified too (the app's "-30 min", Undo, and Home Assistant's trade script) and wanted the reason in the text.
- **Options considered:** A second rule for reductions; widen the existing rule.
- **Decision:** Widen `HM_EXTRA_TIME` (id unchanged, title now "Time was added or taken away") so the owner's existing switch carries over. Text, as approved: "15 min added because the Feed Chloe chore was marked completed.", "30 min added manually by a parent.", "30 min taken away: Traded for play time.", "5 min taken away manually by a parent.", each followed by "<name> now has <time> left today." Titles: "was given more time", "had time taken away", "'s time changed". No parent name and no app-versus-plugin-page distinction in the text. The app's own +30, -30 and Undo send `Source: "app"`. The lock-screen version stays generic.
- **Rationale:** Owner's wording choices, 2026-11-03; no new switch to find.
- **Impact:** `NotifCatalog.kt`, `HallMonitorClient.kt` (`SOURCE_APP`). Chore label text comes from Home Assistant (see `C:\dev\ha\DECISIONS.md`).

### 2026-11-03, Released 0.11.0 after an emulator check
- **Context:** The reasons feature was only unit tested and checked against a captured real push. The owner asked for an emulator run before anything went out, then "publish everything".
- **Decision:** Ran the debug build on a private emulator against the test server with plugin 2.5.0.0, a throw-away admin and child, and the rule switched on. All four texts matched. Then tagged `v0.11.0` on 6a30de9 after `test` and both CodeQL jobs were green.
- **Impact:** `Embidextrous-0.11.0.apk`, 2,576,294 bytes, SHA-256 `20295b011e86d315f7e07f6b8b41b87449dc3c759d7d639aefe44678258a0b0e`. Row added to `docs/HANDOFF.md`. Still never run on a real phone.

### 2026-11-03, Label Maker tab in Library (version 1 scope)
- **Context:** The owner asked for the Label Maker tab. The plugin (0.1.11.0) already has the album and review routes, the alert channel and the status channel (`C:\dev\label-maker-emby\docs\API.md`, `NOTIFICATIONS.md` sections 12 and 13). Notifications already pointed at `library/labelmaker`.
- **Options considered:** (a) mirror the plugin page completely (lanes, thresholds, track mapping); (b) status, review and quick switches only, as the owner decided on 2026-10-13 ("settings stay on the plugin's Emby page").
- **Decision:** (b). Library > Label Maker has a status card (counts, dry run switch, Pause, Check inbox now), filter chips (Needs review first) and lane chips, an album list, and a bottom sheet per album: best match, editions found, search by hand, pasted MusicBrainz link, a preview of what filing would do, the duplicate choices (keep both, replace, file only the new files), Keep my tags, Skip, Check again, Discard and Restore, Undo, Split. Not built: manual track mapping (the plugin's `Mapping` field), lane editing, thresholds. Those stay on the plugin page.
- **Rationale:** Matches the owner's earlier decision and keeps a phone screen usable. Every destructive or irreversible choice (turn dry run off, keep my tags, discard, undo, split) asks first. Dry run is shown as a switch because the owner listed it as a quick switch; turning it off asks for confirmation, turning it on does not.
- **Live updates:** a new push topic `EmbyTopic.LabelMakerStatus` (start message `0,30000,<token>`, no event number, so it is not an alert subscription and `AlertService` does not hold it). The tab holds it only while it is on screen (`keepFresh`); a newer `Version` reloads the status, the list and the open album. A plugin without the `statuspush` feature (before 0.1.11.0) is asked every 20 seconds instead.
- **Gate:** plugin 0.1.8.0 or newer (the duplicate choices and the later-tracks fix are in 0.1.8.0), `ApiLevel` 1. Older versions get a plain "too old" card; a 404 gives "not installed".
- **Impact:** `data/LabelMaker.kt`, `ApiClient.lm*`, `push/PushProtocol.kt`, `labelmaker/`, `MainActivity.kt`, `LabelMakerTest.kt` (12 tests). WORKSPACE.md connection 7 updated. The plugin session's note "the Embidextrous session has not been told about section 13" is now out of date; the owner should tell that session.

### 2026-11-03, Released 0.12.0 with the Label Maker tab, merged straight to main
- **Context:** The owner asked to commit, open a pull request, merge, and publish. The GitHub CLI is not installed here, so a pull request could not be opened. CI runs only on pushes to `main` and on pull requests, not on a plain branch push.
- **Options considered:** Use the GitHub API with a stored token (rejected: no token is stored on purpose); open the pull request by hand in a browser; fast-forward `main` to the branch and let CI run on `main`.
- **Decision:** Pushed `feat/label-maker-tab`, fast-forwarded `main` to 16165e3 and pushed it. `test` and both CodeQL jobs passed on 16165e3, then tagged `v0.12.0` on that commit. The branch stays on origin and can be deleted.
- **Rationale:** `origin/main` had not moved, so the fast-forward is exactly what a merged pull request would have been. The rule "CI and CodeQL green on the exact commit before tagging" was kept. The release workflow does not require the tag to be on `main`, so the merge was a choice, not a technical need.
- **Impact:** `Embidextrous-0.12.0.apk`, 2,625,446 bytes, SHA-256 `a80e0f61b3b81ed322ed35456a6b4b1eafa9801cc8c26918bc460b29c398172c` (the digest GitHub recorded; the APK was not downloaded and re-hashed here). Row added to `docs/HANDOFF.md`. Never run on a real phone; the four UI fixes made after the emulator check were not re-checked on the emulator.

### 2026-12-17, Label Maker destination folders in the app (plugin 0.1.13.0)
- **Context:** Plugin 0.1.13.0 lets each album go to a chosen destination folder (access in Emby is per folder inside one Music library). The owner wants to change the output folder per album from the phone. Contract: the plugin's `docs/API.md` (Destinations) and `NOTIFICATIONS.md` section 6; additive, `ApiLevel` stays 1.
- **Options considered:** (a) pass the album's current `DestinationId` on every Preview/Apply; (b) pass it only when it differs from the lane default; (c) a separate screen for destinations.
- **Decision:** Everything is gated on `Info.Features` containing `"destinations"`, and the picker and per-album destination show only when more than one destination exists. The album sheet has a "Goes to" chip picker with the audience line (Can see / Cannot see; absent lists read "Could not read who can see this folder", never "nobody"); a choice posts `Albums/{Id}/Destination` at once (nothing moves) and drops any open preview. In the list, an album card shows "Goes to <name>"; long-press ticks albums and a bar offers "Send toâ€¦" (`Albums/Destination`, each folder listed with its audience line, plus "each lane's default"); refused albums are reported and stay ticked. Preview and Apply send `DestinationId` only when it is not the lane's default (option b). The two new review reasons keep the plugin's own sentence and get a short "what to do" line under it.
- **Rationale:** Option (a) would count the default as a choice and silently settle the "folder already exists in another destination" review, which must remain the owner's decision. Showing the audience before confirming is the purpose (kids must not see parents' music and the reverse). Older plugins never see the field or the picker, so existing behaviour is unchanged.
- **Impact:** `data/LabelMaker.kt` (`LmDestination`, `LmBulkResult`, parser), `ApiClient.lmSetDestination/lmSetDestinations` and `DestinationId` on `lmPreview/lmApply`, `labelmaker/` (picker, selection bar, send-to dialog), 5 new tests in `LabelMakerTest`. WORKSPACE.md connection 7 updated. Checked on an emulator against a contract-following mock (not the real plugin) on 2026-12-17; not verified on a phone or against the real plugin; the audience lines come from the plugin and were not checked against the owner's real folders.

### 2026-12-17, Redesign: theme follows the phone
- **Context:** Redesign mockups (`docs/redesign-proposal.md`) show dark and light. The owner was asked whether the theme should follow the phone.
- **Decision:** Yes, the default is the phone's light/dark setting (the existing `ThemeMode.System`), with the manual override kept. Fixed plugin colours, flyouts, search scope and tab count are still open (see `docs/redesign-build-plan.md`).
- **Impact:** None yet; planning only.

### 2026-12-17, Redesign: the owner's answers and the shell built (phases 0-2)
- **Context**: the four open questions in the redesign plan were answered, and phases 0 to 2 (tokens/theme, shell with flyouts, shared components) were built.
- **Options considered**: Material `ModalNavigationDrawer` for both sides (rejected: no clean right side, nesting problems); a custom offset drawer driven by one float.
- **Decision**: (1) each service has a default colour (Home sky, Watching amber, Hall Pass pink, Label Maker teal, Smart lists violet, Server blue) that can be changed per service in Settings; this replaces the global accent picker and "Match my wallpaper" in the UI. (2) Search is per section (the pill comes in a later phase). (3) Four bottom tabs (Home, Watching, Library, Server); Settings moved into the left flyout. (4) The theme follows the phone's light/dark setting. (5) Flyouts: left = navigation, right = live panel (Hall Monitor users with +15, Label Maker status with Check inbox/Pause). Both open by swipe and by the menu and bolt buttons, because the phone's back gesture owns the screen edges; swipes that a child already uses (tab pager, Hall Pass cards) win, only the leftover reaches the shell.
- **Rationale**: per-service colour keeps nzb360's recognisable look while staying owner-controlled; one float for both flyouts avoids two drawers fighting over the same drag.
- **Impact**: new `ui/AppShell.kt`, `ui/LivePanel.kt`, `ui/Components.kt`, `ui/Palette.kt`, `data/ServiceColors.kt`; `MainActivity` uses the shell; Settings has a colour row per service; widgets use the Watching colour. Old `accent`/`dynamicColor` settings are still stored but no longer shown. Supersedes the "still open" line in the entry "Redesign: theme follows the phone". Contrast of every hue in both themes is unit tested (`RedesignPaletteTest`).

### 2026-12-18, Hall Monitor: "limit off for the rest of the day" (plugin 2.6.0.0, ApiLevel 8)
- **Context**: the plugin gained `POST Public/SuspendLimits` and `ResumeLimits` and a status field `LimitsSuspendedUntil` (contract: `C:\dev\hall-monitor-emby\docs\suspend-limits.md`). While suspended the daily, weekly, monthly and yearly limits are not enforced; time windows and time-outs still are; the real usage numbers keep showing (so they can read over 100%); it ends at the user's next daily reset.
- **Options considered**: hiding the numbers while suspended (rejected by the owner: show both numbers and a chip); a separate toggle screen (rejected: it belongs in the existing card menu).
- **Decision**: (1) The Hall Monitor card shows the normal numbers plus a chip "Limit off until <time>" (phone time zone, weekday when not today), a neutral (not red) "Over the limit" when used up, and a menu item "Turn off limit for today..." / "Turn limit back on..." with a confirmation dialog (`SuspendText` holds the wording). (2) The same action is in the live panel (button "Limit off"/"Limit on") and, for a user at their limit, on the Home status card ("Limit off"). (3) Only shown when `ApiLevel >= 8` and the user's limit switch is on; a missing or zero-date `LimitsSuspendedUntil` means not suspended; the end time must be after now. (4) Percent alerts ("has used 90%", "used all") stay quiet while suspended (`percentUsed`/`periodPercents` return nothing); the block-based paths (Home attention, widgets, LimitAlerts) key off `BlockReason`, which the plugin does not set to `TimeLimitExceeded` while suspended, so they follow on their own. (5) The shared websocket status updates the chip on every phone; the app also refreshes right after the call. Home Assistant is not involved.
- **Rationale**: a parent usually wants one tap on the phone that is already in hand; the confirmation says exactly what is and is not lifted, and the turn-back-on text warns of an instant block.
- **Impact**: `HallMonitorModels.kt` (`limitsSuspendedUntil`, `supportsSuspend`, `suspendedUntil`, `parseUtc`, `SuspendText`), `HallMonitorClient.kt`, `HallMonitorViewModel.kt`, `HallMonitorScreen.kt`, `ui/LivePanel.kt`, `home/HomeCards.kt`, `home/HomeScreen.kt`, `notifications/NotifRules.kt`; tests in `SuspendLimitsTest`. WORKSPACE.md connection 1 already lists the routes; no other project changes.

### 2026-12-19, UX reorganisation: the owner's answers and phase 1
- **Context**: the owner found "Over the limit" wrong after turning a limit off, a red 0 on Home, mixed names (Watching vs Hall Monitor, Dashboard vs Home, two "Activity", three "Live"), a Label Maker "Not connected" that only meant "not loaded yet", and repeats across Home, flyouts and screens. The plan is `docs/ux-reorg-plan.md`.
- **Decision**: build in phases (limit state first). Answers: turning a limit off has no confirmation, only an Undo message (a dialog stays only for turning back on when the user is already over a limit); Hall Pass stays in the Library group; Tracearr stays in the Hall Monitor group; the right flyout is "Right now"; Bedtime lives inside Hall Monitor; a notification when a limit is turned off or on (later phase). Phase 1: one pure `LimitState` (`data/LimitState.kt`) drives the card, Home, panel and widget; while a limit is off they show an infinity sign, "No limit today" and "until tomorrow 3:00 AM" in place of the time left, never red.
- **Supersedes**: the confirmation dialog and "Over the limit" wording from "Hall Monitor: limit off for the rest of the day".
- **Impact**: `HallMonitorScreen.kt`, `HomeCards.kt`, `LivePanel.kt`, `WidgetText.kt`, `HallMonitorViewModel.kt`; tests `LimitStateTest`.

### 2026-12-20, UX reorganisation phase 4: Home consolidated, Bedtime moved
- **Context**: Home had three Hall Monitor cards (Watching now, Kids today, Bedtime) that repeated the Hall Monitor screen and the Right now panel.
- **Options considered**: keep three cards; one card; one card plus Bedtime as a Home button.
- **Decision**: one "Hall Monitor" Home card (per-user rows with playing line, +30 min, Stop). Bedtime and End all time-outs live on the Hall Monitor Users screen (owner's answer E). Label Maker gets a Home card only when it has something to say; the Plugins card only when something needs attention. The Home status-card "Limit off" has no confirmation (answer A). Saved layouts naming the old cards migrate to the merged one.
- **Rationale**: each fact lives in one place and Home shows only what needs a look.
- **Impact**: `data/HomeLayout.kt` (enum and decode), `home/HomeCards.kt`, `home/HomeScreen.kt`, `home/AdminCards.kt`, `data/ServerStatus.kt` (`PluginChecks.needsAttention`), `watching/HallMonitorScreen.kt`, `watching/BedtimeDialog.kt`; `AdminHomeTest` updated with migration tests.

### 2026-12-20, Limit on/off notification and Settings order
- **Context**: owner answer F (2026-12-19) asked for a notification when a limit is turned off or on; phase 5 of the UX plan regrouped Settings.
- **Decision**: new Hall Monitor alert `HallMonitor.LimitOffToday`, detected by comparing `LimitsSuspendedUntil` between looks (same pattern as time-outs), on by default, one toggle. Settings order: Account, Appearance, phone profile, Hall Monitor, Tracearr, Smart Lists, Notifications, About.
- **Rationale**: a second parent should hear that a limit was lifted; account and appearance are what people open Settings for.
- **Impact**: `notifications/NotifCatalog.kt`, `HallMonitorEngine.kt`, `ui/SettingsScreen.kt`, `ui/LivePanel.kt`.

### 2026-12-21, Start-from-scratch redesign: principles agreed (nothing built yet)
- **Context**: after 0.15.0 the owner found navigation confusing: the left menu grouped tools (Family, Library, Server) one way while screens grouped them another (Tracearr as a tab inside Hall Monitor, Hall Monitor as a tab inside Library). Menu position told you nothing about where a thing lived.
- **Options considered**: keep patching names and groups; redesign from a blank page with no inherited layout or rules.
- **Decision**: redesign from scratch. Rules: (1) one tool, one place; the left menu is a flat list of tools with no group headings; (2) tabs only split a tool's own screens, are swipeable, and never contain another menu item; (3) no bottom bar; navigation is the left swipe menu plus tab swipes; the right swipe panel is a read-only "Right now" view with a few quick buttons; (4) the app opens on Hall Monitor (the daily tool); no separate Home screen; (5) one accent colour, plain rows, no per-service colours; (6) Settings is one entry holding account, appearance, keys, notifications and backups. Tools: Hall Monitor, Tracearr, Smart Lists, Label Maker, Hall Pass (explicit-lyrics review, separate from Label Maker, which writes ID3 tags), and a Plugins tool (GitHub plugin manager). The Emby Server tool is dropped; Sessions, Tasks, Devices, Activity log and Libraries screens are to be removed unless the owner asks to keep one.
- **Rationale**: simplicity; the owner only uses the GitHub plugin manager from the old Server area. Supersedes the grouping and Home decisions in docs/ux-reorg-plan.md and the 2026-12-20 phase 4 entry.
- **Impact**: none yet. Next: mockups of Hall Monitor screens, then a short design doc, then a build plan. Release 0.15.0 stays as shipped until then.

### 2026-12-21, Redesign: Right now panel and Bedtime
- **Context**: continuing the from-scratch redesign (see the entry above).
- **Decision**: (1) Bedtime stays one-tap (pick users, 1 hour or until morning, Undo); no scheduling, no tab. On the single Hall Monitor Users screen it sits in an "Everyone" row with "End all time-outs". (2) The right "Right now" panel shows everyone playing (all Emby users, from Emby's own session list), read-only: user, title, device, paused or playing; plus a "Needs you" list (limited users out of time, Hall Pass tracks to review) that opens the right tool. It has no time buttons and no "limits off" section: Hall Monitor's screen owns +/- 30 min, time-out, limit off/on and Stop stream. Tapping a playing row opens that user in Hall Monitor.
- **Rationale**: the panel answers "who is watching" for everyone, and each action lives in one place.
- **Impact**: none yet (design only). The current panel (`ui/LivePanel.kt`, `data/RightNow.kt`) only uses Hall Monitor's limited users.

### 2026-12-21, Redesign: Right now panel uses Tracearr's rich stream cards
- **Context**: owner prefers Tracearr's Now cards (poster, title, user, device, Direct/Transcoding/Paused, progress) over a plain list in the right panel. Reverses the "plain read-only rows from Emby /Sessions" detail of the entry above.
- **Decision**: the panel's "Playing now" shows everyone's streams as Tracearr-style cards, from Tracearr when connected, falling back to Emby's session list (plainer) when Tracearr is not connected or not answering. Tapping a card opens that user in Hall Monitor. The Tracearr tool drops its Now tab (History, Violations, People remain), since the panel shows the same cards. "Needs you" stays in the panel.
- **Rationale**: richer information where the owner looks daily; no duplicate screen.
- **Impact**: none yet (design only). `watching/TracearrScreens.kt` `StreamCard`, `ui/LivePanel.kt`, `data/RightNow.kt` when built.

### 2026-12-21, Redesign: stream cards come from Emby, Hall Monitor keeps poster and Stop
- **Context**: owner asked why the panel's rich cards would depend on Tracearr; Hall Monitor already loads posters from Emby. Corrects the entry above.
- **Decision**: the right panel's "Playing now" always uses Emby's own session list (`/Sessions`: poster id, title, paused, position, length, device, PlayMethod Direct/Transcode) for everyone; no Tracearr dependency and no plainer fallback. Hall Monitor's user cards keep the poster, what is playing and a Stop stream button on the card (not only in the menu), plus -30/+30 min; the menu holds Time out and Turn off limit for today. Tracearr tool: History, Violations, People.
- **Rationale**: Emby already supplies everything shown; fewer moving parts.
- **Impact**: none yet (design only). Resolution is not confirmed to be in Emby's session data; drop it from the card if not.

### 2026-12-21, Redesign: Plugins tool details
- **Context**: Plugins becomes its own tool (replaces Emby Server). Owner asked for a check button and for Restart to appear only after updating everything.
- **Decision**: Plugins tool = tabs Plugins | History; list top has "Check for updates" and "Update N plugins" (only those with a newer version, GhRunMode.Available). "Update everything, even what is current" (GhRunMode.All) moves to the menu as "Reinstall all plugins". Restart banner shows only when a restart is pending and no updates remain; while updates remain a quiet line says to restart after updating the rest, with a "Restart anyway" link so a deliberately skipped plugin never blocks a restart. Add a plugin, one plugin's detail (notes, switches, previous versions, remove) and manager settings (token, registries, restart after install) as designed in the mockups.
- **Impact**: none yet (design only). `server/PluginManagerScreens.kt` when built.

### 2026-12-21, Redesign: Smart Lists editor shows every option on a new list
- **Context**: owner could not add images while creating a list ("Save the list first..."); the web form has no such limit. Cause: the plugin's image upload (`POST /{id}/images`) needs the list id, and `EditorScreen` hides the Images section when `draft.isNew`.
- **Decision**: the new editor shows every section for a new list. Images chosen before the first save are held on the phone and uploaded right after the create succeeds, in the same Save press; if an upload fails the list stays saved and the screen names the failed picture with a retry. Build step: check the editor against the plugin's web form for any other missing options. Smart Lists screens otherwise as in the mockup (filter chips, search, cards with menu, editor sections; "Import a shared list" in the top menu). Backups and overview density move to Settings (confirm how Backups reaches the lists when building).
- **Impact**: none yet (design only). `ui/editor/EditorScreen.kt`, `EditorViewModel.kt` (`uploadImage` returns early without a `listId`), `ImagesSection.kt`. Untested: whether the plugin accepts an upload immediately after creating the list.

### 2026-12-21, Redesign v2 step 1 (shell) built
- **Context**: first build step of docs/redesign-v2.md.
- **Decision**: kept the proven swipe mechanics of `ui/AppShell.kt` (two flyouts, nested-scroll hand-off) and changed everything else. Bottom bar removed. Left menu is a flat list (Hall Monitor, Tracearr, Smart Lists, Label Maker, Hall Pass, Plugins, then Settings and the user line), no headings, no coloured icon circles. One accent: `APP_HUE` (Violet, the Hall Monitor logo colour) in `ui/Palette.kt`; `serviceRoles` and `SectionTheme` ignore the service so the ~130 old per-service references collapse to one colour until they are removed in step 9. The per-service colour picker was removed from Settings. `MainActivity.kt` has seven flat routes and starts on Hall Monitor; `routeFor` maps the old (group, tab) links from the panel, notifications and widgets to them. Settings uses the shell's top bar.
- **Rationale**: lowest-risk way to get the new structure on screen without touching each screen yet.
- **Impact**: Home, Sessions, Tasks, Activity log, Devices and Libraries are no longer reachable (their code stays until step 9). Tracearr still has its Now tab and Smart Lists still its own top chrome until their steps.

### 2026-12-21, Redesign v2 steps 2 to 4 built (Hall Monitor card, Right now panel, Plugins)
- **Step 2, Hall Monitor**: the existing screen already matched the design (poster and what is playing on each user's card, Bedtime and End time-outs, +/- 30 min, limit-off states). Changed: "Stop stream" is now a button on the card when something is playing (removed from the card menu); the Bedtime row is labelled "Everyone". The menu keeps Time out, End time-out, Reset today's time (kept: it is a real action the owner did not ask to remove) and the limit on/off item.
- **Step 3, Right now panel** (`ui/LivePanel.kt`, new `ui/RightNowViewModel.kt`): "Needs you" (a limited user out of time, Label Maker and Hall Pass work waiting; each row opens its tool) and "Playing now": every session Emby reports as playing, as read-only cards (poster, title, user, device, Direct/Transcoding/Paused, progress), kept live by Emby's own Sessions push with a 5 second fallback. Removed from the panel: the +15 and Limit off buttons, "Limits off today", Label Maker controls. Tapping a card opens Hall Monitor. Checked on the emulator with a throwaway user who is not a Hall Monitor user: the card appeared live.
- **Step 4, Plugins** (`server/PluginManagerScreens.kt`): buttons now "Check for updates" and "Update N plugins"; "Update everything, even what is current" became "Reinstall all plugins" in a new three-dot menu that also holds History and Manager settings (so History and Settings are menu pages, not a tab row as the mockup showed: simpler, same reach). The "Restart Emby" card shows only when a restart is pending and nothing is left to update; while updates remain a quiet line says to restart after the rest, with "Restart anyway". Texts that said "Server tab" now say "Plugins screen".
- **Not checked**: the restart-banner logic on a real pending restart (needs a real update to install); Hall Monitor's card with the new Stop button (needs a configured Hall Monitor key and a limited user playing).

### 2026-12-21, Redesign v2 steps 5 to 9 built
- **Context**: remaining build steps of docs/redesign-v2.md, done in one overnight run (uncommitted).
- **Step 5, Tracearr**: tabs are now History, Violations, People in a swipeable pager (`GroupTabs`); the Now tab and its code (`NowSection`, `StreamCard`) are gone because "Playing now" is the right panel; the "Change connection" menu is gone because the connection is set in Settings. Not looked at on a device (no Tracearr server on the test setup).
- **Step 6, Smart Lists images on a new list**: the editor's Images section always shows. Pictures picked before the first save are held on the phone (`PendingImage`) and uploaded right after `create` returns the new id, in the same Save press. If an upload fails the list stays saved, the editor stays open, and the message says which pictures did not upload. Checked directly against the SmartLists plugin on the test server: an image upload right after creation is accepted (HTTP 200). The full create-with-a-picture flow was NOT run through the phone UI (it needs the system file picker).
- **Step 7, Label Maker and Hall Pass**: already separate tools with their own screens; routed as such in step 1, no further change. Their top card repeats the tool name under the shell's top bar (cosmetic, left as is).
- **Step 8, Settings**: already holds Account, Appearance, Tracearr connection, Smart Lists (overview density, Backups), Notifications and About. Profile wording changed from tabs/Home cards to tools ("Parent" shows Hall Monitor and Tracearr; "Administrator" shows every tool).
- **Step 9, old code deleted**: `home/HomeScreen`, `CustomiseHomeScreen`, `HomeCards`, `AdminCards`; `server/ServerScreens` (Live, Tasks, Activity log, Devices), `ServerHeaderAndLibraries`, `ServerToolsViewModel`. Pieces other screens still need were kept in small files: `home/Shared.kt` (`okColor`, `warnColor`, `HomeCardShape`, `Greeting`), `home/TimeRing.kt`, `home/PluginsCard.kt` (the Plugins card shown on the Plugins screen), `server/Common.kt` (`ago`, `EmptyNote`).
- **Impact**: build and unit tests pass. Leftovers for later: `AdminHomeViewModel` still carries server data the Plugins screen only partly uses; unused data-layer calls for sessions, tasks and devices may remain.

### 2026-12-22, Toasts replaced: feedback inside the card, and a see-through pill
- **Context**: after 0.16.0 the owner reported the bottom message (Material Snackbar) covering the +/- buttons. With three limited users the cards fill the screen, so any bar or strip at the bottom hides a button. A first fix (messages at the top) was rejected: the owner does not want toasts at the top. Mockups on a bar, a strip, a pill and in-card feedback were compared against real screenshots.
- **Decision**: (1) On Hall Monitor, what an action did is shown inside the card it was done on, in the place of the +/- buttons: a green "Added 30 min" and an Undo button for 6 s (3.5 s when there is nothing to undo). Bedtime and End all time-outs show theirs in the Everyone row. (2) Every other message in the app (errors, Plugins, Smart Lists, Label Maker, Hall Pass, Backups, the list editor) uses a small see-through pill above the gesture bar (`ui/Toast.kt`, `ToastHost`) that takes no touches, so a tap on a button under it goes to the button. It has no buttons, so it never carries an Undo.
- **Rationale**: nothing floats over a control; Undo stays where the action was.
- **Impact**: `WatchEvent` is now errors only; `HallMonitorViewModel` has `notes`, `undo(key)`, `CardNote`, `EVERYONE`. The Smart Lists "Deleted <list>" message still uses a Material snackbar because it needs an Undo button (now 4 s, and the New list button moves above it).
- **Also**: music and audio books show a square cover (Right now panel and Hall Monitor card) instead of the tall poster.

### 2026-12-22, Tracearr tab fixes: scrollable chips, Emby avatars, Emby first, server filter chips
- **Context**: Owner found that the History user chips could not be scrolled (a drag switched tabs), that People avatars were blank letters, that Jellyfin was listed before Emby, and asked whether the server badges filter.
- **Options considered**: Leave the badges as status only; make them filters.
- **Decision**: User chips scroll horizontally. Avatars come from Emby, matched to an Emby user by username. Emby sorts first. The server badges became filter chips (All, Emby, Jellyfin) when two or more server types exist; History, Violations and People filter by type.
- **Rationale**: The owner uses both server types and wants one tap to narrow the view. Emby has the profile pictures already.
- **Impact**: `watching/TracearrScreens.kt`, `TracearrViewModel.kt`. The filter only hides rows that are already loaded. Not checked on a device (no Tracearr server in the test setup). Released as 0.16.2.
