// Existing Win32 CTest suite: offscreen resource-owner workload.
// It is used because hosted GitHub Windows jobs cannot discover GUI windows
// across their desktop sessions. No game, injector, network or new framework.
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include <psapi.h>
#include "slinkywinky/windows_preview_gdi_resources.hpp"
#include <array>
#include <chrono>
#include <cstdint>
#include <cstdio>
#include <stdexcept>
#include <string>

namespace {
constexpr int kWidth=444,kHeight=406,kFrames=1000;
constexpr std::array<slinkywinky::PreviewFontSpec,3> fonts{{
    {24,FW_SEMIBOLD,DEFAULT_PITCH|FF_DONTCARE},
    {16,FW_NORMAL,DEFAULT_PITCH|FF_DONTCARE},
    {14,FW_NORMAL,DEFAULT_PITCH|FF_DONTCARE}
}};
void require(bool ok,const char* why) {
    if(!ok)throw std::runtime_error(why);
}
std::uint64_t ticks(FILETIME t) {
    ULARGE_INTEGER v{};
    v.LowPart=t.dwLowDateTime;v.HighPart=t.dwHighDateTime;
    return v.QuadPart;
}
std::uint64_t process_cpu_ticks() {
    FILETIME creation{},exit{},kernel{},user{};
    require(GetProcessTimes(GetCurrentProcess(),&creation,&exit,&kernel,&user)!=0,
            "GetProcessTimes failed");
    return ticks(kernel)+ticks(user);
}
struct Sample {double wall_ms=0,cpu_ms=0;};
template<class Op> Sample measure(Op op) {
    const auto cpu=process_cpu_ticks();
    const auto start=std::chrono::steady_clock::now();
    for(int i=0;i<kFrames;++i)op();
    Sample result;
    result.wall_ms=std::chrono::duration<double,std::milli>(
        std::chrono::steady_clock::now()-start).count();
    result.cpu_ms=static_cast<double>(process_cpu_ticks()-cpu)/10000.0;
    return result;
}
void draw_content(HDC dc,bool stock_brush) {
    RECT bg{0,0,kWidth,kHeight};
    if(stock_brush) {
        slinkywinky::fill_preview_rect(dc,bg,RGB(16,19,26));
    } else {
        HBRUSH brush=CreateSolidBrush(RGB(16,19,26));
        require(brush!=nullptr,"CreateSolidBrush");
        FillRect(dc,&bg,brush);
        require(DeleteObject(brush)!=0,"DeleteObject brush");
    }
    RECT top{8,8,400,40};
    SetBkMode(dc,TRANSPARENT);
    SetTextColor(dc,RGB(237,242,250));
    DrawTextW(dc,L"INDEPENDENT OFFLINE HUD", -1,&top,DT_SINGLELINE|DT_NOPREFIX);
}
void uncached_frame(HDC reference) {
    HDC dc=CreateCompatibleDC(reference);
    require(dc!=nullptr,"CreateCompatibleDC");
    HBITMAP bmp=CreateCompatibleBitmap(reference,kWidth,kHeight);
    require(bmp!=nullptr,"CreateCompatibleBitmap");
    const HGDIOBJ old_bmp=SelectObject(dc,bmp);
    require(old_bmp && old_bmp!=HGDI_ERROR,"SelectObject bitmap");
    std::array<HFONT,3> own{};
    for(std::size_t i=0;i<own.size();++i) {
        own[i]=CreateFontW(fonts[i].height,0,0,0,fonts[i].weight,
            FALSE,FALSE,FALSE,DEFAULT_CHARSET,OUT_DEFAULT_PRECIS,
            CLIP_DEFAULT_PRECIS,CLEARTYPE_QUALITY,fonts[i].pitch_and_family,L"Segoe UI");
        require(own[i]!=nullptr,"CreateFontW");
    }
    const HGDIOBJ old_font=SelectObject(dc,own[0]);
    require(old_font && old_font!=HGDI_ERROR,"SelectObject font");
    draw_content(dc,false);
    require(SelectObject(dc,old_font)!=nullptr,"restore original font");
    for(HFONT own_font:own)require(DeleteObject(own_font)!=0,"DeleteObject font");
    SelectObject(dc,old_bmp);
    require(DeleteObject(bmp)!=0,"DeleteObject bitmap");
    require(DeleteDC(dc)!=0,"DeleteDC");
}
void cached_frame(slinkywinky::WindowsPreviewGdiResources<3>& owner) {
    HDC dc=owner.dc();
    require(dc!=nullptr,"owner DC missing");
    require(SelectObject(dc,owner.font(0))!=nullptr,"owner font select");
    draw_content(dc,true);
}
// Immutable ASCII labels from the offline HUD model, sampled on the same
// retained backbuffer. This is not a full application frame benchmark.
const std::array<std::string,8> kHudText{{
    "SLINKYWINKY","READ-ONLY  /  NATIVE DIAGNOSTICS",
    "Accepted ticks","World transitions","Generation",
    "Player eye Y","Yaw / pitch","Ray distance"
}};
void text_frame(HDC dc,bool direct) {
    for(std::size_t n=0;n<kHudText.size();++n) {
        RECT row{18,static_cast<LONG>(18+n*42),420,static_cast<LONG>(52+n*42)};
        const auto& value=kHudText[n];
        if(direct) {
            DrawTextA(dc,value.c_str(),static_cast<int>(value.size()),&row,
                      DT_SINGLELINE|DT_NOPREFIX);
        } else {
            const std::wstring wide(value.begin(),value.end());
            DrawTextW(dc,wide.c_str(),static_cast<int>(wide.size()),&row,
                      DT_SINGLELINE|DT_NOPREFIX);
        }
    }
}
} // namespace
int main() {
    try {
        HDC screen=GetDC(nullptr);
        if(!screen) {
            std::puts("GDI_OFFSCREEN_PROFILE_UNAVAILABLE reason=no-compatible-screen-dc");
            return 0; // Hosted session limitation, no false acceptance.
        }
        const HANDLE process=GetCurrentProcess();
        const DWORD before=GetGuiResources(process,GR_GDIOBJECTS);
        for(int i=0;i<24;++i)uncached_frame(screen);
        const auto uncached=measure([&]{uncached_frame(screen);});
        const DWORD after_uncached=GetGuiResources(process,GR_GDIOBJECTS);
        slinkywinky::WindowsPreviewGdiResources<3> owner;
        require(owner.ensure(screen,kWidth,kHeight,fonts),"owner ensure failed");
        for(int i=0;i<24;++i)cached_frame(owner);
        const DWORD before_cached=GetGuiResources(process,GR_GDIOBJECTS);
        const auto cached=measure([&]{cached_frame(owner);});
        const DWORD after_cached=GetGuiResources(process,GR_GDIOBJECTS);
        for(int n=0;n<24;++n)text_frame(owner.dc(),false);
        const auto legacy_text=measure([&]{text_frame(owner.dc(),false);});
        for(int n=0;n<24;++n)text_frame(owner.dc(),true);
        const auto ascii_text=measure([&]{text_frame(owner.dc(),true);});
        require(!owner.ensure(screen,0,kHeight,fonts),"invalid dimensions admitted");
        require(owner.ensure(screen,kWidth+1,kHeight,fonts),"resize owner failed");
        owner.reset();
        const DWORD after_reset=GetGuiResources(process,GR_GDIOBJECTS);
        PROCESS_MEMORY_COUNTERS_EX mem{};
        mem.cb=sizeof(mem);
        const bool memory=GetProcessMemoryInfo(process,
            reinterpret_cast<PROCESS_MEMORY_COUNTERS*>(&mem),sizeof(mem))!=0;
        ReleaseDC(nullptr,screen);
        // Verify bounded resource lifetime, not a particular GDI allocation
        // count on every Windows implementation. Cached handles should remain
        // stable across repeated paint and return after explicit reset.
        if(before!=0 && after_uncached!=0 && before_cached!=0) {
            require(after_uncached<=before+4,"uncached run retained GDI objects");
            require(after_cached<=before_cached+1,"cached run grew GDI handles");
            require(after_reset<=before+4,"owner reset retained GDI objects");
        }
        std::printf(
            "GDI_OFFSCREEN_PROFILE requested_frames=%d uncached_wall_ms=%.3f cached_wall_ms=%.3f uncached_cpu_ms=%.3f cached_cpu_ms=%.3f gdi_before=%lu gdi_after_uncached=%lu gdi_cached_start=%lu gdi_cached_end=%lu gdi_after_reset=%lu private_bytes=%llu peak_working_set_bytes=%llu scope=offscreen resource operations; real application FPS=UNMEASURED\n",
            kFrames,uncached.wall_ms,cached.wall_ms,uncached.cpu_ms,cached.cpu_ms,
            static_cast<unsigned long>(before),static_cast<unsigned long>(after_uncached),
            static_cast<unsigned long>(before_cached),static_cast<unsigned long>(after_cached),
            static_cast<unsigned long>(after_reset),
            static_cast<unsigned long long>(memory?mem.PrivateUsage:0),
            static_cast<unsigned long long>(memory?mem.PeakWorkingSetSize:0));
        std::printf("HUD_OFFSCREEN_TEXT_PROFILE requested_frames=%d rows_per_frame=%u legacy_widen_wall_ms=%.3f ascii_direct_wall_ms=%.3f legacy_widen_cpu_ms=%.3f ascii_direct_cpu_ms=%.3f scope=offscreen ASCII HUD text only; real FPS=UNMEASURED\n",
            kFrames,static_cast<unsigned>(kHudText.size()),
            legacy_text.wall_ms,ascii_text.wall_ms,
            legacy_text.cpu_ms,ascii_text.cpu_ms);
        return 0;
    } catch(const std::exception& e) {
        std::fprintf(stderr,"GDI_OFFSCREEN_PROFILE_FAILED: %s\n",e.what());
        return 1;
    }
}
