// Viewpoint compares FMOD_System_GetVersion with the 2.03.09 its build expects. Here the game runs
// FMOD 2.03.15 (arm64 SDK libs), the same 2.03 ABI, and the game's own integration already sees
// 2.03.09 through pzshim. This gives Viewpoint the same answer.
#define _GNU_SOURCE
#include <dlfcn.h>
#include <stdio.h>
typedef int (*getver_t)(void *, unsigned int *, unsigned int *);
static getver_t real;
__attribute__((visibility("default"))) void vpl_set_real(void *fn) { real = (getver_t)fn; }
__attribute__((visibility("default"))) int vpl_FMOD_System_GetVersion(void *sys, unsigned int *ver, unsigned int *build) {
    if (!real) {
        const char *names[] = { "libfmod.so.14", "libfmodL.so.14", "libfmod.so" };
        for (int i = 0; i < 3 && !real; i++) {
            void *h = dlopen(names[i], RTLD_NOW | RTLD_NOLOAD);
            if (h) real = (getver_t)dlsym(h, "FMOD_System_GetVersion");
        }
        if (!real) real = (getver_t)dlsym(RTLD_DEFAULT, "FMOD_System_GetVersion");
        if (!real) { fprintf(stderr, "[ViewpointLinux] FMOD_System_GetVersion not found\n"); return 1; }
    }
    int r = real(sys, ver, build);
    if (r == 0 && ver && (*ver >> 8) == 0x203) *ver = 0x20309;
    return r;
}
