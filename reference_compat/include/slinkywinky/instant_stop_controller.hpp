#pragma once
// Historical compatibility name; canonical first-party movement policy.
#include "slinkywinky/null_move_controller.hpp"
#include "../../../include/slinkywinky/source_movement.hpp"
namespace slinkywinky::reference_compat {
using ::slinkywinky::InstantStopPhase;
using ::slinkywinky::InstantStopChoice;
using ::slinkywinky::InstantStopInput;
using ::slinkywinky::InstantStopDecision;
using ::slinkywinky::InstantStopController;
} // namespace slinkywinky::reference_compat
