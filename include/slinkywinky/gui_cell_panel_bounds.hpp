#pragma once
// R459: bounded, panel-derived GUI-cell scan for read-only native WGL
// test fixture points. Never grants a pointer event or module authority.
#include <cstdint>
#include <optional>

namespace slinkywinky {
struct GuiCellPanelBounds {
    int first_x=0, first_y=0, last_x=0, last_y=0; // exclusive ends
};
inline std::optional<GuiCellPanelBounds> gui_cells_for_painted_panel(
        int fbw,int fbh,int gw,int gh,
        int left,int top,int width,int height) noexcept {
    if(fbw<=0 || fbh<=0 || gw<=0 || gh<=0 ||
       gw>fbw || gh>fbh ||
       left<0 || top<0 || width<=0 || height<=0 ||
       static_cast<std::int64_t>(left)+width>fbw ||
       static_cast<std::int64_t>(top)+height>fbh)return std::nullopt;
    const auto floor_cell=[](int v,int gui,int framebuffer) noexcept {
        return static_cast<int>((static_cast<std::int64_t>(v)*gui)/framebuffer);
    };
    const auto ceil_cell=[](int v,int gui,int framebuffer) noexcept {
        return static_cast<int>((static_cast<std::int64_t>(v)*gui+
                                 framebuffer-1)/framebuffer);
    };
    GuiCellPanelBounds out{
        floor_cell(left,gw,fbw),floor_cell(top,gh,fbh),
        ceil_cell(left+width,gw,fbw),ceil_cell(top+height,gh,fbh)};
    if(out.first_x>=out.last_x || out.first_y>=out.last_y ||
       out.last_x>gw || out.last_y>gh)return std::nullopt;
    return out;
}
}
