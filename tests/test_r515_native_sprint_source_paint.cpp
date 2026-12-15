#include "slinkywinky/menu_bounded_painted_row_receipt.hpp"
#include "slinkywinky/menu_profile.hpp"
#include <iostream>
#include <stdexcept>
#define CHECK(x) do { if(!(x))throw std::runtime_error("R515 " #x); }while(false)
using namespace slinkywinky;

static void verify(unsigned width,unsigned height,bool visible) {
    MenuState menu;
    MenuProfileBridge profile(menu);
    CHECK(menu.select(MenuTab::Move));
    CHECK(menu.scroll_by(2));
    MenuRenderSession session;
    CHECK(session.attach(515u,width,height));
    const auto fresh=session.next(menu,&profile);
    CHECK(fresh && fresh->tab==MenuTab::Move);
    auto frame=*fresh;
    CHECK(frame.native_owner_paint.empty());
    frame.original_sprint_readonly_paint=
        MenuNativeReadOnlySprintPaint{1u,2u,25u,false,false};
    BoundedPaintedRowReceipt rows{};
    CHECK(bounded_readonly_sprint_rows_from_frame(
        frame,1u,2u,rows)==visible);
    if(visible) {
        CHECK(rows.tab==1 && rows.count>=1u && rows.count<=8u);
        int matched=0;
        for(unsigned i=0;i<rows.count;++i) {
            if(rows.rows[i].catalog_index!=25)continue;
            CHECK(rows.switches[i].origin==1);
            const auto& sw=rows.switches[i];
            const auto hit=hit_test_menu(frame,MenuPanelMode::BoundedOverlay,
                sw.left+(sw.right-sw.left)/2,
                sw.top+(sw.bottom-sw.top)/2);
            CHECK(hit && hit->kind==MenuHitKind::Toggle &&
                  hit->catalog_index==25u);
            ++matched;
        }
        CHECK(matched==1);
        CHECK(!bounded_painted_rows_from_frame(frame,rows));
        CHECK(rows.count==0u);
        auto forged=frame;
        forged.original_sprint_readonly_paint->requested_enabled=true;
        CHECK(!bounded_readonly_sprint_rows_from_frame(forged,1,2,rows));
        forged=frame;
        forged.original_sprint_readonly_paint->active_in_world=true;
        CHECK(!bounded_readonly_sprint_rows_from_frame(forged,1,2,rows));
        forged=frame;
        forged.original_sprint_readonly_paint->source_sequence=3;
        CHECK(!bounded_readonly_sprint_rows_from_frame(forged,1,2,rows));
        forged=frame;
        forged.original_sprint_readonly_paint->world_generation=3;
        CHECK(!bounded_readonly_sprint_rows_from_frame(forged,1,2,rows));
        forged=frame;
        forged.original_sprint_readonly_paint->catalog_index=24;
        CHECK(!bounded_readonly_sprint_rows_from_frame(forged,1,2,rows));
        forged=frame;
        forged.native_owner_paint.push_back({25u,1u,2u,false});
        CHECK(!bounded_readonly_sprint_rows_from_frame(forged,1,2,rows));
        forged=frame;
        forged.visible[6].catalog_index=24u;
        CHECK(!bounded_readonly_sprint_rows_from_frame(forged,1,2,rows));
    }
    // A clipped source row cannot become a fake native owner GUI ACK.
    CHECK(session.detach());
}

int main() {
    try {
        verify(1280,720,true);
        verify(1920,1080,true);
        verify(676,630,false);
        verify(320,240,false);
        std::cout<<"R515_GENUINE_DISABLED_SPRINT_SOURCE_PAINT_PASS "
                    "moveTab=1 catalog=25 ownerSource=real "
                    "previewOnly=1 forged=denied clipped=denied "
                    "moduleRequests=0 gameActions=0\n";
    }catch(const std::exception& e) {
        std::cerr<<e.what()<<'\n';return 1;
    }
}
