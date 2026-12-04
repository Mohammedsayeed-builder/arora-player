# REVIEW NOTES — items for the owner (and a lawyer)

Nothing here is decided. Each line is a question or a risk, not a recommendation.

## Brand and trademarks

1. **Name.** "Aurora Player" is a placeholder (`prd.md` §11, `design.md` §2). No final name, logo
   or domain has been chosen. Shipping with a placeholder risks a rename after release.
2. **VideoLAN marks.** "VLC", "VLC media player" and the traffic cone are VideoLAN trademarks
   (`prd.md` §12). The fork ships under its own name, icon and domain, and the About screen
   attributes the engine factually ("Based on VLC / libVLC (GPL)"). Whether that wording is
   acceptable is a legal question, not an engineering one.
3. **Dolby / DTS / Atmos names.** Using these names in UI or store copy carries trademark terms
   (`prd.md` §12). Not used anywhere in the current code.

## Licensing

4. **GPL obligations.** The app is GPLv2+; libVLC is LGPLv2.1+. Any distributed build must offer
   corresponding source, keep copyright notices and document changes. The rebrand keeps every
   licence file and notice.
5. **App stores.** Some store terms conflict with GPL obligations, historically the Apple App
   Store. Android/Play is not affected today; iOS is out of scope for now.
6. **Codec patents.** MPEG-family codecs may carry royalty obligations for distributors
   (`prd.md` §12). Preferring OS decoders reduces exposure but does not remove it.
7. **Disc decryption.** Not implemented and not planned. Decide separately, per jurisdiction.
8. **AI model licences.** No model is bundled or downloaded yet. Before any AI slice ships,
   every model's weights licence must be audited and recorded in a model manifest. Some
   well-known translation weights are non-commercial.

## Document conflicts found

9. **Slice numbering.** `features.md` §1 lists slice 4 = resume + Continue Watching and
   slice 5 = seek-bar thumbnails. The commit `ef83e4e` was written as "slice 4" before
   `features.md` was available. `SLICES.md` records it as slice 5 and keeps slice 4 for
   resume/Continue Watching. No code is affected; only the label in that commit message.
10. **Repo path.** `instructions.md` §3 says the repo lives at `/root/vlc-android`; in this
    checkout it is `~/arora-player`. Documentation only.
11. **`design.md` §3.1 tokens** are specified as `tokens.json` compiled to Kotlin. There is no
    token pipeline yet, so the values are hand-copied into `colors.xml` / `dimens.xml` under the
    `aurora_*` prefix. Until a pipeline exists, those files are the source of truth on Android.

## Open decisions for the owner

12. **CI.** The build gate has never passed. Until it does, no feature claim can be verified
    beyond static checks.
13. **Seek-bar previews on network sources.** Currently local files and `content://` only, so a
    network stream never triggers a keyframe fetch. Extending this needs a rate-limited fetch
    design (TRD §4.6).
14. **Duplicate timestamp.** During a scrub the existing centre overlay still shows the time next
    to the new preview card. Removing one is a UX decision, not a bug.
