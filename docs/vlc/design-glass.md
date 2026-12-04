# design-glass.md — Aurora Glass UI

Addendum to `design.md`. **Where the two disagree on look and feel (colors, surfaces, motion), this file wins.** Information architecture, screens, accessibility rules and `prd.md` requirements in `design.md` stay as they are.

| | |
|---|---|
| **Version** | 0.2 — 2026-12-04 |
| **Applies to** | Android app first (what is built now). Sections 11–12 cover the later platforms |
| **Goal** | Replace VLC's flat orange look with a modern "glass" interface: floating translucent controls over rich content, aurora teal/violet accents, springy motion |
| **Rule zero** | The new look must never cost readability, accessibility, battery or smooth playback. Every glass surface has a solid fallback |

---

## 1. What the famous systems teach us (research summary)

Paraphrased from the sources in §14. These are rules to follow, not designs to copy. Do not copy Apple, Microsoft or Google artwork, icons or fonts.

### 1.1 Apple Liquid Glass (iOS/macOS/tvOS 26)
- Glass is a **separate functional layer for controls and navigation that floats above the content**. It lets content show through instead of hiding it.
- It is **not for the content layer itself**. Content backgrounds use ordinary, more opaque materials.
- **Overusing glass on many custom controls distracts from the content**, so use it sparingly.
- Controls feel alive when touched: a slider knob turns into glass while dragged, and buttons morph into menus and popovers rather than just cutting to them.
- Thicker (more opaque) materials give better contrast for text and fine details. Apple later raised opacity in bars and added more transparency controls after readability complaints.
- Keep color restrained in controls and navigation so content can shine through.

### 1.2 Windows 11 Fluent materials
- **Mica** is an opaque base layer behind the whole app. **Acrylic** (frosted, translucent) is only for **transient surfaces**: flyouts, menus, light-dismiss panels.
- **Do not stack several acrylic layers**; it creates distracting visual effects.
- Both materials fall back to a **solid color** when the user turns transparency off, when Battery Saver is on, in high-contrast mode, or when the GPU is weak.

### 1.3 Material 3 Expressive (Android 16)
- Springs, not fixed-duration tweens, for motion. Use faster springs for small parts, slower for big ones. Never spring alpha or color past 100%.
- More **shape variety** and shape morphing, bigger and bolder type for key moments, wider tonal color palettes, edge-to-edge layouts.
- Apply expressive effects at "hero moments", not on every element.

### 1.4 Glassmorphism practice and accessibility research
- Transparency lowers contrast, because the background bleeds through. Contrast must be judged against the **worst background that can appear behind the text**, not the average.
- Use the effect on **2–3 surfaces per screen** (navigation bar, sheet, floating card). Glass is the accent, not the foundation.
- Offer a **reduce-transparency** path that swaps glass for a solid, high-contrast surface. Control blur and motion intensity.
- Blur gets expensive quickly as the radius grows. Keep mobile blur radii small and downscale the snapshot.

---

## 2. Aurora Glass principles

1. **Content first.** Thumbnails, posters and artwork are the colorful part. Glass only frames them.
2. **Two layers.** *Content layer* = opaque (cards, lists, settings). *Control layer* = glass (nav bar, top bar, mini player, sheets, player controls). Never put glass on glass.
3. **Three glass surfaces per screen, at most.**
4. **Borders carry the shape.** Every glass surface has a 1 dp light border and a soft top highlight, so it is still visible if blur is off.
5. **Light comes from above.** Highlight at the top edge, soft shadow below. Same direction everywhere.
6. **Aurora is the only accent.** Teal→violet gradient for active, selected and progress states. No more VLC orange.
7. **Everything degrades.** Blur → frosted tint → solid. Same layout in all three.
8. **Calm motion.** Springs, small distances, instant when the user asked for no animations.

---

## 3. Android technical reality (read before building)

| Fact | What it means for the build |
|---|---|
| The VLC Android UI is mostly XML Views + data binding **(verify in the repo; some screens may use Compose)** | Use the **View-based** approach below. Use Compose libraries only on screens that already use Compose |
| **Video renders on a `SurfaceView`, which cannot be blurred** by View-blur libraries | **No real blur over the video.** Player controls use "faux glass": tinted translucent panels + border + gradient scrims (Tier F) |
| Real blur is cheap only on **API 31+ (Android 12)** (RenderEffect on the render thread). Older versions use slower paths | Tier B (blur) only on API 31+. Older phones get Tier F (frosted tint) |
| Artwork, thumbnails and lists are normal views | Blur works there: library screens, Now Playing background |
| Android has no single system-wide "reduce transparency" switch like iOS or Windows | Add our own **Glass effects: Auto / On / Off** setting. *Auto* turns blur off when Battery Saver is on or the device is low-RAM |
| The phone building this has very little RAM | You cannot test visuals here. CI builds the APK; the user installs it and reports with screenshots |

### 3.1 Three tiers

| Tier | Name | What it is | When |
|---|---|---|---|
| **S** | Solid | Opaque surface color + border. No transparency | Setting = Off, Battery Saver, low-RAM device, high-contrast text enabled, any rendering problem |
| **F** | Frosted | Semi-transparent tint + border + highlight, **no blur** | API < 31, or any surface over the video |
| **B** | Blur | Tier F + real backdrop blur of the content behind | API 31+, Glass = Auto/On, not Battery Saver, not over a `SurfaceView` |

Resolver sketch (adapt to the codebase):

```kotlin
enum class GlassTier { SOLID, FROSTED, BLUR }

fun resolveGlassTier(ctx: Context, pref: GlassPref, overVideo: Boolean): GlassTier {
    if (pref == GlassPref.OFF) return GlassTier.SOLID
    val power = ctx.getSystemService(PowerManager::class.java)
    val am = ctx.getSystemService(ActivityManager::class.java)
    if (power.isPowerSaveMode || am.isLowRamDevice) return GlassTier.SOLID
    if (overVideo || Build.VERSION.SDK_INT < 31) return GlassTier.FROSTED
    return GlassTier.BLUR
}
```

### 3.2 Libraries (ask the user before adding a dependency)

| Library | Use | Notes |
|---|---|---|
| **BlurView** (Dimezis) | Backdrop blur for **Views** | Apache-2.0 **(verify)**. v3 wraps the content to blur in a `BlurTarget`. API 31+ uses RenderEffect. Cannot blur `SurfaceView`-based views; TextureView only on API 31+. Defaults: radius ~16–20, scale factor 4 on old APIs |
| **Haze** (Chris Banes) | Backdrop blur and a refraction-style "glass" effect for **Compose** | Apache-2.0. Android API 23+. Only for Compose screens |
| None | Tier F is plain drawables and needs no library | Always implement F and S first. B is an upgrade |

If the user declines the dependency, ship Tiers S and F only. The app still looks good.

---

## 4. Tokens

Names use the prefix `aurora_` so they never collide with upstream resources (keeps merges easy). Put colors in `res/values/aurora_colors.xml` (+ `values-night`), dimensions in `aurora_dimens.xml`. Values extend `design.md` §3.

### 4.1 Aurora palette

| Token | Dark | Light |
|---|---|---|
| `aurora_canvas` | `#0B0D12` | `#F6F7FA` |
| `aurora_surface` (content cards) | `#12151C` | `#FFFFFF` |
| `aurora_surface_raised` | `#1A1E27` | `#FFFFFF` |
| `aurora_text_primary` | `#F2F4F8` | `#12151C` |
| `aurora_text_secondary` | `#AAB2C0` | `#4A5262` |
| `aurora_accent_teal` | `#2EE6C5` | `#087A66` |
| `aurora_accent_violet` | `#8B7CFF` | `#5B4CE0` |
| `aurora_on_accent` | `#06231D` | `#FFFFFF` |
| `aurora_error` / `warning` / `success` | `#FF6B6B` / `#FFB84D` / `#3DDC97` | darker equivalents, ≥ 4.5:1 |

**Aurora gradient** (active states, progress, primary buttons, logo glow): 135°, `aurora_accent_teal` → `aurora_accent_violet`. On light theme use the darker pair.
**Remove all VLC orange** (`#FF6600`, `#FF8800` and similar) from tabs, headings, buttons, switches, progress bars and onboarding.

### 4.2 Glass tokens

| Token | Dark | Light | Used for |
|---|---|---|---|
| `aurora_glass_thin` | `#59121520` (35%) | `#73FFFFFF` (45%) | Chips, small floating buttons over artwork |
| `aurora_glass_regular` | `#8C121520` (55%) | `#9EFFFFFF` (62%) | Nav bar, top bar, mini player |
| `aurora_glass_thick` | `#CC121520` (80%) | `#D9FFFFFF` (85%) | Sheets, dialogs, anything with paragraphs of text |
| `aurora_glass_border` | `#24FFFFFF` | `#14000000` | 1 dp outline |
| `aurora_glass_highlight` | `#38FFFFFF` | `#80FFFFFF` | Top-edge sheen (fades to transparent) |
| `aurora_scrim_top` / `bottom` | black 65% → 0 / 0 → black 75% | same | Gradients over video |

Blur parameters (Tier B): radius **16 dp** regular, **24 dp** thick, **10 dp** thin; saturation boost ×1.15 behind glass; optional noise 3–5% to avoid banding. Hard cap: **2 blur views visible at once.**

### 4.3 Shape and elevation

| Token | Value |
|---|---|
| `aurora_radius_s / m / l / xl` | 8 / 12 / 20 / 28 dp |
| Pill | fully rounded |
| Floating bar inset | 12 dp from screen edges and 12 dp above the system navigation |
| Shadow under glass | soft, 8–16 dp blur, 18% black; none in Tier S |

### 4.4 Frosted drawable (Tier F) — starting point

```xml
<!-- res/drawable/aurora_glass_panel.xml -->
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="rectangle">
            <solid android:color="@color/aurora_glass_regular"/>
            <corners android:radius="@dimen/aurora_radius_xl"/>
            <stroke android:width="1dp" android:color="@color/aurora_glass_border"/>
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <gradient android:angle="270"
                      android:startColor="@color/aurora_glass_highlight"
                      android:endColor="#00FFFFFF"/>
            <corners android:radius="@dimen/aurora_radius_xl"/>
        </shape>
    </item>
</layer-list>
```
Make `thin`, `thick` and `solid` variants. Select the drawable from the resolved tier in one helper, not in every screen.

---

## 5. Screen-by-screen changes (based on the current app)

The current build shows these screens: Video, Audio, Browse, Playlists, More, an empty state, onboarding (3 pages), and an auto-update dialog.

| Screen | Now | Change to |
|---|---|---|
| **App bar** (all tabs) | White flat bar, small arc logo, title | Transparent at rest; becomes `glass_regular` when content scrolls under it. Aurora arc logo with a soft glow. Search + overflow icons use `text_primary` |
| **Bottom navigation** | Flat white bar, orange active label | **Floating glass pill** (inset 12 dp, radius 28 dp, `glass_regular`). Active tab: aurora-gradient pill behind the icon + bold label. Spring "slide" of the indicator between tabs. Hide on scroll down in lists if the user enables it |
| **Tab strips** (Videos/Playlists, Artists/Albums/Tracks) | Orange underline | Glass chips/segmented control; selected chip = aurora gradient fill with `on_accent` text |
| **Browse** | Orange section headings, grey folder cards | Section headings in `text_primary` with a small aurora dot; folder cards on the **content layer** (opaque, radius 20 dp, 1 dp border); folder icons in teal/violet duotone |
| **Audio / Artists grid** | Plain placeholder tiles | Content-layer cards. Placeholder artwork = deterministic aurora gradient from the title hash (see `design.md` §6.4) with an initial |
| **Empty states** ("No playlist found.", "Local Network") | Grey traffic-cone illustration | **Aurora arc illustration** (our logo mark, soft glow). Friendly copy from `design.md` §6.8. No cone anywhere |
| **Loading / scanning** | Spinner, "Loading..", orange progress bar | Skeleton cards; aurora gradient progress line; scanning status as a small glass pill above the nav bar |
| **More** | Two outlined buttons + Streams card | Content-layer tiles; Settings and About as glass pills |
| **Onboarding** (3 pages) | Dark navy page, VLC cone art, orange buttons | Full-screen **aurora mesh gradient** background (slow drift; static when animations are off), one **glass card** with illustration + text, primary button = aurora gradient pill, "Skip" = text button. Page dots in aurora. All copy rebranded |
| **Dialogs** | Standard white dialog | Glass-thick dialog, radius 28 dp, dimmed background; primary action = gradient pill |
| **Mini player** (audio) | Upstream bar | Floating glass capsule above the nav bar with artwork, title, play/pause, thin aurora progress line |
| **Now Playing (audio)** | Upstream layout | Album artwork **blurred and enlarged as the full background** (Tier B only; Tier F = dark gradient from artwork color), foreground controls on `glass_regular`. This is the safest place to show off real blur |
| **Video player** | Upstream controls | See §6 |
| **Settings** | Upstream list | Inset grouped cards on the content layer. Toggles use aurora accent. Add **Appearance → Glass effects: Auto / On / Off** |

---

## 6. Video player (faux glass, no blur)

Because the video surface cannot be blurred:

- **Top and bottom scrims:** `aurora_scrim_top` / `aurora_scrim_bottom` gradients so white controls stay readable on any frame.
- **Control groups** (transport, secondary actions) sit in **Tier F glass pills** (`glass_thin`/`regular` + border + highlight). Test against pure-white frames; if contrast < 4.5:1 for text or < 3:1 for icons, switch the pill to `glass_thick`.
- **Seek bar:** 4 dp at rest, 8 dp while dragging; played portion = aurora gradient; handle glows softly; the preview bubble is a glass pill (thumbnail support per `design.md` §6.1).
- **Quick Controls sheet** (`design.md` §5.3): a bottom sheet in `glass_thick` over the video, drag handle, radius 28 dp.
- **Controls auto-hide** as in `design.md`. Hiding and showing: 160 ms fade + 8 dp slide, or instant when animations are off.
- **PiP and lock states:** no glass; keep the system look.
- **Never** place a blur view over the `SurfaceView`. If the code tries, it will show a blank or black area.

---

## 7. Motion

| Interaction | Behavior |
|---|---|
| Press on glass control | Scale to 0.97, brighten the highlight; spring back (stiffness medium, slight bounce) |
| Nav indicator moving between tabs | Spring slide with a small stretch ("liquid" feel). No overshoot beyond 4% |
| Sheet open/close | Spring, damping ~0.85. Sheet content fades in after the container settles |
| Button → menu / popover | Container grows from the button (shared-element morph), not a cut |
| Aurora background (onboarding, empty states) | Slow drift, 20–40 s loop, very low contrast |
| Never animate | Text size, alpha beyond 0–1, blur radius every frame |

**Respect "Remove animations"** (animator duration scale = 0): no drift, no springs, instant state changes. **Reduce motion** setting inside the app also does this.

---

## 8. Accessibility and fallbacks (non-negotiable)

- **Contrast is measured against the worst background.** Body text on glass ≥ 4.5:1, large text and icons ≥ 3:1, focus rings ≥ 3:1. If you cannot guarantee it, use the thicker glass or Tier S.
- **Text-heavy surfaces** (dialogs, sheets, onboarding cards, settings) always use `glass_thick` or Tier S.
- **Never rely on blur or transparency to separate things.** Border + shadow + spacing do that.
- **Glass effects setting:** Auto / On / Off. Off = Tier S everywhere. Auto also forces Tier S when Battery Saver is on or the device is low-RAM.
- **System high-contrast text, large font (200%) and TalkBack** must work on every glass surface. Content descriptions and 48 dp targets as in `design.md` §10.
- **Performance budget:** no dropped frames while scrolling a library of 1,000 items with blur on a mid-range phone. If blur costs frames, drop to Tier F automatically and remember the choice.
- **Battery:** pause drifting backgrounds when the app is in the background or Battery Saver is on.
- **Color-blind safety:** the aurora teal/violet pair is never the only signal; add icons or text.

---

## 9. Famous patterns to adopt (and what to avoid)

| Pattern | Borrow | Avoid |
|---|---|---|
| Floating tab bar over content (Apple-style) | Pill nav that lets artwork pass behind it | Tinting it so strongly that it becomes a colored slab |
| Blurred artwork Now Playing screens (music apps) | Heavily blurred, color-rich background behind foreground controls | Text directly on bright blur with no thick layer |
| Mica base + acrylic only for transient panels (Windows 11) | Opaque base, glass only for menus, sheets, flyouts | Layers of acrylic on top of acrylic |
| Springy expressive motion (Material 3 Expressive) | Springs for position/scale; bold type at hero moments | Bouncing everything; springing opacity |
| Progressive (gradient) blur at scroll edges | Soft blur that fades out under the top bar | Hard blurred rectangles that cut content |
| Dark UI with luminous accents | Aurora glow on active states only | Glow everywhere (it becomes noise and costs battery) |

---

## 10. Implementation order for the agent

Insert these slices **before** the feature slices in `features.md` (renumber `SLICES.md` as needed). One slice per commit, as in `instructions.md`.

| Slice | Name | Notes |
|---|---|---|
| **4** | **Rebrand cleanup** | Remove "VLC" from user-facing strings, the cone art, and the nightly-update prompt. Full list in the rebrand prompt |
| **5** | Aurora theme + glass tokens | `aurora_*` colors/dimens/drawables (S, F tiers), replace orange, light/dark/AMOLED. Add `GlassPref` + resolver + the **Appearance → Glass effects** setting |
| **6** | Floating glass nav + app bar + empty states + tab chips | Tier F first |
| **7** | Onboarding redesign | Aurora mesh background, glass card, rebranded copy |
| **8** | Dialogs, sheets and mini player in glass | Thick glass |
| **9** | Now Playing blurred-artwork background | Tier B behind the artwork; F/S fallbacks. **Ask the user before adding BlurView** |
| **10** | Video player controls (faux glass) + seek bar styling | No blur over video |
| **11+** | Feature slices from `features.md` (resume, thumbnails, folders, ...) | Use the glass components, do not reinvent them |

Acceptance checks per slice: no leftover orange, no leftover VLC brand strings, contrast table filled in the report, all three tiers resolve without crashes, strings in `strings.xml`, previews/screenshots requested from the user (visuals cannot be verified on the build phone).

---

## 11. Later platforms (when those repos are added)

- **iOS / macOS / tvOS:** use the **system's Liquid Glass materials and standard components** instead of imitating them; they adopt the look automatically and respect system accessibility settings. Keep custom glass to a minimum.
- **Windows:** Mica as the window base; acrylic only for flyouts, menus and transient panels; the system turns these into solid colors when transparency is off, in Battery Saver or high-contrast mode, so never depend on them for legibility.
- **Linux (GNOME/KDE):** use compositor blur where available; fall back to solid. Follow the system accent and color scheme.
- **TV:** glass panels with strong focus rings; avoid heavy blur on low-end chipsets; larger type (`design.md` §3.2).

---

## 12. Open questions for the user

1. Are you happy to add the **BlurView** dependency (Apache-2.0) for the Now Playing blur? Without it, Tier B is skipped.
2. Final accent colors: keep aurora teal/violet, or test a warmer second accent?
3. Should the light theme also get glass, or should glass be dark-theme only in v1?
4. Do you want a small "Glass effects" toggle in onboarding, or only in Settings?

---

## 13. Quick do / don't

**Do:** glass for the control layer only · thick glass under text · borders on every glass edge · three tiers with automatic fallback · springs · small blur radii · screenshot-based review.
**Don't:** blur over video · glass on glass · more than 3 glass surfaces on a screen · orange VLC leftovers · cone art · animate blur radius · copy another company's assets.

---

## 14. Sources (accessed 2026-12-04; paraphrased)

- Apple, *Human Interface Guidelines – Materials*: https://developer.apple.com/design/human-interface-guidelines/materials
- Apple, *Adopting Liquid Glass*: https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass
- Apple, WWDC25 "Meet Liquid Glass": https://developer.apple.com/videos/play/wwdc2025/219/
- Microsoft, *Materials in Windows 11 (Mica, Acrylic, Smoke)*: https://learn.microsoft.com/windows/apps/design/signature-experiences/materials
- Microsoft, *Acrylic material*: https://learn.microsoft.com/windows/uwp/style/acrylic
- Microsoft, *Mica material*: https://learn.microsoft.com/windows/apps/design/style/mica
- Android, *Material 3 in Compose (incl. Expressive)*: https://developer.android.com/develop/ui/compose/designsystems/material3
- 9to5Google, *Android 16 Material 3 Expressive redesign*: https://9to5google.com/2025/05/13/android-16-material-3-expressive-redesign/
- Chris Banes, *Haze* (Compose blur/glass): https://chrisbanes.github.io/haze/
- Dimezis, *BlurView* (View blur): https://github.com/Dimezis/BlurView
- Nielsen Norman Group, *Designing with Glassmorphism*: https://www.nngroup.com/articles/glassmorphism/
- WebAIM, *Contrast and Color Accessibility*: https://webaim.org/articles/contrast/
- CSS glassmorphism guide (blur-radius and element-count rules of thumb): https://camoa.github.io/dev-guides/css/css-craft/glassmorphism-and-frosted-glass
