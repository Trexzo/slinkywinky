#pragma once
#include "slinkywinky/menu.hpp"
#include <cstddef>
#include <optional>

namespace slinkywinky {

// First-party standalone GDI paint geometry, not original-client input.
// Coordinates are the exact rectangles rendered by windows_menu_preview.
struct GdiClickGeometry {
    static constexpr int nav_y=78,nav_height=42;
    static constexpr int row_start=153,row_height=49,visible_rows=8;
};
enum class GdiClickKind { SelectTab, FocusRow, ExpandRow, ToggleRow };
struct GdiClick {
    GdiClickKind kind;
    MenuTab tab;
    std::size_t scroll=0;
    std::size_t target=0;
};

// One gesture, one owner-admitted release. This pure geometry/state gate
// intentionally has no ability to mutate a profile, send input or bypass
// Win32 foreground/capture ownership enforced by its WndProc caller.
class GdiClickGesture final {
public:
    bool pending() const noexcept { return pending_.has_value(); }
    void cancel() noexcept { pending_.reset(); }
    bool press(const MenuState& menu,int width,int height,int x,int y) {
        pending_=hit(menu,width,height,x,y);
        return pending_.has_value();
    }
    bool move(const MenuState& menu,int width,int height,int x,int y) {
        if(!pending_)return false;
        const auto candidate=hit(menu,width,height,x,y);
        if(!candidate || !same(*pending_,*candidate)) {
            cancel();return false;
        }
        return true;
    }
    std::optional<GdiClick> release(
            const MenuState& menu,int width,int height,int x,int y) {
        const auto original=pending_;
        cancel();
        if(!original)return std::nullopt;
        const auto candidate=hit(menu,width,height,x,y);
        return candidate && same(*original,*candidate)?
            original:std::nullopt;
    }
    static std::optional<GdiClick> hit(
            const MenuState& menu,int width,int height,int x,int y) {
        if(width<320 || width>8192 || height<240 || height>8192)
            return std::nullopt;
        const auto tab=menu.tab();
        const auto scroll=menu.scroll();
        if(y>=GdiClickGeometry::nav_y &&
           y<GdiClickGeometry::nav_y+GdiClickGeometry::nav_height) {
            const int cell=(width-36)/7;
            for(int i=0;i<6;++i) {
                const int left=18+i*(width-36)/7;
                if(x>=left && x<left+cell)
                    return GdiClick{GdiClickKind::SelectTab,tab,scroll,
                                    static_cast<std::size_t>(i)};
            }
        }
        if(x<18 || x>=width-18 ||
           y<GdiClickGeometry::row_start ||
           y>=GdiClickGeometry::row_start+
              GdiClickGeometry::visible_rows*GdiClickGeometry::row_height ||
           tab==MenuTab::Profiles)return std::nullopt;
        const int row=(y-GdiClickGeometry::row_start)/
                      GdiClickGeometry::row_height;
        const int rowTop=GdiClickGeometry::row_start+
                         row*GdiClickGeometry::row_height;
        if(row<0 || row>=GdiClickGeometry::visible_rows ||
           y>=rowTop+GdiClickGeometry::row_height-5)
            return std::nullopt; // visible inter-row gutter
        const auto rows=menu.page();
        if(static_cast<std::size_t>(row)>=rows.size())
            return std::nullopt;
        const auto index=rows[static_cast<std::size_t>(row)].catalog_index;
        // Exact painted switch/expander rectangles, NOT enlarged invisible
        // hit zones that can toggle when the user clicks surrounding padding.
        const auto kind=x>=width-76 && x<width-31 &&
                         y>=rowTop+12 && y<rowTop+34 ?
            GdiClickKind::ToggleRow :
            x>=width-122 && x<width-90 &&
            y>=rowTop+9 && y<rowTop+37 ?
            GdiClickKind::ExpandRow : GdiClickKind::FocusRow;
        return GdiClick{kind,tab,scroll,index};
    }
private:
    static bool same(const GdiClick& a,const GdiClick& b) noexcept {
        return a.kind==b.kind && a.tab==b.tab &&
               a.scroll==b.scroll && a.target==b.target;
    }
    std::optional<GdiClick> pending_;
};
} // namespace slinkywinky
