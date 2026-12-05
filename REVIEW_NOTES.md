# REVIEW NOTES — items for the owner (and a lawyer)

Nothing here is decided. Each line is a question or a risk, not a recommendation.

## Brand and trademarks

1. **Name.** "Aurora Player" is a placeholder (`prd.md` §11, `design.md` §2). No final name, logo
   or domain has been chosen.
2. **VideoLAN marks.** "VLC", "VLC media player" and the traffic cone are VideoLAN trademarks
   (`prd.md` §12). The app ships under its own name, icon and domain. Whether the attribution
   wording below is acceptable is a legal question.
3. **Attribution kept on purpose.** The About screen still says "Based on VLC / libVLC (GPL)" and
   `vlc_authors` ("and VLC Authors.") is untouched. That is deliberate: it is the required
   attribution, not branding.

## Slice 4 leftovers — decisions needed

4. **The donation block still says VLC.** Strings `donate` ("Help VLC"), `donate_desc`,
   `tip_jar`, `thank_you_desc` and `donation_description` were deliberately **not** rebranded.
   They collect money for the VideoLAN Association. Renaming them to "Aurora Player" would ask
   users to fund a project they are not funding, and removing the block changes a product
   surface. Decide: (a) remove the donation entry from the More screen, (b) keep it and say
   plainly that it supports VideoLAN, or (c) point it at your own donation page.
5. **VLC orange is still everywhere.** Slice 5 replaces it with the aurora teal/violet tokens.
   Inventory for that slice: `orange50..900`, `orange500transparent`, `orange500focus` in
   `resources/res/values/colors.xml`, referenced **181 times** across layouts, menus and styles
   (`grep -rn "@color/orange" application/`). Visible on tab labels and underlines, settings
   section headers, checkboxes, buttons, bottom-nav icons, the spinner and the progress bar.
6. **Inflected brand names in translations.** The rebrand replaced the word inside case suffixes,
   so a few strings now read oddly, e.g. Danish "Aurora Players betaprogram" (was "VLCs") and
   Basque "Aurora Playerk". Grammatically imperfect but unambiguous; a native reviewer should
   look at `values-da`, `values-et`, `values-eu`, `values-fi`, `values-hu` before release.
7. **Update prompt removed.** The nightly prompt, the periodic check and the manual "install
   nightly" entry are gone, and `AutoUpdate.kt`, `UpdateDialog.kt`, `dialog_update.xml` are
   deleted. Users who already had the `show_update` preference keep a dead key in their
   SharedPreferences; it is harmless and no migration was written.

## Licensing

8. **GPL obligations.** The app is GPLv2+; libVLC is LGPLv2.1+. Any distributed build must offer
   corresponding source, keep copyright notices and document changes. Every licence file and
   notice is kept.
9. **App stores.** Some store terms conflict with GPL obligations, historically the Apple App
   Store. Android/Play is not affected today.
10. **Codec patents.** MPEG-family codecs may carry royalty obligations for distributors.
11. **Disc decryption.** Not implemented and not planned.
12. **AI model licences.** No model is bundled. Before any AI slice ships, every model's weights
    licence must be audited and recorded in a model manifest.

## Signing

13. **Never VideoLAN's keys.** Builds are signed with the owner's key only. The current CI
    produces **debug-signed** APKs, which are fine for sideloading and not for Play. Adding a
    release keystore to repository secrets is the owner's decision and has not been done.

## Document conflicts found

14. **Slice numbering.** `features.md` §1 lists slice 4 = resume + Continue Watching and
    slice 5 = seek-bar thumbnails; `design-glass.md` §10 renumbers 4–10 as the glass work.
    `SLICES.md` keeps both lists and labels the feature slices F4–F13.
15. **`design.md` §3.1 tokens** are specified as `tokens.json` compiled to Kotlin. There is no
    token pipeline, so values are hand-copied into `aurora_colors.xml` / `dimens.xml`.
16. **Repo path.** `instructions.md` §3 says `/root/vlc-android`; the working copy is
    `~/arora-player`.

## Open decisions

17. **BlurView dependency** (`design-glass.md` §12): needed for the Now Playing blurred artwork.
    Not added. Tier B currently draws the frosted panel.
18. **Seek previews on network sources** are disabled by design; extending them needs a
    rate-limited fetch design (TRD §4.6).
19. **Duplicate timestamp** during a scrub: the centre overlay and the new preview bubble both
    show the time. Removing one is a UX decision.
