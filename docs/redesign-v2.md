# Redesign v2: design document

Status: **agreed in conversation 2026-12-21, nothing built yet.** Release 0.15.0 stays as shipped until this is built.
This document replaces the layout rules in `docs/ux-reorg-plan.md` and the Home decisions of 2026-12-20. The reasons and the order the decisions were made in are in `DECISIONS.md` (entries dated 2026-12-21).

## Why start again

0.15.0 had two navigation systems that did not match. The left menu grouped tools (Family, Library, Server); the screens grouped them differently (Tracearr as a tab inside Hall Monitor, Hall Monitor as a tab inside Library). A tool's place in the menu told you nothing about where it lived. Renaming labels did not fix that. v2 starts from a blank page: no layout, colour or navigation rule from 0.15.0 is carried over unless it is listed here. The old code stays as a reference for behaviour (API calls, parsing, tests), not for structure or looks.

## Rules

1. **One tool, one place.** Every tool has exactly one entry in the menu.
2. **The menu is a flat list of tools.** No group headings, no folders.
3. **Tabs only split one tool's own screens.** They never hold another menu item. Tabs can be swiped between.
4. **No bottom bar.** Navigation is the left swipe menu plus tab swipes. The right swipe panel is read-only.
5. **The app opens on Hall Monitor.** There is no Home screen.
6. **Every action lives in one place.** The right panel shows; the tool screens act.
7. **One accent colour, plain rows.** No per-service colours, no cards inside cards. Light and dark follow the phone.
8. **Settings is one entry** holding everything that is about the app or the phone, not about a tool's work.
9. **A new item shows every option an existing one has.** Nothing is hidden until after the first save.

## Navigation

```
Hall Monitor      (opens here)
Tracearr
Smart Lists
Label Maker
Hall Pass
Plugins
-----
Settings
```

Swipe in from the left: this menu. Swipe in from the right: "Right now". A regular (non-administrator) account sees only Hall Monitor, as today.

## Right panel: "Right now"

Read-only. Two sections:

- **Needs you:** limited users who are out of time; Hall Pass tracks to review; Label Maker albums to review (only when something is waiting). Each row opens the right tool.
- **Playing now:** everyone playing, from Emby's own session list (`/Sessions`): poster (an episode shows its show's poster), title, user, device, Direct or Transcoding, paused, progress bar. No dependency on Hall Monitor or Tracearr. Tapping a card opens that user in Hall Monitor.

No time buttons, no "limits off" section, no Stop button: Hall Monitor owns those. Not yet confirmed: whether Emby's session data includes resolution (drop it from the card if not).

## Hall Monitor

One screen, no tabs.

- **Everyone row** at the top: **Bedtime** (one tap: pick users, 1 hour or until 6:00 AM, shows when it ends, one Undo) and **End all time-outs**. No scheduled bedtimes.
- **One card per user:** name, time bar and time left (or "No limit today" with the infinity sign and "Until 3:00 AM", or "Time-out until 8:40 PM, Blocked").
- **Now playing on the card** (kept from 0.15.0): poster, title, device, Direct or Transcoding, progress, and a **Stop stream** button.
- **Buttons on the card:** -30 min, +30 min; "Turn limit back on" when the limit is off; "End time-out" when timed out.
- **Card menu:** Time out, Turn off limit for today (no confirmation, Undo only; turning back on asks only when it would block someone at once).
- Shown wording follows `data/LimitState.kt`: never "Over the limit" for a limit that is off.

## Tracearr

Read-only window onto the Tracearr server. Tabs: **History** (filter by person, load more), **Violations** (rule, person, title, IP, severity, acknowledged or not; acted on in Tracearr), **People** (7 days, 30 days, all time, favourite genres). No Now tab: the right panel shows streams. Connection (address and key) is set in Settings.

## Smart Lists

- **List:** search, filter chips (All, Playlists, Collections, Disabled, Failed), one card per list (cover, name, one-line summary, "Last refresh failed"), "+ New list". Import a shared list in the top menu.
- **Card menu:** Refresh now, Edit, Duplicate, Disable, Share, Delete (asks first).
- **Editor:** name, Playlist or Collection, template to start from, users, rules, sort, schedules (refresh and show/hide), description, favourite, colour marker, images, "Preview what matches". Rule 9 applies: **Images work on a new list.** Pictures picked before the first save are held on the phone and uploaded right after the list is created, in the same Save press. If an upload fails the list stays saved and the failed picture is named, with a retry.
- Build step: compare the editor against the plugin's web form for any other missing option.

## Label Maker

Writes ID3 tags and files albums. A review queue: header with running state and "Check inbox now"; search; chips Needs review (with count), Ready, No match, Failed, Filed, All (plus Waiting, Already in library, Left alone if kept); lane chips when there is more than one lane. **Album screen:** best match with score, other matches, "Goes to" destination folder, **File this album**, Keep my tags, Skip for now, See what this would do (dry run), Search by hand. **Search by hand:** artist and album or a pasted MusicBrainz link; choosing moves nothing. The ⋮ menu holds Pause, Dry run, Undo, Restore from the trash. Plugin settings (lanes, thresholds) stay on the plugin's Emby page.

## Hall Pass

Finds tracks with explicit lyrics (separate from Label Maker). **List:** "N to review", Scan now, Tracks / Albums / Artists, chips Needs review, Explicit, Likely clean, Clean, All, order A to Z or Most played, Clean and Explicit buttons on each row. **Swipe review:** one at a time, right is clean, left is explicit, Skip as a button. **Track detail:** why the plugin was unsure (No evidence, Some sign, Sources disagree, Faint sign of clean), decide for the track, its album or its artist. ⋮ menu: Scan all again, Stop scan, All clean, All explicit. Open question: whether decisions save at once and tags are written by a separate Apply (the current code has an "Apply…" action and a dry-run note); keep today's behaviour.

## Plugins (replaces Emby Server)

The GitHub plugin manager only. Needs the "GitHub Repo Plugin Install" plugin on the Emby server; keep today's clear message when it is missing.

- **Tabs:** Plugins, History.
- **Top of the list:** **Check for updates**, then **Update N plugins** (only those with a newer version; `GhRunMode.Available`).
- **Restart:** the "Restart Emby" banner shows only when a restart is pending and no updates remain. While updates remain a quiet line says to restart after updating the rest, with a "Restart anyway" link so a plugin skipped on purpose never blocks a restart.
- **Menu:** Reinstall all plugins (`GhRunMode.All`, was "Update everything, even what is current"), manager settings (GitHub token, registries, restart after scheduled installs).
- **A plugin:** update, check again, release notes, switches (update automatically, allow pre-releases), previous versions with Put back, Remove (asks first).
- **+ Add a plugin:** from a GitHub address or search the registries, with the "only add plugins you trust" warning.

## Settings

Account (name, sign out); Appearance (light, dark or follow the phone); How this phone uses the app (which tools show); Hall Monitor key and widget; Tracearr connection (address and key); Notifications (one section per tool; includes "A limit was turned off or on"); Smart Lists (overview density) and Backups; About. All as the same plain rows.

## Removed

Home and its card layout; the bottom bar; per-service colours and the colour picker; the Emby Server tool (Sessions, Tasks, Devices, Activity log, Libraries screens), unless the owner asks to keep one; the Hall Monitor and Tracearr "Family" grouping; the Tracearr Now tab; the right panel's "Limits off today" and time buttons. Plugin update checks must keep working (they feed Plugins and its alert).

## What does not change

Foundations in `CLAUDE.md` (HTTPS only, token header only, validated ids, no app lock, no FLAG_SECURE), sign-in, the data layer (API clients, parsers, view models) and their unit tests, notifications and push contracts (`docs/notifications-plan.md`, `docs/push-contract.md`), signing and release routine.

## Build plan (proposed order; each step builds and passes tests)

1. **Shell:** new theme (one accent), left menu, right panel frame, tab pager with swipe, open on Hall Monitor. Old screens stay reachable until replaced.
2. **Hall Monitor** screen (cards, Everyone row, now playing, Stop).
3. **Right panel** (Needs you, Playing now from `/Sessions`).
4. **Plugins** tool (move and reshape the plugin manager).
5. **Tracearr** (History, Violations, People) and connection into Settings.
6. **Smart Lists** (list, menu, editor with images on a new list).
7. **Label Maker**, then **Hall Pass**.
8. **Settings** rebuilt; Notifications screen per tool.
9. **Delete** the old screens and unused code; update README, `docs/`, STATUS.

Test on the private emulator against the real plugins at each step, in light and dark. Release as 0.16.0 only when the owner says "publish it".

## Not verified yet (carry into the build)

- Whether the plugin accepts an image upload immediately after creating a list.
- Whether Emby's `/Sessions` includes the stream resolution.
- How Backups reaches the lists, before moving it to Settings.
- Label Maker and Hall Pass screens were drawn from the screen text and route list; neither plugin's current behaviour was run this session.
- How often the right panel's session list can refresh, and whether it can update live.
- Hall Pass: exact meaning of Apply versus saving a decision.
