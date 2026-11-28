# Viewpoint Linux ARM64

Fixes for running [Project Viewpoint](https://steamcommunity.com/sharedfiles/filedetails/?id=3809306528)
(the 3D renderer for Project Zomboid build 42) on **Linux ARM64**. Tested on an Apple M1 running
Asahi Linux, with Project Zomboid 42.22.2 on a native ARM64 Java runtime.

This is an unofficial, independently written add-on. It contains no Viewpoint files and is not
affiliated with or endorsed by the Project Viewpoint team. It patches Viewpoint at run time through
[ZombieBuddy](https://github.com/zed-0xff/ZombieBuddy), which Viewpoint's license (section 5) allows.

## What's here

| Problem on Linux ARM64 | Fix |
| --- | --- |
| Viewpoint's sound engine finds FMOD with Windows' `GetModuleHandle("fmod.dll")` | `Fmod.load` patch: use the game's already loaded `libfmod` (found in `/proc/self/maps`) |
| Viewpoint expects FMOD 2.03.09; ARM64 FMOD SDK libs are 2.03.15 (same ABI) | `native/vplinux.c`: wraps `FMOD_System_GetVersion` and reports 2.03.09 to Viewpoint only |
| Steam Audio is downloaded as Windows DLLs | `NativeFiles` patches: use ARM64 `libphonon.so` / `libphonon_fmod.so` from this mod, never download |
| Steam Audio has no native ARM64 Linux build recipe | `tools/build-steam-audio.sh` + `patches/` |
| Sound output types are WASAPI / Windows Sonic | `SoundFormat` patch: FMOD autodetect |
| Black screen: Viewpoint's settings UI needs imgui-java natives, the game ships x86-64 only | `tools/build-imgui.sh` builds a matching ARM64 `libimgui-java64.so` (with the game's 6 extra natives in `native/imgui/pz_extras.cpp`) |
| `Too many fragment shader texture samplers` on Asahi (16 per stage) | not code: run the game with `MESA_PROCESS_NAME=run` (see below) |

### The texture sampler limit

Mesa's Asahi driver supports 32 texture units per shader stage but only enables it for a few
named programs (`blender`, `run`, `ryujinx`; see `src/gallium/drivers/asahi/agx_pipe.c`). Setting
`MESA_PROCESS_NAME=run` in the game's environment takes that path (16 → 32 per stage, 80 → 160
combined), and all of Viewpoint's shaders then compile. Zink on Honeykrisp is not an alternative:
it exposes no vertex-stage storage buffers, which Viewpoint needs.

### Stock game jar

Viewpoint only enables first person on the unmodified `projectzomboid.jar` for its supported build.
If you use a modified jar (for example a self-built performance patch), turn it off when running
Viewpoint.

## Building

You need the game installed (for `projectzomboid.jar` and `ZombieBuddy.jar`), a JDK 25, gcc, and
cmake.

```sh
# 1. Steam Audio (needs the FMOD Engine SDK for Linux from fmod.com, not redistributable)
FMODROOT=/path/to/fmodstudioapi20315linux tools/build-steam-audio.sh
# 2. The add-on mod (Java patches, version shim, copies the Steam Audio libs in)
PZ_GAME_DIR=/path/to/ProjectZomboid/projectzomboid tools/build.sh
# 3. ARM64 imgui-java natives (needs a JDK 17 for imgui-java's Gradle)
JAVA_HOME=/path/to/jdk17 tools/build-imgui.sh
```

## Installing

1. Copy `mod/ViewpointLinux` into `~/Zomboid/mods/`.
2. Put the built `libimgui-java64.so` in a folder that comes before the game's `natives/` on
   `java.library.path` in your ARM64 launcher.
3. Enable ZombieBuddy, **ViewpointLinux**, then Viewpoint, in that order. ViewpointLinux must load
   before Viewpoint, because Viewpoint starts its sound engine as soon as it loads.
4. Launch with `MESA_PROCESS_NAME=run` and the stock game jar. ZombieBuddy asks once to allow the
   add-on's jar.

The add-on does nothing unless it is running on Linux aarch64.

## Limits

- DLSS and XeSS need NVIDIA or Intel GPUs and Windows; FSR is not ported. Use Viewpoint's built-in
  TAA / TAA+ with a lower render resolution instead.
- On an M1 (16 GB, shared CPU/GPU memory) only Viewpoint's Vanilla mode with the Potato preset is
  smoothly playable. Lowering the memory caps in `~/Zomboid/viewpoint-live.properties` helps.
- Written against Viewpoint 0.1.7. A Viewpoint update that renames the patched methods breaks the
  patches; they log `[ViewpointLinux]` lines in `console.txt`.
