# Redesign build plan (draft, 2026-12-17)

Design: `docs/redesign-proposal.md` (direction, nzb360 notes, light and dark palettes). Owner decision 2026-12-17: the theme follows the phone's light/dark setting (existing `ThemeMode.System` stays the default, with the manual override).

Starting point (verified in code): one `Scaffold` + Material `NavigationBar` in `MainActivity.kt` with 5 routes (Home, Watching, Library, Server, Settings); `GroupTabs.kt` puts a tab row (HorizontalPager) inside each group; `ui/Theme.kt` has `colorSchemeFor(Swatch, dark)` with a user-picked accent and a purple "Hall Monitor" default; `watching/WatchingTheme.kt` gives Hall Monitor its own look.

## Phases (each ends with a build, unit tests, and an emulator check)
0. **Tokens and theme.** New `ui/Palette.kt`: base surfaces and hairlines for light and dark, one fixed accent per plugin (Watching amber, Label Maker teal, Hall Pass pink, Smart lists violet, Server blue, Home blue) with a container, a "text on tint" shade and an "on accent" colour each; `surfaceTint` transparent and every surface role set (standards section 1). Unit-test contrast (text 4.5, body 7 on surface, accent 3) over both modes. Decide what happens to the Swatch picker (proposal: remove in v1; plugin colours are fixed).
1. **Shell.** Replace the Scaffold/NavigationBar: top bar (menu, search pill, panel button), floating pill bar whose active pill takes the section colour, left flyout (navigation for all plugins, settings, server switcher), right flyout (live panel). Compose has `ModalNavigationDrawer` for the left; the right one is a second drawer with layout direction flipped or a custom anchored-draggable panel. Gesture rules: open from an edge swipe only, `systemGestureExclusion` on the edge strips, buttons always present, Hall Pass swipe review and Library tab pager keep their own horizontal gestures (the flyouts open there from the edge strip only). Keep the route names and `goToTab` links so notifications and widgets still open the right tab.
2. **Components.** `SourceCard` ("From X", big title, chevron, tinted), `StatTile`, `ScreenHeader` (tinted card with round icon), `Pill`, `ProgressRing`, `CoverArt` (Coil is not in the app yet: check what Hall Pass and Label Maker use for covers before adding anything).
3. **Home.** Rebuild `home/HomeScreen.kt` as source cards fed by the existing view models; keep Customise Home working (cards stay orderable).
4. **Right panel content.** A small interface each section provides (`LivePanel`): Watching = users with +15/+30 (reuse `HallMonitorViewModel` actions), Label Maker = status, Check inbox, Pause, dry run, Server = live sessions, plus a shared recent-alerts list.
5. **Screens, one per plugin, restyled to the new components:** Label Maker (`labelmaker/`), Watching (`watching/`), Hall Pass (`hallpass/`), Library/Smart lists (`ui/ListsScreen.kt`, editor), Server (`server/`), Settings and Notifications. These touch separate folders, so after phases 0 to 2 land they can be built in parallel sessions, one per folder.
6. **Search pill.** Open question: per-section search (simple, matches what exists) or one global search across lists, albums and users. Proposal: per-section in v1.
7. **Polish and verification.** Both themes on the emulator against a mock server, TalkBack labels, gesture checks on Android 13+ gesture navigation, widgets and notification colours, README screenshots, release notes. Suggested release: 0.13.0 (not 1.0 until it has been used on a real phone).

## Order and risks
- Phases 0 to 2 are sequential and touch shared files (`Theme.kt`, `MainActivity.kt`): one session. Phases 3 and 5 can then fan out.
- Biggest risk: the two flyouts against the system back gesture and the existing horizontal gestures. Prototype phase 1 on the emulator first and show the owner before restyling every screen.
- Second risk: the old accent picker and `WatchingTheme` fight the fixed plugin colours. Remove one of them deliberately, with a `DECISIONS.md` entry.
- Nothing here changes plugin contracts, so WORKSPACE.md connections do not change.
- Never verified on a real phone yet (true for the whole app), so every phase ends with an emulator check only.

## Owner decisions still needed
1. Fixed plugin colours (proposed) or user-chosen? 2. Remove the accent picker? 3. Search: per-section or global? 4. Keep 5 bottom tabs, or only Home, Watching, Library, Server with Settings in the left flyout (the mockups show 4)?

## Progress (2026-12-17)
Phases 0-2 are built and checked on an emulator (light and dark, both flyouts, floating bar, Settings colours). Not yet done: Home rebuild with source cards (phase 3), per-plugin screen restyles, per-section search, the sign-in and profile-choice screens (still the old look), and the right panel loading Label Maker status before that tab has been opened. Nothing is released.

### Phase 3 (2026-12-18)
Home restyled: its own title bar is gone (the shell's bar is the title; the subtitle and Customise button are the first row), cards are hairline 14dp cards, the status and Bedtime cards use the section's soft tint instead of the near-black hero, and each group of cards takes its service colour (Watching, Smart lists, Server). Hall Pass shares `HomeCardShape`, so its cards got the 14dp corners too. Checked on an emulator, light and dark, with a mock server (no Hall Monitor data, so the Kids/Watching-now cards were not seen).

### Library restyle (2026-12-18)
Smart lists cards, Hall Pass cards (summary, next step, track/album/artist rows, gate) and Label Maker cards (status, albums, candidates, preview, gate) now use `HairlineCard` (14dp, hairline border, `surfaceContainer`); a disabled list is dimmed instead of using a lighter tint; the Label Maker multi-select outline still shows. Each sub-tab already took its service colour from the shell. Checked on an emulator (light): Label Maker list and the Hall Pass "plugin missing" card. NOT seen: the Smart lists list (the mock has no SmartLists plugin), the Libraries tab, the Hall Pass swipe cards, the editor.

### Watching and Server restyle (2026-12-18)
Hall Monitor, Activity (Tracearr), the Server tabs (Live, Tasks, Activity, Devices, Plugins) and the plugin manager now use `HairlineCard` in place of the old 24dp Material cards. The inner tiles and rows keep their own rounded shapes. Checked on an emulator (dark) only as far as the mock allows: the Hall Monitor key prompt and the Server "could not load" state. NOT seen: real Hall Monitor user cards, the Activity cards, Tasks, Devices, Plugins lists.

### Sign-in and profile choice (2026-12-18)
Both first-run screens dropped the near-black gradient backdrop (`BrandBackdrop`) for the themed background (`PlainBackdrop`), so they follow the phone's light/dark setting like the rest of the app. The form and the three choice cards are hairline 14dp cards, fields have 12dp corners, and text and accents come from the theme (Home sky). Checked on an emulator, light and dark (sign-in) and dark (profile choice). `BrandBackdrop` is no longer used by any screen. Remaining: per-section search; Settings, Notifications, Backups and the editor still carry their old card shapes.
