#pragma once
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include "slinkywinky/standalone_preview_application.hpp"

namespace slinkywinky {
// Shared startup interaction for BOTH independent preview executables.
// Only explicit YES can authorize the application's existing typed profile
// backup recovery. The recovery itself stays in the canonical application
// owner and never opens a game or changes external process state.
inline PreviewStartResult start_preview_with_profile_recovery_prompt(
        StandalonePreviewApplication& app,
        const std::filesystem::path& root,
        PreviewRenderer renderer,const wchar_t* window_title) {
    auto result=app.start(root,renderer);
    if(result!=PreviewStartResult::invalid_profile)return result;
    const int decision=MessageBoxW(nullptr,
        L"The saved local profile is invalid or unreadable.\n\n"
        L"If a valid last-saved .bak exists, you can explicitly restore it. "
        L"Before replacement the existing malformed profile is preserved "
        L"byte-for-byte as a NEW .damaged or .damaged.N file. "
        L"The .bak is not changed.\n\n"
        L"Restore the last valid backup now?",
        window_title,MB_YESNO|MB_ICONWARNING|MB_DEFBUTTON2);
    if(decision!=IDYES)return result; // No silent rollback.
    if(!app.restore_damaged_profile_from_backup(root,renderer)) {
        MessageBoxW(nullptr,
            L"Profile recovery was refused or could not be completed. "
            L"No existing damaged archive was deleted or overwritten. "
            L"Inspect the local profile, its .bak and any .damaged files "
            L"before attempting manual recovery.",
            window_title,MB_OK|MB_ICONERROR);
        return result;
    }
    // A separate start verifies the entire THREE-document startup
    // transaction; never skip appearance or Piercing validation.
    return app.start(root,renderer);
}
} // namespace slinkywinky
#endif
