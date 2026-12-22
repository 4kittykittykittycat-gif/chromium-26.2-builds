#!/usr/bin/env bash
# Rebuild sounds.epk and music.epk from Mojang's official 26.2 sound objects, like the patcher's
# "Get game audio" step: download every minecraft/sounds/** object from the 26.2 asset index,
# re-encode with FFmpeg (mono, smaller Vorbis for effects; stereo for music/records), and pack
# them with the project's own EPK packager into target_teavm/build/web/{sounds,music}.epk.
#
# Usage: bash wasm-toolchain/fetch-game-audio.sh   (needs curl, jq, ffmpeg, a JDK and ./gradlew)
set -euo pipefail
REPO="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
WORK="${AUDIO_WORK_DIR:-$REPO/build/audio}"
OUT="$REPO/target_teavm/build/web"
VERSION_JSON_URL="https://piston-meta.mojang.com/v1/packages/73300f962b1d9c183957806be67850b740d3c949/26.2.json"
JOBS="${AUDIO_JOBS:-$(nproc)}"

mkdir -p "$WORK/raw" "$WORK/sounds/assets/minecraft/sounds" "$WORK/music/assets/minecraft/sounds" "$OUT"

echo "[audio] reading 26.2 version manifest"
INDEX_URL="$(curl -fsSL "$VERSION_JSON_URL" | jq -r '.assetIndex.url')"
curl -fsSL "$INDEX_URL" -o "$WORK/index.json"
jq -r '.objects | to_entries[] | select(.key | startswith("minecraft/sounds/")) | "\(.value.hash) \(.key)"' "$WORK/index.json" > "$WORK/list.txt"
echo "[audio] $(wc -l < "$WORK/list.txt") sound objects"

echo "[audio] downloading"
download() {
	local hash="$1" key="$2" dest="$WORK/raw/$1"
	[ -s "$dest" ] && return 0
	curl -fsSL --retry 4 "https://resources.download.minecraft.net/${hash:0:2}/$hash" -o "$dest.tmp" && mv "$dest.tmp" "$dest"
}
export -f download
export WORK
xargs -P 16 -n 2 bash -c 'download "$0" "$1"' < "$WORK/list.txt"

echo "[audio] encoding with $(ffmpeg -version | head -1)"
encode() {
	local hash="$1" key="$2" rel="${2#minecraft/sounds/}" target args
	case "$rel" in
		music/*|records/*) target="$WORK/music/assets/minecraft/sounds/$rel"; args=(-ac 2 -ar 32000 -q:a 0) ;;
		*) target="$WORK/sounds/assets/minecraft/sounds/$rel"; args=(-ac 1 -ar 22050 -q:a 0) ;;
	esac
	[ -s "$target" ] && return 0
	mkdir -p "$(dirname "$target")"
	ffmpeg -nostdin -loglevel error -y -i "$WORK/raw/$hash" -map_metadata -1 -vn -c:a libvorbis "${args[@]}" "$target.tmp.ogg"
	mv "$target.tmp.ogg" "$target"
}
export -f encode
xargs -P "$JOBS" -n 2 bash -c 'encode "$0" "$1"' < "$WORK/list.txt"

echo "[audio] packing EPKs"
cd "$REPO"
for name in sounds music; do
	./gradlew :target_lwjgl_desktop:packEPK --console=plain --no-daemon -Dorg.gradle.jvmargs=-Xmx3g \
		-PepkInput="$WORK/$name" -PepkOutput="$OUT/$name.epk" -PepkName="$name.epk"
done
ls -la "$OUT"/*.epk
