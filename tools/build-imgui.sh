#!/usr/bin/env bash
# Build libimgui-java64.so for Linux aarch64, matching the imgui-java build Project Zomboid 42.22 ships
# (1.86.11-8-g3e33dde, x86-64 only). Viewpoint's settings window needs it. The game's build also has
# 6 Indie Stone-only natives; native/imgui/pz_extras.cpp provides them.
#
# Needs: git, a JDK 17 for imgui-java's Gradle 7.4.2 (JAVA_HOME), g++.
# Install the result into the folder your ARM64 setup puts on java.library.path (ahead of the game's natives/).
#
#   JAVA_HOME=/path/to/jdk17 tools/build-imgui.sh [workdir]
set -euo pipefail
R=$(cd "$(dirname "$0")/.." && pwd)
W=${1:-$R/build/ext}
mkdir -p "$W"; cd "$W"
[ -d imgui-java ] || git clone https://github.com/SpaiR/imgui-java.git
cd imgui-java; git checkout -q 3e33dde; git submodule update --init --recursive
# Generates the JNI C++ sources. Its own native build uses ant + x86 flags, so compile them directly.
./gradlew --no-daemon :imgui-binding:generateLibs -Denvs=linux -Dlocal || true
J=imgui-binding/build/jni
[ -f "$J/imgui.h" ] || { echo "generateLibs produced no sources in $J" >&2; exit 1; }
cp "$R/native/imgui/pz_extras.cpp" "$J/"
O=imgui-binding/build/obj-arm64; mkdir -p "$O"
(cd "$J" && ls *.cpp | xargs -P"${JOBS:-$(nproc)}" -I{} g++ -c -O2 -fPIC -w -Ijni-headers -Ijni-headers/linux -I. {} -o "../obj-arm64/{}.o")
g++ -shared -o imgui-binding/build/libimgui-java64.so "$O"/*.o
strip --strip-unneeded imgui-binding/build/libimgui-java64.so
echo "built $PWD/imgui-binding/build/libimgui-java64.so"
