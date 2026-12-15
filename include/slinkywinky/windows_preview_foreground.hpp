#pragma once
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#define WIN32_LEAN_AND_MEAN
#include <windows.h>

namespace slinkywinky {
// One operator-input admission predicate for the independent Win32 windows.
// Not an injected input hook; tests and production call only their own HWND.
inline bool preview_foreground_window(HWND hwnd) noexcept {
    return hwnd && IsWindowVisible(hwnd) && !IsIconic(hwnd) &&
           GetForegroundWindow()==hwnd;
}
inline bool preview_exclusive_input(HWND hwnd) noexcept {
    return preview_foreground_window(hwnd) && GetFocus()==hwnd;
}
} // namespace slinkywinky
#endif
