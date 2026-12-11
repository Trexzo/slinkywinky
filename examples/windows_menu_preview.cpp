// First-party, standalone Windows menu preview. No Minecraft process, Forge,
// injector operations, gameplay module state, input synthesis or networking.
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include "slinkywinky/menu.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/standalone_preview_application.hpp"
#include "slinkywinky/windows_preview_profile_recovery.hpp"
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/windows_preview_gdi_resources.hpp"
#include "slinkywinky/windows_preview_foreground.hpp"
#include "slinkywinky/windows_preview_gdi_click.hpp"
#include <array>
#include <cstdint>
#include <filesystem>
#include <iomanip>
#include <optional>
#include <sstream>
#include <string>
#include <vector>

namespace {
using slinkywinky::MenuTab;
// This owner contains MenuState, whose destructor retires ABI-neutral
// popup sidecars in another translation unit. Explicitly destroy the
// application BEFORE wWinMain returns: static cross-TU destruction order
// is otherwise undefined and can access already-destroyed sidecar maps.
std::optional<slinkywinky::StandalonePreviewApplication> applicationLifetime{
    std::in_place};
auto& application=*applicationLifetime;
auto& menu=application.menu();
auto& profile=application.profile();
auto& navigation=application.navigation();
slinkywinky::MenuRenderSession renderSession;
constexpr int baseWidth=676, wideWidth=844, panelHeight=630;
constexpr int navY=slinkywinky::GdiClickGeometry::nav_y,
              navH=slinkywinky::GdiClickGeometry::nav_height,
              rowStart=slinkywinky::GdiClickGeometry::row_start,
              rowH=slinkywinky::GdiClickGeometry::row_height,
              visibleRows=slinkywinky::GdiClickGeometry::visible_rows;
constexpr wchar_t klass[]=L"SlinkyWinkyMenuPreview";
bool alternateAccent=false;
int windowWidth=baseWidth;

// GDI input admission uses one pure canonical press/release policy.
slinkywinky::GdiClickGesture gdiGesture;
void cancel_gdi_press(HWND hwnd) noexcept {
    gdiGesture.cancel();
    if(hwnd && GetCapture()==hwnd)ReleaseCapture();
}

void save_prefs(HWND hwnd) {
    if(!application.save_appearance())
        MessageBoxW(hwnd,application.appearance_conflict()?
            L"Another preview changed this appearance document. Your unsaved values remain here. Press R to reload before saving again.":
            L"Local appearance save failed. The current appearance remains in memory.",
            L"SlinkyWinky standalone preview",MB_OK|MB_ICONERROR);
}
COLORREF color(std::uint32_t rgb) {
    return RGB((rgb>>16)&0xffu,(rgb>>8)&0xffu,rgb&0xffu);
}
std::wstring widen(const std::string& v) {
    return std::wstring(v.begin(),v.end()); // public catalog is ASCII
}
void rect(HDC dc,int x,int y,int w,int h,COLORREF shade) {
    slinkywinky::fill_preview_rect(dc,{x,y,x+w,y+h},shade);
}
// Maintain the original height signs and font-family settings.
constexpr std::array<slinkywinky::PreviewFontSpec,4> kMenuFonts{{
    {-24,FW_SEMIBOLD,DEFAULT_PITCH|FF_SWISS},
    {-17,FW_NORMAL,DEFAULT_PITCH|FF_SWISS},
    {-13,FW_NORMAL,DEFAULT_PITCH|FF_SWISS},
    {-16,FW_SEMIBOLD,DEFAULT_PITCH|FF_SWISS}
}};
slinkywinky::WindowsPreviewGdiResources<4> paintResources;

void draw(HDC dc,const std::wstring& s,int x,int y,int w,int h,COLORREF shade,
          UINT align=DT_LEFT|DT_VCENTER|DT_SINGLELINE|DT_END_ELLIPSIS) {
    RECT bounds{x,y,x+w,y+h};SetBkMode(dc,TRANSPARENT);SetTextColor(dc,shade);
    DrawTextW(dc,s.c_str(),static_cast<int>(s.length()),&bounds,
              align|DT_NOPREFIX);
}
int tab_x(int index,int width) {return 18+index*(width-36)/7;}
void repaint(HWND hwnd) {InvalidateRect(hwnd,nullptr,FALSE);}
void redraw(HWND hwnd,HDC target) {
    RECT client{};
    if(!GetClientRect(hwnd,&client) || client.right<320 || client.bottom<240 ||
       client.right>8192 || client.bottom>8192) {
        paintResources.release_surface();
        return;
    }
    // No frame is rendered unless the host surface belongs to the current
    // validated owner-thread context with this exact viewport.
    const auto frame=renderSession.next(menu,&profile,&navigation);
    if(!frame || frame->viewport_width!=static_cast<unsigned>(client.right) ||
       frame->viewport_height!=static_cast<unsigned>(client.bottom))
        return;
    if(!paintResources.ensure(target,client.right,client.bottom,kMenuFonts))return;
    const HDC buffer=paintResources.dc();
    const COLORREF bg=RGB(22,22,23),panel=RGB(28,28,29),
                   subtle=RGB(37,37,38),muted=RGB(151,151,153),
                   bright=RGB(244,244,245);
    const COLORREF accent=color(frame->appearance.accent_rgb);
    const int w=client.right;
    rect(buffer,0,0,w,client.bottom,bg);
    rect(buffer,0,0,w,4,accent);
    const HFONT heading=paintResources.font(0),body=paintResources.font(1),
                small=paintResources.font(2),nameFont=paintResources.font(3);
    const HGDIOBJ prevFont=SelectObject(buffer,heading);
    if(!prevFont || prevFont==HGDI_ERROR)return;
    draw(buffer,L"SLINKYWINKY",21,15,w-40,37,bright);
    SelectObject(buffer,small);
    draw(buffer,L"NATIVE MENU  /  STANDALONE VISUAL PREVIEW  /  NO GAME ACTIONS",
         24,51,w-48,19,muted);
    rect(buffer,18,navY,w-36,navH,RGB(16,16,17));
    for(int i=0;i<7;++i) {
        const auto tab=static_cast<MenuTab>(i);
        const int x=tab_x(i,w), cell=(w-36)/7;
        if(frame->tab==tab) {
            rect(buffer,x,navY,cell,navH,RGB(49,43,37));
            rect(buffer,x+8,navY+navH-3,cell-16,3,accent);
        }
        draw(buffer,widen(slinkywinky::menu_tab_name(tab)),x+3,navY,
             cell-6,navH,tab==MenuTab::Unload?RGB(114,114,117):
             (frame->tab==tab?bright:RGB(183,183,185)),
             DT_CENTER|DT_VCENTER|DT_SINGLELINE);
    }
    SelectObject(buffer,body);
    draw(buffer,widen(slinkywinky::menu_tab_name(frame->tab)),25,125,
         w-160,24,bright);
    SelectObject(buffer,small);
    draw(buffer,frame->is_placeholder?L"Profiles not wired to gameplay":
         L"PROFILE SETTINGS ONLY",w-225,125,202,24,muted,
         DT_RIGHT|DT_SINGLELINE|DT_VCENTER);
    const auto& page=frame->visible;
    const auto selected=navigation.visible_focus();
    if(frame->is_placeholder) {
        rect(buffer,18,163,w-36,113,panel);
        draw(buffer,L"Profile management is a separate future milestone.",
             33,172,w-66,32,bright);
        draw(buffer,L"GUI appearance will remain independent of saved combat profiles.",
             33,209,w-66,32,muted);
    } else {
        for(std::size_t i=0;i<page.size();++i) {
            int y=rowStart+static_cast<int>(i)*rowH;
            const auto& item=page[i];
            // The same canonical focus as GL11 is visible to keyboard users.
            const bool focused=selected && *selected==item.catalog_index;
            rect(buffer,18,y,w-36,rowH-5,focused?RGB(47,43,39):
                 (i%2?subtle:panel));
            if(item.preview_enabled)rect(buffer,18,y,3,rowH-5,accent);
            SelectObject(buffer,nameFont);
            draw(buffer,widen(item.title),31,y+5,w-206,23,bright);
            SelectObject(buffer,small);
            if(!frame->appearance.compact) {
                std::wstring detail=L"Not implemented - unavailable";
                if(profile.primary(item.catalog_index))
                    detail=L"Native profile setting - not active in Minecraft";
                for(const auto& parameter:frame->parameters)
                    if(parameter.catalog_index==item.catalog_index)
                        detail=widen(parameter.caption)+L" | +/- adjust | P save";
                draw(buffer,detail,31,y+24,w-206,16,muted);
            }
            // Dedicated + expansion and inert preview-switch affordances.
            draw(buffer,item.expanded?L"-":L"+",w-122,y+9,32,28,muted,
                 DT_CENTER|DT_SINGLELINE|DT_VCENTER);
            const int swX=w-76,swY=y+12;
            rect(buffer,swX,swY,45,22,
                 item.preview_enabled?accent:RGB(85,85,88));
            rect(buffer,swX+(item.preview_enabled?24:3),swY+3,17,16,
                 item.preview_enabled?RGB(255,255,255):RGB(202,202,204));
        }
    }
    rect(buffer,18,565,w-36,1,RGB(61,61,63));
    SelectObject(buffer,small);
    draw(buffer,L"1-6 tabs | Scroll | +/- value | P save | L profile | R appearance | C compact | W wide",
         21,575,w-42,18,muted);
    draw(buffer,L"7 native settings supported; other switches unavailable. NO GAME ACTIONS.",
         21,594,w-42,18,RGB(203,137,90));
    BitBlt(target,0,0,client.right,client.bottom,buffer,0,0,SRCCOPY);
    SelectObject(buffer,prevFont);
    // The owner retains the surface and fonts until resize/display change
    // or shutdown. The paint DC is never retained.
}
LRESULT CALLBACK wndproc(HWND hwnd,UINT message,WPARAM wp,LPARAM lp) {
    switch(message){
        case WM_ERASEBKGND:return 1;
        case WM_SIZE: {
            cancel_gdi_press(hwnd);
            const unsigned width=LOWORD(lp),height=HIWORD(lp);
            if(wp==SIZE_MINIMIZED || width<320u || height<240u ||
               width>8192u || height>8192u) {
                paintResources.release_surface();
                return 0;
            }
            if(!renderSession.attached())
                renderSession.attach(1,width,height);
            else
                renderSession.resize(width,height);
            return 0;
        }
        case WM_DISPLAYCHANGE:
            cancel_gdi_press(hwnd);
            paintResources.reset(); // Rebuild against the next paint DC.
            repaint(hwnd);
            return 0;
        case WM_PAINT: {
            PAINTSTRUCT ps{};HDC dc=BeginPaint(hwnd,&ps);
            if(dc)redraw(hwnd,dc);EndPaint(hwnd,&ps);return 0;
        }
        case WM_PRINTCLIENT:
            // Use the *same* retained model and GDI renderer when Windows
            // asks this owned standalone window to paint an offscreen client.
            // No screen scraping, injection or external-window capture.
            if(wp && (lp&PRF_CLIENT))
                redraw(hwnd,reinterpret_cast<HDC>(wp));
            return 0;
        case WM_KILLFOCUS:
            cancel_gdi_press(hwnd);
            // No stale GDI-only selected slider survives a focus change.
            // Next arrow starts by selecting a visible row explicitly.
            navigation.clear_focus();
            return 0;
        case WM_MOUSEWHEEL:{
            cancel_gdi_press(hwnd);
            if(!slinkywinky::preview_exclusive_input(hwnd))return 0;
            const int sign=GET_WHEEL_DELTA_WPARAM(wp)>0?-1:1;
            if(profile.scroll_by(sign) && !navigation.visible_focus()) {
                const auto rows=menu.page();
                if(!rows.empty())
                    navigation.focus_visible_row(rows.front().catalog_index);
            }
            repaint(hwnd);return 0;
        }
        case WM_LBUTTONDOWN: {
            // A press alone is never a tab change, focus, expansion or toggle.
            // Release must target the SAME painted control in the same page.
            cancel_gdi_press(hwnd);
            if(!slinkywinky::preview_exclusive_input(hwnd))return 0;
            RECT bounds{};
            if(!GetClientRect(hwnd,&bounds) ||
               !gdiGesture.press(menu,bounds.right,bounds.bottom,
                    static_cast<short>(LOWORD(lp)),
                    static_cast<short>(HIWORD(lp))))return 0;
            SetCapture(hwnd);
            if(GetCapture()!=hwnd)gdiGesture.cancel();
            return 0;
        }
        case WM_MOUSEMOVE: {
            if(gdiGesture.pending()) {
                RECT bounds{};
                if((wp&MK_LBUTTON)==0 ||
                   !slinkywinky::preview_exclusive_input(hwnd) ||
                   !GetClientRect(hwnd,&bounds) ||
                   !gdiGesture.move(menu,bounds.right,bounds.bottom,
                       static_cast<short>(LOWORD(lp)),
                       static_cast<short>(HIWORD(lp))))
                    cancel_gdi_press(hwnd);
            }
            return 0;
        }
        case WM_CAPTURECHANGED:
            // ReleaseCapture and another window stealing capture both
            // revoke the old gesture, not only explicit focus loss.
            gdiGesture.cancel();
            return 0;
        case WM_LBUTTONUP: {
            const bool hadCapture=GetCapture()==hwnd;
            RECT bounds{};
            const bool foreground=slinkywinky::preview_exclusive_input(hwnd);
            const bool sized=GetClientRect(hwnd,&bounds)!=0;
            const auto pressed=hadCapture && foreground && sized?
                gdiGesture.release(menu,bounds.right,bounds.bottom,
                    static_cast<short>(LOWORD(lp)),
                    static_cast<short>(HIWORD(lp))):
                std::optional<slinkywinky::GdiClick>{};
            cancel_gdi_press(hwnd);
            if(!pressed)return 0;
            switch(pressed->kind) {
                case slinkywinky::GdiClickKind::SelectTab:
                    navigation.select_tab(
                        static_cast<MenuTab>(pressed->target));
                    break;
                case slinkywinky::GdiClickKind::FocusRow:
                    navigation.focus_visible_row(pressed->target);
                    break;
                case slinkywinky::GdiClickKind::ExpandRow:
                    if(navigation.focus_visible_row(pressed->target))
                        navigation.apply(
                            slinkywinky::MenuNavAction::ExpandFocused);
                    break;
                case slinkywinky::GdiClickKind::ToggleRow:
                    if(navigation.focus_visible_row(pressed->target))
                        navigation.apply(
                            slinkywinky::MenuNavAction::ToggleFocusedPreview);
                    break;
            }
            repaint(hwnd);
            return 0;
        }
        case WM_KEYDOWN:{
            cancel_gdi_press(hwnd); // New input retires a held mouse action.
            if(!slinkywinky::preview_exclusive_input(hwnd))return 0;
            // Auto-repeat is useful for arrows but must not repeatedly
            // toggle appearance or publish the same profile.
            if((static_cast<std::uint32_t>(lp)&(1u<<30))!=0 &&
               (wp==L'C'||wp==L'G'||wp==L'W'||wp==L'P'||wp==L'L'||wp==L'R'))
                return 0;
            if(wp==VK_ESCAPE){DestroyWindow(hwnd);return 0;}
            if(wp>=L'1'&&wp<=L'6')
                navigation.select_tab(static_cast<MenuTab>(wp-L'1'));
            if(wp==L'C'){
                menu.set_compact(!menu.appearance().compact);
                save_prefs(hwnd);
            }
            if(wp==L'G'){
                alternateAccent=!alternateAccent;
                menu.set_accent(alternateAccent?0x779ADB:0xF35D12);
                save_prefs(hwnd);
            }
            if(wp==L'W'){
                menu.set_wide(!menu.appearance().wide);
                windowWidth=menu.appearance().wide?wideWidth:baseWidth;
                SetWindowPos(hwnd,nullptr,0,0,windowWidth,panelHeight,
                             SWP_NOMOVE|SWP_NOZORDER);
                save_prefs(hwnd);
            }
            // GDI and GL11 now share one owner-verified focus and numeric
            // editing path. Arrows select real rows; the navigation owner
            // scrolls when the selection reaches the viewport boundary.
            if(wp==VK_UP)
                navigation.apply(slinkywinky::MenuNavAction::PreviousRow);
            if(wp==VK_DOWN)
                navigation.apply(slinkywinky::MenuNavAction::NextRow);
            if(wp==VK_RETURN)
                navigation.apply(slinkywinky::MenuNavAction::ExpandFocused);
            if(wp==VK_SPACE)
                navigation.apply(slinkywinky::MenuNavAction::ToggleFocusedPreview);
            if(wp==VK_OEM_PLUS || wp==VK_ADD)
                navigation.apply(slinkywinky::MenuNavAction::IncreaseSetting);
            if(wp==VK_OEM_MINUS || wp==VK_SUBTRACT)
                navigation.apply(slinkywinky::MenuNavAction::DecreaseSetting);
            if(wp==L'P' && !application.save_profile())
                MessageBoxW(hwnd,application.profile_conflict()?
                            L"Another preview changed the saved profile. Unsaved values remain here. Reload with L before saving again.":
                            L"Local profile save failed. Current values remain in memory.",
                            L"SlinkyWinky standalone preview",MB_OK|MB_ICONERROR);
            if(wp==L'L' && !application.reload_profile())
                MessageBoxW(hwnd,L"Local profile load failed. Current values were retained.",
                            L"SlinkyWinky standalone preview",MB_OK|MB_ICONERROR);
            if(wp==L'R') {
                if(!application.reload_appearance())
                    MessageBoxW(hwnd,
                        L"Appearance reload failed. Current values were retained.",
                        L"SlinkyWinky standalone preview",MB_OK|MB_ICONERROR);
                else {
                    alternateAccent=menu.appearance().accent_rgb==0x779ADBu;
                    windowWidth=menu.appearance().wide?wideWidth:baseWidth;
                    SetWindowPos(hwnd,nullptr,0,0,windowWidth,panelHeight,
                                 SWP_NOMOVE|SWP_NOZORDER);
                }
            }
            repaint(hwnd);return 0;
        }
        case WM_DESTROY:
            cancel_gdi_press(hwnd);
            paintResources.reset();
            renderSession.detach(); // Only owner thread may release the context.
            application.shutdown();
            PostQuitMessage(0);
            return 0;
        default:return DefWindowProcW(hwnd,message,wp,lp);
    }
}
}
struct ReleaseDesktopApplication {
    ~ReleaseDesktopApplication() noexcept {
        // WM_DESTROY normally tears down the window first. On an early
        // class/window creation failure there was never a WM_DESTROY:
        // still retire the canonical running application explicitly.
        paintResources.reset();
        renderSession.detach(); // Same owning UI thread; harmless after WM_DESTROY.
        if(application.running())application.shutdown();
        applicationLifetime.reset(); // Retire model before process static maps.
    }
};
int WINAPI wWinMain(HINSTANCE instance,HINSTANCE,PWSTR args,int show) {
    ReleaseDesktopApplication retire;
    if(args && args[0]!=L'\0')return 3; // No PIDs, injected objects, or commands.
    const auto root=slinkywinky::preview_local_app_data_root();
    const auto loaded=slinkywinky::start_preview_with_profile_recovery_prompt(
        application,root,slinkywinky::PreviewRenderer::Gdi,
        L"SlinkyWinky standalone preview");
    if(loaded!=slinkywinky::PreviewStartResult::ready) {
        MessageBoxW(nullptr,slinkywinky::preview_start_error(loaded),
                    L"SlinkyWinky standalone preview",MB_OK|MB_ICONERROR);
        return 5;
    }
    windowWidth=menu.appearance().wide?wideWidth:baseWidth;
    alternateAccent=menu.appearance().accent_rgb==0x779ADBu;
    WNDCLASSEXW klassInfo{};klassInfo.cbSize=sizeof(klassInfo);
    klassInfo.lpfnWndProc=wndproc;klassInfo.hInstance=instance;
    klassInfo.hCursor=LoadCursorW(nullptr,MAKEINTRESOURCEW(32512));
    klassInfo.lpszClassName=klass;
    if(!RegisterClassExW(&klassInfo))return 1;
    HWND hwnd=CreateWindowExW(WS_EX_TOOLWINDOW,klass,
         L"SlinkyWinky native menu preview - offline",WS_OVERLAPPED|WS_CAPTION|
         WS_SYSMENU,160,110,windowWidth,panelHeight,nullptr,nullptr,instance,nullptr);
    if(!hwnd){UnregisterClassW(klass,instance);return 2;}
    ShowWindow(hwnd,show==SW_HIDE?SW_SHOWNORMAL:show);UpdateWindow(hwnd);
    MSG msg{};
    BOOL result=0;
    while((result=GetMessageW(&msg,nullptr,0,0))>0) {
        TranslateMessage(&msg);DispatchMessageW(&msg);
    }
    // WM_QUIT can arrive independently of WM_DESTROY. Do not exit the
    // owner thread with a live HWND or WGL/GDI resources still attached.
    // Normal WM_DESTROY has already destroyed it, making this a no-op.
    const bool had_live_window=IsWindow(hwnd)!=0;
    const bool retired=!had_live_window || DestroyWindow(hwnd)!=0;
    // Class retirement is the OS-visible proof that no window of this
    // locally registered preview class remains alive on message-loop exit.
    const bool unregistered=UnregisterClassW(klass,instance)!=0;
    if(!retired || !unregistered)return 6;
    return result<0?4:static_cast<int>(msg.wParam);
}
