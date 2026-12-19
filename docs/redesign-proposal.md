# Redesign proposal (draft, 2026-12-17, awaiting owner approval)

Inspiration reviewed: Sightline (`ui/Theme.kt`, `ui/Chrome.kt`), Downbeat (`ui/FloatingNavBar.kt`, `ui/Cards.kt`, `ui/AppTheme.kt`, `docs/design.md`), and the standards in `C:\dev\_docs\DESIGN-STANDARDS.md`. nzb360 could not be viewed from here (store and site blocked); its traits below are from memory and unconfirmed.

Direction: near-black base with hairline borders and 14 dp cards (Sightline), a rounded tinted header card with a round icon and a floating pill nav bar (Downbeat), and one accent colour per plugin on a dense dashboard of stat tiles, progress bars and rings (nzb360 style): Watching amber, Label Maker teal, Hall Pass pink, Smart lists violet, Server blue. Dark must pop like light (standards section 1): saturated mid-tone accents, faint surface tint, `surfaceTint` transparent.

Open questions: dark only or light too; keep the 5 tabs or fold Settings into a menu; per-plugin colours fixed or user-chosen.

## Update 2026-12-17: nzb360 screenshots seen (owner supplied)
What they show: a left flyout (logo, one row per service with its own colour icon, selected row tinted with a side bar, settings button and profile switcher at the bottom); a right flyout that is a live panel for the current section (nzb360: the downloads queue); a top bar with menu, search pill and one action icon; source cards ("From Radarr", "From Tracearr") tinted in each source's colour with a big title, chevron and poster row; a bottom bar whose active pill takes the section's colour.
Owner request: include both swipe flyouts. Plan: left flyout = navigation across all plugins plus server switcher; right flyout = live panel (Hall Monitor users with +15/+30, Label Maker status and Check inbox, recent alerts).
Gesture risks to settle before building: the Android back gesture uses both screen edges (use an edge-swipe zone with `systemGestureExclusion` and always keep the menu and panel buttons); horizontal swipes inside Library tab rows and the Hall Pass swipe review must win over the flyouts (open flyouts only from a swipe that starts at the edge, or on screens without their own horizontal gestures).

## Update 2026-12-17: light theme mockup
Owner asked for a light theme. Same layout as dark. Light recipe: page `#F4F6F8`, white cards with `#DDE3E9` hairlines, source cards in pale tints of each plugin colour with a deeper text shade of the plugin colour (amber `#8A5200`, teal `#0B6B5E`, pink `#A12858`) so text stays at 4.5:1 or better, solid mid-tone accents (amber `#E08A00`, teal `#0FA390`, pink `#D63C79`, blue `#1B84D8`) for fills and bars. Contrast numbers are not computed yet: unit-test them as DESIGN-STANDARDS section 1 requires before building. Still open: whether the theme follows the phone setting by default.
