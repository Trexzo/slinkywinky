// Real standalone Win32 executable smoke. Own windows only: no game,
// keyboard synthesis, process injection, screen capture or external HWNDs.
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include "slinkywinky/menu.hpp"
#include "slinkywinky/settings.hpp"
#include "slinkywinky/windows_preview_gdi_click.hpp"
#include <chrono>
#include <cstring>
#include <cstdio>
#include <filesystem>
#include <stdexcept>
#include <string>
#include <thread>

using namespace slinkywinky;
namespace {
#define CHECK(x) do {if(!(x))throw std::runtime_error("real desktop operator line "+std::to_string(__LINE__)+": " #x);}while(false)
struct TestRoot {
    std::filesystem::path root;
    TestRoot() {
        root=std::filesystem::temp_directory_path()/
            ("slinkywinky-operator-win-"+std::to_string(
               std::chrono::steady_clock::now().time_since_epoch().count()));
        CHECK(std::filesystem::create_directory(root));
    }
    ~TestRoot() {
        std::error_code e;
        if(!root.empty())std::filesystem::remove_all(root,e);
    }
};
struct Child {
    std::string label;
    const char* stage="unknown";
    PROCESS_INFORMATION process{};
    HWND hwnd=nullptr;
    ~Child(){
        if(process.hProcess) {
            if(WaitForSingleObject(process.hProcess,0)==WAIT_TIMEOUT){
                if(hwnd && IsWindow(hwnd))PostMessageW(hwnd,WM_CLOSE,0,0);
                if(WaitForSingleObject(process.hProcess,2000u)==WAIT_TIMEOUT)
                    TerminateProcess(process.hProcess,98u); // Own test child only.
            }
            CloseHandle(process.hThread);
            CloseHandle(process.hProcess);
        }
    }
    bool run(const std::filesystem::path& executable,
             const std::filesystem::path& settingsRoot) {
        label=executable.filename().string();
        wchar_t priorBuffer[32768]{};
        const DWORD count=GetEnvironmentVariableW(L"LOCALAPPDATA",priorBuffer,32768u);
        CHECK(count<32768u);
        const bool present=count!=0;
        CHECK(SetEnvironmentVariableW(L"LOCALAPPDATA",settingsRoot.c_str()));
        STARTUPINFOW startup{};startup.cb=sizeof(startup);
        startup.dwFlags=STARTF_USESHOWWINDOW;
        startup.wShowWindow=SW_SHOWNORMAL;
        const bool started=CreateProcessW(executable.c_str(),nullptr,
            nullptr,nullptr,FALSE,0,nullptr,nullptr,&startup,&process)!=0;
        CHECK(SetEnvironmentVariableW(L"LOCALAPPDATA",
            present?priorBuffer:nullptr));
        return started;
    }
    bool exited(DWORD* code=nullptr) const {
        if(!process.hProcess ||
           WaitForSingleObject(process.hProcess,0)!=WAIT_OBJECT_0)return false;
        DWORD status=0;
        if(!GetExitCodeProcess(process.hProcess,&status))return false;
        if(code)*code=status;
        return true;
    }
    bool quit_without_wm_destroy() {
        // WM_QUIT is a thread message, not WM_CLOSE. This exercises the
        // real executable entrypoint's fallback HWND retirement path,
        // without injecting input into a game or external window.
        if(!hwnd || !IsWindow(hwnd))return false;
        const DWORD thread=GetWindowThreadProcessId(hwnd,nullptr);
        if(!thread || !PostThreadMessageW(thread,WM_QUIT,0,0))return false;
        if(WaitForSingleObject(process.hProcess,10000u)!=WAIT_OBJECT_0)
            return false;
        DWORD code=999u;
        return GetExitCodeProcess(process.hProcess,&code) && code==0u;
    }
    bool close(){
        const bool available=hwnd && IsWindow(hwnd);
        const bool posted=available && PostMessageW(hwnd,WM_CLOSE,0,0)!=0;
        const DWORD wait=WaitForSingleObject(process.hProcess,10000u);
        DWORD code=999u;
        const bool read=GetExitCodeProcess(process.hProcess,&code)!=0;
        std::fprintf(stderr,
            "STANDALONE_CHILD_EXIT stage=%s executable=%s pid=%lu hwnd=%d posted=%d wait=%lu code=0x%08lx read=%d\n",
            stage,label.c_str(),static_cast<unsigned long>(process.dwProcessId),
            available?1:0,posted?1:0,static_cast<unsigned long>(wait),
            static_cast<unsigned long>(code),read?1:0);
        return (posted || !available) && wait==WAIT_OBJECT_0 &&
               read && code==0u;
    }
};
HWND child_window(const Child& child,const wchar_t* cls,
                  unsigned timeout_ms=10000u) {
    for(unsigned n=0;n<timeout_ms/20u;++n) {
        HWND current=nullptr;
        while((current=FindWindowExW(nullptr,current,cls,nullptr))){
            DWORD pid=0;GetWindowThreadProcessId(current,&pid);
            if(pid==child.process.dwProcessId)return current;
        }
        if(child.exited())break;
        Sleep(20);
    }
    return nullptr;
}
bool deliver(HWND hwnd,UINT message,WPARAM wp=0,LPARAM lp=0) {
    DWORD_PTR response=0;
    return SendMessageTimeoutW(hwnd,message,wp,lp,
        SMTO_ABORTIFHUNG|SMTO_BLOCK,5000u,&response)!=0;
}
bool focused(HWND hwnd) {
    DWORD pid=0;
    const DWORD thread=GetWindowThreadProcessId(hwnd,&pid);
    if(!thread || !IsWindowVisible(hwnd) || IsIconic(hwnd))return false;
    GUITHREADINFO details{};details.cbSize=sizeof(details);
    return GetForegroundWindow()==hwnd &&
           GetGUIThreadInfo(thread,&details) && details.hwndFocus==hwnd;
}
bool acquire_focus(HWND hwnd){
    const DWORD parentThread=GetCurrentThreadId();
    const DWORD childThread=GetWindowThreadProcessId(hwnd,nullptr);
    const bool joined=parentThread!=childThread &&
                      AttachThreadInput(parentThread,childThread,TRUE)!=0;
    ShowWindow(hwnd,SW_SHOWNORMAL);
    SetForegroundWindow(hwnd);
    if(joined){
        SetFocus(hwnd);
        AttachThreadInput(parentThread,childThread,FALSE);
    }
    for(int i=0;i<30;++i){
        if(focused(hwnd))return true;
        Sleep(20);
    }
    return false;
}
// Unlike SendMessage(WM_LBUTTONDOWN), SendInput updates the OS mouse state
// that accompanies real WM_MOUSEMOVE deliveries. Use it ONLY for a known
// owned child that is visibly foreground, and NEVER target another window.
// This is a strict acceptance attempt, not a retry or a production hook.
struct OwnedPhysicalClick {
    bool positioned=false;
    bool down_sent=false;
    bool capture_seen=false;
    bool up_sent=false;
    bool capture_released=false;
    bool owner_retained=false;
    bool success() const noexcept {
        return positioned && down_sent && capture_seen && up_sent &&
               capture_released && owner_retained;
    }
};
OwnedPhysicalClick physical_click_own_child(HWND hwnd,int clientX,int clientY) {
    OwnedPhysicalClick receipt{};
    if(!focused(hwnd))return receipt;
    POINT original{};
    if(!GetCursorPos(&original))return receipt;
    POINT point{clientX,clientY};
    if(!ClientToScreen(hwnd,&point))return receipt;
    RECT client{};
    if(!GetClientRect(hwnd,&client) ||
       clientX<0 || clientY<0 ||
       clientX>=client.right || clientY>=client.bottom)
        return receipt;
    if(!SetCursorPos(point.x,point.y))return receipt;
    receipt.positioned=true;
    // The target must still be our own visible window at this exact
    // physical screen point. No cross-process/game or arbitrary HWND clicks.
    if(!focused(hwnd) || WindowFromPoint(point)!=hwnd) {
        SetCursorPos(original.x,original.y);
        return receipt;
    }
    const DWORD ownerThread=GetWindowThreadProcessId(hwnd,nullptr);
    auto capture=[ownerThread]() -> HWND {
        GUITHREADINFO info{};info.cbSize=sizeof(info);
        return GetGUIThreadInfo(ownerThread,&info)?info.hwndCapture:nullptr;
    };
    INPUT down{};down.type=INPUT_MOUSE;
    down.mi.dwFlags=MOUSEEVENTF_LEFTDOWN;
    INPUT up{};up.type=INPUT_MOUSE;
    up.mi.dwFlags=MOUSEEVENTF_LEFTUP;
    receipt.down_sent=SendInput(1,&down,sizeof(down))==1u;
    if(receipt.down_sent) {
        // Wait for this genuine press to be admitted by the child WndProc
        // before releasing. No second press or replacement click is sent.
        for(int i=0;i<80;++i) {
            if(capture()==hwnd){receipt.capture_seen=true;break;}
            Sleep(10);
        }
        receipt.owner_retained=focused(hwnd);
        receipt.up_sent=SendInput(1,&up,sizeof(up))==1u;
        if(receipt.up_sent) {
            for(int i=0;i<80;++i) {
                if(capture()!=hwnd){
                    receipt.capture_released=true;
                    break;
                }
                Sleep(10);
            }
        }
    }
    SetCursorPos(original.x,original.y);
    return receipt;
}
bool visible_client_accent(HWND hwnd,COLORREF wanted) {
    // PrintWindow asks this OWNED GDI application to render its client.
    // The paint is a real offscreen bitmap, not a simulator or game capture.
    RECT rect{};
    if(!GetClientRect(hwnd,&rect) || rect.right<320 || rect.bottom<240)
        return false;
    HDC screen=GetDC(nullptr);
    CHECK(screen!=nullptr);
    HDC dc=CreateCompatibleDC(screen);
    CHECK(dc!=nullptr);
    BITMAPINFO info{};
    info.bmiHeader.biSize=sizeof(BITMAPINFOHEADER);
    info.bmiHeader.biWidth=rect.right;
    info.bmiHeader.biHeight=-rect.bottom; // Top-down.
    info.bmiHeader.biPlanes=1;
    info.bmiHeader.biBitCount=32;
    info.bmiHeader.biCompression=BI_RGB;
    void* bits=nullptr;
    HBITMAP bitmap=CreateDIBSection(screen,&info,DIB_RGB_COLORS,&bits,nullptr,0);
    CHECK(bitmap!=nullptr && bits!=nullptr);
    HGDIOBJ original=SelectObject(dc,bitmap);
    CHECK(original && original!=HGDI_ERROR);
    PatBlt(dc,0,0,rect.right,rect.bottom,BLACKNESS);
    const BOOL painted=PrintWindow(hwnd,dc,PW_CLIENTONLY);
    const COLORREF pixel=GetPixel(dc,4,1);
    SelectObject(dc,original);
    DeleteObject(bitmap);
    DeleteDC(dc);
    ReleaseDC(nullptr,screen);
    return painted && pixel==wanted;
}
bool wait_for_file(const std::filesystem::path& path) {
    for(int i=0;i<150;++i) {
        std::error_code e;
        if(std::filesystem::is_regular_file(path,e))return true;
        Sleep(20);
    }
    return false;
}
}
int main(int argc,char** argv){
    try {
        // Deterministic production GDI input policy even where the runner
        // cannot obtain actual foreground ownership for Win32 SendMessage.
        // Foreground/capture and real process lifetime are tested separately.
        {
            MenuState menu;
            GdiClickGesture gesture;
            constexpr int w=676,h=630;
            const int x=w-60;
            const int y=GdiClickGeometry::row_start+
                        2*GdiClickGeometry::row_height+16;
            const auto visible=menu.page();
            CHECK(visible.size()>2u);
            const auto id=visible[2].catalog_index;
            CHECK(gesture.press(menu,w,h,x,y) && gesture.pending());
            CHECK(menu.preview_enabled(id)==false); // press is inert
            CHECK(!gesture.release(menu,w,h,30,y) && !gesture.pending());
            CHECK(gesture.press(menu,w,h,x,y));
            CHECK(!gesture.move(menu,w,h,30,y));
            CHECK(!gesture.release(menu,w,h,x,y));
            CHECK(gesture.press(menu,w,h,x,y));
            gesture.cancel(); // focus or capture loss
            CHECK(!gesture.release(menu,w,h,x,y));
            CHECK(gesture.press(menu,w,h,x,y));
            const auto accepted=gesture.release(menu,w,h,x,y);
            CHECK(accepted &&
                  accepted->kind==GdiClickKind::ToggleRow &&
                  accepted->target==id &&
                  !gesture.pending());
            CHECK(menu.preview_enabled(id)==false); // policy never mutates
            const auto padding=GdiClickGesture::hit(menu,w,h,w-85,y);
            CHECK(padding && padding->kind==GdiClickKind::FocusRow);
            const auto gutter=GdiClickGesture::hit(menu,w,h,x,
                GdiClickGeometry::row_start+
                2*GdiClickGeometry::row_height+
                GdiClickGeometry::row_height-2);
            CHECK(!gutter);
            CHECK(gesture.press(menu,w,h,x,y));
            CHECK(menu.select(MenuTab::Block));
            CHECK(!gesture.release(menu,w,h,x,y)); // tab drift
            std::printf("GDI_PRESS_RELEASE_POLICY_PASS no_press_commit=1 "
                        "drag_focus_capture_cancel=1 same_target=1 "
                        "exact_painted_hit=1 tab_drift_fenced=1\n");
        }
        if(argc==3 && std::strcmp(argv[1],"--hud")==0) {
            // Real HUD process, not a simulator. Unlike the menu previews
            // the HUD has no persistent settings, so loss of keyboard
            // ownership is verified by its refusal to honor background ESC.
            const std::filesystem::path hudExe=argv[2];
            CHECK(std::filesystem::is_regular_file(hudExe));
            TestRoot hudRoot;
            Child child;
            child.stage="hud_foreground_admission";
            CHECK(child.run(hudExe,hudRoot.root));
            child.hwnd=child_window(child,L"SlinkyWinkyNativeHudPreview");
            CHECK(child.hwnd!=nullptr);
            // Once it is not the foreground owner, a directly posted
            // WM_KEYDOWN must not close even its own preview process.
            HWND sentinel=CreateWindowW(L"STATIC",L"HUD input owner sentinel",
                WS_OVERLAPPEDWINDOW,12,12,120,100,
                nullptr,nullptr,GetModuleHandleW(nullptr),nullptr);
            CHECK(sentinel!=nullptr);
            ShowWindow(sentinel,SW_SHOWNORMAL);
            SetForegroundWindow(sentinel);
            SetFocus(sentinel);
            bool fenced=false;
            if(GetForegroundWindow()!=child.hwnd) {
                CHECK(deliver(child.hwnd,WM_KEYDOWN,VK_ESCAPE));
                Sleep(30);
                CHECK(!child.exited());
                fenced=true;
            }
            DestroyWindow(sentinel);
            const bool focus=acquire_focus(child.hwnd);
            if(focus) {
                // A genuinely admitted ESC should exit normally; do not
                // falsely claim foreground acceptance on headless runners.
                CHECK(deliver(child.hwnd,WM_KEYDOWN,VK_ESCAPE));
                CHECK(WaitForSingleObject(child.process.hProcess,8000u)==WAIT_OBJECT_0);
                DWORD status=999u;
                CHECK(GetExitCodeProcess(child.process.hProcess,&status) &&
                      status==0u);
            } else CHECK(child.close());
            std::printf(
                "STANDALONE_HUD_EXECUTABLE_PASS process_start_close=1 background_esc_fenced=%d foreground_esc_admitted=%d scope=owned_offline_hud_only\n",
                fenced?1:0,focus?1:0);
            return 0;
        }
        CHECK(argc==3);
        const std::filesystem::path gdiExe=argv[1],glExe=argv[2];
        CHECK(std::filesystem::is_regular_file(gdiExe));
        CHECK(std::filesystem::is_regular_file(glExe));
        TestRoot dir;
        const auto files=dir.root/"SlinkyWinky";
        const auto gdiPrefs=files/"menu-preview.conf";
        const auto glPrefs=files/"menu-gl-preview.conf";
        const auto savedProfile=files/"module-profile-preview.conf";
        bool gdiInput=false,glInput=false,gdiVisual=false,reopenVisual=false;
        bool backgroundFenced=false;
        {
            Child child;
            child.stage="gdi_no_print";
            CHECK(child.run(gdiExe,dir.root));
            child.hwnd=child_window(child,L"SlinkyWinkyMenuPreview");
            CHECK(child.hwnd!=nullptr);
            // First prove normal startup, input and WM_CLOSE without asking
            // Windows to paint a cross-process print DC. This isolates an
            // existing teardown bug from a WM_PRINTCLIENT lifecycle defect.
            gdiInput=acquire_focus(child.hwnd);
            if(gdiInput) {
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'G'));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'C'));
                // The real GDI executable must route keyboard row focus,
                // expansion, numeric editing and toggles through the same
                // application-owned MenuNavigation used by GL11.
                CHECK(deliver(child.hwnd,WM_KEYDOWN,VK_DOWN));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,VK_DOWN));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,VK_RETURN));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,VK_OEM_PLUS));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,VK_SPACE));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'P'));
                CHECK(wait_for_file(gdiPrefs) && wait_for_file(savedProfile));
                MenuAppearance appearance{};
                CHECK(load_menu_appearance(gdiPrefs,appearance));
                CHECK(appearance.accent_rgb==0x779ADBu && appearance.compact);
                const auto typed=load_settings(savedProfile);
                CHECK(typed.valid);
                CHECK(typed.settings.combat.auto_clicker_enabled);
                CHECK(typed.settings.combat.clicks_per_second>
                      ClientSettings{}.combat.clicks_per_second);
                // The actual GDI owner must never toggle at mouse-down.
                // A keyboard event, stolen capture or release on a different
                // row cancels the gesture without altering committed state.
                RECT clickClient{};
                CHECK(GetClientRect(child.hwnd,&clickClient));
                const int mouseX=clickClient.right-60;
                const int mouseY=153+2*49+16; // Auto Clicker row #2
                const LPARAM onToggle=MAKELPARAM(mouseX,mouseY);
                const LPARAM offToggle=MAKELPARAM(30,mouseY);
                CHECK(deliver(child.hwnd,WM_LBUTTONDOWN,MK_LBUTTON,onToggle));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'P'));
                CHECK(deliver(child.hwnd,WM_LBUTTONUP,0,onToggle));
                CHECK(load_settings(savedProfile).settings.combat.auto_clicker_enabled);
                CHECK(deliver(child.hwnd,WM_LBUTTONDOWN,MK_LBUTTON,onToggle));
                CHECK(deliver(child.hwnd,WM_LBUTTONUP,0,offToggle));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'P'));
                CHECK(load_settings(savedProfile).settings.combat.auto_clicker_enabled);
                CHECK(deliver(child.hwnd,WM_LBUTTONDOWN,MK_LBUTTON,onToggle));
                CHECK(deliver(child.hwnd,WM_CAPTURECHANGED,0,0));
                CHECK(deliver(child.hwnd,WM_LBUTTONUP,0,onToggle));
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'P'));
                CHECK(load_settings(savedProfile).settings.combat.auto_clicker_enabled);
                // Two POSITIVE clicks use real OS mouse state, not just
                // direct Win32 messages whose synthetic button-down does
                // not update the MK_LBUTTON state of intervening moves.
                // Keep all invalid press/release/capture tests above.
                const auto firstPhysical=physical_click_own_child(
                    child.hwnd,mouseX,mouseY);
                if(!firstPhysical.success())
                    std::fprintf(stderr,
                        "GDI_PHYSICAL_CLICK_DIAG step=first position=%d "
                        "down=%d capture=%d up=%d release=%d owner=%d\n",
                        firstPhysical.positioned,firstPhysical.down_sent,
                        firstPhysical.capture_seen,firstPhysical.up_sent,
                        firstPhysical.capture_released,
                        firstPhysical.owner_retained);
                CHECK(firstPhysical.success());
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'P'));
                CHECK(!load_settings(savedProfile).settings.combat.auto_clicker_enabled);
                const auto secondPhysical=physical_click_own_child(
                    child.hwnd,mouseX,mouseY);
                if(!secondPhysical.success())
                    std::fprintf(stderr,
                        "GDI_PHYSICAL_CLICK_DIAG step=second position=%d "
                        "down=%d capture=%d up=%d release=%d owner=%d\n",
                        secondPhysical.positioned,secondPhysical.down_sent,
                        secondPhysical.capture_seen,secondPhysical.up_sent,
                        secondPhysical.capture_released,
                        secondPhysical.owner_retained);
                CHECK(secondPhysical.success());
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'P'));
                const auto secondToggleProfile=load_settings(savedProfile);
                if(!secondToggleProfile.valid ||
                   !secondToggleProfile.settings.combat.auto_clicker_enabled)
                    std::fprintf(stderr,
                        "GDI_SECOND_TOGGLE_RECEIPT_DIAG profile_valid=%d "
                        "real_os_click=%d foreground_after=%d actual_enabled=%d\n",
                        secondToggleProfile.valid?1:0,
                        secondPhysical.success()?1:0,focused(child.hwnd)?1:0,
                        secondToggleProfile.settings.combat.auto_clicker_enabled?1:0);
                CHECK(secondToggleProfile.valid &&
                      secondToggleProfile.settings.combat.auto_clicker_enabled);
                // Bit-30 auto-repeat may not flip the appearance again.
                CHECK(deliver(child.hwnd,WM_KEYDOWN,L'G',1L<<30));
                CHECK(load_menu_appearance(gdiPrefs,appearance));
                CHECK(appearance.accent_rgb==0x779ADBu);
                // Losing foreground/focus must retire pending local keyboard
                // admission; stale messages cannot publish user settings.
                HWND sentinel=CreateWindowW(L"STATIC",L"Input owner sentinel",
                    WS_OVERLAPPEDWINDOW,12,12,100,100,
                    nullptr,nullptr,GetModuleHandleW(nullptr),nullptr);
                CHECK(sentinel!=nullptr);
                ShowWindow(sentinel,SW_SHOWNORMAL);
                SetForegroundWindow(sentinel);
                SetFocus(sentinel);
                if(GetForegroundWindow()==sentinel){
                    CHECK(deliver(child.hwnd,WM_KILLFOCUS));
                    CHECK(deliver(child.hwnd,WM_KEYDOWN,L'G'));
                    CHECK(load_menu_appearance(gdiPrefs,appearance));
                    CHECK(appearance.accent_rgb==0x779ADBu);
                    backgroundFenced=true;
                }
                DestroyWindow(sentinel);
            }
            CHECK(child.close());
        }
        {
            Child printed;
            printed.stage="gdi_print_client";
            CHECK(printed.run(gdiExe,dir.root));
            printed.hwnd=child_window(printed,L"SlinkyWinkyMenuPreview");
            CHECK(printed.hwnd!=nullptr);
            gdiVisual=visible_client_accent(printed.hwnd,gdiInput?
                RGB(0x77,0x9A,0xDB):RGB(0xF3,0x5D,0x12));
            CHECK(printed.close());
        }
        {
            Child reopened;
            reopened.stage="gdi_reopened";
            CHECK(reopened.run(gdiExe,dir.root));
            reopened.hwnd=child_window(reopened,L"SlinkyWinkyMenuPreview");
            CHECK(reopened.hwnd!=nullptr);
            if(gdiInput)
                reopenVisual=visible_client_accent(
                    reopened.hwnd,RGB(0x77,0x9A,0xDB));
            CHECK(reopened.close());
        }
        // A completely separate real GL11 desktop process uses the same
        // typed profile, its own appearance document and owned WGL context.
        {
            Child gl;
            gl.stage="gl11";
            CHECK(gl.run(glExe,dir.root));
            gl.hwnd=child_window(gl,L"SlinkyWinkyGL11Preview",15000u);
            CHECK(gl.hwnd!=nullptr);
            glInput=acquire_focus(gl.hwnd);
            if(glInput) {
                CHECK(deliver(gl.hwnd,WM_KEYDOWN,L'G'));
                CHECK(deliver(gl.hwnd,WM_KEYDOWN,L'C'));
                CHECK(wait_for_file(glPrefs));
                MenuAppearance appearance{};
                CHECK(load_menu_appearance(glPrefs,appearance));
                CHECK(appearance.accent_rgb==0x779ADBu && appearance.compact);
                if(gdiInput){
                    MenuAppearance gdi{};
                    CHECK(load_menu_appearance(gdiPrefs,gdi));
                    CHECK(gdi.accent_rgb==0x779ADBu && gdi.compact);
                }
            }
            CHECK(gl.close());
        }
        // Independently exercise the entrypoints when GetMessage returns
        // WM_QUIT without an earlier window WM_DESTROY. These are fresh
        // owned desktop child processes, not synthetic model simulators.
        {
            Child earlyQuit;
            earlyQuit.stage="gdi_thread_quit_without_close";
            CHECK(earlyQuit.run(gdiExe,dir.root));
            earlyQuit.hwnd=child_window(earlyQuit,L"SlinkyWinkyMenuPreview");
            CHECK(earlyQuit.hwnd!=nullptr);
            CHECK(earlyQuit.quit_without_wm_destroy());
        }
        {
            Child earlyQuit;
            earlyQuit.stage="gl11_thread_quit_without_close";
            CHECK(earlyQuit.run(glExe,dir.root));
            earlyQuit.hwnd=child_window(earlyQuit,L"SlinkyWinkyGL11Preview",15000u);
            CHECK(earlyQuit.hwnd!=nullptr);
            CHECK(earlyQuit.quit_without_wm_destroy());
        }
        std::printf(
           "STANDALONE_OPERATOR_EXECUTABLE_PASS GDI_process_start_close=1 GDI_second_launch=1 GL11_process_start_close=1 GDI_focus_admitted=%d GL11_focus_admitted=%d GDI_client_pixels_verified=%d GDI_reopen_pixels_verified=%d background_GDI_input_fenced=%d owned_WM_QUIT_retirement=2 scope=owned_windows_only_no_game\n",
           gdiInput?1:0,glInput?1:0,gdiVisual?1:0,reopenVisual?1:0,
           backgroundFenced?1:0);
        return 0;
    } catch(const std::exception& e) {
        std::fprintf(stderr,"STANDALONE_OPERATOR_EXECUTABLE_FAIL: %s\n",e.what());
        return 1;
    }
}
