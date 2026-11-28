#!/usr/bin/env bash
# Build Steam Audio (libphonon.so) and its FMOD plugin (libphonon_fmod.so) natively on Linux aarch64.
# Upstream only cross-compiles arm64 from x86 with gcc-9 and a /sysroot; the patches in ../patches
# make it a plain native build with a current gcc and CMake 4.
#
# Needs: git, cmake, python3, gcc/g++, and the FMOD Engine SDK for Linux (2.03.x, from fmod.com;
# its EULA does not allow redistribution, so get it yourself). Point FMODROOT at the unpacked SDK.
#
#   FMODROOT=~/fmodstudioapi20315linux tools/build-steam-audio.sh [workdir]
set -euo pipefail
R=$(cd "$(dirname "$0")/.." && pwd)
W=${1:-$R/build/ext}
: "${FMODROOT:?set FMODROOT to the FMOD Engine SDK for Linux}"
export CMAKE_POLICY_VERSION_MINIMUM=3.5 CMAKE_BUILD_PARALLEL_LEVEL=${JOBS:-$(nproc)}
SA_REV=f943b4204b876bc3096b1c3d308784536d461876   # tested (Steam Audio 4.8.1)
mkdir -p "$W"; cd "$W"
[ -d steam-audio ] || git clone https://github.com/ValveSoftware/steam-audio.git
cd steam-audio; git checkout -q "$SA_REV"
git apply --check "$R/patches/steam-audio-native-arm64-toolchain.patch" -p0 2>/dev/null \
  && git apply -p0 "$R/patches/steam-audio-native-arm64-toolchain.patch"

cd core/build
# First run fetches all deps; flatbuffers fails to build until patched, so allow that.
python3 get_dependencies.py -p linux -a arm64 || true
FB=../deps-build/flatbuffers/src/flatbuffers
(cd "$FB" && { git apply --check -p0 "$R/patches/flatbuffers-no-absl-no-werror.patch" 2>/dev/null \
  && git apply -p0 "$R/patches/flatbuffers-no-absl-no-werror.patch" || true; })
rm -rf ../deps-build/flatbuffers/build
python3 get_dependencies.py -p linux -a arm64 --dependency flatbuffers
python3 build.py -p linux -a arm64 -c release -o generate
python3 build.py -p linux -a arm64 -c release -o build --parallel "$CMAKE_BUILD_PARALLEL_LEVEL"
CORE=$PWD/linux-arm64-release/src/core

# FMOD plugin: its CMake looks for phonon in fmod/include + fmod/lib/linux-x64 (the x64 name is hard-coded).
cd ../../fmod
mkdir -p include/phonon lib/linux-x64 b
cp ../core/src/core/phonon.h ../core/src/core/phonon_interfaces.h "$CORE/phonon_version.h" include/phonon/
cp "$CORE/libphonon.so" lib/linux-x64/
cd b
cmake .. -DCMAKE_BUILD_TYPE=Release -DCMAKE_MODULE_PATH="$PWD/../build"
make -j"$CMAKE_BUILD_PARALLEL_LEVEL"
echo "libphonon.so:      $CORE/libphonon.so"
echo "libphonon_fmod.so: $PWD/src/libphonon_fmod.so"
