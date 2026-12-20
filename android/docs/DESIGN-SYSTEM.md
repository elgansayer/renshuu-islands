# Design system

The tokens live in `app/src/main/java/com/elgansayer/shimasanpo/ui/theme/Theme.kt`. `ThemeContrastTest`
checks the floors below, so a token change that breaks one fails `make test`.

The app is built for learners with low vision: high contrast, large text, clear edges.

## Colour

Use `Ri.c.<token>`. Never write a colour literal in a screen.

| Token | Use |
|---|---|
| `bg` | Screen background |
| `surface1` | Cards, navigation bar |
| `surface2` | Inputs, selected options, areas nested in a card |
| `surface3` | Pressed states, segmented-control tracks |
| `borderSubtle` | Card edges and dividers. Decorative only |
| `borderStrong` | Edges of controls: inputs, secondary buttons, unselected options (3:1 or more) |
| `textPrimary`, `textSecondary` | The only two text colours, both 6:1 or more on every surface |
| `primary` / `onPrimary` | One filled button per area, selection, progress |
| `primaryContainer` / `onPrimaryContainer` | Tonal buttons and selected options |
| `info`, `warning`, `danger` / `onDanger` | Status only |

There is no fainter text colour; do not dim text with alpha, except for disabled controls.

## Type

Material slots, never `fontSize` literals. UI text is 13sp or more, and reading text 14sp or more.

| Slot | sp / line | Use |
|---|---|---|
| `headlineMedium` | 24 / 32 | One screen title |
| `headlineSmall` | 20 / 28 | Large section or hero titles |
| `titleLarge` | 18 / 26 | Card and section titles |
| `titleMedium`, `titleSmall` | 16 / 24 | List item titles, card labels |
| `bodyLarge` | 16 / 24 | Paragraphs |
| `bodyMedium`, `bodySmall` | 14 / 20 | Supporting text (`bodySmall` is secondary-coloured) |
| `labelLarge` | 16 / 22 | Buttons, tabs, segmented options |
| `labelMedium`, `labelSmall` | 13 / 18 | Tags, metadata, section overlines |

Japanese text uses `Ri.jp`: `hero` (the line being studied or played), `body` (lines in lists and
practice prompts), `inline` (readings), and `ruby(base)` for furigana (60% of the base, at least
12sp). These carry the ja-JP locale, so kanji get Japanese glyph forms, and they follow the
Japanese text size setting. Japanese outside `Ri.jp` must at least set `localeList = JA`.

## Spacing and shape

`Space`: 4, 8, 12, 16, 24, 32, 48 (`xs` to `xxxl`). Screens pad their edges with `Space.gutter`
(16dp) and cards their content with `Space.card` (16dp). Gaps: 8 inside a row, 12 between cards,
24 between sections.

`Radius`: `sm` 8 (tags, chips, segmented items), `md` 12 (buttons, inputs, option tiles,
segmented tracks), `lg` 16 (cards, sheets, dialogs), `CircleShape` for round buttons and progress
bars. A shape nested in another uses the outer radius minus the inset.

## Components

- One filled (`PrimaryButton`) action per area. Beyond three actions, move the rest into a menu.
  Buttons use 16dp sides (not Material's 24dp) so labels keep their room.
- Rows of two or three related buttons share the width equally and stack full-width above a font
  scale of 1.3 (`EqualButtons` in the lesson tabs). A row whose labels cannot fit side by side
  (Resume audio and Open island on the home card) is stacked at every size rather than wrapping a
  word mid-label. Where buttons keep their natural width, use `FlowRow` so they wrap whole.
- A list row keeps the actions the learner uses every time in view (a line's Japanese and English)
  and puts the rest in its own `OverflowMenu`, labelled with the row ("More for line 3").
- `Choices` shows two or three short options (12 characters or fewer) as equal-width segments. More
  options, longer labels or a font scale above 1.3 switch it to a sideways-scrolling `ChipRow`; the
  selected chip carries a tick and starts in view.
- Every screen has one `ScreenHeader`. Screens opened from another use `Page(title, onBack)` (or put
  `ScreenHeader(onBack = …)` above their own list) so the header stays put; a tab's first screen shows
  a large title that scrolls. The header title is the only title: no overline repeating it, no
  second headline. `context` is a short line of facts under the title.
- Secondary screen actions go in `OverflowMenu`; destructive ones are marked and confirmed with
  `ConfirmDialog`. Buttons: `PrimaryButton` (one per area), `TonalButton`, `SecondaryButton`,
  `QuietButton`, `DangerButton`.
- Empty lists use `EmptyState` (icon, title, one line, next step). Counts use `StatGrid`.
- Disabled controls drop their fill and strong edge so they never look available.
- Theme: System (default), Light or Dark, stored as the native `themeMode` preference. The system
  bar icons follow the app's theme.

## Navigation

- Tabs: Islands, Study, Review, Progress, Settings. Study gathers the learning tools in titled groups;
  Settings is a tab root. Screens opened from a tab keep that tab highlighted.
- The Player is not a tab. The mini player opens it as a pushed screen with Back, and the mini
  player shows only when something can be resumed.
- A tab's first screen uses `Page(title)` without `onBack`; everything opened from it uses
  `Page(title, onBack)` or a pinned `ScreenHeader(onBack = …)`.
- Link labels match the title of the screen they open (Study's "Kanji journey" opens "Kanji
  journey"), and a section heading never repeats a link label inside it.

## Checking a change

- Unit tests include `ThemeContrastTest` (contrast and type floors) and `ChoicesTest`.
- Instrumented tests reach tabs through `androidTest/.../Navigation.kt`, which matches the tab
  role because a screen title can share a tab's label.
- Lint's XML report puts `<issue` alone on its line: count issues with
  `rg -c '^\s*<issue$' app/build/reports/lint-results-debug.xml`.
- Look at every changed screen at font scale 1.0 and 1.5, in light and dark.
