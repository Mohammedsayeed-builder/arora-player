# Aurora Player — Android (debug build)

A media player forked from VLC for Android. It keeps the libVLC engine and adds a
modern interface, seek-bar thumbnail previews, and (in progress) continue-watching.

**This is a debug build.** It is signed with the Android debug key, not a release
key. It is meant for testing and sideloading, not for store distribution.

## Install

1. Download the `.apk` below.
2. Open it on the phone and allow install from unknown sources when asked.
3. It installs next to the real VLC: the package id is `com.auroraplayer.app`, so
   the two do not replace each other.

Requires Android 5.0 or newer (minSdk 17). The universal APK carries arm64-v8a,
armeabi-v7a, x86 and x86_64 libraries, so it is large (~128 MB).

## What works

- Plays the formats and streams libVLC plays, with the same engine underneath.
- Hardware decoding with software fallback, as in upstream.
- Resume, bookmarks, A-B repeat, sleep timer, gestures, PiP, equalizer, casting:
  all inherited from upstream VLC for Android.
- **New: seek-bar thumbnail previews.** Dragging the seek bar shows a preview
  frame and the target timestamp. Local files only; a network stream never
  triggers a keyframe fetch. Switch it off in Settings > Video > Seek bar thumbnails.
- No ads, no analytics, no telemetry.

## Known limitations

- Debug-signed and not optimized; expect debug logging and a larger size.
- The interface is still upstream VLC's, restyled only at the identity level
  (name, icon, About screen). The new design language and the new Home /
  Continue Watching screens are not in this build.
- AI features (subtitles, translation, upscaling) are not implemented.
- The only verified build is the debug one produced by GitHub Actions.

## License and source

GPLv2 or later, like upstream VLC. The full corresponding source is this
repository, and every license file and copyright notice is kept. Engine
attribution: based on VLC / libVLC (GPL).

"VLC" and the VLC cone are trademarks of VideoLAN. This project is not
affiliated with or endorsed by VideoLAN. "Aurora Player" is a working name and
may change.
