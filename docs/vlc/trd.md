# Technical Requirements Document (TRD)

| | |
|---|---|
| **Product (working name)** | Aurora Player — placeholder codename (see `prd.md` §12) |
| **Document version** | 0.1 — draft for engineering review |
| **Date** | 2026-11-13 |
| **Implements** | `prd.md` requirement IDs (`FR-*`, `NFR-*`) — referenced inline as *(FR-xxx)* |
| **Companion docs** | `prd.md` (what/why), `design.md` (UX/UI) |
| **Status of claims** | Items marked **(verify)** depend on the state of your clone or on upstream and must be checked in Phase 0 before work starts |

---

## 1. Purpose and scope

This document defines **how** Aurora Player is built on top of the VLC codebase: architecture decisions, subsystem designs, build/packaging for every target OS, security, testing, performance budgets and the technical risks to burn down first. It does not repeat product rationale (see PRD).

**Out of scope:** DRM streaming, a video editor, mandatory cloud services.

---

## 2. Baseline analysis: what we are forking

### 2.1 Upstream components (state as of Nov 2026, from public sources)

| Component | Status | Implication |
|---|---|---|
| **VLC 3.0.x** (Vetinari) | Maintenance branch; 3.0.23 shipped around end-2025; preparing for Qt 6, FFmpeg 8, newer libplacebo [S1] | Stable but API/UI frozen; not the place for big new features |
| **libvlc 4 / `master`** | Unreleased on desktop; shipping in pre-release on Vega OS (4.0.0-alpha) and iOS/tvOS beta [S2][S4]; new **QML/Qt 6** interface; libplacebo/Vulkan video output | **Build on this** |
| **VLC for Android** (Kotlin app + `libvlcjni`) | 3.7.x current [S19] | Fork; migrate to libvlc 4 bindings when stable **(verify)** |
| **VLC for iOS/tvOS + VLCKit** | 4.0 public beta (HDR, spatial audio, PiP, kids mode) [S4] | Fork for Tier 2 |
| **Languages / licenses** | Core in C, C++ and assembly [S2]; VLC app GPLv2+, libs LGPLv2.1+ [S18] **(verify per-file `COPYING`)** | New code must be license-compatible |
| **Port pattern** | Vega OS port needed only: a Qt platform plugin, a video decoder, an audio output (done in < 2 months) [S2] | Porting to new OSes is cheap if we keep the same layering |

> **Assumption A1:** you cloned upstream `videolan/vlc`. The Android and Apple apps live in **separate upstream repositories** that you also need to fork **(verify names in your environment)**. If you cloned a different repo, the ADRs below still apply but the layout in §5.1 changes.

### 2.2 Baseline pipeline (conceptual)

`access (file/network)` → `demux` → `decoder (SW/HW)` → `video filters / audio filters` → `video output / audio output`, with subtitles (`spu`) rendered alongside, a clock/synchronization layer, and a **module (plugin) system** for almost everything. This plugin boundary is our main extension point.

---

## 3. Architecture decisions (ADRs)

| ID | Decision | Rationale | Trade-off / mitigation |
|---|---|---|---|
| **ADR-01** | **Base branch = upstream `master` (libvlc 4)** for desktop/TV; mobile apps fork current app repos and migrate to libvlc 4 | Avoids rebuilding on a frozen branch; shares QML + libplacebo investment | 4.0 desktop not final → feature flags + spike S2; keep a 3.0.x fallback branch for critical fixes |
| **ADR-02** | **Keep the C core; add features as out-of-tree modules** (C/C++ and **Rust** behind a C ABI) | Keeps upstream diffs small (NFR-15); Rust for new parsers/services (FR-SEC-03) | Needs Rust toolchain in contrib/build images **(verify build integration)** |
| **ADR-03** | **UI strategy:** Windows/Linux/TV = shared **QML (Qt 6)**; **macOS = QML with native adapters** unless upstream's native Cocoa UI proves clearly better **(verify upstream direction)**; **Android = native Kotlin/Compose**; **iOS/tvOS = SwiftUI/UIKit over VLCKit**; all share **design tokens** | One QML codebase proves out on TV and desktop [S2]; native mobile shells match store expectations and platform APIs | QML on macOS may feel non-native → platform adapter layer (menu bar, titlebar, PiP, Now Playing); spike S7 |
| **ADR-04** | **Video output: libplacebo, Vulkan-first**, with D3D11 (Windows), Metal/EDR (Apple), GLES (legacy/TV) fallbacks | libplacebo carries mature tone mapping, Dolby Vision RPU handling and HDR10+ metadata support [S17] | GPU driver variance → capability probe + safe SDR fallback |
| **ADR-05** | **AI runtime abstraction** (`ai/` module) with backends: CPU (AVX2/NEON), Vulkan, Metal/CoreML, DirectML/WinML, NNAPI/LiteRT, optional CUDA | Same feature set across heterogeneous hardware | More test matrix; capability-based model selection (§4.3) |
| **ADR-06** | **Sync = local-first, E2EE, event-log with HLC timestamps**; optional self-hostable Rust server **or** user's WebDAV/Nextcloud/Drive folder | Privacy requirement; no mandatory cloud (PRD N4) | Server optional; conflict rules kept simple (LWW per field) |
| **ADR-07** | **Build: follow upstream build system and contrib mechanism**; add a **superbuild/umbrella repo** with per-platform scripts and containers | Reuses upstream cross-build knowledge; avoids a parallel build system | Track upstream build changes (e.g., any Meson transition **(verify)**) |
| **ADR-08** | **Repo model:** umbrella repo + forks as submodules + **patch discipline** (§5.1) | Keeps rebases tractable | Requires CI gate on diff size |
| **ADR-09** | **Process model:** UI/core process + optional **untrusted-media worker** + **AI worker** + sandboxed **extractor helper** | Crash/exploit isolation; AI load isolation | Zero-copy frame sharing across processes is hard → spike S4, phased rollout |
| **ADR-10** | **Extensions:** sandboxed **WASM** with a capability-based host API + **Lua compatibility** layer for existing VLC scripts | Safe third-party code; backward compatibility | Two runtimes to maintain; Lua off by default on mobile |

---

## 4. System architecture and subsystem designs

### 4.1 Layered view

```
┌───────────────────────────────────────────────────────────────────────────┐
│ SHELLS   QML desktop/TV │ Android (Kotlin/Compose) │ iOS/tvOS (SwiftUI)   │
│          shared design tokens · platform adapters (menus, PiP, media ctrl)│
├───────────────────────────────────────────────────────────────────────────┤
│ APP SERVICES  Library (medialibrary/SQLite) · Sync client · Metadata      │
│ providers · Model manager · Updater · Extension host · Remote/HTTP API    │
├───────────────────────────────────────────────────────────────────────────┤
│ libvlc 4 public C API (+ experimental aurora_* extensions) · bindings     │
├───────────────────────────────────────────────────────────────────────────┤
│ libvlccore: input → demux → decode → filter → vout / aout / spu           │
│ Upstream modules: access, demux, codec, video_output (libplacebo, D3D11…) │
│ NEW modules: ai_stt · ai_translate · ai_upscale · thumbs_index ·          │
│              skip_markers · sandbox_host · cast_airplay · sync_bridge     │
├───────────────────────────────────────────────────────────────────────────┤
│ NATIVE DEPS (contribs): FFmpeg · dav1d · dav2d(exp) · libass · libplacebo │
│ libdovi(RPU) · whisper.cpp(ggml) · ONNX Runtime · taglib · SQLite · …     │
└───────────────────────────────────────────────────────────────────────────┘
```

### 4.2 Process model (target at R3)

```
 ┌────────────────────────┐ IPC (shared mem + control channel)
 │ MAIN: UI + core        │◄──────────────┐
 │ local files, trusted   │               │
 └──────┬─────────────────┘               │
        │ spawns                          │
 ┌──────▼──────────┐ ┌─────────────────┐ ┌▼───────────────┐ ┌──────────────┐
 │ MEDIA WORKER    │ │ AI WORKER       │ │ EXTRACTOR HELPER│ │ EXT HOST     │
 │ network demux + │ │ STT/translate/  │ │ (yt-dlp-style)  │ │ WASM plugins │
 │ decode (sandbox)│ │ upscale models  │ │ sandboxed, no FS│ │ capability   │
 └─────────────────┘ └─────────────────┘ └─────────────────┘ └──────────────┘
```
Rollout: R1 hardening + fuzzing in-process → R2 AI worker out-of-process → R3 media worker + OS sandbox profiles (FR-SEC-05).

### 4.3 Video pipeline, HDR and Dolby Vision (FR-VID-01..08)

**Pipeline:** decode → zero-copy surface import → color conversion → **tone mapping / gamut mapping** (libplacebo) → scaling (user-selected) → debanding / grain / dithering → present with the correct swapchain color space.

| Platform | Presentation path | Notes |
|---|---|---|
| Windows | D3D11/Vulkan swapchain with HDR10 (PQ/BT.2020) or scRGB; detect Windows HDR toggle | Auto-switch; SDR fallback when HDR off |
| macOS / iOS / tvOS | Metal layer with **EDR** (extended dynamic range) | Per-display headroom query |
| Linux | **Wayland `color-management-v1`** (supported by recent GNOME and KDE compositors; mpv already uses it) [S15][S16]; DRM/KMS direct path as stretch; X11 = SDR with tone mapping | Capability probe at startup |
| Android | Display HDR capabilities + MediaCodec HDR passthrough | Device-dependent |

**Dolby Vision / HDR10+:** parse DV RPU and HDR10+ dynamic metadata (libplacebo added DV RPU parsing and HDR10+ metadata handling [S17]); render P5 via reshaping, P8.x via base layer + RPU; **P7 FEL = base-layer fallback (best effort)**. Never display wrong colors: if a stream can't be mapped correctly, fall back to HDR10/SDR tone mapping and log it (PRD R5).
**Tone-mapping UI:** expose algorithms + peak detection; "compare on this frame" renders 2–3 variants side by side (FR-VID-03).
**Tests:** HDR/DV test patterns, golden-image comparison in ΔEITP with tolerance, reference-display spot checks.

### 4.4 Upscaling (FR-AI-04, FR-VID-04)

| Tier | Method | Where |
|---|---|---|
| T0 | Bilinear/bicubic/Lanczos/EWA | all |
| T1 | FSR-class spatial upscaling (compute shaders) | all GPUs |
| T2 | Small CNN shader packs (mpv-style user shaders; e.g., Anime4K-class, FSRCNNX-class) via libplacebo hooks | Vulkan/D3D11 |
| T3 | Vendor/OS upscalers: NVIDIA RTX VSR (Windows, if kept from upstream **(verify)**), Apple MetalFX spatial | per platform |
| T4 | Neural SR via ONNX Runtime on DirectML/CoreML/NNAPI | NPU/GPU-capable devices |

**Selection:** capability probe + 2-second micro-benchmark on first use; **budget rule:** per-frame processing ≤ 70% of frame interval, otherwise auto-downgrade one tier and show a non-blocking notice. Thermal/battery guard pauses T3/T4.

### 4.5 AI subtitle and translation pipeline (FR-AI-01..03)

```
demux ─► audio decoder ─► tap: independent 16 kHz mono decode branch
                              │
                  VAD (Silero-class) ─► chunker (≤30 s, 1 s overlap)
                              │
          ASR: whisper.cpp-class, quantized (tiny/base/small/turbo)
                              │ words + timestamps
              segmenter: ≤2 lines, ≤42 chars/line, reading-speed cap
                              │
              ┌───────────────┴───────────────┐
      translation engine              sidecar writer (.srt/.vtt)
              │                       keyed by content hash (cache)
 SPU "virtual ES" ─► libass/text renderer ─► video overlay
```

- **Modes:** *Ahead-of-time* (background when idle/charging; resumable; cached) and *Live* (decode audio ahead of playback with a 20–60 s pre-roll; if real-time factor < 1, show "preparing" and drop to a smaller model).
- **Model selection:** device-class table (CPU features, RAM, GPU/NPU) → default model/quantization; user override in the model manager. Concrete real-time factors are **TBD from spike S1** — do not publish numbers before measuring.
- **Language handling:** automatic language ID; manual override; limited code-switching.
- **Translation:** pluggable engines — small MT models (Marian/CTranslate2-class), larger multilingual MT, or a small quantized LLM on capable devices; pivot via English when no direct pair exists. **Audit each model's license** (some popular weights are non-commercial) (PRD §12).
- **Quality UX:** "AI-generated" label; user edits saved to the sidecar; optional low-confidence highlighting; profanity-mask option.
- **Privacy:** audio never leaves the device; models downloaded from a **signed manifest with pinned hashes**; cache LRU quota (default 5 GB).
- **Resource control:** runs in the AI worker; pauses on battery saver/thermal throttle; avoids GPU use while decoding 4K HDR (falls back to CPU/NPU).
- **Evaluation harness (CI nightly):** WER on public multilingual speech sets, caption reading-speed stats, latency p50/p95, translation COMET/BLEU on fixed samples; regression thresholds block releases.

### 4.6 Seek thumbnails and indexing (FR-UX-02, FR-UX-10)

- **Index service** builds a **sprite sheet** per media (adaptive interval, e.g., denser for short clips; 160×90–320×180; WebP/AVIF/JPEG), stored in a cache keyed by content hash. Uses HW decode at low priority; pauses on battery saver.
- **Network sources:** use HLS/DASH thumbnail or I-frame tracks when present; otherwise on-demand keyframe fetch with rate limits; never block playback.
- **Audio waveform:** computed from the same decode pass for audio files; optional for video.
- **Interface:** `thumbs_index` exposes lookups by timestamp to UI shells; upstream already has thumbnailing infrastructure used by the media library **(verify and reuse)**.

### 4.7 Media library (FR-LIB-01..08)

- Extend upstream's SQLite-based media library: tables for `playback_state`, `markers` (intro/credits/bookmarks), `external_ids`, `thumb_sprites`, `ai_assets` (transcripts), `profiles`.
- **Folder view:** virtual tree over the folder entity (PRD R8); watcher services per OS (inotify, FSEvents, ReadDirectoryChangesW, Android MediaStore/SAF observers).
- **Scrapers:** provider interface (Rust service) with HTTP cache, rate limiting, offline fallback; filename parser for seasons/episodes; NFO import; **opt-in only**.
- **Migrations:** numbered, forward-only with automatic pre-migration backup; full JSON export/import (FR-SYNC-05).

### 4.8 Sync (FR-SYNC-01..05)

- **Data model:** append-only event log per entity (progress, favorites, playlists, settings) with **hybrid logical clocks**; merge = last-writer-wins per field; tombstones for deletes.
- **Transports:** (A) **Aurora Sync server** — a single Rust binary (REST + WebSocket, SQLite/Postgres, Docker image); (B) **folder sync** over WebDAV/Nextcloud/Drive using encrypted blobs.
- **Crypto:** libsodium; passphrase → Argon2id → master key; per-device keys approved by QR; **E2EE payloads** (server sees ciphertext and sizes only); recovery key.
- **Media identity across devices:** content fingerprint (hash of head/tail bytes + size + duration), not filenames.
- **Compliance:** export/delete endpoints; minimal metadata retention.

### 4.9 Casting, remote control and sharing (FR-NET-03, -07, -08)

- **Chromecast & DLNA:** reuse upstream renderer discovery (mDNS/UPnP) and add a local HTTP server with on-demand remux/transcode, sidecar subtitles and track selection.
- **AirPlay sender:** library selection and licensing = spike S5.
- **Remote/HTTP API:** **disabled by default**; HTTPS with pairing code/QR (the Vega OS port uses a similar HTTPS + code + QR sharing flow [S2]); token auth, strict CORS, rate limits; MPRIS (Linux), SMTC (Windows), Now Playing (Apple), MediaSession (Android).
- **Wi-Fi share/upload server** on all platforms (parity with iOS; gap on Android per PRD R8).

### 4.10 Streaming helper (FR-NET-05)

Optional external **extractor helper** (yt-dlp-compatible) shipped separately: runs in a sandbox with no filesystem access beyond its cache, signed updates on its own channel, explicit user consent, honoring site terms; excluded from store builds where policy requires.

### 4.11 Extension host (FR-EXT-02)

- **WASM runtime** (e.g., a Cranelift-based engine) with a host API defined via interface types: playback control, UI panels, allow-listed HTTP, scoped storage.
- **Lua compatibility** for existing VLC playlist/extension/interface scripts, behind the same permission model; disabled by default on iOS/Android/TV.
- **Signed registry**, permission prompts at install, revocation/kill-switch, per-extension resource limits.

### 4.12 Platform integration layer (FR-PLAT-*)

A single `platform/` abstraction with per-OS implementations:

| Capability | Windows | macOS/iOS | Linux | Android |
|---|---|---|---|---|
| Media controls | SMTC | MPNowPlayingInfoCenter / Remote Command | MPRIS (D-Bus) | MediaSession |
| Sleep inhibit | SetThreadExecutionState | IOPMAssertion / idle timer | systemd-logind / portal | WakeLock / keep-screen-on |
| Display control | DXGI/Advanced Color | CAMetalLayer EDR | Wayland protocols / DRM | Display modes API |
| File access | Win32 + MSIX broker | Security-scoped bookmarks | XDG portals | Storage Access Framework |
| Secrets | Credential Manager | Keychain | libsecret/portal | Android Keystore |
| Updates | MSIX/AppInstaller or signed updater | Signed updater (Sparkle-class) | Flatpak/Snap/distro | Play / sideload checker |

---

## 5. Build, CI/CD and packaging

### 5.1 Repository layout and fork policy

```
aurora/                      umbrella repo (superbuild)
├─ upstream/vlc/             submodule: your fork of videolan/vlc (tracks master)
├─ upstream/vlc-android/     fork of the Android app (+ libvlc JNI bindings)
├─ upstream/vlc-ios/         fork of the iOS/tvOS app + VLCKit
├─ modules/                  out-of-tree libvlc modules (C/C++/Rust)
├─ crates/                   Rust: sync-client, model-manager, nfo, markers, ext-host
├─ ui/qml/                   shared QML design system + platform adapters
├─ android/ apple/           native shells
├─ server/                   optional sync server + metadata proxy
├─ ml/                       model manifests, conversion scripts, eval harness
├─ packaging/                msix/msi · dmg/pkg · flatpak · appimage · deb/rpm · snap · aab/apk
├─ ci/                       pipelines, toolchain container images
├─ tests/                    corpus manifests, golden tests, benchmarks
└─ docs/                     PRD, TRD, design, ADRs
```

**Fork policy:** `upstream-mirror` (fast-forward only) → `aurora/main` (rebased weekly with `git rerere`); every patch inside upstream trees is tagged `AUR-<id>` and tracked; CI fails if the in-tree diff exceeds an agreed budget (NFR-15); contribute generic fixes upstream first.

### 5.2 Build matrix

| Target | Arch | Toolchain (initial plan) | Artifacts |
|---|---|---|---|
| **Windows** | x64, ARM64 | Cross-compile from Linux containers with a mingw-w64/LLVM toolchain as upstream does **(verify)**; Qt 6 | MSIX, MSI, portable ZIP; Authenticode-signed |
| **macOS** | arm64 + x86_64 (universal) | Xcode/clang; Qt 6; deployment target matched to upstream **(verify)** | Notarized DMG/PKG + updater feed |
| **Linux** | x86_64, aarch64 | Clang/GCC in pinned containers; Qt 6 from Flatpak KDE runtime | Flatpak, AppImage, .deb, .rpm, Snap |
| **Android** | arm64-v8a, armeabi-v7a, x86_64 | Current NDK LTS, Gradle/AGP, R8, baseline profiles | **AAB** (Play), **universal APK + per-ABI APKs**; **native libs must meet Google Play's 16 KB page-size requirement (verify current policy)** |
| **iOS/iPadOS/tvOS** | arm64 | Xcode; XCFramework for libvlc/VLCKit | TestFlight / App Store |
| **Vega OS** (Tier 2) | ARMv7/ARM64 | Amazon SDK + Qt platform plugin (pattern proven upstream [S2]) | Amazon Appstore package |
| **Web** (Tier 3) | wasm32 | Emscripten | experimental |

**About the "APK":** only the Android row produces APKs. All other OSes build from the same engine/UI sources but ship as their own installers.

### 5.3 CI/CD

- **Runners:** hosted Linux for most; self-hosted macOS (signing/notarization) and GPU-equipped runners for rendering/AI tests; device farm for Android/iOS.
- **Contribs/third-party:** build per target triple with a cache keyed by (triple, recipe hash); sccache/ccache; reproducible containers.
- **PR gates:** build all Tier-1 targets; unit tests; lints (clang-tidy, clippy, ktlint, swiftlint); license scan (REUSE/ScanCode-class); fuzz smoke; perf smoke vs baseline.
- **Nightly:** full matrix, full fuzzing, AI evaluation, soak tests, upstream-rebase dry run.
- **Release pipeline:** tag → build → sign (Authenticode / Developer ID + notarization / Android signing) → **SBOM (CycloneDX)** → **SLSA-style provenance** → publish to channel (nightly/beta/stable) → **staged rollout 1% → 10% → 50% → 100% with automatic halt on crash-rate regression**.
- **Versioning:** SemVer for the app; libvlc ABI/API versioned via soname; experimental `aurora_*` APIs marked unstable until R3.

---

## 6. Security architecture (FR-SEC-01..07)

### 6.1 Threat model (summary)

| Threat | Vector | Controls |
|---|---|---|
| Malicious media file | Demuxer/decoder/subtitle parser bugs (subtitle/caption parsing is a known bug-dense area [S1]) | Fuzzing, Rust for new parsers, hardening flags, process sandbox (R3) |
| Malicious network server | Manifests, RTSP/HLS, redirects, huge payloads | Media worker sandbox, size/time limits, TLS validation, no auto-follow to local network without prompt |
| Update tampering / MITM | Update channel | Signed metadata (TUF-style or platform-native signing), pinned keys, rollback protection |
| Malicious extension | Plugin code | WASM sandbox, capability grants, signed registry, kill-switch |
| Sync server compromise | Server breach | E2EE; server holds ciphertext only |
| Model tampering | Model download | Signed manifest, pinned hashes, size limits |
| Local API abuse | HTTP control API / share server | Off by default, HTTPS + pairing, token auth, CORS lockdown, rate limits |
| Privacy leakage | Telemetry/crash reports | Opt-in, payload preview, no third-party SDKs |

### 6.2 Engineering controls

- **Compiler/OS hardening:** fortify, stack protectors, PIE/ASLR, RELRO, CFI where supported, CET/shadow stack, macOS hardened runtime, Windows control-flow guard equivalents available in the chosen toolchain **(verify)**.
- **Fuzzing:** libFuzzer/AFL++ harnesses for every demuxer, subtitle/caption parser, playlist (M3U/XSPF/PLS), manifest (HLS/DASH), cover-art/image decoders, NFO/metadata parsers; continuous fuzzing infrastructure; corpus checked in; crash triage SLA.
- **Memory safety:** new components in Rust; `forbid(unsafe_code)` where feasible; `cargo-deny`/`cargo-vet` for supply chain; reviewed C ABI boundary generated with cbindgen.
- **Sandboxing:** Linux Landlock + seccomp-bpf (and Flatpak portals); macOS App Sandbox + XPC services; Windows AppContainer/low-integrity worker; Android `isolatedProcess` services where feasible **(verify)**.
- **Supply chain:** pinned dependencies, reproducible builds, SBOM, provenance attestations, two-person release approval.
- **Vulnerability management:** `SECURITY.md`, coordinated disclosure, optional bounty, critical fix ≤ 14 days (NFR-10).

---

## 7. Data, privacy and telemetry

| Store | Tech | Notes |
|---|---|---|
| Library DB | SQLite (WAL), numbered migrations | Auto-backup before migration |
| Settings | Structured file + schema versioning; **importer for upstream `vlcrc`** (FR-UX-08) | Per-profile overrides |
| Caches | Thumbnails, AI assets, metadata | LRU quotas; one-click clear |
| Secrets | OS keystore (Credential Manager, Keychain, libsecret/portal, Android Keystore) | Never in plain config |
| Telemetry | **Off by default**; opt-in crash/diagnostic reports (Crashpad/Breakpad-class on desktop, native crash handler on Android) with payload preview; self-hosted symbolication; 90-day retention | No third-party analytics SDKs; FOSS build variant has no proprietary blobs |

---

## 8. APIs, ABI and bindings (FR-EXT-01, -04)

- **libvlc 4 additions (experimental until R3):** AI subtitle control (enable/disable, model, language, callbacks for generated segments), thumbnail sprite access, HDR mode/tone-map selection, marker (intro/credits) read/write, renderer/cast selection extensions, events for sync/library changes.
- **Bindings:** generated from headers — Kotlin/Java (JNI), Swift (VLCKit), C#/.NET, Python, Rust (`aurora-sys` + safe wrapper).
- **CLI/IPC:** JSON IPC over local socket/named pipe for scripting; HTTP API as in §4.9.
- **Compatibility:** common upstream command-line flags supported via a mapping layer.

---

## 9. Migration and coexistence

- **Side-by-side install:** distinct app IDs (e.g., reverse-DNS under your own domain), bundle IDs, data directories and file-association handling (FR-DIST-05). On Android you must use a new `applicationId` (it cannot replace the upstream app).
- **Importers:** upstream settings, playlists (XSPF/M3U), library database where possible.
- **Scripts:** Lua extension compatibility layer with permission prompts.

---

## 10. Testing and quality strategy

| Layer | What | Tooling (examples) |
|---|---|---|
| Unit | Core utilities, Rust crates, UI view-models | ctest/check, `cargo test`, JUnit, XCTest |
| Integration | Golden frame hashes vs a reference decoder (FATE-style) for the codec corpus; seek stress; A/V-sync clapper clips; network-protocol fixtures | Custom harness + FFmpeg for reference |
| Fuzz | See §6.2 | libFuzzer/AFL++, continuous fuzzing |
| Performance | Startup, first-frame, seek, dropped frames, CPU/GPU/power, memory; AI real-time factor | Scripted benchmarks on a **reference device lab** |
| HDR/color | Test patterns, golden images in ΔEITP, colorimeter spot checks | libplacebo-based comparison tool |
| UI | Qt Quick Test, Espresso/Compose tests, XCUITest; screenshot diffs across themes/locales/RTL | CI emulators + device farm |
| Accessibility | Automated checks + scripted screen-reader runs (NVDA/Narrator, VoiceOver, TalkBack, Orca); keyboard-only passes | Accessibility Insights-class tools |
| Compatibility | OS/GPU/device matrix | Device farm + lab |
| Soak/reliability | 72-hour loop playback; library churn; sleep/wake; display hot-plug | Automated rigs |
| Upgrade | DB/schema migrations; settings import; updater rollback | Fixture profiles |
| AI quality | WER/COMET regression thresholds | Nightly eval harness |

**Reference matrix (initial):** low-end phone (≤ 4 GB RAM), mid-range and flagship phones; Windows laptops with Intel iGPU, AMD APU, NVIDIA dGPU and an ARM64 laptop; Intel and Apple-silicon Macs; Linux on Intel/AMD/NVIDIA under GNOME and KDE (Wayland) plus a handheld; Android TV, Fire TV and (when available) Vega OS stick.
**Corpus:** public-domain/CC-licensed films, codec conformance streams, HDR10/HLG/HDR10+/DV samples with confirmed redistribution rights, subtitle torture suites, malformed-file sets.

---

## 11. Performance and resource budgets

| Subsystem | Budget |
|---|---|
| UI frame time | ≤ 16.6 ms at 60 Hz (≤ 8 ms at 120 Hz); no jank during 4K playback |
| Core (NFR-01..07) | As in `prd.md` §8 |
| AI worker memory | Model size + ≤ 300 MB working set |
| Thumbnail indexer | ≤ 1 core at low priority; paused on battery saver/thermal throttle |
| Library scan | UI never blocked; incremental batches |
| Upscaling | ≤ 70% of frame interval (auto-downgrade) |
| Binary size | Android per-ABI APK ≤ 60 MB; desktop installer ≤ 150 MB (models excluded) |

---

## 12. Work breakdown (T-shirt sizes) and squads

| Workstream | Size | Phase | Key skills |
|---|---|---|---|
| Rebrand, legal hygiene, umbrella repo, CI skeleton | M | P0 | Release eng, legal liaison |
| Upstream-sync tooling and patch policy | S | P0 | Git/CI |
| QML design system + shell (desktop/TV) | L | R1 | Qt/QML, design systems |
| Seek thumbnails + index service | M | R1 | C++, GPU/decoding |
| Library: folders, continue watching, markers | M | R1 | C++/SQLite |
| HDR10/HLG + tone mapping + platform paths | L | R1 | Graphics, Vulkan/D3D/Metal |
| Dolby Vision / HDR10+ | L | R2 | Graphics, color science |
| AI subtitles + model manager | L | R2 | ML engineering, audio, C++/Rust |
| Translation engine(s) | L | R2 | ML/NLP |
| Upscaling tiers | L | R2 | Graphics/ML |
| Sync client + server | XL | R2 | Rust, crypto |
| Casting + remote API + share server | L | R2 | Networking |
| Android shell on libvlc 4 | L | R1–R2 | Kotlin, NDK |
| Apple shells (iOS/tvOS) | L | R3 | Swift |
| Extension host (WASM + Lua compat) | L | R3 | Rust, security |
| Process sandboxing (media worker) | XL | R3 | Systems, security |
| Accessibility engineering | M | R1 onward | Platform a11y APIs |
| Security program (fuzzing, SBOM, signing) | L | R1 onward | AppSec |

**Squads:** Core/Rendering · UI · Mobile · AI/ML · Platform/Release · Security/QA · Backend · Design/Research.

---

## 13. Technical risks and spikes (burn down in Phase 0)

| # | Spike | Question | Exit criteria |
|---|---|---|---|
| S1 | Live STT performance | Can whisper.cpp-class models run live on mid-range Android, ARM64 Windows and Intel-iGPU laptops? | Measured real-time factor and WER per device class; model-tier table drafted |
| S2 | libvlc 4 + QML maturity | Does current master build, play 4K HDR HEVC without drops and stay stable on Windows/macOS/Linux? | Playback demo + crash log review per OS; list of blockers |
| S3 | Dolby Vision/HDR10+ rendering | Correct P5/P8 rendering through libplacebo on Vulkan/D3D11 and Apple EDR path? | Reference clips match reference renderer; fallback verified |
| S4 | Out-of-process decode | Can frames cross process boundaries zero-copy fast enough on each OS? | Prototype within 10% of in-process CPU/latency |
| S5 | AirPlay sender | Which library, what license, what reliability? | Decision record |
| S6 | Android libvlc 4 + 16 KB pages | Do bindings and native libs meet current Play requirements? | Passing Play pre-launch checks **(verify policy)** |
| S7 | QML on macOS | Native feel for menus, full screen, PiP, trackpad? | UX review with macOS users; adapter plan |
| S8 | Model licensing audit | Which STT/MT/upscale models can we legally ship and redistribute? | Approved model manifest |
| S9 | Store policy review | GPL vs Apple App Store, helper binaries, background AI on each store | Counsel-reviewed decision per store |
| S10 | Upstream rebase cost | What does 4 weeks of upstream churn cost against our patch queue? | Measured conflict count/hours; patch budget set |

---

## 14. Open technical questions

1. Which exact upstream repos/branches does your clone contain (A1)?
2. Does upstream's macOS 4.0 UI use native Cocoa or the Qt/QML interface **(verify)**?
3. Is there an upstream build-system transition (e.g., to Meson) we should adopt early **(verify)**?
4. Minimum OS versions: align with upstream floors or raise for HDR/AI features?
5. Where do hosted pieces (sync server, metadata proxy, model CDN) live and who funds them?
6. Do we ship Lua extension support on mobile at all (store policy)?

---

## 15. References

**From the 2026-11-13 research pass** (full list with URLs in `prd.md` §14): [S1] VLC 3.0.23 · [S2] VLC for Vega OS (libvlc 4 + QML) · [S4] VLC 4.0 iOS/tvOS beta · [S15][S16] mpv 0.42 and Wayland color management · [S17] libplacebo release notes · [S18] VideoLAN licensing/trademarks · [S19] VLC for Android release notes.

**General technical references (not from that pass; verify versions/licenses when adopting):** whisper.cpp (https://github.com/ggml-org/whisper.cpp) · CTranslate2 (https://github.com/OpenNMT/CTranslate2) · ONNX Runtime (https://onnxruntime.ai) · libass (https://github.com/libass/libass) · dovi_tool / libdovi (https://github.com/quietvoid/dovi_tool) · Anime4K (https://github.com/bloc97/Anime4K) · Sparkle (https://sparkle-project.org) · The Update Framework (https://theupdateframework.io) · CycloneDX (https://cyclonedx.org) · SLSA (https://slsa.dev).
