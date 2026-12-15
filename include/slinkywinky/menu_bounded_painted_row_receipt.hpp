#pragma once
// R511: immutable source-frame rows from the SAME bounded GL11 frame.
// This stores only passive geometric identity, NOT native-owner receipts,
// input events, menu actions, module requests or gameplay permissions.
#include "slinkywinky/menu_hit_test.hpp"
#include "slinkywinky/menu_visual_geometry.hpp"
#include <array>
#include <cmath>
#include <cstddef>
#include <optional>

namespace slinkywinky {
struct BoundedPaintedRow final {
    int catalog_index=-1;
    int left=0,top=0,right=0,bottom=0;
};
// R512: 0=not a switch, 1=local preview switch only. No value 2
// (authoritative native owner) may originate from the R512 preview.
struct BoundedPaintedPreviewSwitch final {
    int left=0,top=0,right=0,bottom=0;
    int origin=0;
};
struct BoundedPaintedRowReceipt final {
    int tab=-1,viewport_width=0,viewport_height=0;
    unsigned count=0;
    std::array<BoundedPaintedRow,8> rows{};
    std::array<BoundedPaintedPreviewSwitch,8> switches{};
};

// Called only using the MenuRenderFrame that the native GL11 host
// JUST drew successfully. The caller publishes this data only after
// independent GL state-restoration and current-WGL checks also pass.
inline bool bounded_painted_rows_from_frame_impl(
        const MenuRenderFrame& frame,
        BoundedPaintedRowReceipt& output) noexcept {
    output=BoundedPaintedRowReceipt{};
    if(!frame.epoch || !frame.sequence ||
       frame.tab>=MenuTab::Profiles || frame.visible.empty() ||
       frame.visible.size()>8u || frame.is_placeholder ||
       !frame.native_owner_paint.empty())
        return false;
    const auto panel=menu_panel_geometry(
        frame.viewport_width,frame.viewport_height,frame.appearance.wide,
        MenuPanelMode::BoundedOverlay);
    if(!panel || !std::isfinite(panel->scale) || panel->scale<=0)
        return false;
    output.tab=static_cast<int>(frame.tab);
    output.viewport_width=static_cast<int>(frame.viewport_width);
    output.viewport_height=static_cast<int>(frame.viewport_height);
    const auto& catalog=official_module_catalog();
    int previous=-1;
    for(std::size_t i=0;i<frame.visible.size();++i) {
        const auto& item=frame.visible[i];
        if(item.catalog_index>=catalog.size() ||
           (previous>=0 &&
            item.catalog_index<=static_cast<std::size_t>(previous)) ||
           item.title!=catalog[item.catalog_index].name ||
           catalog[item.catalog_index].tab!=frame.tab)
            return false;
        previous=static_cast<int>(item.catalog_index);
        const auto rect=menu_module_card_rect(frame,panel->logical_width(),i);
        // Same complete-row clipping rule as hit_test_menu / GL11.
        if(rect.y+rect.height>
           panel->logical_height()-menu_panel_padding)continue;
        const float h=menu_row_body_height(frame);
        const int left=static_cast<int>(std::ceil(
            panel->left+rect.x*panel->scale));
        const int top=static_cast<int>(std::ceil(
            panel->top+rect.y*panel->scale));
        const int right=static_cast<int>(std::floor(
            panel->left+(rect.x+rect.width)*panel->scale));
        const int bottom=static_cast<int>(std::floor(
            panel->top+(rect.y+h)*panel->scale));
        if(left<static_cast<int>(panel->left) ||
           top<static_cast<int>(panel->top) ||
           right>static_cast<int>(panel->left+panel->width) ||
           bottom>static_cast<int>(panel->top+panel->height) ||
           right-left<4 || bottom-top<4)return false;
        const int cx=left+(right-left)/2,cy=top+(bottom-top)/2;
        const auto hit=hit_test_menu(
            frame,MenuPanelMode::BoundedOverlay,cx,cy);
        if(!hit || hit->catalog_index!=item.catalog_index ||
           (hit->kind!=MenuHitKind::RowBody &&
            hit->kind!=MenuHitKind::Toggle))
            return false;
        const unsigned slot=output.count;
        output.rows[slot] = BoundedPaintedRow{
            static_cast<int>(item.catalog_index),left,top,right,bottom};
        // R512: same GL11 frame, same geometry as the native hit
        // tester. This preview-only frame has NO native owner receipt.
        const float tx=rect.x+rect.width-
                       menu_card_inner_padding-menu_switch_width;
        const float ty=rect.y+menu_card_inner_padding;
        const int sl=static_cast<int>(std::ceil(
            panel->left+tx*panel->scale));
        const int st=static_cast<int>(std::ceil(
            panel->top+ty*panel->scale));
        const int sr=static_cast<int>(std::floor(
            panel->left+(tx+menu_switch_width)*panel->scale));
        const int sb=static_cast<int>(std::floor(
            panel->top+(ty+menu_switch_height)*panel->scale));
        if(sl>=left && st>=top && sr<=right && sb<=bottom &&
           sr-sl>=4 && sb-st>=4) {
            const int sx=sl+(sr-sl)/2,sy=st+(sb-st)/2;
            const auto switchHit=hit_test_menu(
                frame,MenuPanelMode::BoundedOverlay,sx,sy);
            if(switchHit && switchHit->kind==MenuHitKind::Toggle &&
               switchHit->catalog_index==item.catalog_index)
                output.switches[slot] =
                    BoundedPaintedPreviewSwitch{sl,st,sr,sb,1};
        }
        ++output.count;
    }
    return output.count>0;
}

// R511/R512 MUST reject even source-observed state: earlier receipt
// types are preview only and have no owner epoch semantics.
inline bool bounded_painted_rows_from_frame(
        const MenuRenderFrame& frame,
        BoundedPaintedRowReceipt& output) noexcept {
    if(frame.original_sprint_readonly_paint) {
        output=BoundedPaintedRowReceipt{};
        return false;
    }
    return bounded_painted_rows_from_frame_impl(frame,output);
}

// R515: this frame is source-observed, but its switches remain preview.
// Only exactly one disabled Sprint owner state is accepted, with the
// native source epoch pinned and the real Sprint row actually visible.
inline bool bounded_readonly_sprint_rows_from_frame(
        const MenuRenderFrame& frame,std::uint64_t sequence,
        std::uint64_t generation,BoundedPaintedRowReceipt& output) noexcept {
    output=BoundedPaintedRowReceipt{};
    if(frame.tab!=MenuTab::Move || !frame.native_owner_paint.empty() ||
       !frame.original_sprint_readonly_paint ||
       frame.original_sprint_readonly_paint->source_sequence!=sequence ||
       frame.original_sprint_readonly_paint->world_generation!=generation ||
       frame.original_sprint_readonly_paint->catalog_index!=25u ||
       frame.original_sprint_readonly_paint->requested_enabled ||
       frame.original_sprint_readonly_paint->active_in_world ||
       sequence==0 || generation==0)
        return false;
    BoundedPaintedRowReceipt candidate{};
    if(!bounded_painted_rows_from_frame_impl(frame,candidate))return false;
    unsigned matched=0;
    for(unsigned i=0;i<candidate.count;++i)
        if(candidate.rows[i].catalog_index==25) {
            if(candidate.switches[i].origin!=1 ||
               candidate.switches[i].right<=candidate.switches[i].left ||
               candidate.switches[i].bottom<=candidate.switches[i].top)
                return false;
            ++matched;
        }
    if(matched!=1)return false;
    output=candidate;
    return true;
}
} // namespace slinkywinky
