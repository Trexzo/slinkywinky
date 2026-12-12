#include "slinkywinky/bridge.h"
#include <iostream>
#include <stdexcept>
#include <string>
#include <thread>
#define CHECK(x) do { if(!(x)) throw std::runtime_error("FAIL line "+std::to_string(__LINE__)+": " #x); } while(false)
namespace {
// Inspect every ABI output field, without memcmp of structure padding.
bool inert(const SWOutput& o) {
  return o.abi_version==0 && o.left_edge==0 && o.right_edge==0 &&
         o.left_held==0 && o.right_held==0 && o.attempt_attack==0 &&
         o.has_reach==0 && o.has_rotation==0 &&
         o.reach_distance==0.f && o.yaw==0.f && o.pitch==0.f;
}
}
int main() {
  const uint32_t seed[4]={1,2,3,4};
  SWContext* ctx=nullptr;
  CHECK(sw_create(seed,&ctx)==0); CHECK(ctx!=nullptr);
  CHECK(sw_create(seed,&ctx)==-1);
  SWFrame frame{};frame.abi_version=SW_ABI_VERSION;
  frame.time_ms=100;frame.generation=1;frame.world_valid=1;frame.weapon=1;
  frame.target_present=1;frame.target_visible=1;frame.target_alive=1;
  frame.target_x=2;
  SWSettings settings{};settings.abi_version=SW_ABI_VERSION;
  settings.clicker=1; settings.cps=12;settings.aim=1;settings.aim_range=4;
  settings.aim_hspeed=15;settings.aim_vspeed=15;settings.aim_fov=90;
  SWOutput out{};
  CHECK(sw_step(ctx,&frame,&settings,&out)==0);
  CHECK(out.abi_version==SW_ABI_VERSION && out.attempt_attack && out.has_rotation);
  const SWOutput stale=out; // actual previously issued action output
  frame.abi_version=0;
  CHECK(sw_step(ctx,&frame,&settings,&out)==-3);
  CHECK(inert(out)); // invalid version cannot replay earlier attack/rotation
  frame.abi_version=SW_ABI_VERSION;
  out=stale;
  settings.abi_version=0;
  CHECK(sw_step(ctx,&frame,&settings,&out)==-3 && inert(out));
  settings.abi_version=SW_ABI_VERSION;
  out=stale;
  CHECK(sw_step(ctx,nullptr,&settings,&out)==-1 && inert(out));
  out=stale;
  CHECK(sw_step(ctx,&frame,nullptr,&out)==-1 && inert(out));
  out=stale;
  CHECK(sw_step(nullptr,&frame,&settings,&out)==-1 && inert(out));
  // The foreign thread owns its own result buffer and must not mutate
  // this context or leave a stale proposal after its refused call.
  int cross=-10;
  SWOutput foreignOut=stale;
  std::thread other([&]{
    cross=sw_step(ctx,&frame,&settings,&foreignOut);
  });
  other.join();
  CHECK(cross==-4 && inert(foreignOut));
  int wrongDisable=-10;
  foreignOut=stale;
  std::thread disableOther([&]{
    wrongDisable=sw_disable(ctx,0,0,&foreignOut);
  });
  disableOther.join();
  CHECK(wrongDisable==-4 && inert(foreignOut));
  // None of the rejected requests consumed this owner's runtime state.
  frame.time_ms=250;
  CHECK(sw_step(ctx,&frame,&settings,&out)==0);
  CHECK(out.abi_version==SW_ABI_VERSION && !out.attempt_attack);
  // First tick after the previous synthetic press releases its edge;
  // the next admitted tick may legitimately produce another click.
  frame.time_ms=251;
  CHECK(sw_step(ctx,&frame,&settings,&out)==0);
  CHECK(out.abi_version==SW_ABI_VERSION && out.attempt_attack);
  CHECK(sw_disable(ctx,0,0,&out)==0);
  CHECK(out.abi_version==SW_ABI_VERSION && !out.attempt_attack);
  out=stale;
  CHECK(sw_disable(nullptr,0,0,&out)==-1 && inert(out));
  int wrongDestroy=-10;
  std::thread destroyOther([&]{wrongDestroy=sw_destroy(&ctx);});
  destroyOther.join();
  CHECK(wrongDestroy==-4 && ctx!=nullptr);
  CHECK(sw_destroy(&ctx)==0 && ctx==nullptr);
  out=stale;
  CHECK(sw_step(ctx,&frame,&settings,&out)==-1 && inert(out));
  std::cout<<"PASS portable bridge ABI, inert error outputs, "
              "owner-thread isolation, disable, recovery, lifecycle\n";
}
