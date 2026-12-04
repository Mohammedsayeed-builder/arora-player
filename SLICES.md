# SLICES — Aurora Player (Android)

One slice = one commit = one report. Numbering follows `docs/vlc/features.md` §1.
Tick a slice only when it is committed **and** its CI build is green.

| Slice | Name | FR IDs | Commit | Status | CI |
|---|---|---|---|---|---|
| 0 | Rebrand baseline: `applicationId`, product name, permissions | FR-DIST-05 | `ae095685` | done | n/a |
| 1 | Identity art pack (icons, logo, notification icons, TV banners) | design.md §2 | `9c866444` | done | n/a |
| 2 | Asset hygiene + About-screen identity | design.md §2 | `dab44c8d` | done | n/a |
| 3 | GitHub Actions CI build gate | — | `a215225c` | done | green |
| 3b | Get the CI build green | — | `6df58f8` | done | green (run 47367632231) |
| 5 | Seek-bar thumbnail previews (with graceful fallback) | FR-UX-02 | `ef83e4e` | done, PR #1 | green |
| 4 | Resume + "Continue Watching" row, watched markers, progress | FR-CORE-03, FR-LIB-02 | — | not started | — |
| 6 | Folder-structure browsing as a first-class view | FR-LIB-01 | — | not started | — |
| 7 | Playback gestures + click/tap behaviour review | FR-UX-04 | — | not started | — |
| 8 | Quick Controls sheet | FR-UX-09 | — | not started | — |
| 9 | Themes: light / dark / AMOLED / high contrast + accent | FR-UX-05 | — | not started | — |
| 10 | Subtitle rendering and style options | FR-SUB-01, FR-A11Y-02 | — | not started | — |
| 11 | HDR10/HLG output check + tone-mapping choice | FR-VID-01, FR-VID-03 | — | not started | — |
| 12 | Privacy/security baseline | FR-SEC-01, -06, -07 | — | not started | — |
| 13 | Accessibility pass | FR-A11Y-01, -02 | — | not started | — |

## Why slice 5 was built before slice 4

`features.md` lists slice 4 (resume + Continue Watching) first. Slice 5 was built
first because it is self-contained in the player HUD, while slice 4 needs the
library browser rework that is better done on top of a green build. Recorded in
`REVIEW_NOTES.md`.

## CI status detail

Green since run 47367632231 (2026-12-04, commit `39979d3d`). The earlier
failures were all `Bootstrap (compile.sh --init)`: the runner had no git
identity, so `compile.sh` could not apply its custom VLC patches. Fixed by
setting a repo-local identity inside that step.

Verified against the produced artifact: package `com.auroraplayer.app`,
label "Aurora Player", four ABIs, `libvlc.so` present, and the slice-5
classes (`SeekBarPreviewProvider`, `SeekPreviewTimeline`) inside the dex.

Still open: the build is **debug-signed**. A release build needs a keystore in
repository secrets, which is the owner's decision (`REVIEW_NOTES.md`).

## What is not verified anywhere

No build, lint or unit test has ever completed on this repo. Every "static"
claim in a slice report means XML was parsed, resources and ids were
cross-checked by hand, and referenced APIs were grepped — nothing more.
