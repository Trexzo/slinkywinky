// Independent Windows desktop WGL render + lifecycle workload.
// No JNI, game process, hooks, user input, GPU time or original parity.
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include <psapi.h>
#include <GL/gl.h>
#include "slinkywinky/standalone_preview_application.hpp"
#include "slinkywinky/windows_menu_gl11.hpp"
#include "slinkywinky/menu_render.hpp"
#include <atomic>
#include <chrono>
#include <cstdint>
#include <cstdlib>
#include <cstdio>
#include <filesystem>
#include <new>
#include <stdexcept>
#include <string>

namespace {
std::atomic<std::uint64_t> allocation_calls{0},requested_bytes{0};
}
void* operator new(std::size_t n) {
    if(void* p=std::malloc(n?n:1)) {
        allocation_calls.fetch_add(1,std::memory_order_relaxed);
        requested_bytes.fetch_add(n,std::memory_order_relaxed);
        return p;
    }
    throw std::bad_alloc();
}
void* operator new[](std::size_t n) {
    if(void* p=std::malloc(n?n:1)) {
        allocation_calls.fetch_add(1,std::memory_order_relaxed);
        requested_bytes.fetch_add(n,std::memory_order_relaxed);
        return p;
    }
    throw std::bad_alloc();
}
void operator delete(void* p) noexcept {std::free(p);}
void operator delete[](void* p) noexcept {std::free(p);}
void operator delete(void* p,std::size_t) noexcept {std::free(p);}
void operator delete[](void* p,std::size_t) noexcept {std::free(p);}

namespace {
using namespace slinkywinky;
#define REQUIRE(x) do {if(!(x))throw std::runtime_error("desktop app metric: " #x);}while(false)
constexpr wchar_t window_class[]=L"SlinkyWinky-Standalone-App-Metrics";
LRESULT CALLBACK wndproc(HWND h,UINT m,WPARAM w,LPARAM l){
    return DefWindowProcW(h,m,w,l);
}
struct TempRoot {
    std::filesystem::path path;
    TempRoot() {
        path=std::filesystem::temp_directory_path()/
            ("slinkywinky-wgl-metrics-"+std::to_string(
               std::chrono::steady_clock::now().time_since_epoch().count()));
        REQUIRE(std::filesystem::create_directory(path));
    }
    ~TempRoot() {
        std::error_code ec;
        if(!path.empty())std::filesystem::remove_all(path,ec);
    }
};
struct Context {
    HWND h=nullptr;
    HDC dc=nullptr;
    HGLRC gl=nullptr;
    bool registered=false;
    Context() {
        const auto instance=GetModuleHandleW(nullptr);
        WNDCLASSW cls{};cls.style=CS_OWNDC;cls.lpfnWndProc=wndproc;
        cls.hInstance=instance;cls.lpszClassName=window_class;
        if(RegisterClassW(&cls))registered=true;
        else REQUIRE(GetLastError()==ERROR_CLASS_ALREADY_EXISTS);
        h=CreateWindowW(window_class,L"Standalone WGL resource workload",
            WS_POPUP,0,0,900,630,nullptr,nullptr,instance,nullptr);
        REQUIRE(h!=nullptr);
        dc=GetDC(h);REQUIRE(dc!=nullptr);
        PIXELFORMATDESCRIPTOR d{};
        d.nSize=sizeof(d);d.nVersion=1;
        d.dwFlags=PFD_DRAW_TO_WINDOW|PFD_SUPPORT_OPENGL|PFD_DOUBLEBUFFER;
        d.iPixelType=PFD_TYPE_RGBA;d.cColorBits=24;d.cDepthBits=16;
        d.iLayerType=PFD_MAIN_PLANE;
        const int chosen=ChoosePixelFormat(dc,&d);
        REQUIRE(chosen!=0 && SetPixelFormat(dc,chosen,&d));
        gl=wglCreateContext(dc);
        REQUIRE(gl!=nullptr && wglMakeCurrent(dc,gl));
    }
    ~Context(){
        if(wglGetCurrentContext()==gl)wglMakeCurrent(nullptr,nullptr);
        if(gl)wglDeleteContext(gl);
        if(dc && h)ReleaseDC(h,dc);
        if(h)DestroyWindow(h);
        if(registered)UnregisterClassW(window_class,GetModuleHandleW(nullptr));
    }
};
double process_cpu_ms(){
    FILETIME created{},exited{},kernel{},user{};
    if(!GetProcessTimes(GetCurrentProcess(),&created,&exited,&kernel,&user))
        return -1;
    ULARGE_INTEGER k{},u{};
    k.LowPart=kernel.dwLowDateTime;k.HighPart=kernel.dwHighDateTime;
    u.LowPart=user.dwLowDateTime;u.HighPart=user.dwHighDateTime;
    return static_cast<double>(k.QuadPart+u.QuadPart)/10000.0;
}
std::uint64_t private_usage(){
    PROCESS_MEMORY_COUNTERS_EX v{};
    v.cb=sizeof(v);
    if(!GetProcessMemoryInfo(GetCurrentProcess(),
       reinterpret_cast<PROCESS_MEMORY_COUNTERS*>(&v),sizeof(v)))return 0;
    return static_cast<std::uint64_t>(v.PrivateUsage);
}
}
int main(){
    try {
        TempRoot dir;
        StandalonePreviewApplication app;
        REQUIRE(app.start(dir.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
        REQUIRE(app.profile().toggle(2));
        app.menu().set_compact(true);
        REQUIRE(app.save_profile() && app.save_appearance());
        HANDLE process=GetCurrentProcess();
        const DWORD gdi_before=GetGuiResources(process,GR_GDIOBJECTS);
        const DWORD user_before=GetGuiResources(process,GR_USEROBJECTS);
        const auto memory_before=private_usage();
        constexpr int rounds=3,measured=128,warmup=16;
        double wall_ms=0,cpu_ms=0;
        std::uint64_t calls=0,bytes=0;
        for(int epoch=1;epoch<=rounds;++epoch){
            Context context;
            MenuRenderSession session;
            REQUIRE(session.attach(static_cast<std::uint64_t>(epoch),900u,630u));
            REQUIRE(app.navigation().select_tab(epoch%2?MenuTab::Move:MenuTab::Combat));
            auto draw=[&](unsigned width){
                glViewport(0,0,static_cast<GLsizei>(width),630);
                REQUIRE(session.resize(width,630u));
                const auto frame=session.next(app.menu(),&app.profile(),&app.navigation());
                REQUIRE(frame.has_value());
                REQUIRE(draw_menu_gl11(*frame,context.gl,context.dc,
                    MenuGL11Mode::StandalonePreview,app.navigation().visible_focus()));
                REQUIRE(glGetError()==GL_NO_ERROR);
            };
            for(int i=0;i<warmup;++i)draw(900u);
            const auto prior_calls=allocation_calls.load(std::memory_order_relaxed);
            const auto prior_bytes=requested_bytes.load(std::memory_order_relaxed);
            const auto start_cpu=process_cpu_ms();
            const auto start=std::chrono::steady_clock::now();
            for(int i=0;i<measured;++i)draw((i/32)%2?676u:900u);
            const auto finish=std::chrono::steady_clock::now();
            const auto finish_cpu=process_cpu_ms();
            REQUIRE(start_cpu>=0 && finish_cpu>=start_cpu);
            wall_ms+=std::chrono::duration<double,std::milli>(finish-start).count();
            cpu_ms+=finish_cpu-start_cpu;
            calls+=allocation_calls.load(std::memory_order_relaxed)-prior_calls;
            bytes+=requested_bytes.load(std::memory_order_relaxed)-prior_bytes;
            REQUIRE(session.detach());
        }
        const DWORD gdi_after=GetGuiResources(process,GR_GDIOBJECTS);
        const DWORD user_after=GetGuiResources(process,GR_USEROBJECTS);
        const auto memory_after=private_usage();
        REQUIRE(app.shutdown());
        if(gdi_before && gdi_after)REQUIRE(gdi_after<=gdi_before+8u);
        if(user_before && user_after)REQUIRE(user_after<=user_before+8u);
        std::printf(
            "STANDALONE_WGL_APPLICATION_PROFILE frames=%d contexts=%d wall_ms=%.3f cpu_ms=%.3f cpp_new_calls=%llu cpp_requested_bytes=%llu private_before=%llu private_after=%llu gdi_before=%lu gdi_after=%lu user_before=%lu user_after=%lu gpu_time=unmeasured scope=offscreen_WGL_no_game\n",
            rounds*measured,rounds,wall_ms,cpu_ms,
            static_cast<unsigned long long>(calls),
            static_cast<unsigned long long>(bytes),
            static_cast<unsigned long long>(memory_before),
            static_cast<unsigned long long>(memory_after),
            static_cast<unsigned long>(gdi_before),
            static_cast<unsigned long>(gdi_after),
            static_cast<unsigned long>(user_before),
            static_cast<unsigned long>(user_after));
        return 0;
    } catch(const std::exception& e) {
        std::fprintf(stderr,"STANDALONE_WGL_APPLICATION_FAILED: %s\n",e.what());
        return 1;
    }
}
