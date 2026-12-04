# Product Requirements Document (PRD)

| | |
|---|---|
| **Product (working name)** | **Aurora Player** — *placeholder codename*. The shipped name and logo must not be "VLC" or the VLC traffic cone (see §12). |
| **Document version** | 0.1 — draft for review |
| **Date** | 2026-11-13 |
| **Based on** | Fork of open-source VLC (libVLC engine + VLC media player apps) |
| **Companion docs** | `trd.md` (technical requirements), `design.md` (UX/UI specification) |
| **ID scheme** | `FR-<AREA>-<nn>` functional · `NFR-<nn>` non-functional · `[S#]` = source in §14 |
| **Priority legend** | **P0** must ship in its phase · **P1** should · **P2** could · **P3** explore |

> **How to read this:** §1–6 explain *why* and *for whom*. §7 is the requirement catalog (priority, phase, acceptance criteria). §8–13 cover quality bars, plan, metrics, legal and risks. Evidence is from public web sources gathered on 2026-11-13; much of it is forum/blog opinion, so treat it as *signal to validate* in Phase 0 user research, not as proof.

---

## 1. Executive summary

Aurora Player keeps what makes VLC hard to beat — it plays almost anything, runs almost everywhere, has no ads and no tracking — and fixes what users keep complaining about: a dated interface, missing "modern player" conveniences (seek-bar previews, continue watching, skip intro), uneven HDR/Dolby Vision handling, and no built-in help with subtitles.

It adds:

1. **A modern, consistent UI** on every platform (shared design system, native integration per OS).
2. **On-device AI** — subtitle generation, translation, upscaling — private by default, no cloud required.
3. **A real library** — folders, continue watching, metadata, watched state.
4. **Best-in-class video/audio quality** — HDR10/HLG/HDR10+/Dolby Vision, tone mapping, scaling, passthrough audio.
5. **Optional end-to-end-encrypted sync, casting and remote control.**
6. **One codebase shipped everywhere** — Windows, macOS, Linux, Android, iOS/tvOS, Android TV/Fire TV, with stretch targets beyond.

**Positioning:** *"The player that plays everything, looks modern, respects your privacy, and gets smarter on your own device."*

**Scope clarification:** an **APK is Android-only**. "One app on every OS" here means **one engine + one design language + per-OS installers** (see §6 and `trd.md` §5).

---

## 2. Context: where VLC stands (November 2026)

- **Scale:** VideoLAN reported 6 billion downloads at CES 2025 [S6]; press reports put it past 7 billion in late summer 2026.
- **VLC 3.0.x ("Vetinari") is in maintenance.** 3.0.23 shipped around the 2025/26 turn, mostly subtitle, Windows and security fixes, plus groundwork for Qt 6, FFmpeg 8 and newer libplacebo; VideoLAN credits Sovereign Tech Fund sponsorship and plans 3.0.24 later in 2026 [S1][S20].
- **VLC 4.0 still has no desktop release date.** It is already shipping in pre-release form: VLC for Vega OS (Amazon's Linux-based Fire TV OS) went into Early Access in July 2026 on **libvlc 4 + a new QML (Qt 6) interface** [S2], and an **iOS/iPadOS/tvOS public beta** (July 2026) adds HDR, spatial audio, PiP, kids mode, library thumbnails, watched markers, frame-by-frame playback, App Intents and more [S4]. Desktop nightlies exist.
- **VLC for Android 3.7.x** is current; 3.6 added remote access, favorites, tap-to-fast-play, metered-connection warnings, PiP improvements and audio chapter navigation [S19].
- **AI subtitles:** VideoLAN demoed local/offline, real-time subtitle generation and translation at CES 2025 (100+ languages planned, two languages at once, save to SRT) [S5][S6]. I found no confirmation of a stable release as of this date — **do not assume it exists in your clone**.
- **New codecs:** VideoLAN announced **dav2d**, an open-source AV2 decoder (May 2026); AV2 offers roughly 25% better compression than AV1 but ~5× the decode complexity [S3].
- **Competition:** mpv 0.42 (Nov 2026) added DVD/Blu-ray menus, Dolby Vision improvements and native Wayland color management [S15]; IINA (macOS), Infuse (Apple), Haruna (Linux/KDE) are cited by users as the "modern" alternatives [S13][S21][S22].

**Opportunity window:** upstream's 4.0 desktop is late and conservative. A fork built on the same libvlc 4/QML foundation can ship the modern experience now while staying mergeable with upstream.

---

## 3. Research: what people want

| # | Theme | What we found | Src |
|---|---|---|---|
| R1 | **Modern interface** | "Poor/outdated interface design" is the most-cited dislike in VLC reviews; users praise IINA for dark mode, gestures, PiP, Touch Bar. Even loyal users say they "hadn't made peace with the GUI". | [S7][S4][S21] |
| R2 | **Seek-bar thumbnail previews** | Requested since at least 2007 (ticket #1251); users still switch players for it; 4.0 was rumored to include it. | [S8][S22] |
| R3 | **Resume / continue watching** | Long-standing complaint that VLC doesn't remember last session/position; 4.0 TV/iOS UIs now ship "Continue Watching". | [S9][S2][S4] |
| R4 | **Full-screen usability** | Full-width seek bar in full screen, click-to-pause without the double-click "pause glitch", not having to leave full screen to change things. | [S10] |
| R5 | **HDR / Dolby Vision correctness** | Mac users report HDR/DV looking wrong in VLC; users report DV and HDR10+ rendering incorrectly; mpv users cite control over HDR→SDR tone mapping and scaling as the reason to switch. | [S12][S13][S14] |
| R6 | **Scaling / upscaling control** | Users want control over up/down-scaling (esp. 1080i/DVD on 4K screens). | [S13] |
| R7 | **AI subtitles & translation, offline** | Strong media interest in VLC's demo; the privacy angle (no cloud, no login) is a big part of the appeal. Skeptics note small translation models can be weak. | [S5][S6] |
| R8 | **Library that respects folders** | iOS beta commenters ask why VLC can't handle folder structures, want to mount external folders (Infuse-style), and want a web-upload server on Android. | [S4] |
| R9 | **Skip intro / smart skip** | Users resort to setting a custom "long skip" to approximate skipping intros; others complain when quick-skip options get buried in settings. | [S23] |
| R10 | **Frame-rate matching** | Apple TV users explicitly want automatic frame-rate matching. | [S4] |
| R11 | **Audio waveform on the progress bar** | Requested to spot silences and skip quickly. | [S11] |
| R12 | **Linux HDR** | Wayland color-management protocol merged Feb 2025; mpv now uses it natively; Linux users expect HDR from a flagship player. | [S15][S16] |
| R13 | **Security & maintenance** | Subtitle/caption parsing is a major bug surface for VLC; public funding is being spent on maintenance. Memory safety and sandboxing are differentiators. | [S1] |
| R14 | **Kids/parental controls & access PIN** | Now appearing in the iOS 4.0 beta (4/6-digit codes, kids mode). | [S4] |
| R15 | **Cloud & NAS** | SMB/UPnP browsing is expected; pCloud and cloud-folder downloads appear in 4.0 iOS. | [S2][S4] |

**Confidence note:** R2, R3, R5, R7 have multiple independent signals (high confidence). R9–R11 are thinner (single threads) — validate before investing heavily.

---

## 4. Vision, goals and non-goals

### Goals
- **G1 — Parity first:** zero regressions vs. upstream playback/format support.
- **G2 — Modern UX:** the interface stops being the reason people leave (R1–R4).
- **G3 — Quality leadership:** best-looking HDR/DV and scaling among mainstream players (R5, R6, R12).
- **G4 — Private intelligence:** useful AI features that run locally and are clearly labeled (R7).
- **G5 — Everywhere:** one codebase, native feel, all Tier-1 platforms at launch (§6).
- **G6 — Trustworthy:** no ads, no tracking, hardened against malicious media, reproducible signed builds.
- **G7 — Stay mergeable:** keep the fork close to upstream (see `trd.md` §5).

### Non-goals
- **N1** DRM streaming (Widevine/FairPlay) support — out of scope for v1.
- **N2** Bundled piracy catalogs, torrent search or DRM-circumvention features. (Optional disc-decryption libraries are a legal decision — §12.)
- **N3** Ads, trackers, or mandatory accounts.
- **N4** Cloud-dependent core features. Hosted services (sync, metadata proxy, model CDN) are optional.
- **N5** A full video editor/transcoder (basic clip/export only).
- **N6** Replacing media servers (Plex/Jellyfin); we integrate with them.

---

## 5. Personas

| Persona | Needs | Top requirements |
|---|---|---|
| **Pat — "just play it"** (casual, all ages) | Open file, it works; resume where I stopped; readable subtitles | UX-01..04, CORE-04, SUB-01 |
| **Dana — home-theater enthusiast** | HDR/DV, Atmos/DTS passthrough, NAS library, frame-rate matching | VID-01..03, AUD-01, CORE-07, LIB-01..04, NET-01 |
| **Sam — learner / accessibility** | Accurate subtitles in any language, translation, captions styling, screen reader | AI-01..03, SUB-*, A11Y-* |
| **Kai — power user / developer** | Scripting, CLI/IPC, shaders, hotkeys, embedding libVLC | EXT-*, UX-07, NET-08 |
| **Maya — parent** | Kids profile, PIN, no accidental deletes, no ads | SYNC-02, LIB-08 |
| **IT admin** | Silent MSI, policies, no phone-home, signed builds | DIST-03, SEC-* |

---

## 6. Platform scope and parity

### 6.1 Support tiers

| Tier | Platform | Architectures | Packaging |
|---|---|---|---|
| **1 (launch)** | **Windows** 10 22H2+ / 11 | x64, ARM64 | MSIX, MSI (enterprise), portable ZIP, winget, Microsoft Store (evaluate) |
| | **macOS** (floor TBD with upstream, ≥ 12 target) | universal (Apple silicon + Intel) | Notarized DMG/PKG, Homebrew cask, in-app updater; Mac App Store (license check, §12) |
| | **Linux** (Wayland-first, X11 fallback) | x86_64, aarch64 | Flatpak (Flathub), AppImage, .deb, .rpm, Snap |
| | **Android** phones/tablets/foldables/ChromeOS | arm64-v8a, armeabi-v7a, x86_64 | **AAB** (Play), **universal + per-ABI APK** (sideload/F-Droid-style) |
| | **Android TV / Google TV / Fire OS** | same | same APK/AAB, leanback UI |
| **2 (fast follow)** | iOS / iPadOS / tvOS | arm64 | TestFlight → App Store |
| | Vega OS (Fire TV, Linux-based, **not Android; no APK sideload**) | ARMv7/ARM64 | Amazon Appstore, separate build via Qt platform plugin [S2] |
| **3 (evaluate)** | Web (WASM), FreeBSD, HarmonyOS NEXT, Tizen/webOS TVs, visionOS, Steam Deck (via Flatpak) | — | case by case |

### 6.2 Feature parity matrix (target at R3)

● full ◐ partial/hardware-dependent ○ later or N/A

| Feature | Win | macOS | Linux | Android | iOS/tvOS | TV |
|---|---|---|---|---|---|---|
| HW decode (H.264/HEVC/VP9/AV1) | ● | ● | ● | ● | ● | ● |
| Seek-bar thumbnails | ● | ● | ● | ● | ● | ● |
| HDR10 / HLG | ● | ● | ◐ (needs compositor support) | ● | ● | ● |
| Dolby Vision / HDR10+ | ◐ | ◐ | ◐ | ◐ | ◐ | ◐ |
| AI subtitles (ahead-of-time) | ● | ● | ● | ● | ● | ◐ |
| AI subtitles (live) | ● | ● | ● | ◐ high-end | ◐ | ○ |
| AI upscaling | ● | ● | ◐ | ◐ | ◐ | ○ |
| Casting (send) | ● | ● | ● | ● | ● | ○ |
| Sync | ● | ● | ● | ● | ● | ● |
| PiP / mini-player | ◐ | ● | ◐ | ● | ● | ○ |
| Extensions | ● | ● | ● | ○ | ○ | ○ |

---

## 7. Functional requirements

### 7.1 Core playback (`CORE`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-CORE-01 | Play every format/protocol upstream plays today (MKV, MP4, AVI, TS, OGG, DVD/Blu-ray, streams, etc.) | P0 | R1 | Passes upstream regression corpus; no regressions on 100% of corpus |
| FR-CORE-02 | Hardware decoding on all Tier-1 platforms (VideoToolbox, D3D11VA, VAAPI/NVDEC/Vulkan Video, MediaCodec) with automatic software fallback; H.264/HEVC/VP9/AV1 | P0 | R1 | HW path used by default where supported; fallback without user action; no green/black frames in test matrix |
| FR-CORE-03 | **Resume**: remember position per file; "Restore last session" (queue + position) on launch | P0 | R1 | Close/reopen restores within ±2 s; setting to disable; works for network files |
| FR-CORE-04 | A–B loop, frame step (forward/back), speed 0.25–4× with pitch correction, named bookmarks, chapter navigation | P1 | R1 | Frame-back works on all codecs with HW or SW decode; bookmarks persist |
| FR-CORE-05 | Gapless and crossfade audio playback | P1 | R2 | Gap < 10 ms on gapless-tagged albums |
| FR-CORE-06 | Robust A/V sync incl. Bluetooth latency compensation | P1 | R2 | Lip-sync test clip within ±40 ms on reference BT headsets |
| FR-CORE-07 | **Display refresh-rate / frame-rate matching** (incl. Apple TV, Android TV, Windows VRR, macOS where supported) | P1 | R2 | 23.976/24/25/29.97/50/59.94 content judder-free on reference TVs (R10) |
| FR-CORE-08 | Disc support incl. menus for DVD/Blu-ray (unencrypted; decryption per §12) | P2 | R3 | Menus navigable by mouse/remote |
| FR-CORE-09 | Graceful handling of corrupt/truncated files | P1 | R2 | Fuzz corpus: no crashes/hangs |
| FR-CORE-10 | Optional AV2 via dav2d (flag-gated, software) | P3 | R4 | 1080p AV2 plays on reference laptop without HW decode |

### 7.2 UI/UX (`UX`) — details in `design.md`

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-UX-01 | New shared UI (QML on desktop/TV; native shells on Android/Apple) with desktop, tablet, phone and TV layouts | P0 | R1 | Usability: ≥ 90% success on 10 core tasks (design.md §13) |
| FR-UX-02 | **Seek-bar thumbnail previews** on hover/drag, chapter ticks, buffered range | P0 | R1 | Preview appears ≤ 300 ms after hover on indexed local files; degrades gracefully for network sources |
| FR-UX-03 | Full-screen controls with full-width seek bar; common actions (subtitles, audio, speed) never force leaving full screen | P0 | R1 | All listed actions reachable in full screen |
| FR-UX-04 | Configurable click/tap behavior: single-click pause with no pause-glitch on double-click fullscreen; touch gestures (seek, volume, brightness, long-press 2×, pinch zoom) | P0 | R1 | No spurious pause on double-click; gestures configurable |
| FR-UX-05 | Light, dark, AMOLED and high-contrast themes; follows OS; accent color | P0 | R1 | Theme switch live without restart; WCAG AA contrast |
| FR-UX-06 | Mini-player / always-on-top / PiP on every OS that supports it | P1 | R2 | Resume to full player restores state |
| FR-UX-07 | Command palette (Ctrl/Cmd+K), searchable settings, rebindable hotkeys with conflict detection, import VLC keymaps | P1 | R2 | Any setting reachable in ≤ 2 steps via search |
| FR-UX-08 | First-run flow + import of VLC 3.x settings/playlists | P1 | R2 | Import succeeds on ≥ 95% of sample profiles |
| FR-UX-09 | Single "Quick controls" sheet: audio/subtitle track, speed, filters, aspect, AI | P0 | R1 | All reachable from the player in ≤ 2 interactions |
| FR-UX-10 | Audio waveform progress bar (audio files; optional for video silence skipping) | P2 | R3 | Waveform generated in background; cached |
| FR-UX-11 | Theme/skin engine (token files), community themes | P2 | R3 | Theme file hot-reload; invalid theme rejected safely |

### 7.3 Library and discovery (`LIB`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-LIB-01 | Video + music library with auto-scan and folder watching; **folder-structure browsing as a first-class view** | P0 | R1 | Folder tree mirrors disk; scan of 50k files doesn't block UI |
| FR-LIB-02 | Continue Watching row, watched/unwatched markers, progress bars, favorites | P0 | R1 | State consistent across views and after restart |
| FR-LIB-03 | Metadata for movies/TV/anime/music via pluggable providers (bring-your-own key or proxy), local NFO support, offline-first, opt-in | P1 | R2 | ≥ 90% correct match on sample library; works offline from cache |
| FR-LIB-04 | Series grouping, next-episode autoplay, **skip intro/credits** markers (from chapters, shared markers or detection) | P1 | R2 | "Skip intro" appears ≥ 90% correctly on test shows with markers |
| FR-LIB-05 | Queue and playlists: reorder, save, smart rules, M3U/XSPF import/export | P1 | R2 | Round-trip import/export lossless |
| FR-LIB-06 | Global search across library, sources and (opt-in) AI transcripts | P2 | R3 | Results ≤ 200 ms for 100k items |
| FR-LIB-07 | Attach external storage/OS file providers (Android SAF, iOS Files, network volumes) | P1 | R2 | Folders added once persist across reboots |
| FR-LIB-08 | Kids/restricted library view | P2 | R3 | Kids profile can't see or delete adult items |

### 7.4 Subtitles and captions (`SUB`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-SUB-01 | High-quality rendering: ASS/SSA, SRT, WebVTT, PGS/DVB bitmap, CEA-608/708; style overrides (font, size, outline, background, position, safe margins) | P0 | R1 | Reference subtitle suite renders identically to libass reference |
| FR-SUB-02 | Place subtitles in the black bars/below video; per-file vertical offset memory | P1 | R2 | No manual crop/pad filter needed |
| FR-SUB-03 | Sync tools: nudge ±, speed ratio, **auto-align to audio** | P1 | R2 | Auto-align fixes ≥ 80% of 2–10 s offsets in test set |
| FR-SUB-04 | Subtitle search/download (user-supplied credentials, hash matching), opt-in | P1 | R2 | Works with ≥ 2 providers; never auto-sends without consent |
| FR-SUB-05 | Dual subtitles (two languages at once) | P1 | R2 | Independent styling per line set |
| FR-SUB-06 | Remember language/track preferences per series and global; forced/SDH rules | P1 | R2 | Preference honored on next episode |

### 7.5 On-device AI (`AI`) — all opt-in, offline-first, labeled

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-AI-01 | **AI subtitles (speech-to-text)** for any media: "ahead-of-time" mode (background, cached as sidecar .srt/.vtt) and "live" mode (lag ≤ 3 s after warm-up). ≥ 50 languages | P0 | R2 | WER targets in §10; ahead-of-time ≥ 2× realtime on reference mid-range laptop; live works on high-end phones |
| FR-AI-02 | **Subtitle translation** on-device; show original + translation; save to SRT; target ≥ 100 languages over time (start with top 30) | P1 | R2 | Quality targets in §10; clearly labeled machine translation |
| FR-AI-03 | **Model manager**: download/delete models, size/quality picker, hardware recommendation, integrity verification, storage quota | P0 | R2 | Pinned hashes verified; interrupted downloads resume |
| FR-AI-04 | **AI upscaling** (≤1080p → 4K), tiered by hardware (§ TRD 4.2), thermal guard, per-title presets | P1 | R2 | Never drops frames: auto-downgrades if frame time > 70% budget |
| FR-AI-05 | Audio enhancement: dialogue clarity, noise reduction, loudness leveling | P2 | R3 | A/B toggle; ≤ 20 ms added latency |
| FR-AI-06 | Smart skip: detect intros/recaps/credits (fingerprint + black-frame/silence heuristics) | P2 | R3 | Precision ≥ 90% on test shows; user can correct and share |
| FR-AI-07 | Semantic search inside a video ("where do they mention X") via local transcript (+ optional visual embeddings) | P3 | R4 | Returns timestamps in ≤ 1 s from cached transcript |
| FR-AI-08 | Auto-chapters and summaries for long videos (small on-device LLM) | P3 | R4 | Labeled AI; opt-in |
| FR-AI-09 | Optional user-supplied cloud AI key (e.g., better translation) with explicit consent + data-flow disclosure; **never default** | P3 | R4 | Consent screen; off by default; no silent fallback to cloud |

**AI integrity rules:** AI output is always labeled "AI-generated"; users can edit and export it; no audio/video leaves the device unless the user enables FR-AI-09; every model's license is audited before shipping (§12).

### 7.6 Video quality and HDR (`VID`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-VID-01 | Correct **HDR10 and HLG** on Windows (Advanced Color), macOS (EDR), Android, iOS/tvOS; Linux via Wayland color management | P0 | R1 | Test patterns within ΔEITP tolerance on reference displays |
| FR-VID-02 | **HDR10+ dynamic metadata and Dolby Vision** (P5, P8.x; P7 FEL best-effort fallback to base layer) | P1 | R2 | Reference clips match reference renderer; fallback never shows wrong colors (R5) |
| FR-VID-03 | **HDR→SDR tone mapping**: selectable algorithms, display-peak auto-detect, live preview/compare | P0 | R1 | User can compare ≥ 3 algorithms on the current frame |
| FR-VID-04 | Scaling presets (bilinear/bicubic/Lanczos/EWA), user shader packs (mpv-style), debanding, film-grain synthesis, hardware deinterlacing | P1 | R2 | Presets selectable per-title/per-display (R6) |
| FR-VID-05 | ICC/color-managed output | P2 | R3 | sRGB/P3 patches within tolerance |
| FR-VID-06 | Optional frame interpolation (GPU) | P3 | R4 | Toggle; off by default; artifact guard |
| FR-VID-07 | 360°/VR, stereoscopic 3D and spatial video maintained and extended | P2 | R3 | No regression vs upstream |
| FR-VID-08 | 8K and high refresh (120/144 Hz, VRR) where hardware allows | P1 | R2 | No dropped frames on capable reference HW |

### 7.7 Audio (`AUD`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-AUD-01 | Passthrough/bitstream for Dolby Digital/Plus/TrueHD (Atmos), DTS/DTS-HD/DTS:X over HDMI/eARC, WASAPI exclusive, CoreAudio, ALSA/PipeWire, Android | P1 | R2 | Receiver shows correct format on reference setups |
| FR-AUD-02 | Spatial/binaural audio for headphones | P1 | R2 | Toggle; platform-native where available |
| FR-AUD-03 | Loudness normalization (EBU R128/ReplayGain), night-mode DRC | P1 | R2 | Level variance ≤ 2 LU between test items |
| FR-AUD-04 | Equalizer: presets, parametric EQ **and** simple bass/treble knobs | P1 | R2 | Settings persist per device |
| FR-AUD-05 | Audio-only/background mode, sleep timer, car integration (Android Auto, CarPlay) | P1 | R2 | Playback survives screen-off, app switching |
| FR-AUD-06 | Higher-quality pitch-preserving speed change | P1 | R2 | No audible dropouts at 1.5–2× on speech sample |

### 7.8 Network, streaming and casting (`NET`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-NET-01 | Sources: SMB, NFS, FTP/SFTP, WebDAV, UPnP/DLNA, HTTP(S); cloud drives (Google Drive, OneDrive, Dropbox, pCloud) via OAuth | P0 / P1 | R1 / R2 | Browse, play, resume from each; credentials in OS keystore |
| FR-NET-02 | Jellyfin / Plex / Emby browsing with resume sync | P2 | R3 | Progress syncs both ways |
| FR-NET-03 | Casting: Chromecast, AirPlay (send), DLNA renderers; "Cast to" picker | P1 | R2 | Subtitles + audio track selection survive casting |
| FR-NET-04 | Streaming: improved HLS/DASH ABR, SRT, RIST, RTSP, low-latency mode; WebRTC (WHEP) | P2 | R3 | Startup ≤ 2 s on 25 Mbps HLS; live latency modes selectable |
| FR-NET-05 | Optional web-URL extraction helper (yt-dlp-compatible), sandboxed, signed auto-update, user consent | P1 | R2 | Helper updates independently; disabled in store builds if policy requires |
| FR-NET-06 | IPTV: M3U + XMLTV EPG, favorites, catch-up, timeshift/recording | P2 | R3 | EPG for 5k channels renders ≤ 1 s |
| FR-NET-07 | **Wi-Fi share/upload server** (HTTPS, code-protected, QR) on **all** platforms (users note Android lacks it) | P1 | R2 | Upload from phone/PC browser works on each platform |
| FR-NET-08 | Remote control: phone-as-remote, authenticated HTTP/WebSocket API, MPRIS/SMTC/Now Playing integration | P1 | R2 | API off by default; pairing via QR |
| FR-NET-09 | Metered-connection warnings and bandwidth caps | P1 | R2 | Warns before streaming over cellular |

### 7.9 Sync and profiles (`SYNC`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-SYNC-01 | Cross-device sync of progress, favorites, playlists, settings; **end-to-end encrypted**; backends: self-hosted server or user's WebDAV/Nextcloud/Drive folder; opt-in | P1 | R2 | Two devices converge within 10 s online; server sees only ciphertext |
| FR-SYNC-02 | Profiles (adult/kids), 4/6-digit PIN, restrictions | P2 | R3 | Kids profile can't change settings/delete media |
| FR-SYNC-03 | Trakt/Simkl/AniList scrobbling (opt-in) | P2 | R3 | Scrobbles ≥ 95% of watched items |
| FR-SYNC-04 | Watch-together rooms (SyncPlay-style) | P3 | R4 | Drift ≤ 300 ms between participants |
| FR-SYNC-05 | Full export/import of user data | P1 | R2 | Round-trip lossless |

### 7.10 Privacy and security (`SEC`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-SEC-01 | No ads, no telemetry by default; opt-in diagnostics/crash reports with payload preview | P0 | R1 | Zero outbound traffic before consent; verified by network capture test |
| FR-SEC-02 | Harden all parsers reachable from untrusted input (subtitles/captions first) [S1]; fuzzing in CI | P0 | R1 | All network-reachable demuxers/parsers have fuzz targets and nightly runs |
| FR-SEC-03 | Memory-safe implementation (Rust) for new parsers and services | P0 | R1 | No new C parsers without review exception |
| FR-SEC-04 | Signed, reproducible builds; SBOM; signed update metadata | P0 | R1 | Independent rebuild matches hash for Linux/Android artifacts |
| FR-SEC-05 | Process sandboxing for decode/demux of untrusted network content | P1 | R3 | Crash/exploit of worker can't reach user files (pen-test) |
| FR-SEC-06 | Minimal permissions (scoped storage, no unnecessary Android permissions) | P0 | R1 | Permission audit passes |
| FR-SEC-07 | Public security policy, coordinated disclosure, patch SLA | P0 | R1 | Critical fix ≤ 14 days |

### 7.11 Accessibility and localization (`A11Y`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-A11Y-01 | Full screen-reader support (NVDA/JAWS/Narrator, VoiceOver, TalkBack, Orca) and keyboard-only operation; WCAG 2.2 AA UI | P0 | R1 | Scripted SR walkthrough of 10 core tasks passes |
| FR-A11Y-02 | Caption styling (size 50–300%, font, edge, background, window opacity), audio-description track support, reduce motion, high contrast, text scaling to 200% | P0 | R1 | OS accessibility settings honored |
| FR-A11Y-03 | ≥ 60 languages at launch (inherit upstream translations), RTL layouts, locale-aware formatting | P0 | R1 | Pseudo-localization + RTL screenshot tests pass |
| FR-A11Y-04 | TV: remote-only navigation, large-text mode; switch-access compatible | P1 | R2 | All screens focus-navigable |

### 7.12 Extensibility (`EXT`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-EXT-01 | Stable libVLC 4 C API with bindings: Kotlin/Java, Swift, C#/.NET, Python, Rust | P1 | R3 | Semver'd ABI; sample app per binding |
| FR-EXT-02 | Plugin system: sandboxed WASM + Lua compatibility for existing VLC scripts; permission prompts; signed registry | P2 | R3 | Plugin can't access files/network without grant |
| FR-EXT-03 | Shader-pack manager (mpv-style user shaders) in UI | P2 | R3 | Install/enable/disable per profile |
| FR-EXT-04 | CLI + JSON IPC (mpv-like) and HTTP API | P1 | R2 | Documented; auth required for network access |

### 7.13 Platform integration (`PLAT`)

| ID | Requirement | Pri | Phase |
|---|---|---|---|
| FR-PLAT-01 | **Windows:** SMTC media controls, taskbar thumbnail toolbar/jump lists, HDR auto-detect, WASAPI exclusive, file associations, Windows 11 visual integration | P1 | R1–R2 |
| FR-PLAT-02 | **macOS:** Now Playing, media keys, trackpad gestures, PiP, AirPlay, Quick Look, Shortcuts/App Intents | P1 | R1–R2 |
| FR-PLAT-03 | **Linux:** MPRIS, Wayland + X11, PipeWire, XDG portals (Flatpak-friendly), GNOME/KDE integration, gamepad/Steam Deck | P1 | R1–R2 |
| FR-PLAT-04 | **Android:** MediaSession, PiP, Android Auto, TV launcher recommendations, SAF, per-app language, predictive back, foldable posture, Chromecast | P1 | R1–R2 |
| FR-PLAT-05 | **iOS/tvOS:** PiP, widgets, App Intents, Photos import, gamepads, iOS 26 visual style | P1 | R3 |

### 7.14 Distribution and updates (`DIST`)

| ID | Requirement | Pri | Phase | Acceptance criteria |
|---|---|---|---|---|
| FR-DIST-01 | Installers/stores for each Tier-1 OS per §6.1 | P0 | R1 | Clean install/uninstall verified per OS |
| FR-DIST-02 | Opt-in auto-update with stable/beta/nightly channels, delta updates, staged rollout, rollback | P0 | R1 | Rollback tested; halts on crash-rate regression |
| FR-DIST-03 | Enterprise: silent MSI, MDM/GPO policies (disable updates/network features/AI) | P1 | R2 | Policy templates published |
| FR-DIST-04 | Portable mode (no install, local data dir) | P1 | R2 | Runs from USB; no registry writes |
| FR-DIST-05 | Coexists with upstream VLC (different app/bundle IDs, data dirs, file-association handoff) | P0 | R1 | Both installable side by side |

---

## 8. Non-functional requirements (targets — validate in Phase 0 against the upstream baseline)

| ID | Area | Target |
|---|---|---|
| NFR-01 | Cold start to interactive window | Desktop ≤ 1.0 s (SSD); mid-range phone ≤ 1.5 s |
| NFR-02 | Time to first frame after Open | Local 1080p HW decode ≤ 400 ms; 4K HDR ≤ 800 ms |
| NFR-03 | Seek latency | Local keyframe seek ≤ 150 ms; network p95 ≤ 1 s at 50 Mbps |
| NFR-04 | Dropped frames | ≤ 0.1% over 10 min at 4K60 HEVC 10-bit, HW decode, reference HW |
| NFR-05 | Memory | Idle ≤ 200 MB desktop / ≤ 150 MB mobile; 4K playback ≤ 600 MB (excl. AI models) |
| NFR-06 | CPU during 1080p HW playback | ≤ 10% average on reference laptop |
| NFR-07 | Power | Not worse than upstream baseline on reference phone/laptop |
| NFR-08 | Size | Android per-ABI APK ≤ 60 MB (AI models downloaded on demand); desktop installer ≤ 150 MB without models |
| NFR-09 | Reliability | Crash-free sessions ≥ 99.7%; library/progress writes transactional (no loss on crash) |
| NFR-10 | Security | Critical issues in own code fixed ≤ 14 days; all network-reachable parsers fuzzed |
| NFR-11 | Privacy | No network traffic before consent; no third-party analytics SDKs |
| NFR-12 | Accessibility | WCAG 2.2 AA for UI; screen-reader pass on all core tasks |
| NFR-13 | Localization | ≥ 60 languages; RTL supported |
| NFR-14 | Offline | All non-network features work with no connectivity |
| NFR-15 | Mergeability | ≥ 90% of changed lines live in out-of-tree modules; upstream sync lag ≤ 2 weeks |

---

## 9. Roadmap and release plan (indicative; assumes a core team of roughly 8–12 engineers)

| Phase | Window | Theme | Contents | Exit criteria |
|---|---|---|---|---|
| **P0 Foundation** | Dec 2026 – Feb 2027 (~10 wks) | Make it buildable, legal and measurable | Rebrand + legal review (§12); CI builds on all Tier-1 OSes; upstream-sync process; baseline benchmarks; 10 user interviews + survey to validate §3; technical spikes (`trd.md` §12) | Green CI matrix; benchmark report; legal sign-off on name/license; validated top-10 feature list |
| **R1 "Parity+"** | Mar – Jun 2027 | Modern basics | UX-01..05,09; thumbnails; resume; library folders/continue watching; HDR10/HLG + tone mapping; subtitle rendering; security baseline; installers + updater; A11Y baseline | NFR-01..04 met; no regressions vs upstream corpus; beta to 1k testers |
| **R2 "Smart"** | Jul – Oct 2027 | Intelligence + polish | AI subtitles/translation/upscaling + model manager; DV/HDR10+; sync; casting; remote API; metadata; audio features; frame-rate matching; cloud sources | AI quality targets (§10); 1.0 public release on Tier-1 |
| **R3 "Connected"** | Nov 2027 – Feb 2028 | Ecosystem | Server integrations; IPTV; extensions + bindings; process sandboxing; enterprise; iOS/tvOS/Vega ports; kids profiles | Pen-test passed; Tier-2 platforms in stores |
| **R4 "Frontier"** | 2028 | Explore | AV2, semantic search, auto-chapters, frame interpolation, watch-together | Based on R1–R3 data |

Dates depend on team size and on upstream's 4.0 timeline; re-plan at each phase gate.

---

## 10. Success metrics

| Metric | Target | Measured by |
|---|---|---|
| Core-task success (10 tasks, `design.md` §13) | ≥ 90% | Moderated usability tests, 5 users per persona per round |
| Crash-free sessions | ≥ 99.7% | Opt-in crash reports + store vitals |
| AI subtitle accuracy (clean speech, top-10 languages) | WER ≤ 15% (target; set per language after benchmarking) | Nightly eval harness (FLEURS/Common Voice-class sets) |
| AI translation quality | COMET/BLEU thresholds per language pair, set after model selection | Eval harness + human spot checks |
| AI speed | Ahead-of-time ≥ 2× realtime on reference mid-range laptop | CI benchmark device |
| Perf budgets (NFR-01..07) | Met on ≥ 95% of the reference device matrix | Automated benchmark suite |
| Store rating | ≥ 4.5 average | Stores |
| Opt-in 30-day retention | Calibrate after R1 (no target until baseline exists) | Opt-in analytics |
| Upstream mergeability | NFR-15 | Git statistics in CI |
| Security | 0 critical vulns open > 14 days | Tracker |

---

## 11. Assumptions, dependencies, open questions

**Assumptions**
- **A1** Your clone includes (or you will add) upstream `videolan/vlc` (master / libvlc 4), and you will also fork the Android and Apple app repos. *Confirm which repositories you actually cloned.*
- **A2** Team of ~8–12 engineers across core/rendering, UI, mobile, AI/ML, build/release, security/QA, backend, design.
- **A3** Upstream libvlc 4 and QML UI keep maturing during 2027.

**Dependencies:** FFmpeg, libplacebo, libass, dav1d/dav2d, Qt 6, whisper.cpp/ONNX Runtime-class runtimes, platform SDKs/stores, model licenses.

**Open questions**
1. **Name and brand** — final name, logo, domain (cannot use VLC/cone).
2. **License path** — stay GPLv2+ for the app (simplest); how to handle Apple App Store terms.
3. **Hosted services** — who runs and pays for the optional sync server, metadata proxy and model CDN?
4. **Upstream strategy** — upstream features aggressively, or maintain a long-lived fork?
5. **Funding/sustainability** — donations, sponsorship, grants, paid support?
6. **Disc decryption** — ship, make optional download, or exclude (jurisdiction-dependent)?

---

## 12. Legal, licensing and compliance (not legal advice — engage counsel before release)

- **Trademarks:** VideoLAN, VLC, VLC media player and x264 are trademarks owned by VideoLAN [S18]. A modified fork should ship under its **own name, icon and domain**, avoid implying endorsement, and describe the relationship factually ("based on libVLC"). Ask VideoLAN if you want to use their marks.
- **Source licenses:** VideoLAN publishes its projects under **GPL v2 or later**, with VLC itself under GPL v2; the engine libraries are **LGPL v2.1+** (verify each `COPYING` file in your clone) [S18]. A distributed derivative must offer corresponding source under a compatible license, keep copyright notices, and document changes.
- **App stores:** Some stores' terms conflict with GPL obligations (historically the Apple App Store). Plan the iOS/tvOS route with counsel; upstream's own App Store arrangement is a useful reference (verify).
- **Codec/patent exposure:** most MPEG-family codecs are patent-encumbered in some countries and the *user/distributor* may owe royalties [S18]. Prefer OS-provided decoders on Apple/Android/Windows; get advice on HEVC/AAC/AC-3/DTS distribution. **Dolby Vision, Atmos and DTS** also carry trademark/licensing terms — confirm before using their names/logos or shipping passthrough marketing.
- **AI model licenses:** audit every model's weights license before shipping. Some popular translation models are non-commercial only (e.g., NLLB-200 weights) — pick permissively licensed alternatives or confirm terms. Record provenance in a model manifest.
- **Privacy law:** GDPR/CCPA for any account/sync/server component; COPPA-style rules for kids features; data minimization and export/delete endpoints.
- **Content rules:** no piracy features; DRM circumvention is illegal in many jurisdictions; disc-decryption libraries need a jurisdiction-aware decision.
- **Accessibility regulation:** the EU Accessibility Act and similar rules may apply to consumer media apps — treat WCAG 2.2 AA as a legal as well as UX requirement.
- **Export controls:** encryption in sync/updates — confirm classification before distribution.

---

## 13. Risks and mitigations

| # | Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|---|
| 1 | Merge burden vs upstream grows unmanageable | High | High | Out-of-tree modules, weekly rebase, upstream-first policy, NFR-15 gate |
| 2 | Upstream 4.0 desktop stays unstable or delayed | Medium | High | Feature-flag new stack; keep a 3.0.x-compatible fallback branch for critical fixes |
| 3 | AI too slow on low-end hardware | High | Medium | Model tiers, ahead-of-time mode, graceful "not available" UX |
| 4 | Trademark/licence/patent problems | Medium | High | Legal review in Phase 0; rebrand early; OS decoders |
| 5 | HDR/DV fragmentation across OS/displays | High | Medium | libplacebo-based pipeline, reference lab, per-display profiles, safe fallbacks |
| 6 | Scope creep | High | High | P-levels, phase gates, "no new P0 after R1 plan lock" |
| 7 | Security regressions from new features | Medium | High | Rust, fuzzing, sandboxing, extension permissions |
| 8 | Store policy blocks (GPL, helper binaries, background AI) | Medium | Medium | Separate store/direct builds; policy review per store |
| 9 | Team capacity/sustainability | Medium | High | Modular roadmap, contributor docs, sponsorship plan |
| 10 | Hosting cost/abuse of optional services | Medium | Medium | Self-hostable by design; rate limits; no mandatory cloud |

---

## 14. Sources and glossary

### Sources (accessed 2026-11-13; paraphrased, not quoted)
- **[S1]** VLC 3.0.23 release notes — https://jbkempf.com/blog/2026/vlc-3.0.23/
- **[S2]** VLC for Vega OS (first VLC 4.0 in production, libvlc 4 + QML) — https://jbkempf.com/blog/2026/vlc-vegaos/
- **[S3]** dav2d / AV2 decoder announcement — https://jbkempf.com/blog/2026/dav2d/
- **[S4]** VLC 4.0 public beta for iPhone/iPad/Apple TV (iphone-ticker.de, 2 Jul 2026, incl. reader comments) — https://www.iphone-ticker.de/vlc-4-0-fuer-iphone-und-ipad-startet-als-oeffentliche-beta-280780/
- **[S5]** VLC offline AI subtitles demo (OMG! Ubuntu) — https://www.omgubuntu.co.uk/2025/01/vlc-demo-ai-real-time-subtitles-for-any-video
- **[S6]** VLC 6 billion downloads + AI subtitles (TechSpot) — https://www.techspot.com/news/106279-vlc-celebrates-6-billion-downloads-teases-ai-generated.html
- **[S7]** VideoLAN reviews (G2) — https://www.g2.com/products/videolan
- **[S8]** Seek-bar thumbnail request — https://trac.videolan.org/vlc/ticket/1251 and https://forum.videolan.org/viewtopic.php?p=516664
- **[S9]** "VLC doesn't remember last session" — https://forum.videolan.org/viewtopic.php?p=294725
- **[S10]** Full-screen seek bar / click-to-pause threads — https://forum.videolan.org/viewtopic.php?p=306940 , https://forum.videolan.org/viewtopic.php?p=424517
- **[S11]** Audio waveform progress bar request — https://forum.videolan.org/viewtopic.php?p=535991
- **[S12]** HDR/Dolby Vision on Mac players (MacRumors forum) — https://spy.macrumors.com/threads/its-2023-still-no-working-hdr-video-players-iina-optimus-movist-all-fail.2380543/page-3
- **[S13]** "Why I switched from VLC to mpv" (HDR→SDR, scaling) — https://forum.makemkv.com/forum/viewtopic.php?p=152283
- **[S14]** VLC DV/HDR10+ reproduction report (Emby forum) — https://emby.media/community/topic/143487-tone-mapping-doesnt-work-with-dolby-vision-correct
- **[S15]** mpv 0.42 release (DVD/Blu-ray menus, Wayland color management) — https://linuxiac.com/mpv-0-42-released-with-dvd-and-blu-ray-menus-better-hdr-support/
- **[S16]** Wayland color-management/HDR protocol merged — https://www.gamingonlinux.com/2025/02/wayland-colour-management-and-hdr-protocol-finally-merged/page=1/
- **[S17]** libplacebo release notes (Dolby Vision RPU parsing, HDR10+ metadata) — https://code.videolan.org/haasn/libplacebo/-/tags
- **[S18]** VideoLAN intellectual property / license / trademarks — https://wiki.videolan.org/Intellectual_Property
- **[S19]** VLC for Android 3.6 release notes — https://www.apkmirror.com/apk/videolabs/vlc/vlc-for-android-3-6-4-beta-4-release/
- **[S20]** VLC 3.0.23 and AV2 demo coverage (Habr) — https://habr.com/ru/post/984022
- **[S21]** VLC alternatives overview (vendor blog — low weight) — https://recorder.easeus.com/screen-recording-tips/vlc-alternatives-for-mac.html
- **[S22]** r/linux thread on VLC AI subtitles (Haruna seek thumbnails), Jan 2025 — https://lr.in.psf.lt/r/linux/comments/1i0k6ib/vlc_media_player_will_soon_offer_aigenerated/m6yjh8a/?context=3
- **[S23]** "VLC had smart skipping but why removed?" — https://forum.videolan.org/viewtopic.php?p=537970

### Glossary
**ABR** adaptive bitrate · **DV** Dolby Vision · **EDR** extended dynamic range (Apple) · **FEL/MEL** full/minimal enhancement layer · **HLG** hybrid log-gamma · **libVLC** VLC's embeddable engine · **QML** Qt's declarative UI language · **SMTC** System Media Transport Controls (Windows) · **MPRIS** Linux media-player control interface · **WER** word error rate · **VAD** voice activity detection.
