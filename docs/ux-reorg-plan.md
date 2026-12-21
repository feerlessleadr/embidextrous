# UX reorganisation plan

Written 2026-12-19 after the owner's feedback on 0.14.0. Status: PLAN ONLY, nothing built. The owner reviews, answers the open questions at the bottom, then we build phase by phase.

## 1. What the owner found (the complaints, with the cause of each)

| # | What the owner saw | Cause in the code |
|---|---|---|
| 1 | After "Turn off limit for today..." the card says "Over the limit", which is wrong and unhelpful | The plugin keeps reporting the REAL numbers while a limit is off, so remaining is 0. My card only changed the wording ("No time left" to "Over the limit") and kept the 0. There is no "limit is off" state, only a chip bolted on. |
| 2 | Home still shows 0 left in red | The Home "Kids today" card (`HomeCards.kt` `KidsCard`), the live panel, the widget and the notification text each work out "time left" on their own from `remainingNow`. I only changed the Hall Monitor card. Five places, five rules. |
| 3 | Left menu mixes plugin names and made-up names ("Watching" instead of "Hall Monitor", "Dashboard" vs the "Home" tab) | Names were chosen screen by screen: tab "Watching", drawer "Watching", sub-tab "Hall Monitor", sub-tab "Activity" (Tracearr), plus Server > "Activity" (a different thing with the same name), and "Live" is used three times (Server > Live, the right flyout, the Hall Monitor connection dot). |
| 4 | Right flyout shows Label Maker as "Not connected" although Emby is connected | It is not a connection problem. The Label Maker state loads only when the Label Maker tab is opened (`LabelMakerViewModel.load()`); until then `status` is null and the panel prints "Not connected". It is really "not loaded yet". Hall Pass is missing from the panel altogether. |
| 5 | Disjointed flow, a lot of repetition between Home, the two flyouts and the service screens | Each surface was built to show "everything about X". Hall Monitor users appear in six places, plugins and server info in three, smart lists in three, with different wording and different buttons. |

## 2. Principles (the rules every screen must follow)

1. **One name per thing, and it is the product's own name.** Hall Monitor, Hall Pass, Label Maker, Smart Lists, Tracearr, Server, Plugins. No nicknames ("Watching", "Dashboard", "Library" as a grab bag).
2. **One home per thing.** Every feature has exactly one full screen. Other surfaces may show a short summary that opens that screen, or at most one urgent quick action. They never show a second copy of the full controls.
3. **Each surface has one job.**
   - Home = "is everything fine, and what needs me now". A glance, with at most one tap to act.
   - Bottom bar = the four main areas.
   - Left flyout = the complete map (every screen, plus settings and account). Navigation only.
   - Right flyout = "Right now": what is happening or needs a quick action. No navigation, no detail.
   - Service screen = full detail and every control.
4. **One state model, one wording, everywhere.** A user's limit state is worked out once (pure function, unit tested) and every surface (card, Home, panel, widget, notification) draws from it. This is what stops the 0-in-red bug coming back.
5. **Say what is true in plain words.** Never show a raw 0 or "Not connected" when the real situation is "limit is off" or "not loaded yet".
6. **Do not over-build.** No new tabs, no new settings screens unless a rule above forces it. Most of the work is renaming, deleting repeats and one shared state model.

## 3. The limit-off experience (fixes complaints 1 and 2)

### 3.1 One state model: `LimitState` (new, `data/LimitState.kt`, pure, tested)
Worked out from a `UserStatus` and "now". Exactly one of:

| State | When | Headline | Colour |
|---|---|---|---|
| NoLimit | no limit configured | "No limit" | neutral |
| Switched off | the user's limit switch is off in the plugin | "Limit is off in the plugin" | neutral |
| **LimitOff(until)** | `LimitsSuspendedUntil` is in the future | **infinity symbol** + "No limit today" | accent (not red, not warning) |
| TimedOut(until) | active time-out | "Timed out until 4:00 PM" | red |
| OutsideWindow | `BlockReason` OutsideTimeWindow | "Outside allowed hours" | amber |
| UsedUp | remaining is 0 and not suspended | "No time left" | red |
| Low | under 5 minutes | "4 min left" | amber |
| Ok | otherwise | "1 h 20 min left" | green/accent |

Priority: TimedOut and OutsideWindow win over LimitOff (they still apply while a limit is off, so the card must say so, as a chip next to the infinity: "No limit today · Outside allowed hours"). Then LimitOff, then UsedUp, Low, Ok.

### 3.2 What a user card shows while the limit is off
- Big text: **∞** and "No limit today" (instead of "0 min left").
- Second line (human date, local time): "Limit off until tomorrow 3:00 AM" (or "until today 11:00 PM", or "until Sat 3:00 AM" when more than a day away). Never a raw `12/19/26`.
- Third line: "Watched today 1 h 40 m" (muted). The progress bar is replaced by a full accent bar so nothing looks "over".
- Ring: full, accent colour. Never red.
- Main button: **Turn limit back on**. The +30 / -30 buttons stay.
- The word "Over the limit" is deleted.

### 3.3 The action, where the owner actually needs it
- When a user is **used up** the card shows two big buttons: `+30 min` and **`Limit off for today`**. This is the case the owner described (a child with no time left): the answer must be on the card, not behind the three dots.
- The three-dot menu keeps "Turn off limit for today" / "Turn limit back on" for the not-used-up case.
- Same two actions appear (as the one urgent action) in: the Home Hall Monitor card (see section 6) and the right flyout. No other place.
- **Feedback:** after turning off, a bottom message "suspendtest: limit off until tomorrow 3:00 AM" with **Undo** (which turns it back on). After turning on: "suspendtest: limit is back on" with Undo.
- **Confirmation dialog:** drop it for turning OFF (Undo covers a mis-tap and it is one fewer step). Keep it only for turning back ON when the user is already over a limit ("This blocks playback right away"). See open question A.

### 3.4 Everywhere else
- Home kids row, live panel, widget: show **∞** where they would show minutes.
- Notifications: percent and "used all" alerts already stay quiet; also add one gentle notification line option "Limit turned off for X" only if the owner wants it (open question F). Default: none.
- Widget text: "Alex ∞" instead of "Alex 0m".

Tests: `LimitStateTest` (every row and priority above, the expiry boundary, old plugin), plus text tests for the date wording (today / tomorrow / weekday).

## 4. Names (fixes complaint 3)

### 4.1 The structure
Bottom bar (4), left flyout (the full map, grouped with small headings), same names in both:

| Bottom tab | Contains (second-level tabs) | Left flyout entries |
|---|---|---|
| **Home** | (one screen) | Home |
| **Hall Monitor** (was "Watching") | **Users** (the limits, was "Hall Monitor"), **Tracearr** (was "Activity") | Hall Monitor, Tracearr |
| **Library** | **Smart Lists**, **Libraries**, **Hall Pass**, **Label Maker** | Smart Lists, Hall Pass, Label Maker, Libraries |
| **Server** | **Sessions** (was "Live"), **Tasks**, **Activity log** (was "Activity"), **Devices**, **Plugins** | Server, Plugins |

Left flyout headings: *Family* (Hall Monitor, Tracearr, Hall Pass), *Library* (Smart Lists, Label Maker, Libraries), *Server* (Sessions, Tasks, Activity log, Devices, Plugins), then a divider and *Settings*, *Notifications*, *Backups*, account line with the profile and Sign out. Because the flyout is the complete map, every second-level screen can be reached in one tap from it, which the bottom bar alone cannot do.

Hall Pass is moved under Family in the flyout (it is a kids' feature) but stays inside the Library tab in the bottom bar group unless the owner prefers otherwise (open question B).

### 4.2 Rename list (all strings, one pass)
- Tab and title "Watching" -> "Hall Monitor". Sub-tab "Hall Monitor" -> "Users".
- Flyout "Dashboard" -> "Home". Flyout "Watching" -> "Hall Monitor".
- Sub-tab "Activity" in the first group (Tracearr) -> "Tracearr". Server "Activity" -> "Activity log".
- Server "Live" -> "Sessions".
- Right flyout title "Live" -> **"Right now"**. Hall Monitor connection dot "Live" -> "Updating live" / "Offline, retrying".
- Settings: colour row "Watching" -> "Hall Monitor".
- The `Service.Watching` enum label becomes "Hall Monitor" (the key stays `watching` so saved colours keep working).
- Notification settings headings use the same names.
- Widget title and the app's about text follow the same names.
Nothing is stored under the old names except the colour key and the open-request strings (`watching/hall`), which stay as internal keys.

## 5. The right flyout, "Right now" (fixes complaint 4)

Purpose: what is happening right now plus a quick action. Contents, each section hidden when it has nothing to say:
1. **Playing now**: anyone watching (limited or not), what, for how long, with the Stop stream button for a limited user.
2. **Needs you**: users who are used up (buttons: +15 and Limit off for today), time-outs running, Label Maker items to review (count, opens the Label Maker).
3. **Limits off today**: users whose limit is off (chip with the time, button Turn back on).
4. Empty state: "Nothing needs you." (one friendly line, not a list of services).

Fixes in the same change:
- **Load shared state at sign-in, not when a tab opens.** Move Label Maker (and Hall Pass) status into an app-level repository like Hall Monitor already has (`HallMonitorRepository`), loaded when the app is signed in and kept fresh by the existing push channel. The panel then never says "not loaded".
- Honest states for a service: *loading* (skeleton), *not installed on this server* (the section is simply not shown), *can't reach it* ("Label Maker is not answering. Try again", with a Retry button), *ready*. The words "Not connected" are removed from the app.
- The panel stops listing services as a fixed set of boxes. It lists situations (above). So it stops duplicating Home.

## 6. Home (fixes the repetition)

Home keeps its customise screen but the cards change from "one card per data type" to "one card per service, named like the service, tap opens it":

1. **Status card** (top): "All good" or the things needing attention. Each attention row has at most one button. Used-up user: `+15` or `Limit off`. This is the only place Home shows controls apart from Hall Monitor.
2. **Hall Monitor** (merges today's "Watching now", "Kids today" and "Bedtime"): one row per user: avatar, name, state from `LimitState` (time left, or **∞**, or time-out), what they are playing (if any), one `+15` button. Tap a row opens the full card on the Hall Monitor screen. Bedtime stays as one button at the bottom of this card.
3. **Smart Lists**: lists count, any failures, Refresh all.
4. **Label Maker** (new, small): "3 to review" with Open, hidden when none or not installed.
5. **Server**: Emby version and who is connected, failed tasks.
6. **Plugins**: updates available only (hidden when everything is current).
Home customise keeps working (the card list updates; saved layouts migrate: Kids, WatchingNow and Bedtime collapse into one `HallMonitor` entry; hidden state is kept if the owner had hidden all three).

## 7. Everything else, top to bottom

- **Sign-in and first-run profile**: wording only (use the names above; profile cards list tabs by the new names).
- **Settings** (one screen, grouped by service, same order as the flyout): *Account* (server, user, profile, sign out), *Appearance* (theme and one colour row per service), *Hall Monitor* (key, hide names on widget), *Tracearr* (address and key), *Notifications* (opens per-service pages), *Backups*. No new settings.
- **Notifications screen**: headings use the new names; the Home Assistant mention stays on Hall Monitor.
- **Hall Monitor Users screen**: the connection chip renamed (section 4.2); the empty state ("No limited users yet") gets a one-line "add users on the plugin page"; the key prompt keeps its wording.
- **Hall Pass and Label Maker tabs**: no layout change in this plan, only names and the shared status loading. (Audited at design level only, see the Phase 0 note.)
- **Editor and Backups screens**: old card shapes; restyle is a later nice-to-have, not in this plan.
- **Per-section search pill**: still not built; stays on the backlog until this lands.

## 8. Build phases (each ends with a unit test run, an emulator check against the real plugin where one exists, and its own small release)

| Phase | What | Files (main ones) | Release |
|---|---|---|---|
| **0. Inventory** | Screenshot every screen on the emulator and list any other wording or repeat not covered here (Hall Pass, Label Maker, Server tabs, Settings, notifications, widget). The plan above is based on reading the navigation, Home, flyout and Hall Monitor code, not on seeing every screen. | docs only | none |
| **1. Limit state and the infinity fix** (most urgent, fixes complaints 1 and 2) | `LimitState`, card redesign (3.2), buttons on a used-up card (3.3), Undo message, ∞ on Home kids row, panel and widget, date wording | `data/LimitState.kt`, `HallMonitorScreen.kt`, `HomeCards.kt`, `LivePanel.kt`, `WatchingWidget.kt`, `WidgetText.kt`, tests | **0.14.1** |
| **2. Names** (complaint 3) | The rename list in 4.2, plus flyout headings | `MainActivity.kt`, `AppShell.kt`, `ServiceColors.kt`, `GroupTabs`, Hall Monitor and Server screens, strings in settings and notifications | 0.15.0 (with 3) |
| **3. Right flyout "Right now" and shared status** (complaint 4) | App-level Label Maker and Hall Pass status, situations instead of boxes, honest states, "Not connected" removed | `ui/LivePanel.kt`, new repositories, `LabelMakerViewModel`, `HallPassViewModel` | 0.15.0 |
| **4. Home consolidation** | Merge cards per section 6, layout migration, Label Maker card | `home/*`, `data/HomeLayout.kt`, `CustomiseHomeScreen.kt`, tests | 0.16.0 |
| **5. Settings and flow sweep** | Settings grouped by service, wording sweep, empty states, final emulator walk-through of every screen in light and dark, then fix leftovers | `ui/SettingsScreen.kt`, `NotificationsScreen.kt`, misc | 0.16.0 or 0.17.0 |

Order reasoning: phase 1 first because it is a visible bug on the owner's phone with a clear fix and no dependency; names before the panel and Home so the new screens are written with the final names once.

## 9. How each phase is checked
- Unit tests for every pure rule (`LimitState`, date wording, layout migration, rename of saved keys).
- Emulator against the real Hall Monitor 2.6.0.0 on the test server (limit used up, then off, then back on; a time-out while off; a window while off), light and dark. Label Maker against the real 0.1.13.0 plugin if available, otherwise the mock (and say so).
- Not covered, to be said at every release: a real phone, a second phone updating over the push channel, widgets on a real home screen.

## 10. Open questions for the owner (each has a recommended default)
- **A. Confirmation for turning a limit off:** recommended = no dialog, an Undo message instead; keep a dialog only when turning back ON would block someone at once. Alternative: keep the dialog both ways.
- **B. Hall Pass location:** recommended = in the Library tab group (as now) but listed under "Family" in the left flyout. Alternative: move it into the Hall Monitor tab group as a third tab.
- **C. Tracearr name:** recommended = tab "Tracearr" inside the Hall Monitor group. Alternative: move it to the Server group (it is a server-wide viewer, not a kids' feature).
- **D. Right flyout name:** recommended = "Right now". Alternatives: "Live", "Now".
- **E. Bedtime** (time everyone out for an hour or until morning): recommended = a button at the bottom of the Home Hall Monitor card and a menu item on the Hall Monitor Users screen. Is that where you expect it?
- **F. A notification when someone turns a limit off** (so a second parent knows): recommended = off by default, one toggle under Notifications > Hall Monitor.

## 11. Explicitly not doing
No new tabs, no global search, no new theme work, no changes to the plugins (all of this is app-side), nothing for Home Assistant, no change to how the plugin counts time (the card tells the truth about what the plugin reports; it just stops treating "0 left" as the headline when the limit is off).

## 12. Owner's answers (2026-12-19)
A: no confirmation dialog for turning a limit off, just Undo (a dialog remains only when turning back on would block someone at once). B: default (Hall Pass stays in the Library group, listed under Family in the left flyout). C: default (Tracearr inside the Hall Monitor group). D: default ("Right now"). E: Bedtime lives inside Hall Monitor (its screen), not as its own Home card or button. F: yes, a notification when someone turns a limit off or back on (build with the Notifications work in phase 2/3; one toggle under Notifications > Hall Monitor).
Phase 1 (limit state, infinity, buttons, Undo) is being built first.

## 13. Progress
- Phase 1 (limit state, infinity, buttons, Undo): built 2026-12-19, uncommitted.
- Phase 2 (names): built 2026-12-19, uncommitted. Bottom tab and title "Hall Monitor" (sub-tabs Users, Tracearr); Server sub-tabs Sessions, Tasks, Activity log, Devices, Plugins; left flyout "Home" with headings Family, Library, Server, App (adds Libraries, Tracearr, every Server tab, Notifications, Backups); right flyout "Right now"; connection dot "Updating live"; "Smart Lists" capitalised everywhere; the colour row for Watching now reads "Hall Monitor". Checked on the emulator (flyout, Server tabs, Right now). Not yet: the notification when a limit is turned off or on (F), the "Not connected" fix (phase 3).
- Phase 3 (right panel "Right now"): built 2026-12-19, uncommitted. Sections "Needs you" (used-up users with +15 and Limit off, time-outs with End, Label Maker albums to review or failed or MusicBrainz trouble, Hall Pass tracks to review, each with Open), "Playing now", "Limits off today" (Turn on), and Label Maker's Check inbox/Pause only when the plugin answered; "Nothing needs you." when empty. Label Maker and Hall Pass are read at sign-in and Label Maker's live status runs app-wide (the tab no longer starts its own). "Not connected" is gone: a missing plugin is hidden, an unanswering one shows Retry. Checked on the emulator against the real Hall Monitor and Hall Pass (Label Maker is not installed on the test server, so its rows are covered by code reading only).
- Phase 4 (Home): built 2026-12-20, uncommitted. Home cards are now Hall Monitor (one card: each limited user with time left or the infinity sign, the playing title, +30 min and Stop), Smart Lists, Label Maker (admin; shows only with albums to review, failed albums, MusicBrainz trouble or paused), Server, and Plugins (admin; shows only when a plugin is missing, old, has an update, or the GitHub updater reports updates or failures). Bedtime and End all time-outs moved to the top of the Hall Monitor Users screen. The Home status card's "Limit off" now acts at once with Undo (no dialog, per answer A). A saved layout that names the old WatchingNow, Kids or Bedtime cards becomes the one Hall Monitor card (hidden only if Kids was hidden). Checked on the emulator against the real Hall Monitor 2.6.0.0: merged card, Bedtime button and dialog, Limit off with Undo, then the infinity on Home. Not checked on screen: the Label Maker card (plugin not on the test server), the Plugins card showing when something is wrong, a migrated old layout (unit-tested only), light theme.
- Notification for limits (answer F): built 2026-12-20. New Hall Monitor alert "A limit was turned off or on" (`HallMonitorEngine`, id `HallMonitor.LimitOffToday`, per user, on by default), one toggle under Notifications > Hall Monitor. Announced after the first look only; unit-tested (`HallMonitorEngineTest`). Not seen on a device.
- Phase 5 (Settings, wording, empty states): built 2026-12-20. Settings order is now Account, Appearance, How this phone uses the app, Hall Monitor, Tracearr, Smart Lists (with backups), Notifications, About. Plugins card names the plugins ("Smart Lists plugin", "Hall Monitor plugin"). The Right now panel says "Needs the Hall Monitor key. Add it in Settings." (or "Can't reach", "refused the key") instead of "Looking..." forever. Walked on the emulator in dark and light: Settings, left flyout, right panel, Home. Not walked: every Library and Server screen in both themes, Settings Notifications screen, Tracearr card styling (it still uses the older outlined card, unlike the other Settings cards).
