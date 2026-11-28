package viewpointlinux;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.lwjgl.system.JNI;
import org.lwjgl.system.Library;
import org.lwjgl.system.SharedLibrary;

/** Helpers called from the advice that ZombieBuddy inlines into Viewpoint's classes (so: public). */
public final class Env {
    private Env() {}

    public static final boolean ON = System.getProperty("os.name", "").toLowerCase().contains("linux")
        && System.getProperty("os.arch", "").matches("aarch64|arm64");

    /** Viewpoint's Windows library names -> the ARM64 builds shipped in this mod. */
    private static final Map<String, String> STEAM_AUDIO = Map.of(
        "phonon.dll", "libphonon.so",
        "phonon_fmod.dll", "libphonon_fmod.so");

    private static File nativeDir;
    private static SharedLibrary shim;
    private static boolean outputsFixed;

    static void log(String s) { System.out.println("[ViewpointLinux] " + s); }

    public static synchronized File nativeDir() {
        if (nativeDir != null) return nativeDir;
        File d = null;
        try {
            File jar = new File(Env.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            d = new File(jar.getParentFile().getParentFile(), "native/linux-arm64");   // media/java/x.jar -> media/native
        } catch (Throwable t) { /* fall through */ }
        if (d == null || !d.isDirectory())
            d = new File(System.getProperty("user.home"), "Zomboid/mods/ViewpointLinux/42/media/native/linux-arm64");
        nativeDir = d;
        log("natives from " + d);
        return d;
    }

    /** ARM64 Steam Audio file for one of Viewpoint's names, or null for every other file. */
    public static File steamAudioFile(String name) {
        String so = name == null ? null : STEAM_AUDIO.get(name);
        return so == null ? null : new File(nativeDir(), so);
    }

    public static boolean steamAudioPresent() {
        for (String so : STEAM_AUDIO.values()) if (!new File(nativeDir(), so).isFile()) return false;
        return true;
    }

    public static boolean isSteamAudio(Object setOrLibrary) {
        if (setOrLibrary == null) return false;
        String s = setOrLibrary.toString();
        return s.equals("STEAM_AUDIO") || s.contains("name=phonon");
    }

    /** The game's already loaded copy of libfmod / libfmodstudio, found in /proc/self/maps. */
    public static SharedLibrary fmod(String windowsName) {
        String want = windowsName.startsWith("fmodstudio") ? "/libfmodstudio" : "/libfmod";
        String path = null;
        try {
            for (String line : Files.readAllLines(Path.of("/proc/self/maps"))) {
                int i = line.indexOf('/');
                if (i < 0) continue;
                String p = line.substring(i);
                String base = p.substring(p.lastIndexOf('/'));
                if (base.startsWith(want + ".so") || base.startsWith(want + "L.so")) { path = p; break; }
            }
        } catch (Throwable t) { log("could not read /proc/self/maps: " + t); }
        if (path == null) path = want.substring(1) + ".so.14";   // let dlopen find it on the library path
        log(windowsName + " -> " + path);
        return Library.loadNative(Env.class, "viewpoint", path);
    }

    /** Address Viewpoint should call for FMOD_System_GetVersion: the real one, reported as 2.03.09. */
    public static long versionFunction(SharedLibrary core, long real) {
        try {
            synchronized (Env.class) {
                if (shim == null) shim = Library.loadNative(Env.class, "viewpoint", new File(nativeDir(), "libvplinux.so").getAbsolutePath());
            }
            if (real != 0) JNI.callPV(real, shim.getFunctionAddress("vpl_set_real"));
            long f = shim.getFunctionAddress("vpl_FMOD_System_GetVersion");
            if (f != 0) return f;
        } catch (Throwable t) { log("version shim failed, Viewpoint sees the real FMOD version: " + t); }
        return real;
    }

    /** Viewpoint's sound outputs are WASAPI / Windows Sonic; here FMOD should pick its Linux output itself. */
    public static void fixOutputs(Class<?> soundFormat) {
        if (outputsFixed) return;
        outputsFixed = true;
        try {
            var f = soundFormat.getDeclaredField("OUTPUT_TYPES");
            f.setAccessible(true);
            int[] types = (int[]) f.get(null);
            for (int i = 0; i < types.length; i++) if (types[i] == 6 || types[i] == 17) types[i] = 0;  // -> AUTODETECT
            log("sound outputs set to FMOD autodetect");
        } catch (Throwable t) { log("could not change the sound outputs: " + t); }
    }
}
