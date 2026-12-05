#!/usr/bin/env bash
#
# rebrand-strings.sh - replace the product name in user-facing strings.
#
# Idempotent: running it twice changes nothing the second time, so it can be
# re-run after an upstream merge without producing spurious diffs.
#
# Replaces the standalone word "VLC" with "Aurora Player" in every
# res/values*/strings.xml, base locale and translations alike. A brand name is
# not translated, so the same replacement is correct in every locale.
#
# Deliberately NOT touched (see REVIEW_NOTES.md):
#   - "libVLC" and other engine references: \bVLC\b never matches inside libVLC
#   - attribution and licence text: about_vlc_text, vlc_authors, Copyright, GPL
#   - the VideoLAN donation block: donate*, tip_jar, thank_you_desc,
#     donation_description. Rebranding a donation drive that collects for
#     VideoLAN would mislead users, so it needs a product decision first.
#
# Usage: tools/rebrand-strings.sh [--dry-run]
set -euo pipefail

cd "$(dirname "$0")/.."

DRY_RUN=0
[[ "${1:-}" == "--dry-run" ]] && DRY_RUN=1

# Strings whose value must keep the upstream name.
EXCLUDE='libVLC|libvlc|VideoLAN|Copyright|GPL|vlc_authors|about_vlc_text|donate|donation|tip_jar|thank_you_desc|sponsorship'

mapfile -t FILES < <(find application -path '*/res/values*/strings.xml' -type f | sort)

changed=0
for f in "${FILES[@]}"; do
    before=$(grep -c 'VLC' "$f" || true)
    [[ "$before" -eq 0 ]] && continue
    if [[ $DRY_RUN -eq 1 ]]; then
        echo "$f: $before line(s) would change"
        changed=$((changed + before))
        continue
    fi
    # Only rewrite lines that carry the product name and are not excluded.
    # The lookarounds, not \b: in CJK text VLC is glued to a word character
    # (VLCプレイヤー) and in Finnish/Estonian/Basque it takes a case suffix
    # (VLCk, VLCle), so \b never matches either. Only a following capital
    # letter stops the match, which keeps identifiers such as VLCApplication
    # and libVLC intact.
    perl -CSD -i -pe '
        next if /'"$EXCLUDE"'/;
        s/(?<![A-Za-z])VLC[- ]Player/Aurora Player/g;
        s/(?<![A-Za-z])VLC(?![A-Z])/Aurora Player/g;
        s/Aurora Player-Player/Aurora Player/g;
        s/Aurora Player Player/Aurora Player/g;
    ' "$f"
    after=$(grep -c 'VLC' "$f" || true)
    echo "$f: $before -> $after"
    changed=$((changed + before - after))
done

if [[ $DRY_RUN -eq 1 ]]; then
    echo "dry run: $changed line(s) would change"
else
    echo "rebranded $changed line(s) across ${#FILES[@]} strings.xml files"
fi
