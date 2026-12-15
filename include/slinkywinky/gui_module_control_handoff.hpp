#pragma once
#include "slinkywinky/module_arraylist.hpp"
#include <cstdint>
#include <mutex>
#include <optional>
#include <string>
#include <string_view>
#include <thread>

namespace slinkywinky {
class MenuState;
class MenuNavigation;
struct MenuRenderFrame;
struct MenuHit;

// R210: copy-only first-party GUI -> admitted module-owner request transport.
// A request is NEVER an activation acknowledgement or a gameplay action.
// R398: four canonical JNI-backed native probes (No Jump Delay, No Slow,
// Sprint, Anti Debuff) have source-authoritative request identities, while
// the older R211/R246 source snapshot ABI remains THREE states. Three
// separate OFFLINE R254 policy models (No Hit Delay, Safe Walk, Fast Place)
// never attach to Minecraft. The latter do NOT attach to a
// Minecraft JVM. R244 registration identity applies to all names.
// The remaining catalog items are still preview-only.
struct GuiModuleControlRequest {
    std::uint64_t id=0;
    std::uint64_t observed_source_sequence=0;
    std::uint64_t world_generation=0;
    std::string canonical_name;
    bool enable=false;
};
enum class GuiModuleControlPhase : unsigned char {
    Idle, Pending, Dispatched, Acknowledged, Denied, Retired
};
struct GuiModuleControlView {
    GuiModuleControlPhase phase=GuiModuleControlPhase::Idle;
    std::optional<GuiModuleControlRequest> request;
    std::uint64_t last_confirmed_source_sequence=0;
    bool last_confirmed_active=false;
};

class GuiModuleControlHandoff final {
public:
    GuiModuleControlHandoff();
    GuiModuleControlHandoff(const GuiModuleControlHandoff&)=delete;
    GuiModuleControlHandoff& operator=(const GuiModuleControlHandoff&)=delete;

    // Called only AFTER a separately authenticated GUI gesture, from the
    // painted menu's actual render owner. This API does NOT capture input.
    bool request_focused_toggle(const MenuState& menu,
        const MenuNavigation& navigation,const ModuleArrayListFeed& source,
        std::uint64_t expected_source_sequence=0);
    // R404: once a GUI owner has independently authenticated BOTH pointer
    // edges against an actual painted GL11 frame, bind the hit row, focus,
    // canonical module, immutable owner receipt and source epoch. This is
    // still a request, never a self-acknowledgement or gameplay write.
    bool request_painted_native_toggle(
        const MenuState& menu,const MenuNavigation& navigation,
        const ModuleArrayListFeed& source,
        const MenuRenderFrame& actual_painted_frame,
        const MenuHit& verified_released_hit,
        std::uint64_t expected_source_sequence);
    // The caller must be the externally admitted game/module owner.
    // Its thread identity is pinned on first successful dequeue.
    // R430: prefer this admission immediately before applying an owner
    // action. A healthy newer source publication denies the stale request
    // without permanently retiring the handoff or the live feed; a fresh
    // GUI gesture may use the new source version. Missing/malformed source
    // or an inconsistent same-version state still retires the handoff.
    // The true game owner and thread must still be independently admitted.
    std::optional<GuiModuleControlRequest> take_on_module_owner_if_current(
        const ModuleArrayListFeed& source);
    // Legacy copy-only dequeue, retained for older offline consumers.
    // It does NOT revalidate the source and must not be used to execute
    // effects in a newly connected runtime.
    std::optional<GuiModuleControlRequest> take_on_module_owner();
    bool acknowledge_on_module_owner(std::uint64_t id,
        const ModuleArrayListSnapshot& acknowledged,
        ModuleArrayListFeed& published_view);
    bool deny_on_module_owner(std::uint64_t id);
    GuiModuleControlView view() const;
    void retire();
private:
    bool module_owner_locked() const noexcept;
    void retire_locked() noexcept;
    // Commit one already validated, immutable owner-source snapshot. Both
    // focused and painted paths use this single queue transaction. The true
    // module owner must still revalidate against its current feed on dequeue.
    bool queue_verified_toggle(std::string_view selected,
                               const ModuleArrayListSnapshot& source);
    mutable std::mutex mutex_;
    const std::thread::id gui_owner_;
    std::thread::id module_owner_{};
    GuiModuleControlView view_{};
    std::uint64_t next_request_id_=1;
};
} // namespace slinkywinky
