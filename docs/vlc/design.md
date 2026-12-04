# Design Specification (design.md)

| | |
|---|---|
| **Product (working name)** | Aurora Player — placeholder codename (final name/logo must not be "VLC" or the VLC cone; see `prd.md` §12) |
| **Document version** | 0.1 — draft for design review |
| **Date** | 2026-11-13 |
| **Scope** | UX/UI: principles, identity direction, tokens, navigation, screens, components, interaction, accessibility, platform adaptation. System architecture is in `trd.md`; product requirements in `prd.md`. |
| **Traceability** | Requirement IDs (*FR-UX-02*, etc.) point to `prd.md` §7 |

> Wireframes are low-fidelity ASCII sketches that fix **structure, hierarchy and behavior**, not final visuals. Hex values are **starting tokens** to be verified with automated contrast checks.

---

## 1. Design principles

1. **Content first, chrome second.** Video is the hero; controls appear when needed and get out of the way.
2. **Instant.** Any action gives visible feedback in < 100 ms; the player never blocks on library scans, AI jobs or network.
3. **One soul, native skin.** Same information architecture, tokens, icons and motion everywhere; menus, dialogs, windowing and system integration follow each OS.
4. **Power without clutter.** Common things in one tap; advanced things one search away (command palette, searchable settings). VLC's depth is a strength — we keep it, but hide it behind progressive disclosure.
5. **Honest and private by default.** AI output is labeled, permissions are explained in plain language, nothing phones home before consent, no dark patterns.
6. **Accessible by construction.** Keyboard, screen reader, captions, reduced motion and large text are design inputs, not afterthoughts.

**Problems this design must fix (from research):** dated interface; no seek previews; no continue-watching; awkward full-screen controls; buried quick-skip options; no folder-aware library (see `prd.md` §3).

---

## 2. Identity direction (to be finalized by a designer)

- **Name/logo:** new mark, **no traffic cone, no orange cone silhouette**, nothing confusable with VideoLAN's trademarks. Concept direction: a soft *aurora arc* flowing into a *play triangle*.
- **Personality:** calm, precise, quietly smart. Dark-first because it is used in front of video.
- **Voice:** plain, friendly, short sentences (see §11).
- **App icons:** Windows 11 tile + unplated variants; macOS squircle with depth; Android adaptive + monochrome themed icon; Linux full-color SVG + symbolic icon; TV banner 16:9.

---

## 3. Design tokens

Tokens live in one source (`tokens.json`) and are compiled to QML, Kotlin, Swift and XAML/CSS-like outputs so every shell stays in sync.

### 3.1 Color (dark is default)

```yaml
dark:
  bg.canvas: "#0B0D12"
  bg.surface: "#12151C"
  bg.raised: "#1A1E27"
  bg.overlay: "rgba(12,14,20,0.82)"
  text.primary: "#F2F4F8"
  text.secondary: "#AAB2C0"
  text.disabled: "#6B7380"
  accent.primary: "#2EE6C5"   # aurora teal; on-accent text: "#06231D"
  accent.secondary: "#8B7CFF" # violet
  border.subtle: "rgba(255,255,255,0.10)"
  focus.ring: "#FFFFFF"       # + 2px inner dark gap for contrast on any background
  state.success: "#3DDC97"
  state.warning: "#FFB84D"
  state.error: "#FF6B6B"
  state.info: "#5CC8FF"
light:
  bg.canvas: "#F6F7FA"
  bg.surface: "#FFFFFF"
  bg.raised: "#FFFFFF"        # separated by elevation, not tint
  text.primary: "#12151C"
  text.secondary: "#4A5262"
  accent.primary: "#087A66"   # darker teal so text/fills meet contrast
  accent.secondary: "#5B4CE0"
amoled:
  bg.canvas: "#000000"
  bg.surface: "#07090D"
high_contrast:                # maps to OS forced-colors / high-contrast settings; no custom palette
video_overlay:
  scrim.top: "linear-gradient(rgba(0,0,0,0.65) → rgba(0,0,0,0))"
  scrim.bottom: "linear-gradient(rgba(0,0,0,0) → rgba(0,0,0,0.75))"
  text: "#FFFFFF"
```

**Rules:** body text ≥ 4.5:1, large text and UI components ≥ 3:1 (WCAG 2.2 AA); controls over video always sit on a scrim tested against pure-white frames; never use color alone to convey state (pair with icon/text).

### 3.2 Typography

| Platform | Primary font | Fallbacks |
|---|---|---|
| Windows | Segoe UI Variable | Inter, Noto Sans |
| macOS / iOS / tvOS | SF Pro | Inter |
| Android | Roboto / system | Noto Sans |
| Linux | System UI font (via portal) | Inter, Noto Sans |
| CJK / Arabic / Indic | Platform default + Noto families | — |

**Scale (desktop / mobile; line-height in px):** Display 32/40 · Title 24/32 · Subtitle 18/26 · Body 14/20 desktop, 16/24 mobile · Caption 12/16. **Timecodes use tabular numerals** (no jitter while counting). **TV (10-foot):** minimum body 28 px at 1080p.

### 3.3 Spacing, shape, elevation, motion

| Token group | Values |
|---|---|
| Spacing (4-pt grid) | 4, 8, 12, 16, 24, 32, 48, 64 |
| Radius | 4 (inputs), 8 (cards), 12 (sheets), 20 (large surfaces), 999 (pills) |
| Elevation | 0 flat · 1 card · 2 menu · 3 dialog · 4 floating player |
| Durations | 90 ms (micro) · 160 ms (controls) · 240 ms (page) · 360 ms (shared-element) |
| Easing | standard `cubic-bezier(0.2, 0, 0, 1)`; accelerate `(0.3, 0, 1, 1)`; decelerate `(0, 0, 0, 1)` |
| Touch/click targets | ≥ 48 dp Android · ≥ 44 pt Apple · ≥ 32 px desktop pointer (never below 24 px) |
| TV focus | 4 px ring + 2 px gap, scale 1.05, never clipped by container |
| Icons | 24 px grid, 1.75–2 px rounded stroke; choose a permissively licensed set (e.g., Lucide or Material Symbols) and confirm the license before adoption |

**Reduced motion:** replace slides/scales with ≤ 100 ms fades or none; stop shimmer loops.

---

## 4. Information architecture and navigation

```
Home ─ Continue Watching · New in library · Recently played · Playlists shortcuts
Library ─ Videos (Movies · Shows · Other) · Music (Artists · Albums · Tracks · Genres)
  └ Folders (real folder tree)  ← FR-LIB-01
Browse ─ This device · Network (SMB/NFS/UPnP/WebDAV) · Cloud · Discs · URLs & streams · IPTV
Queue & Playlists
Settings ─ Playback · Video & HDR · Audio · Subtitles & AI · Library · Network & Sync · Privacy · Appearance · Accessibility · Advanced
Global: Search (Ctrl/Cmd+F) · Command palette (Ctrl/Cmd+K) · Open file/URL (Ctrl/Cmd+O) · Now-playing mini bar
```

| Form factor | Primary navigation |
|---|---|
| Desktop ≥ 1200 px | Left sidebar (collapsible to icon rail) + top search |
| Tablet / small desktop | Icon rail |
| Phone (compact) | Bottom bar: Home · Library · Browse · Queue (+ Settings in profile menu) |
| TV | Left focus rail or top tabs, D-pad navigable |

---

## 5. Key screens (low-fidelity wireframes)

*(Note: spacing in these ASCII sketches was flattened when the document was exported, so box edges may not line up. The structure and labels are what matter.)*

### 5.1 Desktop — Home

```
┌──────┬───────────────────────────────────────────────────────────────────┐
│ ▶    │ 🔍 Search or type a command (Ctrl+K)              [Open ▾]   ⚙   │
│ Home │───────────────────────────────────────────────────────────────────│
│ Lib  │ Continue Watching                                                 │
│ Brws │ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐              │
│ Queue│ │ ▓▓▓░░░░  │ │ ▓▓▓▓▓░░  │ │ ▓░░░░░░  │ │ ▓▓▓▓▓▓░  │ ← progress   │
│      │ │ Title    │ │ S2·E04   │ │ Title    │ │ Title    │   bars       │
│      │ │ 4K HDR   │ │ AI subs  │ │ DV · Atmos│ │          │ ← badges     │
│ ⚙    │ └──────────┘ └──────────┘ └──────────┘ └──────────┘              │
│      │ New in your library    Recently played    Playlists               │
└──────┴───────────────────────────────────────────────────────────────────┘
```
Behavior: cards open playback at the saved position; long-press/right-click → menu (Play from start, Mark watched, Add to queue, Info, Remove from history).

### 5.2 Desktop — Player (windowed or full screen)

```
┌───────────────────────────────────────────────────────────────────────────┐
│ ‹ Back   Title · S2E04   ⓘ                                      ⛶   ✕    │ ← top bar (auto-hides)
│                                                                           │
│                               VIDEO                                       │
│                        ┌────────────┐                                     │
│                        │  [thumb]   │ ← seek preview                      │
│                        │  00:42:10  │   + chapter title                   │
│                        └────────────┘                                     │
│ ░░░▓▓▓▓▓▓▓▓▓▓▓▓●━━━━━━━━━|━━━━━━━━|━━━━━━━━━━━━━━━━━━━━  (full width)    │
│ ⏮ ⏯ ⏭ 🔊━━━ 00:42:10 / 01:31:00        CC 🎧 1.0× ✦AI 📡 ▭ ⛶ ⋯        │
└───────────────────────────────────────────────────────────────────────────┘
```
Seek bar legend: `░` buffered · `▓` played · `●` handle · `|` chapter tick · soft accent segments mark intro/credits ("Skip intro" pill appears at those ranges).
Control order (left→right): transport · volume · time | subtitles/captions · audio track · speed · **AI** · cast · PiP/mini · full screen · more.
Behavior: controls auto-hide after 3 s of pointer inactivity; never hide while hovering controls, with a menu open, when paused, or while a screen-reader is focused on them. **Full screen keeps the full-width seek bar and every common action** (FR-UX-03).

### 5.3 Quick controls sheet (one panel for everything common — FR-UX-09)

```
┌────────────────────────────────────────────────────────┐
│ Audio      English · 5.1 · Atmos ▾                     │
│ Subtitles  English (AI) · [Style] ▾                    │
│            + Add file…   + Generate with AI            │
│ Speed      0.5×  1×  1.25×  1.5×  2×  [custom]         │
│ Video      Aspect Auto ▾ · HDR→SDR: Auto ▾ · Upscale: Off ▾ │
│ Sync       Audio −/+ 0 ms · Subtitles −/+ 0 ms · [Auto-align] │
│ Sleep timer  Off ▾                                     │
└────────────────────────────────────────────────────────┘
```

### 5.4 Subtitles + AI panel

```
┌─ Subtitles ───────────────────────────────┐
│ ◉ English (embedded)                      │
│ ○ French (external .srt)                  │
│ ○ English — AI generated [AI] [Edit]      │
│ ○ Off                                     │
│───────────────────────────────────────────│
│ ✦ AI subtitles                            │
│ Language: Auto-detect ▾                   │
│ Mode: ◉ Prepare ahead  ○ Live             │
│ Translate to: Spanish ▾  ☑ Show both      │
│ Model: Balanced (460 MB) ▾  [Manage]      │
│ Runs on this device. No audio is sent     │
│ anywhere. May contain mistakes.           │
│ [ Generate ]                              │
└───────────────────────────────────────────┘
```
**AI chip states** (player control + library badge): *Off* → *Preparing 40% (≈ 3 min)* → *Live* → *Paused (battery saver)* → *Error (details)*. Each state has an icon, text and a screen-reader announcement.

### 5.5 Library — folder view (FR-LIB-01)

```
 Library › Videos › Folders › /Movies/Sci-Fi
 ┌──────────────────────────────────────────────────────────────┐
 │ 📁 Classics         12 items   ▓▓▓▓░ 4 watched                │
 │ 📁 2020s            31 items                                  │
 │ 🎞 Film A (2019)    2:04:11  4K HDR       ✓ watched           │
 │ 🎞 Film B (2021)    1:48:30  1080p · AI subs  ▓▓▓░░           │
 └──────────────────────────────────────────────────────────────┘
 View: Folders ▾ | Grid ▾   Sort: Name ▾   Filter: Unwatched · Favorites · HDR · …
```

### 5.6 Phone — player (landscape) and gestures

```
┌─────────────────────────────────────────────────────────────────────┐
│ ‹  Title                                              CC   ⋮        │
│                                                                     │
│          ◀◀10          ⏯          10▶▶                              │
│        (double-tap              (double-tap                         │
│         left edge)               right edge)                        │
│ ━━━━━━━━━●━━━━━━━━━━━━━━━━━━━━━  00:42 / 1:31   🔒  ⛶  ✦           │
└─────────────────────────────────────────────────────────────────────┘
Gestures: horizontal drag = scrub (with thumbnail) · vertical drag left = brightness ·
vertical drag right = volume · long-press = 2× while held · pinch = zoom/crop ·
double-tap edges = ±10 s (configurable) · lock icon disables all gestures
```
Phone portrait: video on top, scrollable "Up next / Info / AI subtitles" panel below; PiP on swipe-up/home.

### 5.7 TV (10-foot) — home and player

```
┌─────────────────────────────────────────────────────────────────────────┐
│  Home   Library   Browse   Settings                         ◉ Profile   │
│                                                                         │
│  Continue Watching                                                      │
│  ╔════════════╗  ┌────────────┐  ┌────────────┐  ┌────────────┐        │
│  ║ ▓▓▓░░░░    ║  │            │  │            │  │            │        │
│  ║ Title      ║  │            │  │            │  │            │        │
│  ╚════════════╝  └────────────┘  └────────────┘  └────────────┘        │
│   ← focused card is larger                                              │
└─────────────────────────────────────────────────────────────────────────┘
Player: D-pad ←/→ seek 10 s (hold = accelerate) · ↑ shows controls/tracks · ↓ opens info ·
OK = play/pause · long-OK = context menu · Back = hide controls, then exit
```
Large type (≥ 28 px), generous focus targets, thumbnails on seek, "Skip intro" focused by default when it appears.

### 5.8 Settings

- **Search at top**; sections as in §4. **Simple / Advanced toggle** (Advanced reveals expert VLC-style options).
- Each setting has a one-line plain description and a link "Why this matters" for complex ones (HDR, tone mapping, passthrough).
- Per-title and per-display overrides appear as "Customize for this video/display".

### 5.9 AI onboarding and model manager

```
┌─ Set up on-device AI ─────────────────────────────────┐
│ Generate and translate subtitles on this device.      │
│ Nothing is uploaded.                                  │
│                                                       │
│ Recommended for your device:  ● Balanced (460 MB)     │
│                               ○ Fast (150 MB)         │
│                               ○ Best (1.6 GB)         │
│ Storage used: 0 / 5 GB (change)                       │
│ [ Download over Wi-Fi only ☑ ] [ Not now ] [ Get ]    │
└───────────────────────────────────────────────────────┘
```
(Sizes are illustrative; real values come from the model manifest.)

### 5.10 Cast picker

```
┌─ Play on… ────────────────────────┐
│ ◉ This device                     │
│ ○ Living-room TV (Chromecast)     │
│ ○ Bedroom Apple TV (AirPlay)      │
│ ○ NAS renderer (DLNA)             │
│ Subtitles & audio track carry over│
└───────────────────────────────────┘
```

### 5.11 First run

1. Welcome (one screen, skippable) → 2. Add folders / import from VLC (checklist) → 3. Choose theme (follows system by default) → 4. Optional: AI subtitles, sync (both off by default) → 5. Privacy summary ("No tracking. Optional diagnostics are off.") → Done. No network calls happen before the user opts in.

---

## 6. Component specifications

### 6.1 Seek bar (FR-UX-02, FR-UX-10)
- **States:** rest 4 px tall · hover/drag 8 px · handle 16 px visible on hover/focus/drag.
- **Layers:** buffered, played, chapter ticks, intro/credits segments, optional audio waveform.
- **Preview bubble:** 160×90 desktop, 120×68 mobile; follows pointer **without easing**; shows timestamp + chapter title; falls back to timestamp only when no thumbnail exists yet (never a spinner).
- **Keyboard:** ←/→ = small step (default 5 s), Shift+←/→ = large step (default 30 s), Home/End; step sizes configurable.
- **Accessibility:** exposed as a slider with spoken value ("12 minutes 5 seconds of 1 hour 31 minutes"); chapters announced when crossed during keyboard seeking.

### 6.2 Control bar
- Auto-hide 3 s (desktop) / 4 s (touch); delay adjustable in accessibility settings; always visible when paused.
- Overflow (`⋯`) collapses secondary controls on narrow windows in a fixed priority order: speed → PiP → cast → AI → audio → subtitles (subtitles/AI never collapse first on TV).

### 6.3 Track picker
Two tabs (Audio, Subtitles) with language name, codec/channel badges (5.1, Atmos, DTS:X), "Default/Forced/SDH" tags, and quick actions: *Add file…*, *Search online* (opt-in), *Generate with AI*.

### 6.4 Cards and badges
- **Video card (16:9):** thumbnail, title, progress bar, watched check, badges: `4K` `HDR` `DV` `Atmos` `AI subs`. Max 3 badges visible; the rest in the info popover.
- **Poster card (2:3)** for movies/shows when metadata is enabled.
- **Placeholders:** deterministic gradient from the title's hash until thumbnails load.

### 6.5 Skip pill
"Skip intro" / "Skip credits" / "Next episode" appears bottom-right over the video for 8 s, keyboard focusable, announced to screen readers, and remembers per-show preference (auto-skip option).

### 6.6 Dialogs and consent
Plain-language titles, one primary action, one safe alternative, never pre-checked data-sharing boxes. **Extensions** show requested permissions as a list before install (e.g., "Network: example.com", "Read library titles"). **Sync** and **AI** consent screens state where data goes (or that it doesn't leave the device).

### 6.7 Toasts and progress
Non-blocking, bottom-center on desktop, above the control bar on mobile; support **Undo** where reversible; background tasks (library scan, thumbnails, AI jobs) share one **Activity** popover with pause/cancel.

### 6.8 Empty, loading and error states

| State | Pattern | Example copy |
|---|---|---|
| Empty library | Illustration + primary action | "No videos yet. Add a folder and we'll find them." |
| Loading | Skeleton cards; no full-screen spinners | — |
| Can't decode | Reason + one-tap alternatives | "This video uses a format your device can't decode in hardware. Try software decoding?" |
| Network lost | Inline banner; keep UI usable | "Connection lost. Playing from buffer…" |
| AI unavailable | Explain + alternative | "Live AI subtitles need a faster device. You can still prepare them ahead of time." |

### 6.9 Command palette (FR-UX-07)
Ctrl/Cmd+K opens a centered list: fuzzy search over commands, settings, library items and recent files; shows hotkeys next to commands; Enter runs, Esc closes; fully keyboard- and screen-reader operable.

---

## 7. Interaction and input

### 7.1 Default shortcuts (VLC-compatible where possible; import upstream keymaps)

| Action | Default |
|---|---|
| Play/pause | Space |
| Full screen | F (and Esc to exit) |
| Mute | M |
| Seek small / large | ← → / Shift+← → |
| Volume | ↑ ↓ (and mouse wheel) |
| Speed down / up / reset | [ / ] / Backspace |
| Frame step | . (forward), , (back) |
| Cycle subtitles / audio | V / A |
| Bookmark | B |
| Skip intro | S |
| Command palette | Ctrl/Cmd+K |
| Open file / URL | Ctrl/Cmd+O / Ctrl/Cmd+U |
| Mini-player / PiP | P |

All keys are rebindable with conflict detection.

### 7.2 Pointer behavior
Single click = play/pause (configurable); double-click = full screen **without a pause glitch** (delay-free toggle implemented by committing the pause only after the double-click interval, then reverting if a double-click occurs); wheel = volume; middle-click = mute (configurable); right-click = context menu; drag in windowed mode moves the window; drag-and-drop files/URLs/subtitles to open or attach.

### 7.3 Input modes
Mouse + keyboard · touch (gestures in §5.6) · TV remote D-pad · gamepad (D-pad = navigate, A = select, B = back, shoulders = seek, triggers = speed).

---

## 8. Responsive layout rules

| Class | Width | Layout |
|---|---|---|
| Compact | < 600 dp | Single column, bottom nav, sheets instead of side panels |
| Medium | 600–839 dp | Rail nav, 2-pane Library (list + detail) |
| Expanded | 840–1199 dp | Sidebar nav, side panels dock beside video |
| Large | ≥ 1200 dp | Sidebar + optional right "Info/AI/Queue" panel |
| TV | 1920×1080 @ 10 ft | Focus-first, ≥ 28 px type, overscan-safe margins (5%) |

Foldables: respect hinge/posture — player on one half, controls/queue on the other in tabletop posture.

---

## 9. Platform adaptation (native skin)

| Platform | Do |
|---|---|
| **Windows** | Fluent-style window with Mica/backdrop where supported, rounded corners, snap-layout friendliness, SMTC media overlay, taskbar thumbnail toolbar, HDR toggle awareness |
| **macOS** | Native menu bar (full command set), traffic-light window controls, native full-screen and PiP, trackpad gestures (pinch/swipe), Now Playing integration, Touch Bar where present |
| **Linux (GNOME/KDE)** | Follow system color scheme and accent via portals, correct fractional-scaling behavior, MPRIS, client- vs server-side decorations per desktop, Wayland-first |
| **Android** | Material 3 dynamic color option + themed icon, edge-to-edge, predictive back, PiP, foldable posture, TV leanback variant |
| **iOS/iPadOS/tvOS** | HIG patterns; adopt the platform's current visual style (the upstream iOS 4.0 beta already follows iOS 26's new design language [S4]); PiP, widgets, App Intents, sidebar on iPad |

**Shared across all:** tokens, icon set, information architecture, motion language, copy.

---

## 10. Accessibility specification (FR-A11Y-01..04)

- **Standard:** WCAG 2.2 AA for all UI; platform guidelines where stricter.
- **Screen readers:** every control has name, role, value and state; custom widgets (seek bar, track picker, command palette) implement the platform accessibility tree; **live regions** announce important changes ("Generating subtitles, 40 percent", "Skip intro available").
- **Keyboard:** full operation without a pointer; logical focus order; visible focus ring (≥ 3:1 contrast); no keyboard traps; Esc always closes the top-most layer.
- **Captions & subtitles:** size 50–300%, font family, color, edge style, background and window opacity, position; preview in settings; system caption settings are honored by default; audio-description tracks selectable.
- **Visual:** text scaling to 200% without loss; high-contrast mode maps to OS forced colors; color is never the only signal.
- **Motion & time:** respect "reduce motion"; control auto-hide delay adjustable or off; no content flashes more than 3 times per second.
- **Motor:** large targets, no precision-only gestures (every gesture has a button equivalent); switch-access compatible; hold-to-activate has a toggle alternative.
- **Cognitive:** consistent layout, plain language, undo for destructive actions, Kids mode with locked settings.
- **Testing:** per release — scripted screen-reader runs (NVDA/Narrator, VoiceOver, TalkBack, Orca), keyboard-only pass, contrast audit, 200% text pass, reduced-motion pass.

---

## 11. Content design, voice and localization

**Voice:** clear, calm, helpful; explain *what happened* and *what to do next*; no blame, no jargon unless the user is in Advanced.

| Situation | Preferred copy |
|---|---|
| AI disclaimer | "Subtitles are generated on your device and may contain mistakes." |
| Permission request | "Allow Aurora to read the folders you add so it can build your library." |
| Update available | "A new version is ready. Install now or later?" |
| Telemetry prompt | "Help fix crashes? You can preview exactly what would be sent. Off by default." |

**Localization:** no concatenated strings; ICU plural/gender rules; plan for 30–40% text expansion; locale-aware dates/numbers; pseudo-localization in CI. **RTL:** mirror navigation, back/forward chevrons and lists; **keep the seek bar and playback timeline left-to-right** (common media convention) while mirroring surrounding layout — confirm with RTL-language users in testing; do not mirror the play triangle.

---

## 12. Motion specification

| Interaction | Spec |
|---|---|
| Controls show/hide | 160 ms fade + 8 px slide, standard easing |
| Seek preview bubble | Tracks pointer 1:1, no easing; fade in 90 ms |
| Page/panel transitions | 240 ms |
| Library card → player | 360 ms shared-element expand (reduced-motion: cross-fade) |
| Skeleton shimmer | 1.2 s loop (disabled in reduced-motion) |
| AI progress ring | Determinate when ETA known; otherwise indeterminate with text |

---

## 13. Design operations and validation

**Tooling:** Figma library mirrors the token structure; tokens exported via a style-dictionary-style pipeline to QML, Kotlin, Swift and XAML/CSS outputs; components named identically across platforms.

**Process:** design critique weekly; accessibility review before engineering handoff; design QA checklist (spacing, tokens, states, focus order, themes, RTL, locale expansion) before each release.

**Core usability tasks (target ≥ 90% success — PRD §10):**
1. Open a local video and play it.
2. Resume a half-watched video.
3. Turn on subtitles and change their size.
4. Generate AI subtitles in the original language.
5. Translate subtitles into another language and show both.
6. Switch audio track (e.g., commentary).
7. Change playback speed and use frame-step.
8. Cast to a TV.
9. Find a movie inside a folder in the library.
10. Switch theme and enable high contrast.

**Method:** moderated sessions, 5 participants per persona per round (Pat, Dana, Sam, Kai, Maya from `prd.md` §5), including at least one screen-reader user and one keyboard-only user per round; track task success, time on task, errors, and satisfaction; iterate until targets are met before each phase gate.

---

## 14. Open design questions

1. Final name and visual identity (and domain) — pending legal review.
2. Native macOS UI vs QML-with-native-adapters — decide after the macOS spike (`trd.md` S7).
3. Default accent: aurora teal vs a more neutral system accent on Apple/Android — test with users.
4. How prominent should AI be in the control bar (always visible vs inside Quick controls) — A/B in beta.
5. Whether Kids mode is a profile or a separate simplified shell on TV.

---

## 15. Research references that informed this design

Seek-bar previews requested since 2007 and still sought (PRD R2) · full-screen controls and click-to-pause complaints (R4) · "continue watching" now appearing in upstream's 4.0 TV and iOS builds (R3) · kids mode and PIN in the iOS 4.0 beta (R14) · QML interface shared between desktop and TV in upstream's Vega OS port (design target for focus-driven navigation) · IINA's native-feeling gestures/PiP/dark mode as user-cited benchmarks (R1). Full sources are listed in `prd.md` §14.
