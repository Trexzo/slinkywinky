#include "slinkywinky/gui_cell_panel_bounds.hpp"
#include "slinkywinky/menu_hit_test.hpp"
#include <cstdio>
#include <array>

int main() {
    unsigned cases=0;
    constexpr std::array<std::array<int,2>,5> frames{{
        {{676,630}},{{854,480}},{{801,601}},{{1024,768}},{{320,240}}
    }};
    for(const auto& frame:frames) {
        const int fbw=frame[0],fbh=frame[1];
        const auto panel=slinkywinky::menu_panel_geometry(
            fbw,fbh,false,slinkywinky::MenuPanelMode::CompactOverlay);
        if(!panel)return 1;
        for(int scale=1;scale<=4;++scale) {
            const int gw=(fbw+scale-1)/scale,gh=(fbh+scale-1)/scale;
            const auto cells=slinkywinky::gui_cells_for_painted_panel(
                fbw,fbh,gw,gh,panel->left,panel->top,
                panel->width,panel->height);
            if(!cells)return 2;
            for(int y=static_cast<int>(panel->top);
                y<static_cast<int>(panel->top+panel->height);y+=7) {
                for(int x=static_cast<int>(panel->left);
                    x<static_cast<int>(panel->left+panel->width);x+=7) {
                    const int gx=static_cast<int>(
                        static_cast<long long>(x)*gw/fbw);
                    const int gy=static_cast<int>(
                        static_cast<long long>(y)*gh/fbh);
                    if(gx<cells->first_x || gx>=cells->last_x ||
                       gy<cells->first_y || gy>=cells->last_y) {
                        std::fprintf(stderr,
                            "R459 missed panel source pixel x=%d y=%d scale=%d\n",
                            x,y,scale);
                        return 3;
                    }
                    ++cases;
                }
            }
        }
    }
    if(slinkywinky::gui_cells_for_painted_panel(854,480,427,240,
        -1,0,480,420) ||
       slinkywinky::gui_cells_for_painted_panel(854,480,427,240,
        0,0,855,420) ||
       slinkywinky::gui_cells_for_painted_panel(854,480,900,240,
        0,0,480,420) ||
       slinkywinky::gui_cells_for_painted_panel(854,480,427,240,
        0,0,0,420))return 4;
    std::printf("R459_PANEL_DERIVED_EFFECTS_GUI_CELL_SCAN_PASS cases=%u no_input=1\n",cases);
    return 0;
}
