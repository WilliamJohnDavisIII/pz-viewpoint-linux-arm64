#!/usr/bin/env bash
# Build the ViewpointLinux add-on: Java patches + version shim + ARM64 Steam Audio libs.
# Steam Audio is built from github.com/ValveSoftware/steam-audio (Apache 2.0) in $SA (tools/build-steam-audio.sh).
set -euo pipefail
R=$(cd "$(dirname "$0")/.." && pwd)
GAME=${PZ_GAME_DIR:-$HOME/.local/share/Steam/steamapps/common/ProjectZomboid/projectzomboid}
SA=${SA:-$R/build/ext/steam-audio}   # from tools/build-steam-audio.sh
M=$R/mod/ViewpointLinux/42/media
B=$R/build/java; rm -rf "$B"; mkdir -p "$B/classes"
javac --release 25 -Xlint:all,-processing -d "$B/classes" -cp "$GAME/projectzomboid.jar:$GAME/ZombieBuddy.jar" $(find "$R/src" -name '*.java')
printf 'Manifest-Version: 1.0\nImplementation-Title: ViewpointLinux\n' > "$B/MANIFEST.MF"
mkdir -p "$M/java"; jar cfm "$M/java/ViewpointLinux.jar" "$B/MANIFEST.MF" -C "$B/classes" .
N=$M/native/linux-arm64; mkdir -p "$N"
gcc -shared -fPIC -O2 -Wall -o "$N/libvplinux.so" "$R/native/vplinux.c" -ldl
install -m644 "$SA/core/build/linux-arm64-release/src/core/libphonon.so" "$N/libphonon.so"
install -m644 "$SA/fmod/b/src/libphonon_fmod.so" "$N/libphonon_fmod.so"
strip --strip-unneeded "$N/libphonon.so"
echo "built $(sha256sum "$M/java/ViewpointLinux.jar" | cut -c1-16); natives: $(ls "$N" | tr '\n' ' ')"
