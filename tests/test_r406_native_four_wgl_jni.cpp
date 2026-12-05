// R406 - disposable Win32 WGL + actual JNI C ABI acceptance.
// This is NOT a Minecraft instance, injector, or proof of original gameplay.
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include <GL/gl.h>
#include <jni.h>
#include <array>
#include <algorithm>
#include <cmath>
#include <cstdlib>
#include <cstdint>
#include <iostream>
#include <stdexcept>
#include <string>
#include <vector>

extern "C" {
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeOpen(JNIEnv*,jclass);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativePaint(JNIEnv*,jclass,jint,jint);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeFocus(JNIEnv*,jclass,jstring,jint,jint);
JNIEXPORT jintArray JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeSourcePoint(JNIEnv*,jclass,jstring,jint,jint);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(JNIEnv*,jclass,jint,jint,jint,jint,jlong);
JNIEXPORT jlongArray JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(JNIEnv*,jclass,jint,jint,jint,jint,jlong);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeAck(JNIEnv*,jclass,jlong,jlong,jint,jboolean,jboolean);
JNIEXPORT jlongArray JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(JNIEnv*,jclass);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseCancel(JNIEnv*,jclass);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeClose(JNIEnv*,jclass);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeOpenWorld(JNIEnv*,jclass,jlong,jlong,jint,jint);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(JNIEnv*,jclass,jint,jint);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorld(JNIEnv*,jclass,jlong,jlong,jint,jint);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(JNIEnv*,jclass,jlong,jlong,jint,jint,jint,jlong,jboolean,jboolean,jboolean);
JNIEXPORT jlongArray JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectsView(JNIEnv*,jclass);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeCloseWorld(JNIEnv*,jclass);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeEnableWorldSourceInput(JNIEnv*,jclass);
JNIEXPORT jintArray JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldSourcePoint(JNIEnv*,jclass,jint,jint);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldMouseDown(JNIEnv*,jclass,jint,jint,jint,jint,jlong);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldCancel(JNIEnv*,jclass);
JNIEXPORT jintArray JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectPoint(JNIEnv*,jclass,jint,jint,jint,jint,jint);
JNIEXPORT jboolean JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(JNIEnv*,jclass,jint,jint,jint,jint,jlong);
JNIEXPORT jlongArray JNICALL Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(JNIEnv*,jclass,jint,jint,jint,jint,jlong);
}
#define CHECK(x) do { if(!(x))throw std::runtime_error("R406: " #x); }while(false)
namespace {
constexpr jint W=676, H=630;
constexpr std::array<const char*,4> Names{
    "No Jump Delay","No Slow","Sprint","Anti Debuff"};
constexpr std::array<jlong,4> Indices{21,22,25,27};
struct OwnedWgl {
    HINSTANCE inst=GetModuleHandleW(nullptr);
    HWND window=nullptr;
    HDC dc=nullptr;
    HGLRC gl=nullptr;
    static LRESULT CALLBACK windowProc(HWND h,UINT m,WPARAM w,LPARAM l) {
        return DefWindowProcW(h,m,w,l);
    }
    OwnedWgl() {
        WNDCLASSW cls{};
        cls.lpfnWndProc=windowProc;
        cls.style=CS_OWNDC;
        cls.hInstance=inst;
        cls.lpszClassName=L"SlinkyWinky-R406-Disposable-WGL";
        CHECK(RegisterClassW(&cls)!=0);
        window=CreateWindowW(cls.lpszClassName,L"R406 owned GL11 context",
            WS_POPUP,0,0,W,H,nullptr,nullptr,inst,nullptr);
        CHECK(window);
        dc=GetDC(window);
        CHECK(dc);
        PIXELFORMATDESCRIPTOR fmt{};
        fmt.nSize=sizeof(fmt);
        fmt.nVersion=1;
        fmt.dwFlags=PFD_DRAW_TO_WINDOW|PFD_SUPPORT_OPENGL|PFD_DOUBLEBUFFER;
        fmt.iPixelType=PFD_TYPE_RGBA;
        fmt.cColorBits=24;
        fmt.cDepthBits=16;
        fmt.iLayerType=PFD_MAIN_PLANE;
        const int chosen=ChoosePixelFormat(dc,&fmt);
        CHECK(chosen && SetPixelFormat(dc,chosen,&fmt));
        gl=wglCreateContext(dc);
        CHECK(gl && wglMakeCurrent(dc,gl));
        glViewport(0,0,W,H);
        CHECK(glGetError()==GL_NO_ERROR);
    }
    ~OwnedWgl() {
        wglMakeCurrent(nullptr,nullptr);
        if(gl)wglDeleteContext(gl);
        if(dc && window)ReleaseDC(window,dc);
        if(window)DestroyWindow(window);
        UnregisterClassW(L"SlinkyWinky-R406-Disposable-WGL",inst);
    }
};
using VMCreate=jint(JNICALL *)(JavaVM**,void**,void*);
struct OwnedJvm {
    HMODULE library=nullptr;
    JavaVM* vm=nullptr;
    JNIEnv* env=nullptr;
    OwnedJvm() {
        wchar_t javaHome[32768]{};
        CHECK(GetEnvironmentVariableW(
            L"JAVA_HOME",javaHome,32768)>0);
        const std::wstring home(javaHome);
        const std::wstring jreBin=home+L"\\jre\\bin";
        // Java 8's native runtime libraries reside beside the server JVM.
        wchar_t oldPath[32768]{};
        CHECK(GetEnvironmentVariableW(L"PATH",oldPath,32768)>0);
        const std::wstring updated=jreBin+L";"+oldPath;
        CHECK(SetEnvironmentVariableW(L"PATH",updated.c_str()));
        const std::wstring path=
            jreBin+L"\\server\\jvm.dll";
        library=LoadLibraryW(path.c_str());
        CHECK(library);
        const auto create=reinterpret_cast<VMCreate>(
            GetProcAddress(library,"JNI_CreateJavaVM"));
        CHECK(create);
        JavaVMInitArgs args{};
        args.version=JNI_VERSION_1_8;
        args.nOptions=0;
        args.options=nullptr;
        args.ignoreUnrecognized=JNI_FALSE;
        CHECK(create(&vm,reinterpret_cast<void**>(&env),&args)==JNI_OK);
        CHECK(vm && env && env->GetVersion()>=JNI_VERSION_1_8);
    }
    ~OwnedJvm() {
        if(vm)vm->DestroyJavaVM();
        if(library)FreeLibrary(library);
    }
    jstring name(const char* x) {
        jstring result=env->NewStringUTF(x);
        CHECK(result);
        return result;
    }
    template<std::size_t N> std::array<jlong,N> read(jlongArray array) {
        CHECK(array && env->GetArrayLength(array)==static_cast<jsize>(N));
        std::array<jlong,N> v{};
        env->GetLongArrayRegion(array,0,N,v.data());
        CHECK(!env->ExceptionCheck());
        env->DeleteLocalRef(array);
        return v;
    }
    std::array<jint,2> coords(jintArray array) {
        CHECK(array && env->GetArrayLength(array)==2);
        std::array<jint,2> v{};
        env->GetIntArrayRegion(array,0,2,v.data());
        CHECK(!env->ExceptionCheck());
        env->DeleteLocalRef(array);
        return v;
    }
};
}
int main() {
    try {
        OwnedJvm jvm;
        OwnedWgl gl;
        JNIEnv* env=jvm.env;
        CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeOpen(
            env,nullptr)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeOpen(
            env,nullptr)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativePaint(
            env,nullptr,W,H)==JNI_TRUE);
        auto initial=jvm.read<5>(
            Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(
                env,nullptr));
        CHECK(initial[0]==1 && initial[1]==0 && initial[2]==0);
        const auto invalid=jvm.name("Chest Stealer");
        CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeFocus(
            env,nullptr,invalid,W,H)==JNI_FALSE);
        CHECK(!Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeSourcePoint(
            env,nullptr,invalid,W,H));
        env->DeleteLocalRef(invalid);
        CHECK(!Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(
            env,nullptr,W,H,0,0,999));
        CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseCancel(
            env,nullptr)==JNI_TRUE);
        // R408: actual GL11 framebuffer evidence, not merely a source
        // Boolean or JNI mask. Sample center track (away from both knobs).
        const auto switchColor=[&](int px,int py)->std::uint32_t {
            GLint previous=0;
            glGetIntegerv(GL_READ_BUFFER,&previous);
            glReadBuffer(GL_BACK);
            GLubyte rgba[4]{};
            glReadPixels(px,H-1-py,1,1,GL_RGBA,GL_UNSIGNED_BYTE,rgba);
            glReadBuffer(static_cast<GLenum>(previous));
            CHECK(glGetError()==GL_NO_ERROR);
            return (std::uint32_t(rgba[0])<<16) |
                   (std::uint32_t(rgba[1])<<8) |
                    std::uint32_t(rgba[2]);
        };
        const auto closeTo=[](std::uint32_t actual,std::uint32_t wanted){
            return std::abs(int((actual>>16)&255u)-int((wanted>>16)&255u))+
                   std::abs(int((actual>>8)&255u)-int((wanted>>8)&255u))+
                   std::abs(int(actual&255u)-int(wanted&255u))<=50;
        };
        std::uint64_t clock=1000;
        // R407: real WGL source tabs navigate only after a paired click.
        // No tab creates a module-owner control request.
        const auto clickTab=[&](int target) {
            clock+=600;
            const double logicalWidth=480.0/0.7;
            const double tabWidth=(logicalWidth-16.0)/7.0;
            const int x=static_cast<int>(std::lround(
                98.0+0.7*(8.0+(target+0.5)*tabWidth)));
            const int y=125;
            CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(
                env,nullptr,W,H,x,y,static_cast<jlong>(clock++))==JNI_TRUE);
            CHECK(!Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(
                env,nullptr,W,H,x,y,static_cast<jlong>(clock++)));
            CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativePaint(
                env,nullptr,W,H)==JNI_TRUE);
            const auto view=jvm.read<5>(
                Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(
                    env,nullptr));
            CHECK(view[0]==1 && view[1]==0 && view[4]==target);
        };
        clickTab(0); // Combat is catalogue-only in this isolated GUI.
        CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(
            env,nullptr,W,H,553,161,static_cast<jlong>(clock++))==JNI_FALSE);
        clickTab(2); // Visual has one JNI-owned native switch.
        clickTab(1); // Return to Move before the source click sequence.
        unsigned activeMask=0;
        for(int pass=0;pass<2;++pass) {
            for(std::size_t i=0;i<Names.size();++i) {
                // Source MenuMouseGesture owns the same 500ms physical
                // double-click quarantine as the real GUI. Distinct test
                // clicks must not be synthetic near-simultaneous replays.
                clock+=600;
                jstring canonical=jvm.name(Names[i]);
                // No Slow remains source-visible after selecting No Jump
                // Delay. A physical click must focus No Slow by itself.
                if(!(pass==0 && i==1))
                    CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeFocus(
                        env,nullptr,canonical,W,H)==JNI_TRUE);
                CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativePaint(
                    env,nullptr,W,H)==JNI_TRUE);
                auto position=jvm.coords(
                    Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeSourcePoint(
                        env,nullptr,canonical,W,H));
                CHECK(position[0]>=0 && position[0]<W &&
                      position[1]>=0 && position[1]<H);
                CHECK(closeTo(switchColor(position[0],position[1]),
                    pass==0?0x404040u:0xF35D12u));
                CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(
                    env,nullptr,W,H,position[0],position[1],
                    static_cast<jlong>(clock++))==JNI_TRUE);
                CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(
                    env,nullptr,W,H,position[0],position[1],
                    static_cast<jlong>(clock++))==JNI_FALSE);
                if(pass==0 && i==0) {
                    // R412: the R411 Java focus-loss callback uses this exact
                    // native revoke. Test the real WGL+JNI gesture owner, not
                    // a copied preview flag or a mocked mouse state.
                    const auto before=jvm.read<5>(
                        Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(
                            env,nullptr));
                    CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseCancel(
                        env,nullptr)==JNI_TRUE);
                    CHECK(!Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(
                        env,nullptr,W,H,position[0],position[1],
                        static_cast<jlong>(clock++)));
                    const auto after=jvm.read<5>(
                        Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(
                            env,nullptr));
                    CHECK(after[0]==before[0] && after[1]==before[1] &&
                          after[2]==before[2] && after[4]==before[4]);
                    CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(
                        env,nullptr,W,H,position[0],position[1],
                        static_cast<jlong>(clock++))==JNI_TRUE);
                    // A mismatched release is denied and revokes the hold.
                    CHECK(!Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(
                        env,nullptr,W,H,0,0,static_cast<jlong>(clock++)));
                    CHECK(!Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(
                        env,nullptr,W,H,position[0],position[1],
                        static_cast<jlong>(clock++)));
                    CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(
                        env,nullptr,W,H,position[0],position[1],
                        static_cast<jlong>(clock++))==JNI_TRUE);
                }
                const auto request=jvm.read<5>(
                    Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(
                        env,nullptr,W,H,position[0],position[1],
                        static_cast<jlong>(clock++)));
                const jlong id=static_cast<jlong>(pass*4+i+1);
                const jlong expectedSequence=id;
                const jboolean target=pass==0?JNI_TRUE:JNI_FALSE;
                CHECK(request[0]==id && request[1]==(pass==0?1:0) &&
                      request[2]==expectedSequence && request[3]==0 &&
                      request[4]==Indices[i]);
                CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeAck(
                    env,nullptr,request[0],request[2],
                    static_cast<jint>(request[4]),target,JNI_TRUE)==JNI_FALSE);
                CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeAck(
                    env,nullptr,request[0],request[2],
                    static_cast<jint>(request[4]),target,JNI_FALSE)==JNI_TRUE);
                CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeAck(
                    env,nullptr,request[0],request[2],
                    static_cast<jint>(request[4]),target,JNI_FALSE)==JNI_FALSE);
                if(pass==0)activeMask|=(1u<<i);
                else activeMask&=~(1u<<i);
                CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativePaint(
                    env,nullptr,W,H)==JNI_TRUE);
                CHECK(closeTo(switchColor(position[0],position[1]),
                    pass==0?0xF35D12u:0x404040u));
                const auto view=jvm.read<5>(
                    Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(
                        env,nullptr));
                CHECK(view[0]==id+1 && view[1]==activeMask &&
                      view[2]==0 && view[3]>0);
                env->DeleteLocalRef(canonical);
            }
        }
        CHECK(activeMask==0);
        CHECK(Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeClose(
            env,nullptr)==JNI_TRUE);
        CHECK(!Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(
            env,nullptr));
        // R451: exercise the independent R419-world DLL's REAL exported
        // JNI read-only Effects publication, not just its C++ helpers.
        // This is a private disposable WGL context/JVM, never a game.
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeOpenWorld(
            env,nullptr,2L,1L,4,4)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,3L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,2L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,5,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,0,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,2L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,1L,JNI_TRUE,JNI_FALSE,JNI_TRUE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(
            env,nullptr,W,H)==JNI_TRUE);
        const auto firstEffects=jvm.read<6>(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectsView(
                env,nullptr));
        CHECK(firstEffects[0]==2L && firstEffects[1]==1L &&
              firstEffects[2]==1L && firstEffects[3]==1L &&
              firstEffects[4]==1L && firstEffects[5]==0L);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorld(
            env,nullptr,3L,1L,4,4)==JNI_TRUE);
        CHECK(!Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectsView(
            env,nullptr)); // stale source sequence not painted as current
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,3L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,3L,1L,4,4,8,2L,JNI_TRUE,JNI_FALSE,JNI_TRUE)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(
            env,nullptr,W,H)==JNI_TRUE);
        const auto updatedEffects=jvm.read<6>(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectsView(
                env,nullptr));
        CHECK(updatedEffects[0]==3L && updatedEffects[1]==1L &&
              updatedEffects[2]==2L && updatedEffects[3]==1L &&
              updatedEffects[4]==0L && updatedEffects[5]==1L);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeCloseWorld(
            env,nullptr)==JNI_TRUE);
        // R451: Minecraft's drawScreen can repaint while a real native
        // source toggle mouse button is HELD. An identical Effects copy
        // may repaint; a changed receipt must be refused until release.
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeOpenWorld(
            env,nullptr,2L,1L,4,4)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeEnableWorldSourceInput(
            env,nullptr)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(
            env,nullptr,W,H)==JNI_TRUE);
        const auto heldPt=jvm.coords(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldSourcePoint(
                env,nullptr,W,H));
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldMouseDown(
            env,nullptr,W,H,heldPt[0],heldPt[1],50000L)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_FALSE)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(
            env,nullptr,W,H)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,2L,JNI_TRUE,JNI_FALSE,JNI_TRUE)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldCancel(
            env,nullptr)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeCloseWorld(
            env,nullptr)==JNI_TRUE);
        // R453: test the actual EXPORTed C ABI and private WGL
        // geometry for two original source Boolean switches. A
        // source click is just a candidate: this independent renderer
        // must never modify the actual Java8 native module owner's bits.
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeOpenWorld(
            env,nullptr,2L,1L,4,4)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeEnableWorldSourceInput(
            env,nullptr)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_TRUE)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(
            env,nullptr,W,H)==JNI_TRUE);
        const auto blindPoint=jvm.coords(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectPoint(
                env,nullptr,W,H,0,W,H));
        const auto nauseaPoint=jvm.coords(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectPoint(
                env,nullptr,W,H,1,W,H));
        CHECK(blindPoint!=nauseaPoint);
        // R454: the source locator must choose a pixel that survives
        // physical->scaled GuiScreen->physical WGL rounding. Test both
        // dimensions of a real 1.8.9 GUI-scale 2 and 4 viewport.
        for(int scale : {2,4}) {
            const jint guiW=(W+scale-1)/scale;
            const jint guiH=(H+scale-1)/scale;
            for(int kind=0;kind<2;++kind) {
                const auto point=jvm.coords(
                    Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectPoint(
                        env,nullptr,W,H,kind,guiW,guiH));
                const auto gx=static_cast<int>(
                    static_cast<std::int64_t>(point[0])*guiW/W);
                const auto gy=static_cast<int>(
                    static_cast<std::int64_t>(point[1])*guiH/H);
                const auto cx=static_cast<int>(
                    (2LL*gx+1)*W/(2LL*guiW));
                const auto cy=static_cast<int>(
                    (2LL*gy+1)*H/(2LL*guiH));
                CHECK(cx==point[0] && cy==point[1]);
                CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(
                    env,nullptr,W,H,cx,cy,53000L+scale*1000L+kind*10L)==JNI_TRUE);
                CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldCancel(
                    env,nullptr)==JNI_TRUE);
            }
        }
        CHECK(!Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(
            env,nullptr,W,H,blindPoint[0],blindPoint[1],59000L));
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(
            env,nullptr,W,H,-1,-1,59001L)==JNI_FALSE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(
            env,nullptr,W,H,blindPoint[0],blindPoint[1],60000L)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,1L,JNI_TRUE,JNI_TRUE,JNI_TRUE)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(
            env,nullptr,W,H)==JNI_TRUE);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
            env,nullptr,2L,1L,4,4,8,2L,JNI_TRUE,JNI_FALSE,JNI_TRUE)==JNI_FALSE);
        const auto blindCandidate=jvm.read<7>(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(
                env,nullptr,W,H,blindPoint[0],blindPoint[1],60001L));
        const std::array<jlong,7> expectedBlind{{2,1,1,0,1,1,0}};
        CHECK(blindCandidate==expectedBlind);
        CHECK(!Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(
            env,nullptr,W,H,blindPoint[0],blindPoint[1],60002L));
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(
            env,nullptr,W,H,nauseaPoint[0],nauseaPoint[1],61000L)==JNI_TRUE);
        CHECK(!Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(
            env,nullptr,W,H,blindPoint[0],blindPoint[1],61001L));
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(
            env,nullptr,W,H,nauseaPoint[0],nauseaPoint[1],62000L)==JNI_TRUE);
        const auto nauseaCandidate=jvm.read<7>(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(
                env,nullptr,W,H,nauseaPoint[0],nauseaPoint[1],62001L));
        const std::array<jlong,7> expectedNausea{{2,1,1,1,1,1,0}};
        CHECK(nauseaCandidate==expectedNausea);
        // R453: a held Effects click exceeding the shared 1500 ms
        // physical-gesture limit cannot request an owner settings edit.
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(
            env,nullptr,W,H,blindPoint[0],blindPoint[1],70000L)==JNI_TRUE);
        CHECK(!Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(
            env,nullptr,W,H,blindPoint[0],blindPoint[1],71501L));
        const auto unmodifiedOwnerCopy=jvm.read<6>(
            Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectsView(
                env,nullptr));
        const std::array<jlong,6> expectedUnmodified{{2,1,1,1,1,1}};
        CHECK(unmodifiedOwnerCopy==expectedUnmodified);
        CHECK(Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeCloseWorld(
            env,nullptr)==JNI_TRUE);
        std::cout<<"R453_WGL_PAIRED_ORIGINAL_EFFECTS_SOURCE_CANDIDATE_PASS "
                 <<"options=2 orphan=DENIED long_hold=DENIED setting_owner_writes=0\\n";
        std::cout<<"R451_WORLD_WGL_REAL_JNI_READONLY_EFFECTS_PASS "
                 <<"settings_writes=0 stale_source=DENIED reload=VERIFIED\\n";
        std::cout<<"R406_WGL_REAL_JNI_FOUR_NATIVE_SWITCH_ROUNDTRIP_PASS"
                 <<" requests=8 names=4 source_epochs=9"
                 <<" mismatch_release_denied=1 orphan_up_denied=1"
                 <<" replay_ack_denied=1 unready_active_denied=1"
                 <<" final_requested_mask=0 tab_pointer=3 direct_row_focus=1"
                 <<" focus_loss_native_cancel=1 stale_after_cancel_denied=1\\n";
        return 0;
    } catch(const std::exception& e) {
        std::cerr<<e.what()<<"\\n";
        return 1;
    }
}
