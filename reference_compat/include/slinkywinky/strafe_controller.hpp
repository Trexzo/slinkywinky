#pragma once
// Historical compatibility name; one maintained first-party implementation.
#include "../../../include/slinkywinky/source_movement.hpp"
namespace slinkywinky::reference_compat {
using ::slinkywinky::kStrafeSnapshotEvent;
using ::slinkywinky::kStrafeSteeringEvent;
using ::slinkywinky::StrafeSettings;
using ::slinkywinky::StrafeMotionInput;
using ::slinkywinky::StrafeMotionProposal;
using ::slinkywinky::StrafeMotionDecision;
using ::slinkywinky::StrafeController;
} // namespace slinkywinky::reference_compat
