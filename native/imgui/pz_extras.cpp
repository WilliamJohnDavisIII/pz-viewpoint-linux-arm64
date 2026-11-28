// The 6 natives Project Zomboid's own imgui-java 1.86.11 build adds on top of upstream (local, for the ARM64 port).
#include <jni.h>
#include <cstdint>
#include "imgui.h"
extern "C" {
// = ImGui::GetWindowDrawList() (the game's ImGui::GetCurrentDrawList marks the window written and returns its DrawList).
JNIEXPORT jlong JNICALL Java_imgui_ImGui_nGetCurrentDrawList(JNIEnv*, jclass) { return (jlong)(intptr_t)ImGui::GetWindowDrawList(); }
// The game frees draw-data copies from its own pool and ignores other pointers; this build makes no copies.
JNIEXPORT void JNICALL Java_imgui_ImGui_nFreeDrawData(JNIEnv*, jclass, jlong) {}
// Lua-debugger TextEditor additions: no breakpoints, no executing line, never focused.
JNIEXPORT jint JNICALL Java_imgui_extension_texteditor_TextEditor_nGetBreakpointCount(JNIEnv*, jobject) { return 0; }
JNIEXPORT jint JNICALL Java_imgui_extension_texteditor_TextEditor_nGetBreakpoint(JNIEnv*, jobject, jint) { return 0; }
JNIEXPORT void JNICALL Java_imgui_extension_texteditor_TextEditor_setExecutingLine(JNIEnv*, jobject, jint) {}
JNIEXPORT jboolean JNICALL Java_imgui_extension_texteditor_TextEditor_isFocused(JNIEnv*, jobject) { return JNI_FALSE; }
}
