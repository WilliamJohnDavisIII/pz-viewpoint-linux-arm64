package viewpointlinux;

import java.io.File;
import me.zed_0xff.zombie_buddy.Patch;
import org.lwjgl.system.SharedLibrary;

/** Runtime patches on Project Viewpoint 0.1.7 (allowed by its license, section 5); no Viewpoint code here. */
public final class Patches {
    private Patches() {}

    /** Fmod.load("fmod.dll") uses Windows' GetModuleHandle; take the game's loaded libfmod instead. */
    @Patch(className = "viewpoint.sound.Fmod", methodName = "load")
    public static class FmodLoad {
        @Patch.OnEnter(skipOn = true)
        public static boolean enter() { return Env.ON; }

        @Patch.OnExit
        public static void exit(@Patch.Argument(0) String name, @Patch.Return(readOnly = false) SharedLibrary ret) {
            if (Env.ON) ret = Env.fmod(name);
        }
    }

    /** Hand Viewpoint the version wrapper for FMOD_System_GetVersion. */
    @Patch(className = "viewpoint.sound.Fmod", methodName = "function")
    public static class FmodFunction {
        @Patch.OnExit
        public static void exit(@Patch.Argument(0) SharedLibrary lib, @Patch.Argument(1) String name,
                                @Patch.Return(readOnly = false) long ret) {
            if (Env.ON && "FMOD_System_GetVersion".equals(name)) ret = Env.versionFunction(lib, ret);
        }
    }

    /** phonon.dll / phonon_fmod.dll -> this mod's ARM64 builds. */
    @Patch(className = "viewpoint.platform.NativeFiles", methodName = "file")
    public static class NativeFile {
        @Patch.OnExit
        public static void exit(@Patch.Argument(0) String name, @Patch.Return(readOnly = false) File ret) {
            if (Env.ON) {
                File f = Env.steamAudioFile(name);
                if (f != null) ret = f;
            }
        }
    }

    /** Steam Audio counts as installed when the ARM64 files are here (the Windows DLL checksums never match). */
    @Patch(className = "viewpoint.platform.NativeFiles", methodName = "present")
    public static class Present {
        @Patch.OnExit
        public static void exit(@Patch.Argument(0) Object what, @Patch.Return(readOnly = false) boolean ret) {
            if (Env.ON && Env.isSteamAudio(what)) ret = Env.steamAudioPresent();
        }
    }

    /** Never download the Windows Steam Audio DLLs here. */
    @Patch(className = "viewpoint.platform.NativeFiles", methodName = "download")
    public static class Download {
        @Patch.OnEnter(skipOn = true)
        public static boolean enter(@Patch.Argument(0) Object set) { return Env.ON && Env.isSteamAudio(set); }
    }

    @Patch(className = "viewpoint.sound.SoundFormat", methodName = "chosen")
    public static class Outputs {
        @Patch.OnEnter
        public static void enter() { if (Env.ON) Env.fixOutputs(viewpointSoundFormat()); }
    }

    public static Class<?> viewpointSoundFormat() {
        try { return Class.forName("viewpoint.sound.SoundFormat", false, Thread.currentThread().getContextClassLoader()); }
        catch (Throwable t) {
            try { return Class.forName("viewpoint.sound.SoundFormat"); } catch (Throwable u) { return Object.class; }
        }
    }
}
