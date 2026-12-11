#pragma once
// Historical compatibility name; canonical first-party movement policy.
#include "../../../include/slinkywinky/source_movement.hpp"
namespace slinkywinky::reference_compat {
using ::slinkywinky::kKeepSprintAttackEvent;
using ::slinkywinky::kKeepSprintPostEvent;
using ::slinkywinky::kKeepSprintUpdateEvent;
using ::slinkywinky::KeepSprintMotion;
using ::slinkywinky::KeepSprintAttackInput;
using ::slinkywinky::KeepSprintAttackDecision;
using ::slinkywinky::KeepSprintPostInput;
using ::slinkywinky::KeepSprintPostDecision;
using ::slinkywinky::KeepSprintUpdateInput;
using ::slinkywinky::KeepSprintUpdateDecision;
using ::slinkywinky::KeepSprintController;
} // namespace slinkywinky::reference_compat
