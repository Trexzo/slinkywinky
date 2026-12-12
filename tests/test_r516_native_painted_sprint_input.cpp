#include "slinkywinky/original_sprint_painted_input_lease.hpp"
#include <iostream>
#include <stdexcept>
#include <thread>
#define CHECK(x) do {if(!(x))throw std::runtime_error("R516 " #x);}while(false)
using namespace slinkywinky;
static OriginalSprintPaintedSwitch paint(std::uint64_t tick=1,
                                        std::uint64_t frame=11) {
    return {tick,2,frame,1280,720,210,115,260,150,25,1};
}
int main() {
    try {
        OriginalSprintPaintedInputLease lease;
        CHECK(lease.publish(paint()));
        auto accepted=lease.consume(1,11,2,2,0,220,130,230,135);
        CHECK(accepted && accepted->candidate_id==1 &&
              accepted->painted_tick==1 &&
              accepted->observed_tick==2 &&
              accepted->world_generation==2 &&
              accepted->frame_sequence==11 &&
              accepted->catalog_index==25 &&
              !accepted->native_module_request &&
              !accepted->native_module_ack &&
              !lease.has_painted_frame());
        CHECK(!lease.consume(1,11,2,2,0,220,130,230,135));
        CHECK(lease.publish(paint(2,12)));
        CHECK(!lease.consume(2,12,4,2,0,220,130,230,135));
        CHECK(lease.publish(paint(2,13)));
        CHECK(!lease.consume(2,13,3,3,0,220,130,230,135));
        CHECK(lease.publish(paint(2,14)));
        CHECK(!lease.consume(2,15,3,2,0,220,130,230,135));
        CHECK(lease.publish(paint(2,16)));
        CHECK(!lease.consume(2,16,3,2,1,220,130,230,135));
        CHECK(lease.publish(paint(2,17)));
        CHECK(!lease.consume(2,17,3,2,0,209,130,230,135));
        CHECK(lease.publish(paint(2,18)));
        CHECK(!lease.consume(2,18,3,2,0,220,130,260,135));
        CHECK(lease.publish(paint(2,19)));
        CHECK(!lease.consume(1,19,3,2,0,220,130,230,135));
        auto invalid=paint(2,20);
        invalid.preview_origin=2;
        CHECK(!lease.publish(invalid));
        CHECK(!lease.has_painted_frame());
        invalid=paint(2,21);invalid.catalog_index=24;
        CHECK(!lease.publish(invalid));
        invalid=paint(2,22);invalid.right=1281;
        CHECK(!lease.publish(invalid));
        CHECK(lease.publish(paint(2,23)));
        CHECK(!lease.publish(paint(2,23))); // same draw replay revokes
        CHECK(lease.publish(paint(3,24)));
        bool foreign_result=true;
        std::thread wrong([&]{
            foreign_result=lease.publish(paint(3,25));
            CHECK(!lease.consume(3,24,4,2,0,220,130,230,135));
            lease.revoke();
        });
        wrong.join();
        CHECK(!foreign_result && lease.has_painted_frame());
        // A foreign attempt cannot revoke or overwrite the genuine
        // game owner's valid pending native paint.
        CHECK(lease.publish(paint(4,26)));
        CHECK(lease.consume(2,26,5,2,0,220,130,230,135));
        CHECK(!lease.consume(2,26,5,2,0,220,130,230,135));
        std::cout<<"R516_NATIVE_SOURCE_PAINTED_SPRINT_INTENT_PASS "
                    "oneShot=1 sourceTick=next gameActions=0 "
                    "requests=0 acknowledgements=0 forged=denied\n";
    }catch(const std::exception& e){std::cerr<<e.what()<<'\n';return 1;}
}
