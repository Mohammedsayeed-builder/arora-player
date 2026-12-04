# instructions.md — How to build Aurora Player

You are the coding agent for **Aurora Player**, an upgraded fork of VLC. Read this file first, then the four documents below. These instructions win over anything you assume. If something here conflicts with the repo or the other documents, stop and ask the user.

## 1. Documents (read in this order)

| File | What it is |
|---|---|
| `prd.md` | What to build and why: requirements (`FR-*`), priorities, phases |
| `trd.md` | How to build it: architecture, build, security, tests |
| `design.md` | How it looks and behaves: tokens, screens, components, accessibility |
| `features.md` | Checklist and slice order. This is your to-do list |

Keep them in the repo at `docs/vlc/`. Do not edit them unless the user asks. If you find a mistake or a conflict, write it in `REVIEW_NOTES.md` and tell the user.

## 2. What you are building

An **app**, not a platform: a media player forked from VLC. It keeps VLC's engine (libVLC) and adds a modern UI, resume/continue-watching, seek-bar previews, a real library, better HDR, and optional on-device AI (subtitles, translation, upscaling). "One app on every OS" means one engine, one design language, and a separate installer per OS. An **APK is Android only**.

**Current scope: Android first.** The repo cloned here is `vlc-android`. Windows, macOS, Linux and iOS need other upstream repos. Do not start them, or clone them, without asking the user.

## 3. Environment facts

- You run on the user's **phone**, inside a proot Ubuntu in Termux. Free RAM is about 1.5 GB.
- Repo: `/root/vlc-android`. `origin` is the user's GitHub repo (`arora-player`). `upstream` is VideoLAN's `vlc-android`. Never push to `upstream`.
- **Do not install the JDK or Android SDK, and do not run Gradle here.** It will run out of memory and fill the phone's storage. Verify with **static checks** (section 6). The real build runs in **GitHub Actions** (`.github/workflows/ci.yml`).
- **Tokens and secrets:** never print, log, echo or commit a GitHub token, signing key or password. When git asks for credentials, stop and let the user type them. Do not put secrets in files, scripts or CI logs.
- Network and disk are limited. Do not download big files without asking.

## 4. Rules that always apply

**Brand and legal**
- The shipped name is **Aurora Player** (placeholder until the user decides). Never use "VLC", "VLC media player" or the VLC traffic cone in user-facing places (app name, icons, store text, About screen). Internal package names and code references to libVLC are fine; do not mass-rename Kotlin/Java package folders.
- **Keep every license file and copyright notice.** The app is GPL. Add and keep attribution in the About screen: "Based on VLC / libVLC (GPL)".
- Do not decide legal questions. Put them in `REVIEW_NOTES.md` for the user and a lawyer.

**Coexist with upstream VLC**
- Separate `applicationId`, content-provider authorities, file-provider authorities and data directories, so Aurora installs next to the real VLC. Check this whenever you touch the manifest.

**Stay mergeable (NFR-15)**
- Make the smallest change that works. Put new code in **new files and packages** (for example `org.auroraplayer.*`) and hook into existing code with small, clear patches. Do not reformat or reorganise upstream files. Avoid touching `libvlc/` and native code unless the slice needs it.
- Search for an existing implementation before writing one.

**Privacy and safety**
- No ads, no analytics SDKs, no telemetry by default. No network request before the user opts in.
- Minimal Android permissions. Use scoped storage.
- All AI features are **opt-in**, run **on the device**, and label output **"AI-generated"**. Never send audio or video off the device.
- Before shipping any AI model, record its name, source and license in a model manifest. Flag non-commercial licenses in `REVIEW_NOTES.md` and do not ship them.

**Design**
- Use the tokens in `design.md` §3 (colors, type scale, spacing, radius, motion). Dark theme is the default. Put colors, dimensions and text in resource files (`colors.xml`, `dimens.xml`, `strings.xml`), not hard-coded.
- Accessibility is part of "done": content descriptions, 48 dp touch targets, visible focus, readable contrast (WCAG 2.2 AA), support for reduce-motion and 200% text.
- All user-facing text goes in `strings.xml`. No concatenated sentences. Keep RTL working.

**Quality**
- Never remove or weaken existing playback behaviour (FR-CORE-01: no regressions).
- Do not add features outside `prd.md`. Do not build things listed as out of scope in `features.md` §4.
- If a requirement is unclear, ask. Do not guess.

## 5. Work loop (one slice at a time)

A **slice** is one small feature, one commit, one report. Follow `features.md` for the order.

1. **Pick the next slice.** Read `SLICES.md` and `git log` to see what is done. Start at the first slice not finished. First task right now: get the CI build green, then start slice 4.
2. **Audit.** Search the repo for what already exists for this feature. Write down the files you will touch.
3. **Plan.** Write 5–10 lines: files to change, risks, how it meets the acceptance criteria in `prd.md`, how it follows `design.md`, and how it will be tested.
4. **Implement** only this slice.
5. **Static checks** (section 6). Fix what they find.
6. **Add tests** (unit tests in the existing test folders). You cannot run them here. CI runs them.
7. **Commit** with a clear message: `slice N: <name> (FR-IDs)`.
8. **Push** only when the user says so: `git push -u origin HEAD`. Then read the CI result. If the user has logged in with `gh`, use `gh run list` and `gh run view --log-failed`. Otherwise ask the user to paste the failed log lines.
9. **Fix CI failures** in follow-up commits until green.
10. **Update `SLICES.md`** (status, commit hash, what is verified, what is not).
11. **Report** (section 7), then **stop and wait** for the user to say "continue".

## 6. Static checks (since you cannot build here)

For every slice:
- Review `git diff` line by line. Look for typos, missing imports, wrong types, unclosed XML, missing resources.
- Validate every changed XML file (for example `xmllint --noout file.xml` if available, or a careful read).
- Check every new string, color, dimen, drawable or id you reference actually exists.
- Search for leftover brand strings: `grep -ri "vlc" app/src/main/res/values*/strings.xml` and review the user-facing hits.
- Check manifest changes: `applicationId`, authorities, permissions, exported components.
- Make sure no secrets, tokens or personal data are in the diff (`git diff --staged`).
- Never claim something "works". Say what you checked and what is unverified until CI runs.

## 7. Report format (keep it short)

1. **Slice** and commit hash
2. **What changed** (files, in a few lines)
3. **Checked statically** (list)
4. **Unverified until CI** (list)
5. **Risks or decisions needing the user**
6. **Recommended next slice**

Then stop.

## 8. Files you maintain

- `SLICES.md` — one row per slice: number, name, FR-IDs, commit, status, CI result.
- `REVIEW_NOTES.md` — anything needing the user or a lawyer: name/brand, licenses, model licenses, store policies, patents/codecs.
- `docs/vlc/` — the four documents. Read only.

## 9. Ask the user before you

- Pushing to GitHub for the first time or force-pushing anything.
- Deleting files outside the slice, or touching `libvlc/` or native build scripts.
- Adding a dependency, a model, or any download larger than about 50 MB.
- Starting a desktop or iOS port.
- Changing the app name, `applicationId`, icons or any legal text.
- Anything not covered by this file.

## 10. Current status

- Done: slice 0 (rebrand baseline), slice 1 (identity art pack, `9c8664446`), slice 2 (asset hygiene + About-screen identity, `dab44c8d6`), slice 3 (GitHub Actions CI gate, `a215225c4`).
- Next: run the CI build and get it green. Then slice 4: resume and "Continue Watching" (FR-CORE-03, FR-LIB-02).
- Known unknown: compiling libVLC from source can take hours and may not fit GitHub's free runners. Check `buildsystem/` for a prebuilt-libVLC mode before changing the CI workflow. Make CI use the fastest option that works.

Start by reading the four documents, then tell the user in under 15 lines: the goal, the platform scope, and the slice you will do first.
