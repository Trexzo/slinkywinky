#ifdef _WIN32
#define NOMINMAX
#include <windows.h>
#include "slinkywinky/windows_stop_gate.hpp"
#include "slinkywinky/windows_menu_operator_events.hpp"
// R94: compiled PID-scoped event names must exactly match the target JNI DLL;
// never substitute a Java Attach for these owner-process control events.
#include <cstdint>
#include <filesystem>
#include <iostream>
#include <string>
#include <cwctype>
#include <vector>

namespace {
std::wstring quoted(const std::wstring& s) {
    // Paths derived from our own executable/JDK; reject quotes in all user arguments.
    return L"\"" + s + L"\"";
}
bool regular_file_exists(const std::filesystem::path& file) {
    std::error_code ec;
    return std::filesystem::is_regular_file(file, ec);
}
bool numeric(const std::wstring& value) {
    if (value.empty() || value.size() > 10) return false;
    for (wchar_t ch : value) if (ch < L'0' || ch > L'9') return false;
    return true;
}
}
int wmain(int argc, wchar_t** argv) {
    const bool list = argc == 3 && std::wstring(argv[1]) == L"list";
    const bool attach = (argc == 4 || argc == 5) && std::wstring(argv[1]) == L"attach";
    const std::wstring option = argc == 5 ? argv[4] : L"";
    // R465: the Java 8 dynamic-JVMTI breakpoint path cannot establish
    // an authenticated tick. In attach-test mode it previously fell
    // through to the ordinary "probe" and produced a false success.
    // Refuse this legacy option BEFORE spawning Java or touching any JVM.
    if (attach && option == L"--tick-probe") {
        std::wcerr << L"R465_UNSUPPORTED_LATE_JVMTI_TICK_PROBE: "
                      L"use the separately gated Java 8 --hook-probe Instrumentation path\n";
        return 2;
    }
    const bool two_class_option=
        option==L"--original-two-class-source-r1205";
    const bool original_jump_option=
        option==L"--original-no-jump-delay=36000";
    const bool original_combined_option=
        option==L"--original-no-jump-and-sprint=36000";
    const bool original_hotkey_controller=
        option==L"--original-module-hotkeys=36000";
    const bool original_native_controller=
        option==L"--original-module-hotkeys-native=36000";
    const bool source_option=option == L"--source-tick-readonly" ||
                             option == L"--source-tick-readonly=600" ||
                             option == L"--source-click-readonly" ||
                             option == L"--source-click-readonly=600" ||
                             option == L"--source-network-readonly" ||
                             option == L"--source-network-readonly=600" ||
                             // R1110 explicit read-only original ave.ag click
                             // source joins the existing native hook route.
                             option == L"--original-click-counter-readonly-r1090" ||
                             // R1132: separately consented original JNI
                             // No Hit Delay proposal shadow (game writes OFF).
                             option == L"--original-nohit-native-shadow-readonly-r1130";
    const bool hook_option = source_option || option == L"--hook-probe" ||
                             option == L"--hook-probe=120" ||
                             option == L"--hook-probe=600" ||
                             option == L"--hook-probe=continuous";
    const bool stop_option = option == L"--stop-observation";
    const bool render_preflight = option == L"--render-preflight";
    const bool render_callback = option == L"--render-callback=8";
    const bool no_hurt_cam_canary = option == L"--no-hurt-cam-render-canary=8";
    const bool no_hurt_cam_action = option == L"--no-hurt-cam-render-action=1";
    const bool no_hurt_cam_eight = option == L"--no-hurt-cam-render-action=8";
    const bool no_hurt_cam_long = option == L"--no-hurt-cam-render-action=36000";
    const bool no_hurt_cam_stop = option == L"--no-hurt-cam-render-stop";
    const bool render_context = option == L"--render-context=8";
    const bool render_window_audit = option == L"--render-window-audit=8";
    const bool render_overlay = option == L"--render-overlay=8";
    const bool render_multiframe = option == L"--render-overlay=72";
    const bool render_retained = option == L"--render-retained=72";
    const bool render_operator = option == L"--render-menu=operator";
    const bool render_visibility = option == L"--render-visibility=72";
    const bool manual_visibility = option == L"--render-visibility=manual";
    const bool toggle_visibility = option == L"--toggle-visibility";
    const bool stop_visibility = option == L"--stop-visibility";
    // R100: no Attach, keystroke synthesis or Minecraft window messages.
    const std::wstring operator_options[9]={
        L"--menu-next-tab",L"--menu-previous-tab",L"--menu-next-row",
        L"--menu-previous-row",L"--menu-expand",L"--menu-toggle-preview",
        L"--menu-increase",L"--menu-decrease",L"--menu-stop"
    };
    int operator_slot=-1;
    for(int i=0;i<9;i++)
        if(option==operator_options[i])operator_slot=i;
    const bool operator_command=operator_slot>=0;
    if ((!list && !attach) || (attach && !numeric(argv[2])) ||
        (argc == 5 && option != L"--instrument-probe" && !hook_option && !stop_option && !render_preflight && !render_callback && !no_hurt_cam_canary && !no_hurt_cam_action && !no_hurt_cam_eight &&
         !no_hurt_cam_long && !no_hurt_cam_stop && !render_context && !render_window_audit && !render_overlay && !render_multiframe && !render_retained && !render_operator && !render_visibility && !manual_visibility &&
         !toggle_visibility && !stop_visibility && !operator_command &&
         !two_class_option && !original_jump_option &&
         !original_combined_option && !original_hotkey_controller &&
         !original_native_controller)) {
        std::wcerr << L"Usage: slinkywinky_loader.exe list JDK8_HOME\n"
                   << L"   or: slinkywinky_loader.exe attach PID JDK8_HOME [--hook-probe[=120|600|continuous]|--source-tick-readonly[=600]|--source-click-readonly[=600]|--source-network-readonly[=600]|--stop-observation|--render-preflight|--render-callback=8|--no-hurt-cam-render-canary=8|--no-hurt-cam-render-action=1|--no-hurt-cam-render-action=8|--no-hurt-cam-render-action=36000|--no-hurt-cam-render-stop|--original-no-jump-delay=36000|--original-no-jump-and-sprint=36000|--original-module-hotkeys=36000|--original-module-hotkeys-native=36000|--render-context=8|--render-window-audit=8|--render-overlay=8|--render-overlay=72|--render-retained=72|--render-menu=operator|--render-visibility=72|--render-visibility=manual|--toggle-visibility|--stop-visibility|--menu-next-tab|--menu-previous-tab|--menu-next-row|--menu-previous-row|--menu-expand|--menu-toggle-preview|--menu-increase|--menu-decrease|--menu-stop]\n";
        return 2;
    }
    // R100 producer is serialized by a process-birth-scoped named mutex.
    // It only reports SUCCESS after the original WGL owner has acknowledged
    // this exact action; an ambiguous timeout or rejected action fails closed.
    if(operator_command) {
        std::uint64_t pidWide=0,birth=0;
        try {pidWide=std::stoull(std::wstring(argv[2]));}
        catch(...) {return 2;}
        if(!pidWide || pidWide>0xffffffffULL)return 2;
        const auto pid=static_cast<std::uint32_t>(pidWide);
        if(!slinkywinky::menu_operator_process_birth(pid,&birth))return 2;
        const auto mutexName=slinkywinky::menu_operator_event_name(pid,birth,11);
        const auto uncertainName=slinkywinky::menu_operator_event_name(pid,birth,12);
        // Open the receiver-owned session latch BEFORE the sender mutex.
        // A sender must never create a standalone command channel.
        HANDLE uncertain=OpenEventW(EVENT_MODIFY_STATE|SYNCHRONIZE,
                                    FALSE,uncertainName.c_str());
        if(!uncertain) {
            std::wcerr<<L"ATTACH_RESULT=FAIL R223 no active original-menu session\n";
            return 2;
        }
        HANDLE producer=CreateMutexW(nullptr,FALSE,mutexName.c_str());
        if(!producer) {
            CloseHandle(uncertain);
            return 2;
        }
        const auto claim=slinkywinky::menu_operator_claim_mutex(
            producer,uncertain);
        if(claim!=slinkywinky::MenuOperatorClaim::Acquired) {
            CloseHandle(producer);
            CloseHandle(uncertain);
            std::wcerr<<(claim==slinkywinky::MenuOperatorClaim::Abandoned ?
                L"ATTACH_RESULT=FAIL R223 abandoned sender poisoned session\n":
                L"ATTACH_RESULT=FAIL R223 command producer busy/uncertain\n");
            return 2;
        }
        const auto commandName=slinkywinky::menu_operator_event_name(pid,birth,operator_slot);
        const auto successName=slinkywinky::menu_operator_event_name(pid,birth,9);
        const auto refusedName=slinkywinky::menu_operator_event_name(pid,birth,10);
        HANDLE command=OpenEventW(EVENT_MODIFY_STATE,FALSE,commandName.c_str());
        HANDLE success=OpenEventW(EVENT_MODIFY_STATE|SYNCHRONIZE,FALSE,successName.c_str());
        HANDLE rejected=OpenEventW(EVENT_MODIFY_STATE|SYNCHRONIZE,FALSE,refusedName.c_str());
        DWORD reply=WAIT_FAILED;
        // R223 claim already validated an unpoisoned session while
        // holding this exclusive process-birth-scoped producer mutex.
        if(command && success && rejected &&
           ResetEvent(success) && ResetEvent(rejected) && SetEvent(command)) {
            const HANDLE acknowledgments[2]={success,rejected};
            reply=WaitForMultipleObjects(2,acknowledgments,FALSE,2500);
        }
        // Poison BEFORE releasing producer lock, not after another sender
        // can reset the shared ACK and mistake an old reply for its own.
        if(uncertain && reply!=WAIT_OBJECT_0 && reply!=WAIT_OBJECT_0+1)
            SetEvent(uncertain);
        if(command)CloseHandle(command);
        if(success)CloseHandle(success);
        if(rejected)CloseHandle(rejected);
        if(uncertain)CloseHandle(uncertain);
        ReleaseMutex(producer);
        CloseHandle(producer);
        if(reply==WAIT_OBJECT_0) {
            std::wcout<<L"ATTACH_RESULT=SUCCESS pid="<<pid<<L" mode="<<
                         operator_options[operator_slot].substr(2)<<L"\n";
            return 0;
        }
        std::wcerr<<(reply==WAIT_OBJECT_0+1?
            L"ATTACH_RESULT=FAIL R100 menu action refused\n":
            L"ATTACH_RESULT=FAIL R100 no acknowledged active operator session\n");
        return 2;
    }
    // R94 named controls do NOT use the Java Attach API (safepoint). They
    // work only while the owner-PID JNI renderer has created the events.
    if(toggle_visibility || stop_visibility) {
        std::uint64_t target=0;
        try {target=std::stoull(std::wstring(argv[2]));}
        catch(...) {return 2;}
        if(!target || target>0xffffffffULL)return 2;
        const auto eventName=toggle_visibility ?
            slinkywinky::visibility_toggle_event_name(static_cast<std::uint32_t>(target)):
            slinkywinky::visibility_stop_event_name(static_cast<std::uint32_t>(target));
        HANDLE event=OpenEventW(EVENT_MODIFY_STATE,FALSE,eventName.c_str());
        if(!event) {
            std::wcerr << L"ATTACH_RESULT=FAIL no active R94 visibility gate for PID\n";
            return 2;
        }
        const BOOL sent=SetEvent(event);
        CloseHandle(event);
        if(!sent)return 2;
        std::wcout << L"ATTACH_RESULT=SUCCESS pid=" << target <<
                      (toggle_visibility?L" mode=toggle-visibility\n":
                                         L" mode=stop-visibility\n");
        return 0;
    }
    // Never enter the Java Attach API for an active continuous session. It may
    // require a JVM safepoint while our tick instrumentation is executing.
    // This separate event has one power only: request cooperative shutdown.
    if(stop_option) {
        std::uint64_t target=0;
        try { target=std::stoull(std::wstring(argv[2])); }
        catch(...) {return 2;}
        if(target==0 || target>0xffffffffULL)return 2;
        const auto eventName=slinkywinky::continuous_stop_event_name(
            static_cast<std::uint32_t>(target));
        // R468.1: stop is an irrevocable, single-use request. SetEvent on a
        // manual-reset event succeeds even when it is ALREADY signaled:
        // therefore "SetEvent succeeded" cannot be a second stop receipt.
        // Serialize senders for this PID, inspect the live owner's event
        // state under that lock, then signal at most once.
        HANDLE signal=OpenEventW(EVENT_MODIFY_STATE|SYNCHRONIZE,
                                 FALSE,eventName.c_str());
        if(!signal) {
            std::wcerr << L"ATTACH_RESULT=FAIL no active continuous stop gate for PID\n";
            return 2;
        }
        const auto mutexName=eventName+L"-OneShotSender-v1";
        HANDLE senderMutex=CreateMutexW(nullptr,FALSE,mutexName.c_str());
        if(!senderMutex) {
            CloseHandle(signal);
            std::wcerr << L"ATTACH_RESULT=FAIL stop sender lock unavailable\n";
            return 2;
        }
        const DWORD claimed=WaitForSingleObject(senderMutex,0);
        if(claimed!=WAIT_OBJECT_0) {
            // An abandoned mutex is ambiguous; never guess whether the
            // previous process already sent its one allowed request.
            if(claimed==WAIT_ABANDONED)ReleaseMutex(senderMutex);
            CloseHandle(senderMutex);
            CloseHandle(signal);
            std::wcerr << L"ATTACH_RESULT=FAIL stop sender busy/uncertain\n";
            return 2;
        }
        const DWORD prior=WaitForSingleObject(signal,0);
        const BOOL requested=(prior==WAIT_TIMEOUT) ? SetEvent(signal) : FALSE;
        ReleaseMutex(senderMutex);
        CloseHandle(senderMutex);
        CloseHandle(signal);
        if(!requested) {
            std::wcerr << (prior==WAIT_OBJECT_0 ?
                L"ATTACH_RESULT=FAIL stop was already requested\n" :
                L"ATTACH_RESULT=FAIL stop event cannot be admitted\n");
            return 2;
        }
        std::wcout << L"ATTACH_RESULT=SUCCESS pid=" << target
                   << L" mode=stop-observation\n";
        return 0;
    }
    const std::filesystem::path home = list ? argv[2] : argv[3];
    const auto java = home / L"bin" / L"java.exe";
    const auto tools = home / L"lib" / L"tools.jar";
    wchar_t self[MAX_PATH] = {};
    if (!GetModuleFileNameW(nullptr, self, MAX_PATH)) return 2;
    const auto folder = std::filesystem::path(self).parent_path();
    const auto agent = folder / L"slinkywinky_agent.dll";
    const auto instrument = folder / L"slinkywinky_instrument.jar";
    const auto classes = folder / L"attach-classes";
    if (!regular_file_exists(java) || !regular_file_exists(tools) || !regular_file_exists(agent) ||
        (argc == 5 && (option == L"--instrument-probe" || two_class_option ||
         original_jump_option || original_combined_option ||
         original_hotkey_controller || original_native_controller ||
         hook_option || stop_option || render_preflight || render_callback || no_hurt_cam_canary || no_hurt_cam_action || no_hurt_cam_eight ||
         no_hurt_cam_long || no_hurt_cam_stop || render_context || render_window_audit || render_overlay || render_multiframe || render_retained || render_operator || render_visibility || manual_visibility) &&
         !regular_file_exists(instrument)) ||
        (argc == 5 && (original_native_controller || hook_option ||
          render_context || render_window_audit || render_overlay ||
          render_multiframe || render_retained || render_operator ||
          render_visibility) &&
         !regular_file_exists(folder / L"slinkywinky_jni.dll")) ||
        !regular_file_exists(classes / L"dev" / L"slinkywinky" / L"attach" / L"AttachMain.class")) {
        std::wcerr << L"Missing JDK8 tools.jar, executable, native agent or attach helper.\n";
        return 2;
    }
    if ((list ? std::wstring(argv[2]) : std::wstring(argv[3])).find(L'"') != std::wstring::npos)
        return 2;
    std::wstring command = quoted(java.wstring()) + L" -cp " +
        quoted(classes.wstring() + L";" + tools.wstring()) +
        L" dev.slinkywinky.attach.AttachMain ";
    if (list) command += L"list";
    else command += L"attach " + std::wstring(argv[2]) + L" " + quoted(agent.wstring()) +
        (argc == 5 ? L" " + std::wstring(argv[4]) : L"");
    std::vector<wchar_t> commandBuffer(command.begin(), command.end());
    commandBuffer.push_back(L'\0');
    STARTUPINFOW startup{};
    startup.cb = sizeof(startup);
    PROCESS_INFORMATION process{};
    if (!CreateProcessW(java.c_str(), commandBuffer.data(), nullptr, nullptr,
                        FALSE, 0, nullptr, folder.c_str(), &startup, &process)) {
        std::wcerr << L"Java 8 attach helper could not start. Win32 code: " << GetLastError() << L'\n';
        return 2;
    }
    CloseHandle(process.hThread);
    WaitForSingleObject(process.hProcess, INFINITE);
    DWORD exitCode = 2;
    GetExitCodeProcess(process.hProcess, &exitCode);
    CloseHandle(process.hProcess);
    return static_cast<int>(exitCode);
}
#else
int main() { return 2; }
#endif
