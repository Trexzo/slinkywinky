# Module coverage matrix

Reference: user-supplied native C++ archive (not an authenticated commercial release), independently recovered Java source, and first-party PR #2 code. This is a **source-file inventory**, not verified active registration, live integration, or completed gameplay parity. Status was reconciled at R253; offline models remain unfinished modules.

| Category | Candidate module | SlinkyWinky implementation | Next fidelity check |
| --- | --- | --- | --- |
| block | `auto_tool` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| block | `block_in` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| block | `bridge_assist` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| block | `clutch` | Offline C++ controller + opt-in Forge read-only observations | Validate host event timing, settings and world-owner lifecycle |
| block | `fast_mine` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| block | `fast_place` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| block | `ghost_hand` | Offline C++ policy + event-8 bridge (no game interactions) | Authenticate original callback priority; test real Minecraft entity/ray context |
| combat | `aim_assist` | Experimental decision model (offline) | Compare branch-by-branch and host timing |
| combat | `auto_block` | Experimental decision model (offline) | Compare branch-by-branch and host timing |
| combat | `auto_clicker` | Experimental decision model (offline) | Compare branch-by-branch and host timing |
| combat | `auto_weapon` | Offline event-25 bridge + source Weapons tick cache (no hotbar writes) | Verify host callback priority and real Minecraft player-tick observations |
| combat | `backtrack` | Offline C++ controller (candidate packet/target tracking only) | Identify state, host events and reference traces |
| combat | `criticals` | Offline C++ controller (candidate chance/packet/timer policy; no game writes) | Identify state, host events and reference traces |
| combat | `hit_select` | Experimental decision model (offline) | Compare branch-by-branch and host timing |
| combat | `hitboxes` | Offline C++ controller + event-8 bridge (no entity writes) | Authenticate native event ordering and Minecraft collision query |
| combat | `knockback_delay` | Offline C++ controller (candidate transaction/velocity delay decisions; no transport) | Identify state, host events and reference traces |
| combat | `knockback_displace` | Offline C++ controller (candidate rotation/click proposal; no game actions) | Identify state, host events and reference traces |
| combat | `lag_range` | Offline C++ controller (candidate outgoing hold and cooldown policy only) | Identify state, host events and reference traces |
| combat | `piercing` | Offline C++ event-8 bridge + separate rank/blocks proposals | Verify original native event priority, real entity ray and cached weapon host state |
| combat | `reach` | Experimental decision model (offline) | Compare branch-by-branch and host timing |
| combat | `sprint_reset` | Offline C++ controller (candidate staged key state; no live key writes) | Identify state, host events and reference traces |
| combat | `timer_range` | Offline C++ controller (candidate timer/freezing policy; ray simulation deferred) | Identify state, host events and reference traces |
| combat | `velocity` | Experimental decision model (offline) | Compare branch-by-branch and host timing |
| combat | `weapons` | Offline C++ item/slot policy + event-26 clearing proposal | Verify source per-tick cache, host settings and real hotbar read-only snapshots |
| move | `fast_accel` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| move | `instant_stop` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| move | `inv_walk` | Offline C++ controller (candidate inventory/key/packet state; no game IO) | Identify state, host events and reference traces |
| move | `keep_sprint` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| move | `no_jump_delay` | Offline C++ controller + R533–R535 native JNI-to-jumpTicks field action and GuiScreen ACK; R556 adds an isolated three-row native owner GUI; real original-runtime parity unverified | Verify real Space/key and GUI action, combined disable/teardown, and original standalone-client parity |
| move | `no_slow` | Offline C++ controller + isolated R214 source-matched ASM action and R546–R554 three-module Forge/JNI integration candidate (live original parity unverified) | Verify genuine held item/movement field outcomes, independent disable/retirement and original standalone-client parity; see R546_R553_THREE_NATIVE_MODULE_BATCH.md |
| move | `null_move` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| move | `safe_walk` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| move | `sprint` | Offline C++ controller + limited Forge diagnostics | Validate host event timing, settings and world-owner lifecycle |
| move | `strafe` | Offline C++ controller + limited Forge diagnostics | Validate host event timing, settings and world-owner lifecycle |
| utility | `anti_bot` | Offline per-UUID history + event-0 Teams-aware bit-2 bridge (no game writes) | Validate original native event precedence and host player roster ownership |
| utility | `auto_pot` | Offline C++ controller (splash classification and activation count subset) | Recover remaining original policy and lifecycle; no host actions |
| utility | `auto_rod` | Offline C++ controller (item classification subset) | Recover remaining original policy and lifecycle; no host actions |
| utility | `auto_soup` | Offline C++ controller (health thresholds and item classification subset) | Recover remaining original policy and lifecycle; no host actions |
| utility | `blink` | Offline C++ controller (candidate packet directions, duration and bypasses; no transport) | Identify state, host events and reference traces |
| utility | `chest_stealer` | Not implemented | Identify state, host events and reference traces |
| utility | `debug` | Offline C++ controller (typed diagnostic records from supplied observations) | Verify remaining original settings, host callbacks and runtime integration |
| utility | `fake_lag` | Offline C++ controller (candidate pulse/delay/attack policies; no transport) | Identify state, host events and reference traces |
| utility | `friends` | Offline C++ controller (UUID table and relationship-bit snapshot) | Verify remaining original settings, host callbacks and runtime integration |
| utility | `inv_manager` | Offline C++ controller (supplied score ranking and paired-kind subset) | Recover remaining original policy and lifecycle; no host actions |
| utility | `item_use_fix` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| utility | `no_hit_delay` | Offline C++ controller + R536–R538 event-14 JNI-to-leftClickCounter action and real GuiScreen ACK; R556 adds a separately consented shared three-row GUI; original runtime parity unverified | Verify real FML mouse event timing, GUI toggle, combined disable/teardown and standalone-client parity |
| utility | `no_item_release` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| utility | `no_use_delay` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| utility | `ping_fix` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| utility | `refill` | Offline C++ controller (27-slot classification and capacity subset) | Recover remaining original policy and lifecycle; no host actions |
| utility | `teams` | Offline C++ Teams color policy + event-0 bridge (no relationship writes) | Validate owner-safe player-list snapshots and original callback priority |
| utility | `timer` | Offline C++ controller (no verified live integration) | Validate host event timing, settings and world-owner lifecycle |
| visual | `anti_debuff` | Offline C++ event-18 proposal + real Forge 1.8.9 singleplayer blindness/portal field actions PASS (R386; 4 phases; original event-18 dispatch simulated, standalone injector not tested) | Authenticate native event-18 phase/priority and original settings, validate isolated in-world field behavior, wire native owner/ClickGUI |
| visual | `block_esp` | Offline C++ controller (synthetic resource lifecycle only) | Recover original settings and rendering; no world scanning |
| visual | `chams` | Offline C++ original relationship mask + Graphics begin/end policy | Recover actual RenderConstants offsets and verify vanilla render-entity invocation/restore |
| visual | `chest_esp` | Offline source event-0 collector + R303 first-party JNI ChestPlan and actual Forge RenderWorldLast debug GL; R751–R765 adds a separately consented F4 GuiScreen and bounded 64-frame native draw/cleanup; R766–R780 real integrated chest/X11/GL acceptance blocked by Forge startup crash; R781–R789 adds crash forensics + GL witness; R790–R820 exact R300 CI gate passed in live Minecraft, but R780 failed at a malformed shell focus-message command (exit 127) before chest fixture/JNI/GL acceptance; R850 shell and executable receipt verifier CI passed; R885 scopes the R766 same-commit JNI file check against the distinct R861 profile, and real-client R780 remains pending after R910 preflight hard-coded F6 instead of F4; R920 fixes its executable source check | Validate real-world F4 click and chest pixels, source event-0 equivalence, original GUI colors, persistent module toggle and standalone native lifecycle |
| visual | `free_look` | Offline C++ controller + event-13 bridge (no game camera writes) | Verify event priority, settings and in-game camera restoration |
| visual | `gui` | Offline C++ controller (lifecycle and appearance intent model) | Verify original rendering, remaining settings and host callbacks |
| visual | `indicators` | Offline C++ controller (bounded projectile label collection) | Verify remaining original settings, host callbacks and runtime integration |
| visual | `item_esp` | Offline source event-18 collection + native R298 count-merge model; existing R304 first-party JNI RenderWorldLast debug geometry; R861–R875 adds one strictly isolated integrated-world EntityItem fixture and requires 64 nonempty actual JNI item draw frames (R875 first live run blocked at older R300 TEMP gate; R880–R884 exact canonical CI admission added and Java8 refusal tests wired (R910 live Item run stalled before mod initialization while ForgeGradle 2.1 made HTTP asset requests returning 400; R925 adds SHA1-pinned official HTTPS asset prefetch to the CI cache (gameplay still pending; original graphics and event-18 parity unverified))) | Validate real-client R861 positive item JNI/GL acceptance, recovered count text/font, original event-18 priority, GUI module activation, and unmodified Minecraft runtime parity |
| visual | `mod_overlay` | Offline C++ controller (entry visibility and fade lifecycle) | Verify remaining original settings, host callbacks and runtime integration |
| visual | `name_tags` | Offline C++ controller (structured label components and roster filters) | Verify original rendering, remaining settings and host callbacks |
| visual | `no_hurt_cam` | Offline C++ controller + previous R381 six-render-frame Forge source field acceptance; R717–R727 separately consented, real F6 GuiScreen-click → eight-frame Forge render-field transaction candidate (R733 eight real Minecraft 1.8.9 Forge RenderTick START/END pairs passed with GUI callback, MAX sentinel and baseline restoration on commit 8be838ba (CI-simulated click; original renderer unverified); R738 real X11 run reached/focused Minecraft but CI driver failed at malformed focus-message command (exit 127); R850 source/synthetic log tests passed; the live R738 X11 run reached in-world readiness and window focus but F6 was not observed. R895 adds CI-only focus-grab and raw LWJGL key diagnostics (R910 real-client rerun was blocked by the same R842 F4 preflight error before X11 launch; R920 corrects the key-specific preflight (physical-user/standalone-native parity still pending))) | Verify real R717 manual GUI/game callback and restore; authenticate commercial native render hook, verify visible hurt-camera behavior against original, connect PR #1 ClickGUI and standalone JVM/JNI lifecycle, test unload |
| visual | `notifications` | Offline C++ controller (bounded message queue and toggle batching) | Verify authenticated callback dispatch, settings and original drawing |
| visual | `player_esp` | Offline source event-18 row/health/sort model (no projection or rendering) | Authenticate Forge player snapshots, 2D/3D renderer and live source colors |
| visual | `pointers` | Offline C++ controller (source scalar style arithmetic only) | Verify original rendering, remaining settings and host callbacks |
| visual | `trajectories` | Offline C++ controller (launch selection and bounded free-flight diagnostic) | Verify original rendering, remaining settings and host callbacks |

The offline `PacketHoldQueue` is a generic identity-only queue, **not** a completed Backtrack/FakeLag implementation. Rotation, input ownership and profile handling are infrastructure rather than module parity.

R311 distinguishes 67 candidate descriptors from the 66-entry decrypted-binary pointer table. Chest Stealer is descriptor-only and is excluded from the 66-module reconstruction target. The category of Ghost Hand is Block, as verified directly from the descriptor. The C++ archive has 66 separate logic files (no separate No Hurt Cam file), while the recovered Java snapshot has 68 names. R329 records 60 matching offline C++ controller headers in PR #2, including four new candidate-source-only packet/sprint policies, and the existing six experimental offline combat decision models. Only descriptor-only Chest Stealer remains without a controller; it is outside the 66-entry target. All other modules are still partial or experimental and require live bindings and parity verification. The remaining rows require source reconstruction; no row should be interpreted as a fully playable module. The separate reconstructed Java bundle includes 68 class names, which is not a direct 1:1 match to this native inventory.
