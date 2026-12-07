#include "slinkywinky/menu_bounded_painted_row_receipt.hpp"
#include "slinkywinky/menu_profile.hpp"
#include <iostream>
#include <stdexcept>
#include <utility>
#define CHECK(x) do { if(!(x))throw std::runtime_error("R511: " #x); }while(false)

using namespace slinkywinky;

static void verify(unsigned width,unsigned height) {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuRenderSession session;
    CHECK(session.attach(511u,width,height));
    const auto frame=session.next(menu,&profile);
    CHECK(frame && frame->native_owner_paint.empty());
    BoundedPaintedRowReceipt output{};
    CHECK(bounded_painted_rows_from_frame(*frame,output));
    CHECK(output.count>=1u && output.count<=8u &&
          output.tab==0 && output.viewport_width==static_cast<int>(width) &&
          output.viewport_height==static_cast<int>(height));
    int previous=-1;
    for(unsigned i=0;i<output.count;++i) {
        const auto row=output.rows[i];
        CHECK(row.catalog_index>previous &&
              row.left>=0 && row.top>=0 &&
              row.right<=static_cast<int>(width) &&
              row.bottom<=static_cast<int>(height) &&
              row.right>row.left && row.bottom>row.top);
        const int centerX=row.left+(row.right-row.left)/2;
        const int centerY=row.top+(row.bottom-row.top)/2;
        const auto actual=hit_test_menu(
            *frame,MenuPanelMode::BoundedOverlay,centerX,centerY);
        CHECK(actual && actual->catalog_index==
              static_cast<std::size_t>(row.catalog_index) &&
              (actual->kind==MenuHitKind::RowBody ||
               actual->kind==MenuHitKind::Toggle));
        previous=row.catalog_index;
        for(unsigned j=0;j<i;++j) {
            const auto prior=output.rows[j];
            CHECK(!(row.left<prior.right && row.right>prior.left &&
                    row.top<prior.bottom && row.bottom>prior.top));
        }
    }
    for(unsigned j=output.count;j<8u;++j)
        CHECK(output.rows[j].catalog_index==-1);
    auto forged=*frame;
    forged.sequence=0;
    CHECK(!bounded_painted_rows_from_frame(forged,output));
    CHECK(output.count==0u);
    forged=*frame;
    forged.visible[0].catalog_index=66u;
    CHECK(!bounded_painted_rows_from_frame(forged,output));
    forged=*frame;
    forged.native_owner_paint.push_back({0u,1u,1u,false});
    CHECK(!bounded_painted_rows_from_frame(forged,output));
    CHECK(session.detach());
}

int main() {
    try {
        verify(1280,720);
        verify(676,630);
        verify(320,240);
        std::cout << "R511_NATIVE_BOUNDED_PAINTED_ROWS_PASS "
                     "same_frame=1 width=3 forged=denied owner_state=absent "
                     "game_actions=0\n";
    }catch(const std::exception& e) {
        std::cerr << e.what() << '\n';
        return 1;
    }
}
