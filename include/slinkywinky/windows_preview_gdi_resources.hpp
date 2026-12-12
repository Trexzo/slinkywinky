#pragma once
// Shared resource ownership for independent Win32 desktop previews.
// UI-thread only; never retains borrowed BeginPaint HDCs, hooks a game,
// or exposes injection/runtime APIs.
#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include <array>
#include <cstddef>

namespace slinkywinky {
struct PreviewFontSpec {
    int height;
    int weight;
    DWORD pitch_and_family;
};

inline void fill_preview_rect(HDC dc,RECT bounds,COLORREF color) noexcept {
    const auto brush=static_cast<HBRUSH>(GetStockObject(DC_BRUSH));
    if(dc && brush && SetDCBrushColor(dc,color)!=CLR_INVALID)
        FillRect(dc,&bounds,brush);
}

// One independently owned memory DC, bitmap and immutable font set.
// A replacement surface is admitted only after all Win32 calls succeed.
// The borrowed paint DC is used only for compatible resource creation.
template<std::size_t FontCount>
class WindowsPreviewGdiResources final {
    static_assert(FontCount>0,"at least one font is required");
    HDC backbuffer_dc_=nullptr;
    HBITMAP backbuffer_=nullptr;
    HGDIOBJ original_bitmap_=nullptr;
    int width_=0,height_=0;
    std::array<HFONT,FontCount> fonts_{};
public:
    WindowsPreviewGdiResources()=default;
    WindowsPreviewGdiResources(const WindowsPreviewGdiResources&)=delete;
    WindowsPreviewGdiResources& operator=(const WindowsPreviewGdiResources&)=delete;
    ~WindowsPreviewGdiResources(){reset();}

    void release_surface() noexcept {
        if(backbuffer_dc_) {
            if(original_bitmap_)SelectObject(backbuffer_dc_,original_bitmap_);
            DeleteDC(backbuffer_dc_);
        }
        if(backbuffer_)DeleteObject(backbuffer_);
        backbuffer_dc_=nullptr;
        backbuffer_=nullptr;
        original_bitmap_=nullptr;
        width_=height_=0;
    }
    void reset() noexcept {
        release_surface(); // Deselect all fonts before destroying them.
        for(auto& handle:fonts_) {
            if(handle)DeleteObject(handle);
            handle=nullptr;
        }
    }
    bool ensure(HDC reference,int width,int height,
                const std::array<PreviewFontSpec,FontCount>& specs) noexcept {
        if(!reference || width<1 || height<1 || width>8192 || height>8192)
            return false;
        if(!fonts_[0]) {
            std::array<HFONT,FontCount> pending{};
            for(std::size_t i=0;i<FontCount;++i) {
                pending[i]=CreateFontW(specs[i].height,0,0,0,
                    specs[i].weight,FALSE,FALSE,FALSE,DEFAULT_CHARSET,
                    OUT_DEFAULT_PRECIS,CLIP_DEFAULT_PRECIS,
                    CLEARTYPE_QUALITY,specs[i].pitch_and_family,L"Segoe UI");
                if(!pending[i]) {
                    for(auto handle:pending)if(handle)DeleteObject(handle);
                    return false;
                }
            }
            fonts_=pending;
        }
        if(backbuffer_dc_ && width_==width && height_==height)return true;
        const HDC next_dc=CreateCompatibleDC(reference);
        if(!next_dc)return false;
        const HBITMAP next_bitmap=CreateCompatibleBitmap(reference,width,height);
        if(!next_bitmap){DeleteDC(next_dc);return false;}
        const HGDIOBJ old_bitmap=SelectObject(next_dc,next_bitmap);
        if(!old_bitmap || old_bitmap==HGDI_ERROR) {
            DeleteDC(next_dc);
            DeleteObject(next_bitmap);
            return false;
        }
        release_surface();
        backbuffer_dc_=next_dc;
        backbuffer_=next_bitmap;
        original_bitmap_=old_bitmap;
        width_=width;height_=height;
        return true;
    }
    HDC dc() const noexcept {return backbuffer_dc_;}
    HFONT font(std::size_t index) const noexcept {
        return index<FontCount?fonts_[index]:nullptr;
    }
};
} // namespace slinkywinky
