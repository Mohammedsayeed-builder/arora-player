# features.md — Aurora Player build checklist

Companion to `prd.md`, `trd.md`, `design.md` and `instructions.md`. This is the agent's working checklist: every feature from the PRD, grouped by build order. Tick a box only when the slice is committed **and** its CI build is green.

**Status key:** `[x]` done · `[~]` partly done / needs CI check · `[ ]` not started
**Target key:** **A** = Android app (`vlc-android`, what is cloned now) · **D** = desktop (needs the main `videolan/vlc` repo) · **I** = iOS/tvOS (separate repo) · **All** = every platform
**Priority:** P0 must · P1 should · P2 could · P3 explore (from `prd.md`)

> **Audit first.** Upstream VLC for Android already has some of these (for example resume, folder browsing, gestures, PiP, equalizer, remote access). Before building any item, search the repo to see what exists. If it exists, mark it `[~]`, then improve it to meet the PRD acceptance criteria instead of rewriting it.

---

## 0. Foundation (done)

- [x] **Slice 0** — Rebrand baseline: new `applicationId` and display name "Aurora Player", brand-string hygiene, flagged for legal review (FR-DIST-05 groundwork)
- [x] **Slice 1** — Identity art pack (`9c8664446`): launcher icons, in-app logo, notification icons, TV banners
- [x] **Slice 2** — Asset hygiene + About-screen identity (`dab44c8d6`)
- [x] **Slice 3** — GitHub Actions CI build gate (`a215225c4`, `.github/workflows/ci.yml`)
- [ ] **Slice 3b — Run the CI build and get it green** (do this before any feature slice; fix errors from the build log)
- [ ] Keep `SLICES.md` (tracker) and `REVIEW_NOTES.md` (legal/brand flags) up to date

---

## 1. Suggested slice order for Android (R1 "Parity+")

One slice = one commit = one report. Do them in this order unless the user says otherwise.

| Slice | Feature | IDs | Target |
|---|---|---|---|
| 4 | Resume + "Continue Watching" row, watched markers, progress bars | FR-CORE-03, FR-LIB-02 | A |
| 5 | Seek-bar thumbnail previews (with graceful fallback) | FR-UX-02 | A |
| 6 | Folder-structure browsing as a first-class library view | FR-LIB-01 | A |
| 7 | Playback gestures + click/tap behavior review | FR-UX-04 | A |
| 8 | Quick Controls sheet (audio, subtitles, speed, aspect, sync in one panel) | FR-UX-09 | A |
| 9 | Themes: light, dark, AMOLED, high contrast, accent (tokens from `design.md` §3) | FR-UX-05 | A |
| 10 | Subtitle rendering/style options (size 50–300%, font, outline, background, position) | FR-SUB-01, FR-A11Y-02 | A |
| 11 | HDR10/HLG output check + HDR→SDR tone-mapping choice | FR-VID-01, FR-VID-03 | A |
| 12 | Privacy/security baseline: no telemetry, minimal permissions, security policy | FR-SEC-01, -06, -07 | A |
| 13 | Accessibility pass: TalkBack labels, focus order, 48 dp targets, reduce motion | FR-A11Y-01, -02 | A |

Then R2 "Smart" (see section 3). Do not start R2 until R1 slices are green in CI.

---

## 2. Feature catalog by area

### Core playback (CORE)
- [ ] FR-CORE-01 Play everything upstream plays — no regressions (P0, All)
- [ ] FR-CORE-02 Hardware decoding with automatic software fallback (P0, All; Android = MediaCodec)
- [ ] FR-CORE-03 Resume position per file + restore last session (P0, A) → slice 4
- [ ] FR-CORE-04 A–B loop, frame step, speed 0.25–4× with pitch correction, bookmarks, chapters (P1, A)
- [ ] FR-CORE-05 Gapless + crossfade audio (P1, R2)
- [ ] FR-CORE-06 A/V sync with Bluetooth latency compensation (P1, R2)
- [ ] FR-CORE-07 Display refresh-rate / frame-rate matching (P1, R2)
- [ ] FR-CORE-08 DVD/Blu-ray menus (P2, D, R3)
- [ ] FR-CORE-09 Graceful handling of corrupt/truncated files (P1, R2)
- [ ] FR-CORE-10 Optional AV2 via dav2d, flag-gated (P3, R4)

### UI/UX (UX)
- [ ] FR-UX-01 New shared UI with phone, tablet, TV layouts (P0)
- [ ] FR-UX-02 Seek-bar thumbnail previews (P0) → slice 5
- [ ] FR-UX-03 Full-screen controls keep full-width seek bar; no leaving full screen (P0)
- [ ] FR-UX-04 Configurable click/tap + touch gestures (P0) → slice 7
- [ ] FR-UX-05 Light/dark/AMOLED/high-contrast themes + accent (P0) → slice 9
- [ ] FR-UX-06 Mini-player / PiP (P1, R2)
- [ ] FR-UX-07 Command palette, searchable settings, rebindable hotkeys (P1, R2)
- [ ] FR-UX-08 First-run flow + import of VLC settings/playlists (P1, R2)
- [ ] FR-UX-09 Quick Controls sheet (P0) → slice 8
- [ ] FR-UX-10 Audio waveform progress bar (P2, R3)
- [ ] FR-UX-11 Theme/skin engine (P2, R3)

### Library (LIB)
- [ ] FR-LIB-01 Library with folder-structure view (P0) → slice 6
- [ ] FR-LIB-02 Continue Watching, watched markers, progress, favorites (P0) → slice 4
- [ ] FR-LIB-03 Metadata providers, NFO support, offline-first, opt-in (P1, R2)
- [ ] FR-LIB-04 Series grouping, autoplay next, skip intro/credits markers (P1, R2)
- [ ] FR-LIB-05 Queue and playlists, M3U/XSPF import/export (P1, R2)
- [ ] FR-LIB-06 Global search incl. opt-in AI transcripts (P2, R3)
- [ ] FR-LIB-07 External storage / OS file providers (SAF) (P1, R2)
- [ ] FR-LIB-08 Kids/restricted library view (P2, R3)

### Subtitles (SUB)
- [ ] FR-SUB-01 High-quality rendering ASS/SSA/SRT/WebVTT/PGS/CEA + style overrides (P0) → slice 10
- [ ] FR-SUB-02 Place subtitles in black bars; per-file vertical offset (P1, R2)
- [ ] FR-SUB-03 Sync tools: nudge, speed ratio, auto-align to audio (P1, R2)
- [ ] FR-SUB-04 Subtitle search/download, opt-in, user credentials (P1, R2)
- [ ] FR-SUB-05 Dual subtitles (two languages at once) (P1, R2)
- [ ] FR-SUB-06 Remember track/language preferences, forced/SDH rules (P1, R2)

### On-device AI (AI) — all opt-in, offline-first, labeled "AI-generated"
- [ ] FR-AI-01 AI subtitles (speech-to-text): ahead-of-time and live modes, 50+ languages (P0, R2)
- [ ] FR-AI-02 On-device subtitle translation, show original + translation, save SRT (P1, R2)
- [ ] FR-AI-03 Model manager: download/delete, size picker, hash check, storage quota, resume downloads (P0, R2)
- [ ] FR-AI-04 AI upscaling ≤1080p → 4K, tiered by hardware, auto-downgrade at 70% frame budget (P1, R2)
- [ ] FR-AI-05 Audio enhancement: dialogue clarity, noise reduction, loudness (P2, R3)
- [ ] FR-AI-06 Smart skip: detect intros/recaps/credits (P2, R3)
- [ ] FR-AI-07 Semantic search inside a video via transcript (P3, R4)
- [ ] FR-AI-08 Auto-chapters and summaries (P3, R4)
- [ ] FR-AI-09 Optional user-supplied cloud AI key, never default (P3, R4)

### Video quality / HDR (VID)
- [ ] FR-VID-01 Correct HDR10 and HLG output (P0) → slice 11
- [ ] FR-VID-02 HDR10+ and Dolby Vision (P5, P8.x; P7 falls back to base layer) (P1, R2)
- [ ] FR-VID-03 HDR→SDR tone-mapping algorithms + compare view (P0) → slice 11
- [ ] FR-VID-04 Scaling presets, user shader packs, debanding, film grain, deinterlace (P1, R2)
- [ ] FR-VID-05 ICC/color-managed output (P2, R3)
- [ ] FR-VID-06 Optional frame interpolation, off by default (P3, R4)
- [ ] FR-VID-07 360°/VR, stereoscopic 3D, spatial video kept working (P2, R3)
- [ ] FR-VID-08 8K and high refresh (120/144 Hz, VRR) where hardware allows (P1, R2)

### Audio (AUD)
- [ ] FR-AUD-01 Passthrough/bitstream Dolby/DTS over HDMI/eARC (P1, R2)
- [ ] FR-AUD-02 Spatial/binaural audio for headphones (P1, R2)
- [ ] FR-AUD-03 Loudness normalization (R128/ReplayGain), night mode (P1, R2)
- [ ] FR-AUD-04 Equalizer: presets, parametric EQ, simple bass/treble (P1, R2)
- [ ] FR-AUD-05 Background audio, sleep timer, car integration (Android Auto) (P1, R2)
- [ ] FR-AUD-06 Higher-quality pitch-preserving speed change (P1, R2)

### Network, streaming, casting (NET)
- [ ] FR-NET-01 SMB, NFS, FTP/SFTP, WebDAV, UPnP/DLNA, HTTP(S); cloud drives via OAuth (P0/P1)
- [ ] FR-NET-02 Jellyfin / Plex / Emby browsing with resume sync (P2, R3)
- [ ] FR-NET-03 Casting: Chromecast, AirPlay (send), DLNA (P1, R2)
- [ ] FR-NET-04 HLS/DASH ABR, SRT, RIST, RTSP, low-latency, WebRTC (P2, R3)
- [ ] FR-NET-05 Optional URL-extraction helper, sandboxed, consent (P1, R2)
- [ ] FR-NET-06 IPTV: M3U + XMLTV EPG, catch-up, timeshift (P2, R3)
- [ ] FR-NET-07 Wi-Fi share/upload server (HTTPS, code, QR) (P1, R2)
- [ ] FR-NET-08 Remote control: authenticated HTTP/WebSocket API, off by default (P1, R2)
- [ ] FR-NET-09 Metered-connection warnings and bandwidth caps (P1, R2)

### Sync and profiles (SYNC)
- [ ] FR-SYNC-01 End-to-end-encrypted sync of progress, favorites, playlists, settings; opt-in (P1, R2)
- [ ] FR-SYNC-02 Profiles (adult/kids), PIN, restrictions (P2, R3)
- [ ] FR-SYNC-03 Trakt/Simkl/AniList scrobbling, opt-in (P2, R3)
- [ ] FR-SYNC-04 Watch-together rooms (P3, R4)
- [ ] FR-SYNC-05 Full export/import of user data (P1, R2)

### Privacy and security (SEC)
- [ ] FR-SEC-01 No ads, no telemetry by default; opt-in diagnostics with preview (P0) → slice 12
- [ ] FR-SEC-02 Harden parsers reachable from untrusted input; fuzzing in CI (P0)
- [ ] FR-SEC-03 Memory-safe (Rust) for new parsers/services (P0)
- [ ] FR-SEC-04 Signed, reproducible builds; SBOM; signed updates (P0)
- [ ] FR-SEC-05 Process sandboxing for untrusted network content (P1, R3)
- [ ] FR-SEC-06 Minimal permissions, scoped storage (P0) → slice 12
- [ ] FR-SEC-07 Public security policy, disclosure, patch SLA (P0) → slice 12

### Accessibility and localization (A11Y)
- [ ] FR-A11Y-01 Screen-reader support, keyboard-only operation, WCAG 2.2 AA (P0) → slice 13
- [ ] FR-A11Y-02 Caption styling, audio description, reduce motion, high contrast, 200% text (P0) → slices 10, 13
- [ ] FR-A11Y-03 60+ languages, RTL layouts (P0)
- [ ] FR-A11Y-04 TV remote-only navigation, large text (P1, R2)

### Extensibility (EXT)
- [ ] FR-EXT-01 Stable libVLC 4 API + bindings (P1, R3)
- [ ] FR-EXT-02 Sandboxed plugin system (WASM + Lua compatibility) (P2, R3)
- [ ] FR-EXT-03 Shader-pack manager (P2, R3)
- [ ] FR-EXT-04 CLI + JSON IPC + HTTP API (P1, R2)

### Platform integration (PLAT)
- [ ] FR-PLAT-04 Android: MediaSession, PiP, Android Auto, TV recommendations, SAF, per-app language, predictive back, foldables, Chromecast (P1)
- [ ] FR-PLAT-01 Windows · FR-PLAT-02 macOS · FR-PLAT-03 Linux · FR-PLAT-05 iOS/tvOS (later, other repos)

### Distribution (DIST)
- [~] FR-DIST-05 Coexists with upstream VLC (separate app ID, authorities, data dirs) (P0) — verify in CI/manifest
- [ ] FR-DIST-01 Installers/stores for each Tier-1 OS (P0)
- [ ] FR-DIST-02 Opt-in auto-update with channels, staged rollout, rollback (P0)
- [ ] FR-DIST-03 Enterprise silent install + policies (P1, R2)
- [ ] FR-DIST-04 Portable mode (P1, R2)

---

## 3. R2 "Smart" order for Android (after R1 is green)

| Slice | Feature | IDs |
|---|---|---|
| 14 | Model manager (download, verify hash, delete, quota, Wi-Fi only) | FR-AI-03 |
| 15 | AI subtitles ahead-of-time mode → `.srt` sidecar, labeled "AI-generated" | FR-AI-01 |
| 16 | AI subtitles live mode (high-end devices only, graceful "not available" message) | FR-AI-01 |
| 17 | On-device translation + dual subtitles | FR-AI-02, FR-SUB-05 |
| 18 | Upscaling tiers with 70% frame-budget auto-downgrade | FR-AI-04, FR-VID-04 |
| 19 | Skip intro/credits markers | FR-LIB-04 |
| 20 | Casting, share server, remote API (all off by default) | FR-NET-03, -07, -08 |
| 21 | E2EE sync (opt-in) | FR-SYNC-01, -05 |

**Blockers to resolve first (see `trd.md` §13):** real-time speed of speech models on phones (spike S1); license audit of every AI model before shipping (spike S8). Do not ship numbers or promises before measuring.

---

## 4. Out of scope (do not build)

DRM streaming (Widevine/FairPlay) · piracy catalogs or DRM circumvention · ads, trackers, mandatory accounts · cloud-dependent core features · full video editor · replacing media servers (Plex/Jellyfin).
