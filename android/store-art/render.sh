#!/bin/sh
# Renders the Play Store artwork from the SVG masters into the fastlane metadata folder.
# Needs Inkscape and the Noto Sans and Noto Sans CJK JP fonts.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
out="$here/../fastlane/metadata/android/en-GB/images"
mkdir -p "$out"
# Store icon: 512 x 512, full bleed (Play rounds the corners), artwork zoomed to fill the square.
sed 's/viewBox="0 0 108 108"/viewBox="14 14 80 80"/' "$here/icon.svg" > "$out/.icon.svg"
inkscape "$out/.icon.svg" --export-type=png --export-filename="$out/icon.png" -w 512 -h 512 --export-background-opacity=1
rm "$out/.icon.svg"
inkscape "$here/feature.svg" --export-type=png --export-filename="$out/featureGraphic.png" -w 1024 -h 500 --export-background-opacity=1
