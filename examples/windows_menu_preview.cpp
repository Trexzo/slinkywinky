// First-party, standalone Windows menu preview. No Minecraft process, Forge,
// injector operations, gameplay module state, input synthesis or networking.
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include "slinkywinky/menu.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_render.hpp"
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
slinkywinky::MenuState menu;
slinkywinky::MenuProfileBridge profile(menu);
slinkywinky::MenuRenderSession renderSession;
constexpr int baseWidth=676, wideWidth=844, panelHeight=630;
constexpr int navY=78, navH=42, rowStart=153, rowH=49, visibleRows=8;
constexpr wchar_t klass[]=L"SlinkyWinkyMenuPreview";
bool alternateAccent=false;
int windowWidth=baseWidth;
std::filesystem::path prefsPath;
std::filesystem::path profilePath;
std::optional<std::size_t> focusedParameter;

void save_prefs() {
    if(!prefsPath.empty())
        slinkywinky::save_menu_appearance(prefsPath,menu.appearance());
}
std::filesystem::path profile_path() {
    wchar_t buffer[32768]{};
    const DWORD n=GetEnvironmentVariableW(L"LOCALAPPDATA",buffer,32768);
    if(n==0 || n>=32768)return {};
    return std::filesystem::path(buffer)/L"SlinkyWinky"/
           L"module-profile-preview.conf";
}
std::filesystem::path prefs_path() {
    wchar_t buffer[32768]{};
    const DWORD n=GetEnvironmentVariableW(L"LOCALAPPDATA",buffer,32768);
    if(n==0 || n>=32768)return {};
    return std::filesystem::path(buffer)/L"SlinkyWinky"/L"menu-preview.conf";
}

COLORREF color(std::uint32_t rgb) {
    return RGB((rgb>>16)&0xffu,(rgb>>8)&0xffu,rgb&0xffu);
}
std::wstring widen(const std::string& v) {
    return std::wstring(v.begin(),v.end()); // public catalog is ASCII
}
void rect(HDC dc,int x,int y,int w,int h,COLORREF shade) {
    RECT r{x,y,x+w,y+h};
    // DC_BRUSH is a borrowed stock object; its color belongs to this DC.
    const auto brush=static_cast<HBRUSH>(GetStockObject(DC_BRUSH));
    if(brush && SetDCBrushColor(dc,shade)!=CLR_INVALID)FillRect(dc,&r,brush);
}
HFONT font(int size,int weight) {
    return CreateFontW(-size,0,0,0,weight,FALSE,FALSE,FALSE,
        DEFAULT_CHARSET,OUT_DEFAULT_PRECIS,CLIP_DEFAULT_PRECIS,
        CLEARTYPE_QUALITY,DEFAULT_PITCH|FF_SWISS,L"Segoe UI");
}
// Single UI-thread owner for the offline GDI window. Keep a compatible
// drawing surface and immutable font handles across paints; never retain
// the borrowed BeginPaint DC. Failed replacement leaves the old surface
// intact, but it is not admitted for a different client size.
class PreviewGdiResources final {
    HDC dc_=nullptr;
    HBITMAP bitmap_=nullptr;
    HGDIOBJ previous_=nullptr;
    int width_=0,height_=0;
    std::array<HFONT,4> fonts_{};
public:
    PreviewGdiResources()=default;
    PreviewGdiResources(const PreviewGdiResources&)=delete;
    PreviewGdiResources& operator=(const PreviewGdiResources&)=delete;
    ~PreviewGdiResources(){reset();}
    void release_surface() noexcept {
        if(dc_) {
            if(previous_)SelectObject(dc_,previous_);
            DeleteDC(dc_);
        }
        if(bitmap_)DeleteObject(bitmap_);
        dc_=nullptr;bitmap_=nullptr;previous_=nullptr;
        width_=height_=0;
    }
    void reset() noexcept {
        release_surface();
        for(auto& handle:fonts_) {
            if(handle)DeleteObject(handle);
            handle=nullptr;
        }
    }
    bool ensure(HDC target,int width,int height) noexcept {
        if(!target || width<320 || height<240 || width>8192 || height>8192)
            return false;
        if(!fonts_[0]) {
            std::array<HFONT,4> pending{font(24,FW_SEMIBOLD),
                font(17,FW_NORMAL),font(13,FW_NORMAL),font(16,FW_SEMIBOLD)};
            for(const auto handle:pending) {
                if(!handle) {
                    for(const auto created:pending)if(created)DeleteObject(created);
                    return false;
                }
            }
            fonts_=pending;
        }
        if(dc_ && width_==width && height_==height)return true;
        const HDC next=CreateCompatibleDC(target);
        if(!next)return false;
        const HBITMAP bitmap=CreateCompatibleBitmap(target,width,height);
        if(!bitmap){DeleteDC(next);return false;}
        const HGDIOBJ previous=SelectObject(next,bitmap);
        if(!previous || previous==HGDI_ERROR) {
            DeleteDC(next);DeleteObject(bitmap);return false;
        }
        release_surface();
        dc_=next;bitmap_=bitmap;previous_=previous;
        width_=width;height_=height;
        return true;
    }
    HDC dc() const noexcept {return dc_;}
    HFONT heading() const noexcept {return fonts_[0];}
    HFONT body() const noexcept {return fonts_[1];}
    HFONT small() const noexcept {return fonts_[2];}
    HFONT name() const noexcept {return fonts_[3];}
};
PreviewGdiResources paintResources;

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
    const auto frame=renderSession.next(menu,&profile);
    if(!frame || frame->viewport_width!=static_cast<unsigned>(client.right) ||
       frame->viewport_height!=static_cast<unsigned>(client.bottom))
        return;
    if(!paintResources.ensure(target,client.right,client.bottom))return;
    const HDC buffer=paintResources.dc();
    const COLORREF bg=RGB(22,22,23),panel=RGB(28,28,29),
                   subtle=RGB(37,37,38),muted=RGB(151,151,153),
                   bright=RGB(244,244,245);
    const COLORREF accent=color(frame->appearance.accent_rgb);
    const int w=client.right;
    rect(buffer,0,0,w,client.bottom,bg);
    rect(buffer,0,0,w,4,accent);
    const HFONT heading=paintResources.heading(),body=paintResources.body(),
                small=paintResources.small(),nameFont=paintResources.name();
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
            rect(buffer,18,y,w-36,rowH-5,i%2?subtle:panel);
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
    draw(buffer,L"1-6 tabs | Scroll | +/- expanded value | P save | L load | C compact | W wide",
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
            paintResources.reset(); // Rebuild against the next paint DC.
            repaint(hwnd);
            return 0;
        case WM_PAINT: {
            PAINTSTRUCT ps{};HDC dc=BeginPaint(hwnd,&ps);
            if(dc)redraw(hwnd,dc);EndPaint(hwnd,&ps);return 0;
        }
        case WM_MOUSEWHEEL:{
            const int sign=GET_WHEEL_DELTA_WPARAM(wp)>0?-1:1;
            if(profile.scroll_by(sign))focusedParameter.reset();
            repaint(hwnd);return 0;
        }
        case WM_LBUTTONDOWN:{
            const int x=static_cast<short>(LOWORD(lp));
            const int y=static_cast<short>(HIWORD(lp));
            RECT client{};GetClientRect(hwnd,&client);
            const int clientWidth=client.right;
            if(y>=navY && y<navY+navH && x>=18 && x<clientWidth-18) {
                const int idx=(x-18)*7/(clientWidth-36);
                if(idx>=0 && idx<6) {
                    profile.select(static_cast<MenuTab>(idx));
                    focusedParameter.reset();
                }
            } else if(y>=rowStart && y<rowStart+8*rowH &&
                     menu.tab()!=MenuTab::Profiles) {
                const auto rows=menu.page();
                const int idx=(y-rowStart)/rowH;
                if(idx>=0 && static_cast<std::size_t>(idx)<rows.size()) {
                    if(x>=clientWidth-92 && x<=clientWidth-19)
                        profile.toggle(rows[idx].catalog_index);
                    else if(x>=clientWidth-145 && x<clientWidth-92) {
                        const auto id=rows[idx].catalog_index;
                        if(menu.toggle_expanded(id)) {
                            focusedParameter.reset();
                            if(menu.expanded(id) && profile.primary(id))
                                focusedParameter=id;
                        }
                    }
                }
            }
            repaint(hwnd);return 0;
        }
        case WM_KEYDOWN:{
            if(wp==VK_ESCAPE){DestroyWindow(hwnd);return 0;}
            if(wp>=L'1'&&wp<=L'6') {
                profile.select(static_cast<MenuTab>(wp-L'1'));
                focusedParameter.reset();
            }
            if(wp==L'C'){
                menu.set_compact(!menu.appearance().compact);
                save_prefs();
            }
            if(wp==L'G'){
                alternateAccent=!alternateAccent;
                menu.set_accent(alternateAccent?0x779ADB:0xF35D12);
                save_prefs();
            }
            if(wp==L'W'){
                menu.set_wide(!menu.appearance().wide);
                windowWidth=menu.appearance().wide?wideWidth:baseWidth;
                SetWindowPos(hwnd,nullptr,0,0,windowWidth,panelHeight,
                             SWP_NOMOVE|SWP_NOZORDER);
                save_prefs();
            }
            if(wp==VK_UP && profile.scroll_by(-1))focusedParameter.reset();
            if(wp==VK_DOWN && profile.scroll_by(1))focusedParameter.reset();
            const int step=(wp==VK_OEM_PLUS || wp==VK_ADD)?1:
                           (wp==VK_OEM_MINUS || wp==VK_SUBTRACT)?-1:0;
            if(step && focusedParameter)
                profile.adjust_primary(*focusedParameter,step);
            if(wp==L'P' && !profilePath.empty())profile.save(profilePath);
            if(wp==L'L' && !profilePath.empty())profile.load(profilePath);
            repaint(hwnd);return 0;
        }
        case WM_DESTROY:
            paintResources.reset();
            renderSession.detach(); // Only owner thread may release the context.
            PostQuitMessage(0);
            return 0;
        default:return DefWindowProcW(hwnd,message,wp,lp);
    }
}
}
int WINAPI wWinMain(HINSTANCE instance,HINSTANCE,PWSTR args,int show) {
    if(args && args[0]!=L'\0')return 3; // No PIDs, injected objects, or commands.
    prefsPath=prefs_path();
    profilePath=profile_path();
    if(!profilePath.empty())profile.load(profilePath);
    slinkywinky::MenuAppearance stored{};
    if(!prefsPath.empty() && slinkywinky::load_menu_appearance(prefsPath,stored))
        menu.set_appearance(stored);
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
    if(result<0 && IsWindow(hwnd))DestroyWindow(hwnd);
    UnregisterClassW(klass,instance);
    return result<0?4:static_cast<int>(msg.wParam);
}
