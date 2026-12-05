# SLICES — Aurora Player (Android)

One slice = one commit = one report. Numbering follows `docs/vlc/design-glass.md`
section 10, which inserts the Aurora Glass slices before the feature slices in
`features.md`. Tick a slice only when it is committed **and** its CI build is green.

## Foundation

| Slice | Name | Commit | Status | CI |
|---|---|---|---|---|
| 0 | Rebrand baseline: `applicationId`, product name, permissions | `ae095685` | done | n/a |
| 1 | Identity art pack (icons, logo, notification icons, TV banners) | `9c866444` | done | n/a |
| 2 | Asset hygiene + About-screen identity | `dab44c8d` | done | n/a |
| 3 | GitHub Actions CI build gate | `a215225c` | done | green |
| 3b | Get the CI build green (git identity for `compile.sh`) | `6df58f8` | done | green, run 47367632231 |

## Aurora Glass (design-glass.md 10)

| Slice | Name | Commit | Status | CI |
|---|---|---|---|---|
| 4 | Rebrand cleanup: no "VLC" in user-facing strings, no cone art, no update prompt | this commit | done | pending |
| 5 | Aurora theme + glass tokens (S and F tiers), `GlassPref`, resolver, Appearance setting | `HEAD` | done | pending |
| 6 | Floating glass nav + app bar + empty states + tab chips | — | not started | — |
| 7 | Onboarding redesign (aurora mesh, glass card) | — | not started | — |
| 8 | Dialogs, sheets and mini player in glass | — | not started | — |
| 9 | Now Playing blurred-artwork background (needs the BlurView decision) | — | not started | — |
| 10 | Video player controls (faux glass) + seek bar styling | — | not started | — |

## Feature slices (features.md)

| Slice | Name | FR IDs | Commit | Status |
|---|---|---|---|---|
| F5 | Seek-bar thumbnail previews | FR-UX-02 | `ef83e4e` | done, green |
| F4 | Resume + "Continue Watching" row, watched markers, progress | FR-CORE-03, FR-LIB-02 | — | not started |
| F6 | Folder-structure browsing as a first-class view | FR-LIB-01 | — | not started |
| F7 | Playback gestures + click/tap behaviour review | FR-UX-04 | — | not started |
| F8 | Quick Controls sheet | FR-UX-09 | — | not started |
| F9 | Themes: light / dark / AMOLED / high contrast + accent | FR-UX-05 | — | partially (tokens) |
| F10 | Subtitle rendering and style options | FR-SUB-01, FR-A11Y-02 | — | not started |
| F11 | HDR10/HLG output check + tone-mapping choice | FR-VID-01, FR-VID-03 | — | not started |
| F12 | Privacy/security baseline | FR-SEC-01, -06, -07 | — | not started |
| F13 | Accessibility pass | FR-A11Y-01, -02 | — | not started |

## Notes

- Slice 5 ships tokens, drawables, the tier resolver and the setting. Nothing
  visible changes yet except the seek preview bubble, which now uses thick
  glass. The visible restyle lands in slices 6–10.
- Tier B (real blur) resolves but draws the frosted panel: no blur library is
  added until the owner decides (design-glass.md 12, question 1).
- VLC orange is still present across upstream styles. Removing it is slice 4
  plus the per-screen work in 6–10; it is not done.
