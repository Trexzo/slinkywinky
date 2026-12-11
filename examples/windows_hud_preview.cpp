// Read-only Win32 HUD preview: no process injection, game access or networking.
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include "slinkywinky/hud.hpp"
#include "slinkywinky/hud_snapshot.hpp"
#include "slinkywinky/windows_hud_ipc.hpp"
#include "slinkywinky/windows_preview_gdi_resources.hpp"
#include "slinkywinky/windows_preview_foreground.hpp"
#include <array>
#include <cmath>
#include <condition_variable>
#include <cstdint>
#include <string>
#include <atomic>
#include <thread>
#include <memory>
#include <mutex>
#include <chrono>
#include <cwchar>

namespace {
constexpr wchar_t class_name[]=L"SlinkyWinkyNativeHudPreview";
constexpr int width=444, height=406;
struct Preview { std::atomic<int> page{3}; bool compact=false,angles=true; };
Preview preview;
constexpr std::array<slinkywinky::PreviewFontSpec,3> kHudFonts{{
    {24,FW_SEMIBOLD,DEFAULT_PITCH|FF_DONTCARE},
    {16,FW_NORMAL,DEFAULT_PITCH|FF_DONTCARE},
    {14,FW_NORMAL,DEFAULT_PITCH|FF_DONTCARE}
}};
slinkywinky::WindowsPreviewGdiResources<3> paintResources;
std::uint32_t livePid=0; // Nonzero only with explicit --pid.
slinkywinky::HudIpcReader liveReader; // Accessed on GDI window thread only.
std::mutex producerIdleMutex;
std::condition_variable producerIdleWake;
std::atomic<bool> producerPresentationActive{false};
bool refreshTimerActive=false; // UI-thread only; never shared with producer.
void reconcile_refresh_timer(HWND hwnd,bool visible) noexcept {
    const bool needed=visible && !IsIconic(hwnd) &&
                      !(livePid==0 && preview.page.load()==0);
    // The synthetic producer is only a disposable offline fixture.
    // Its visibility lease follows the UI timer and is never read by JNI.
    if(livePid==0) {
        {
            std::lock_guard<std::mutex> idle(producerIdleMutex);
            producerPresentationActive.store(needed);
        }
        producerIdleWake.notify_one();
    }
    if(!needed) {
        if(refreshTimerActive)KillTimer(hwnd,1);
        refreshTimerActive=false;
        return;
    }
    if(!refreshTimerActive)
        refreshTimerActive=SetTimer(hwnd,1,50,nullptr)!=0;
}
bool liveConnected=false;
std::atomic<bool> producerRunning{true};
std::mutex mailboxAccess;
std::shared_ptr<slinkywinky::HudSnapshotMailbox> publishedMailbox;

// A fake game-thread producer for the OFFLINE preview only. The GDI thread
// never calls the state engine: it reads immutable, owner-published copies.
void synthetic_producer() {
    auto mailbox=std::make_shared<slinkywinky::HudSnapshotMailbox>();
    {
        std::lock_guard<std::mutex> guard(mailboxAccess);
        publishedMailbox=mailbox;
    }
    std::uint64_t tick=0, generation=1, transitions=0;
    std::uint32_t previousFlags=0;
    while(producerRunning.load()) {
        const int page=preview.page.load();
        // Page zero presents no observation. Publish at most one transition
        // to the detached state, then park without creating fake ticks.
        if(page==0 && previousFlags==0u) {
            std::unique_lock<std::mutex> idle(producerIdleMutex);
            producerIdleWake.wait(idle,[]{
                return !producerRunning.load() || preview.page.load()!=0;
            });
            continue;
        }
        // Keep one detached transition on entry to page zero, even though
        // the page no longer needs continuous publication or painting.
        if(page!=0 && !producerPresentationActive.load()) {
            std::unique_lock<std::mutex> idle(producerIdleMutex);
            producerIdleWake.wait(idle,[]{
                return !producerRunning.load() ||
                       producerPresentationActive.load() ||
                       preview.page.load()==0;
            });
            continue;
        }
        const std::uint32_t flags=page<=1?0u:(page==2?3u:7u);
        if(((previousFlags^flags)&3u)!=0) {++generation;++transitions;}
        previousFlags=flags;
        slinkywinky::ObservationStatus sample{};
        sample.valid_ticks=++tick;
        sample.generation=generation;
        sample.session_transitions=transitions;
        sample.time_ms=1000+tick*50;
        sample.flags=flags;
        sample.eye_y=65.62;
        sample.yaw=42.0f;
        sample.pitch=-8.0f;
        if(flags==7)
            sample.target_distance=3.3+0.5*std::sin(static_cast<double>(tick)*0.05);
        if(!mailbox->publish(sample)) break;
        if(page==0)continue; // Next iteration parks after this transition.
        std::unique_lock<std::mutex> idle(producerIdleMutex);
        producerIdleWake.wait_for(idle,std::chrono::milliseconds(50),[page]{
            return !producerRunning.load() ||
                   preview.page.load()!=page ||
                   !producerPresentationActive.load();
        });
    }
    mailbox->revoke();
    std::lock_guard<std::mutex> guard(mailboxAccess);
    publishedMailbox.reset();
}
std::wstring widen(const std::string& s) {return std::wstring(s.begin(),s.end());}
void fill(HDC dc,RECT r,COLORREF color) {
    slinkywinky::fill_preview_rect(dc,r,color);
}
void label(HDC dc,const std::wstring& text,RECT r,UINT format) {
    DrawTextW(dc,text.c_str(),static_cast<int>(text.size()),&r,format|DT_NOPREFIX);
}
slinkywinky::HudPanel model(){
    const slinkywinky::HudOptions options{preview.angles,true,preview.compact};
    if(livePid!=0) {
        if(!liveConnected)liveConnected=liveReader.connect(livePid);
        if(!liveConnected)return slinkywinky::make_hud_panel(std::nullopt,options);
        const auto published=liveReader.read();
        if(!published){
            liveReader.close();liveConnected=false;
            return slinkywinky::make_hud_panel(std::nullopt,options);
        }
        return slinkywinky::make_hud_panel(published->status,options);
    }
    if(preview.page.load()==0) return slinkywinky::make_hud_panel(std::nullopt,options);
    std::shared_ptr<slinkywinky::HudSnapshotMailbox> box;
    {
        std::lock_guard<std::mutex> guard(mailboxAccess);
        box=publishedMailbox;
    }
    if(!box) return slinkywinky::make_hud_panel(std::nullopt,options);
    const auto copied=box->read(); // UI thread consumes an immutable copy.
    return slinkywinky::make_hud_panel(
        copied ? std::optional<slinkywinky::ObservationStatus>(copied->status) :
                 std::nullopt,options);
}
void paint(HWND hwnd,HDC dc){
    RECT bounds{};
    if(!GetClientRect(hwnd,&bounds) || bounds.right<1 || bounds.bottom<1 ||
       bounds.right>8192 || bounds.bottom>8192) {
        paintResources.release_surface();
        return;
    }
    if(!paintResources.ensure(dc,bounds.right,bounds.bottom,kHudFonts))return;
    const HDC memory=paintResources.dc();
    fill(memory,bounds,RGB(16,19,26));
    fill(memory,{0,0,width,4},RGB(97,157,221));
    fill(memory,{0,63,width,64},RGB(48,53,67));
    SetBkMode(memory,TRANSPARENT);
    const HFONT large=paintResources.font(0),normal=paintResources.font(1),
                small=paintResources.font(2);
    const HGDIOBJ oldFont=SelectObject(memory,large);
    if(!oldFont || oldFont==HGDI_ERROR)return;
    auto panel=model();
    SetTextColor(memory,RGB(237,242,250));
    label(memory,widen(panel.title),{22,14,421,45},DT_SINGLELINE|DT_VCENTER);
    if(normal)SelectObject(memory,normal);
    SetTextColor(memory,RGB(144,159,178));
    label(memory,widen(panel.subtitle),{22,46,422,62},DT_SINGLELINE);
    if(small)SelectObject(memory,small);
    SetTextColor(memory,RGB(145,193,244));
    label(memory,widen(panel.state),{22,76,423,100},DT_SINGLELINE|DT_VCENTER);
    if(normal)SelectObject(memory,normal);
    int y=109,rowIndex=0;
    for(const auto& row:panel.rows) {
        if(y+30>355)break;
        fill(memory,{16,y,428,y+29},
             rowIndex%2==0?RGB(26,30,40):RGB(22,26,35));
        SetTextColor(memory,RGB(157,171,191));
        label(memory,widen(row.label),{26,y+3,192,y+26},
              DT_LEFT|DT_SINGLELINE|DT_VCENTER|DT_END_ELLIPSIS);
        SetTextColor(memory,RGB(239,243,250));
        label(memory,widen(row.value),{188,y+3,416,y+26},
              DT_RIGHT|DT_SINGLELINE|DT_VCENTER|DT_END_ELLIPSIS);
        ++rowIndex;y+=30;
    }
    fill(memory,{16,361,428,362},RGB(49,55,68));
    if(small)SelectObject(memory,small);
    SetTextColor(memory,RGB(140,151,170));
    const std::wstring footer=livePid?
        L"LOCAL READ-ONLY  |  C compact  |  A angles  |  Esc close":
        L"OFFLINE  |  1-4 states  |  C compact  |  A angles  |  Esc close";
    label(memory,footer,{18,371,426,397},
          DT_SINGLELINE|DT_CENTER|DT_VCENTER);
    BitBlt(dc,0,0,bounds.right,bounds.bottom,memory,0,0,SRCCOPY);
    SelectObject(memory,oldFont);
    // Owned resources survive this frame and are released on display change
    // or shutdown, not destroyed while still selected in the memory DC.
}
LRESULT CALLBACK procedure(HWND hwnd,UINT message,WPARAM wp,LPARAM lp){
    switch(message){
        case WM_CREATE:
            // WM_SHOWWINDOW arms the timer once this UI is visible.
            return 0;
        case WM_SHOWWINDOW:
            reconcile_refresh_timer(hwnd,wp!=FALSE);
            return 0;
        case WM_SIZE:
            if(wp==SIZE_MINIMIZED || LOWORD(lp)==0 || HIWORD(lp)==0)
                paintResources.release_surface();
            reconcile_refresh_timer(hwnd,IsWindowVisible(hwnd)!=FALSE);
            InvalidateRect(hwnd,nullptr,FALSE);
            return 0;
        case WM_DISPLAYCHANGE:
            paintResources.reset();
            InvalidateRect(hwnd,nullptr,FALSE);
            return 0;
        case WM_TIMER:
            if(wp==1 && refreshTimerActive &&
               !IsIconic(hwnd) &&
               !(livePid==0 && preview.page.load()==0))
                InvalidateRect(hwnd,nullptr,FALSE);
            return 0;
        case WM_KEYDOWN:
            // This process owns only its own HUD preview. Posted background
            // messages must not change its local display or dismiss it.
            if(!slinkywinky::preview_exclusive_input(hwnd))return 0;
            if((static_cast<std::uint32_t>(lp)&(1u<<30))!=0 &&
               (wp==L'C'||wp==L'A'))return 0;
            if(wp==VK_ESCAPE){DestroyWindow(hwnd);return 0;}
            if(livePid==0 && wp>=L'1'&&wp<=L'4') {
                {
                    std::lock_guard<std::mutex> idle(producerIdleMutex);
                    preview.page.store(static_cast<int>(wp-L'1'));
                }
                producerIdleWake.notify_one();
            }
            if(wp==L'C')preview.compact=!preview.compact;
            if(wp==L'A')preview.angles=!preview.angles;
            reconcile_refresh_timer(hwnd,IsWindowVisible(hwnd)!=FALSE);
            InvalidateRect(hwnd,nullptr,FALSE);return 0;
        case WM_NCHITTEST:{
            LRESULT hit=DefWindowProcW(hwnd,message,wp,lp);
            return hit==HTCLIENT?HTCAPTION:hit;
        }
        case WM_ERASEBKGND:return 1;
        case WM_PAINT:{
            PAINTSTRUCT p{};HDC dc=BeginPaint(hwnd,&p);
            if(dc)paint(hwnd,dc);
            EndPaint(hwnd,&p);return 0;
        }
        case WM_DESTROY:
            reconcile_refresh_timer(hwnd,false);
            paintResources.reset();
            PostQuitMessage(0);
            return 0;
        default:return DefWindowProcW(hwnd,message,wp,lp);
    }
}
}
int WINAPI wWinMain(HINSTANCE instance,HINSTANCE,PWSTR commandLine,int show){
    const std::wstring arguments(commandLine?commandLine:L"");
    if(!arguments.empty()) {
        if(arguments.rfind(L"--pid ",0)!=0)return 3;
        const wchar_t* begin=arguments.c_str()+6;
        wchar_t* end=nullptr;
        const unsigned long chosen=std::wcstoul(begin,&end,10);
        if(end==begin || (end && *end!=L'\0') || chosen==0 ||
           chosen>0xfffffffful)return 3;
        livePid=static_cast<std::uint32_t>(chosen);
    }
    WNDCLASSEXW cls{};cls.cbSize=sizeof(cls);
    cls.hInstance=instance;cls.lpfnWndProc=procedure;
    cls.lpszClassName=class_name;cls.hCursor=LoadCursorW(nullptr,MAKEINTRESOURCEW(32512));
    if(!RegisterClassExW(&cls))return 1;
    const int x=(GetSystemMetrics(SM_CXSCREEN)-width)/2;
    const int y=(GetSystemMetrics(SM_CYSCREEN)-height)/2;
    HWND hwnd=CreateWindowExW(WS_EX_TOOLWINDOW|WS_EX_LAYERED,
        class_name,L"SlinkyWinky native HUD - offline preview",
        WS_POPUP,x,y,width,height,nullptr,nullptr,instance,nullptr);
    if(!hwnd){UnregisterClassW(class_name,instance);return 2;}
    SetLayeredWindowAttributes(hwnd,RGB(0,0,0),248,LWA_ALPHA);
    std::thread producer;
    if(livePid==0)producer=std::thread(synthetic_producer);
    ShowWindow(hwnd,show==SW_HIDE?SW_SHOWNORMAL:show);
    UpdateWindow(hwnd);SetFocus(hwnd);
    MSG msg{};
    BOOL result=0;
    while((result=GetMessageW(&msg,nullptr,0,0))>0) {
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }
    if(result<0 && IsWindow(hwnd))DestroyWindow(hwnd);
    {
        std::lock_guard<std::mutex> idle(producerIdleMutex);
        producerRunning.store(false);
    }
    producerIdleWake.notify_one();
    if(producer.joinable())producer.join();
    liveReader.close();
    UnregisterClassW(class_name,instance);
    return result<0?4:static_cast<int>(msg.wParam);
}
