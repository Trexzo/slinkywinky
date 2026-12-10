cmake_minimum_required(VERSION 3.20)
project(slinkywinky VERSION 0.1.0 LANGUAGES CXX)

add_library(slinkywinky_core STATIC src/core.cpp src/runtime.cpp src/combat.cpp src/movement.cpp src/settings.cpp src/session.cpp src/observation.cpp src/hud.cpp src/hud_snapshot.cpp src/module_arraylist.cpp src/gui_module_control_handoff.cpp src/menu.cpp src/menu_profile.cpp src/menu_prefs.cpp src/menu_preview_document.cpp src/menu_render.cpp src/menu_navigation.cpp src/menu_keyboard_router.cpp src/menu_hit_test.cpp src/menu_mouse_gesture.cpp src/menu_bitmap_font.cpp src/recovered_settings.cpp
  src/piercing_preview_prefs.cpp)
find_package(Threads REQUIRED)
target_link_libraries(slinkywinky_core PUBLIC Threads::Threads)
target_include_directories(slinkywinky_core PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
target_compile_features(slinkywinky_core PUBLIC cxx_std_17)
if(MSVC)
  target_compile_options(slinkywinky_core PRIVATE /W4)
else()
  target_compile_options(slinkywinky_core PRIVATE -Wall -Wextra -Wpedantic -Werror)
endif()

add_library(slinkywinky_bridge SHARED src/bridge.cpp)
target_compile_definitions(slinkywinky_bridge PRIVATE SLINKYWINKY_BRIDGE_BUILD)
target_link_libraries(slinkywinky_bridge PRIVATE slinkywinky_core)
target_include_directories(slinkywinky_bridge PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
set_target_properties(slinkywinky_core PROPERTIES POSITION_INDEPENDENT_CODE ON)
add_executable(slinkywinky_offline_demo examples/offline_demo.cpp)
target_link_libraries(slinkywinky_offline_demo PRIVATE slinkywinky_core)
add_executable(slinkywinky_preview_document examples/preview_document_cli.cpp)
target_link_libraries(slinkywinky_preview_document PRIVATE slinkywinky_core)
include(CTest)
if(BUILD_TESTING)
  # R1270: real first-party R211 control owner, logical same-tick source,
  # native selection ACK, replay and thread ownership. No game injection.
  add_executable(slinkywinky_r1270_native_original_owner_tests
    tests/test_r1270_original_two_module_owner.cpp)
  target_include_directories(slinkywinky_r1270_native_original_owner_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_link_libraries(slinkywinky_r1270_native_original_owner_tests
    PRIVATE slinkywinky_core Threads::Threads)
  target_compile_features(slinkywinky_r1270_native_original_owner_tests
    PRIVATE cxx_std_17)
  add_test(NAME r1270_original_two_module_cpp_owner
    COMMAND slinkywinky_r1270_native_original_owner_tests)
  set_tests_properties(r1270_original_two_module_cpp_owner PROPERTIES TIMEOUT 20)
  # R467: original source -> actual first-party native Sprint manager,
  # with selection OFF, no callback actions and closed owner lifetime.
  add_executable(slinkywinky_r467_disabled_owner_tests
    tests/test_r467_original_sprint_disabled_owner.cpp)
  target_include_directories(slinkywinky_r467_disabled_owner_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r467_disabled_owner_tests PRIVATE cxx_std_17)
  target_link_libraries(slinkywinky_r467_disabled_owner_tests PRIVATE
    slinkywinky_core Threads::Threads)
  add_test(NAME r467_original_sprint_disabled_owner_integration
    COMMAND slinkywinky_r467_disabled_owner_tests)
  # R466: one native zero-action observation owns one read-only Sprint
  # receipt. This does not claim module activation or original parity.
  add_executable(slinkywinky_r466_original_sprint_tests
    tests/test_r466_original_sprint_source.cpp)
  target_include_directories(slinkywinky_r466_original_sprint_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r466_original_sprint_tests PRIVATE cxx_std_17)
  target_link_libraries(slinkywinky_r466_original_sprint_tests PRIVATE Threads::Threads)
  add_test(NAME r466_original_sprint_source_native_receipt
    COMMAND slinkywinky_r466_original_sprint_tests)
  # R459: source WGL panel scan covers all GUI-scale callback cells.
  add_executable(slinkywinky_r459_effect_panel_cells_tests
    tests/test_r459_effect_panel_cells.cpp)
  target_include_directories(slinkywinky_r459_effect_panel_cells_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_link_libraries(slinkywinky_r459_effect_panel_cells_tests PRIVATE
    slinkywinky_core)
  target_compile_features(slinkywinky_r459_effect_panel_cells_tests PRIVATE cxx_std_17)
  add_test(NAME r459_source_effect_panel_gui_cells
    COMMAND slinkywinky_r459_effect_panel_cells_tests)
  # R458 native JVMTI attach lease; one owner, conservative no-retry.
  add_executable(slinkywinky_r458_native_attach_tests
    tests/test_r458_native_tick_attach_lease.cpp)
  target_include_directories(slinkywinky_r458_native_attach_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r458_native_attach_tests PRIVATE cxx_std_17)
  target_link_libraries(slinkywinky_r458_native_attach_tests PRIVATE Threads::Threads)
  add_test(NAME r458_native_tick_attach_single_owner
    COMMAND slinkywinky_r458_native_attach_tests)
  # R457: engine receipt and both JVMTI cleanup operations gate PASS.
  add_executable(slinkywinky_r457_native_tick_probe_tests
    tests/test_r457_native_tick_probe_status.cpp)
  target_include_directories(slinkywinky_r457_native_tick_probe_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r457_native_tick_probe_tests PRIVATE cxx_std_17)
  add_test(NAME r457_native_tick_probe_completion_guards
    COMMAND slinkywinky_r457_native_tick_probe_tests)
  # R456 class-specific original Minecraft 1.8.9 tick method admission.
  add_executable(slinkywinky_r456_native_tick_tests
    tests/test_r456_native_tick_method_mapping.cpp)
  target_include_directories(slinkywinky_r456_native_tick_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r456_native_tick_tests PRIVATE cxx_std_17)
  add_test(NAME r456_exact_native_minecraft_tick_method
    COMMAND slinkywinky_r456_native_tick_tests)
  # R434: candidate world-update event sequence drives actual EventReplay.
  add_executable(slinkywinky_r434_world_tick_tests
    reference_compat/tests/test_r434_candidate_world_tick_sequence.cpp)
  target_include_directories(slinkywinky_r434_world_tick_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_link_libraries(slinkywinky_r434_world_tick_tests PRIVATE Threads::Threads)
  target_compile_features(slinkywinky_r434_world_tick_tests PRIVATE cxx_std_17)
  add_test(NAME r434_candidate_world_tick_owner_event_replay
    COMMAND slinkywinky_r434_world_tick_tests)
  set_tests_properties(r434_candidate_world_tick_owner_event_replay
    PROPERTIES TIMEOUT 15)
  # R334: original EventReplay.apply() disable callback lifecycle receipts.
  add_executable(slinkywinky_r334_source_toggle_tests reference_compat/tests/test_r334_source_toggle_cleanup.cpp)
  target_link_libraries(slinkywinky_r334_source_toggle_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_r334_source_toggle_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r334_source_toggle_tests PRIVATE cxx_std_17)
  add_test(NAME r334_source_toggle_cleanup_lifecycle COMMAND slinkywinky_r334_source_toggle_tests)
  # R333: copy-only original-source movement prediction and GL-free render proposals.
  add_executable(slinkywinky_r333_source_prediction_tests reference_compat/tests/test_r333_source_geometry_prediction.cpp)
  target_link_libraries(slinkywinky_r333_source_prediction_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_r333_source_prediction_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r333_source_prediction_tests PRIVATE cxx_std_17)
  add_test(NAME r333_source_geometry_prediction_bridge COMMAND slinkywinky_r333_source_prediction_tests)
  # R332: packet + frame + GUI queue callbacks in existing source event replay.
  add_executable(slinkywinky_r332_source_packet_tests reference_compat/tests/test_r332_packet_frame_flush_bridge.cpp)
  target_link_libraries(slinkywinky_r332_source_packet_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_r332_source_packet_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r332_source_packet_tests PRIVATE cxx_std_17)
  add_test(NAME r332_source_packet_frame_flush_bridge COMMAND slinkywinky_r332_source_packet_tests)
  # R330: existing ModuleExecutionBridge now owns four candidate tick policies.
  add_executable(slinkywinky_r330_source_event_tests reference_compat/tests/test_r330_source_tick_bridge.cpp)
  target_link_libraries(slinkywinky_r330_source_event_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_r330_source_event_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r330_source_event_tests PRIVATE cxx_std_17)
  add_test(NAME r330_four_source_tick_event_bindings COMMAND slinkywinky_r330_source_event_tests)
  # R329: candidate-source Backtrack, Lag Range, Timer Range and Inv Walk.
  add_executable(slinkywinky_r329_missing_models_tests reference_compat/tests/test_r329_missing_models.cpp)
  target_include_directories(slinkywinky_r329_missing_models_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r329_missing_models_tests PRIVATE cxx_std_17)
  add_test(NAME r329_four_remaining_partial_models COMMAND slinkywinky_r329_missing_models_tests)
  # R328 source-informed Criticals and Knockback Displace, offline only.
  add_executable(slinkywinky_r328_combat_tests reference_compat/tests/test_r328_candidate_combat.cpp)
  target_include_directories(slinkywinky_r328_combat_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r328_combat_tests PRIVATE cxx_std_17)
  add_test(NAME r328_two_candidate_combat_models COMMAND slinkywinky_r328_combat_tests)
  # R327: candidate-source packet/sprint policies, value-only (no network/game IO).
  add_executable(slinkywinky_r327_policy_tests reference_compat/tests/test_r327_source_policies.cpp)
  target_include_directories(slinkywinky_r327_policy_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r327_policy_tests PRIVATE cxx_std_17)
  add_test(NAME r327_four_source_policy_models COMMAND slinkywinky_r327_policy_tests)
  add_executable(slinkywinky_r326_utf8_tests tests/test_menu_utf8.cpp)
  target_include_directories(slinkywinky_r326_utf8_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r326_utf8_tests PRIVATE cxx_std_17)
  add_test(NAME r326_utf8_scalar_and_display COMMAND slinkywinky_r326_utf8_tests)
  add_executable(slinkywinky_r325_glyph_metrics_tests tests/test_menu_glyph_metrics.cpp)
  target_include_directories(slinkywinky_r325_glyph_metrics_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r325_glyph_metrics_tests PRIVATE cxx_std_17)
  add_test(NAME r325_glyph_metrics COMMAND slinkywinky_r325_glyph_metrics_tests)
  add_executable(slinkywinky_r324_preview_document_tests tests/test_r324_preview_document.cpp)
  target_link_libraries(slinkywinky_r324_preview_document_tests PRIVATE slinkywinky_core)
  add_test(NAME r324_offline_preview_document COMMAND slinkywinky_r324_preview_document_tests)
  add_test(NAME r324_preview_document_cli
    COMMAND ${CMAKE_COMMAND}
      -DTOOL=$<TARGET_FILE:slinkywinky_preview_document>
      -DTEST_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r324_preview_document_cli.cmake)
  # R317: GUI-only preferences, bounded reads and atomic replacement.
  add_executable(slinkywinky_r317_preferences_tests tests/test_r317_preferences_persistence.cpp)
  target_link_libraries(slinkywinky_r317_preferences_tests PRIVATE slinkywinky_core)
  add_test(NAME r317_gui_preferences_persistence COMMAND slinkywinky_r317_preferences_tests)
  # R316: independent translation unit per controller; no runtime linkage.
  file(GLOB R316_CONTROLLER_HEADERS CONFIGURE_DEPENDS
    "${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include/slinkywinky/*_controller.hpp")
  set(R316_CONTROLLER_UNITS "")
  foreach(R316_HEADER IN LISTS R316_CONTROLLER_HEADERS)
    get_filename_component(R316_NAME "${R316_HEADER}" NAME)
    get_filename_component(R316_STEM "${R316_HEADER}" NAME_WE)
    set(R316_UNIT "${CMAKE_CURRENT_BINARY_DIR}/r316_headers/${R316_STEM}.cpp")
    file(GENERATE OUTPUT "${R316_UNIT}" CONTENT "#include \"slinkywinky/${R316_NAME}\"\n")
    list(APPEND R316_CONTROLLER_UNITS "${R316_UNIT}")
  endforeach()
  add_library(slinkywinky_r316_header_compile OBJECT ${R316_CONTROLLER_UNITS})
  target_include_directories(slinkywinky_r316_header_compile PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include"
    "${CMAKE_CURRENT_SOURCE_DIR}/include")
  target_compile_features(slinkywinky_r316_header_compile PRIVATE cxx_std_17)
  # R315: synthetic resource ownership and cleanup.
  add_executable(slinkywinky_r315_resource_tests reference_compat/tests/test_r315_resource_lifecycle.cpp)
  target_include_directories(slinkywinky_r315_resource_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r315_resource_tests PRIVATE cxx_std_17)
  add_test(NAME r315_resource_lifecycle COMMAND slinkywinky_r315_resource_tests)
  # R314: value-only inventory reference fixtures.
  add_executable(slinkywinky_r314_inventory_tests reference_compat/tests/test_r314_inventory_models.cpp)
  target_include_directories(slinkywinky_r314_inventory_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r314_inventory_tests PRIVATE cxx_std_17)
  add_test(NAME r314_five_inventory_models COMMAND slinkywinky_r314_inventory_tests)
  # R313: offline visual and GUI state models.
  add_executable(slinkywinky_r313_visual_tests reference_compat/tests/test_r313_visual_models.cpp)
  target_include_directories(slinkywinky_r313_visual_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r313_visual_tests PRIVATE cxx_std_17)
  add_test(NAME r313_four_visual_models COMMAND slinkywinky_r313_visual_tests)
  # R312: combined offline state and presentation fixtures.
  add_executable(slinkywinky_r312_presentation_tests reference_compat/tests/test_r312_presentation_state.cpp)
  target_include_directories(slinkywinky_r312_presentation_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r312_presentation_tests PRIVATE cxx_std_17)
  add_test(NAME r312_four_offline_controllers COMMAND slinkywinky_r312_presentation_tests)
  # R310: offline Notifications state/lifecycle only.
  add_executable(slinkywinky_notifications_source_tests
    reference_compat/tests/test_notifications_controller.cpp)
  target_include_directories(slinkywinky_notifications_source_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_notifications_source_tests PRIVATE cxx_std_17)
  add_test(NAME r310_notifications_offline_queue
    COMMAND slinkywinky_notifications_source_tests)
  # R299: Player ESP source event-18 selection, descending Java float sort.
  add_executable(slinkywinky_player_esp_source_tests
    reference_compat/tests/test_player_esp_controller.cpp)
  target_include_directories(slinkywinky_player_esp_source_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_player_esp_source_tests PRIVATE cxx_std_17)
  add_test(NAME r299_player_esp_source_rows_sort_health
    COMMAND slinkywinky_player_esp_source_tests)
  # R298: original Item ESP event-18 collection + order-sensitive count merge.
  add_executable(slinkywinky_item_esp_source_tests
    reference_compat/tests/test_item_esp_controller.cpp)
  target_include_directories(slinkywinky_item_esp_source_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_item_esp_source_tests PRIVATE cxx_std_17)
  add_test(NAME r298_item_esp_source_sample_and_merge
    COMMAND slinkywinky_item_esp_source_tests)
  # R297: recovered Chest ESP collection and draw-plan, fake world only.
  add_executable(slinkywinky_chest_esp_source_tests
    reference_compat/tests/test_chest_esp_controller.cpp)
  target_include_directories(slinkywinky_chest_esp_source_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_chest_esp_source_tests PRIVATE cxx_std_17)
  add_test(NAME r297_chest_esp_source_collector_and_plan
    COMMAND slinkywinky_chest_esp_source_tests)
  # R295: Chams original Java filter+GL begin/end, fake Graphics only.
  add_executable(slinkywinky_chams_source_tests
    reference_compat/tests/test_chams_controller.cpp)
  target_include_directories(slinkywinky_chams_source_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_chams_source_tests PRIVATE cxx_std_17)
  add_test(NAME r295_chams_source_gl_and_relationship_policy
    COMMAND slinkywinky_chams_source_tests)
  # R281: owner-bound Java-style receipt -> existing native event0 decisions.
  add_executable(slinkywinky_roster_event0_tests
    reference_compat/tests/test_roster_readonly_event0.cpp)
  target_link_libraries(slinkywinky_roster_event0_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_roster_event0_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_roster_event0_tests PRIVATE cxx_std_17)
  add_test(NAME r281_readonly_owner_uuid_event0_proposals
    COMMAND slinkywinky_roster_event0_tests)
  # R276: host-free Java 8 owner-bound roster receipts.
  find_package(Java COMPONENTS Runtime Development QUIET)
  if(Java_FOUND)
    add_test(NAME r276_java8_readonly_roster_owner_receipt COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r276_roster_readonly.cmake)
    set_tests_properties(r276_java8_readonly_roster_owner_receipt PROPERTIES TIMEOUT 35)
    # R279: real R277 Port compiles against isolated Java 8 API stubs.
    add_test(NAME r279_java8_forge_roster_stub_source COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r279_forge_roster_stub.cmake)
    set_tests_properties(r279_java8_forge_roster_stub_source PROPERTIES TIMEOUT 35)
    # R285: realpath TEMP root + exact dummy identity, roster only.
    add_test(NAME r285_java8_independent_roster_temp_gate COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r285_roster_temp_gate.cmake)
    set_tests_properties(r285_java8_independent_roster_temp_gate
      PROPERTIES TIMEOUT 30)
  endif()
  # R273: Piercing source query override with separate ranking preview.
  add_executable(slinkywinky_piercing_event_bridge_tests
    reference_compat/tests/test_piercing_event_bridge.cpp)
  target_link_libraries(slinkywinky_piercing_event_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_piercing_event_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_piercing_event_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r273_piercing_event8_separate_rank_preview
    COMMAND slinkywinky_piercing_event_bridge_tests)
  # R272: recovered Piercing decision policy (no game ray writes).
  add_executable(slinkywinky_piercing_source_tests
    reference_compat/tests/test_piercing_controller.cpp)
  target_include_directories(slinkywinky_piercing_source_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_piercing_source_tests PRIVATE cxx_std_17)
  add_test(NAME r272_piercing_source_rank
    COMMAND slinkywinky_piercing_source_tests)
  # R271: Anti Bot and Teams on the same validated offline event0.
  add_executable(slinkywinky_antibot_event_bridge_tests
    reference_compat/tests/test_anti_bot_event_bridge.cpp)
  target_link_libraries(slinkywinky_antibot_event_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_antibot_event_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_antibot_event_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r271_antibot_teams_event0_bit_isolation
    COMMAND slinkywinky_antibot_event_bridge_tests)
  # R270: recovered Anti Bot per-UUID history and relationship flag policy.
  add_executable(slinkywinky_antibot_tests
    reference_compat/tests/test_anti_bot_controller.cpp)
  target_include_directories(slinkywinky_antibot_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_antibot_tests PRIVATE cxx_std_17)
  add_test(NAME r270_antibot_source_history_policy
    COMMAND slinkywinky_antibot_tests)
  # R267: Teams source event0 joins offline Clutch/Block In/Safe Walk.
  add_executable(slinkywinky_teams_bridge_tests
    reference_compat/tests/test_teams_event_bridge.cpp)
  target_link_libraries(slinkywinky_teams_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_teams_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_teams_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r267_teams_source_event0_bridge
    COMMAND slinkywinky_teams_bridge_tests)
  # R266: source-derived Teams UTF-16 color parsing, offline only.
  add_executable(slinkywinky_teams_tests
    reference_compat/tests/test_teams_controller.cpp)
  target_include_directories(slinkywinky_teams_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_teams_tests PRIVATE cxx_std_17)
  add_test(NAME r266_teams_color_source_parity
    COMMAND slinkywinky_teams_tests)
  # R265: Hitboxes, Reach and Ghost Hand share source event8 offline.
  add_executable(slinkywinky_hitboxes_event_bridge_tests
    reference_compat/tests/test_hitboxes_event_bridge.cpp)
  target_link_libraries(slinkywinky_hitboxes_event_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_hitboxes_event_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_hitboxes_event_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r265_hitboxes_reach_ghost_event8
    COMMAND slinkywinky_hitboxes_event_bridge_tests)
  # R264: exact float-to-double Hitboxes event8 expansion proposal.
  add_executable(slinkywinky_hitboxes_tests
    reference_compat/tests/test_hitboxes_controller.cpp)
  target_include_directories(slinkywinky_hitboxes_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_hitboxes_tests PRIVATE cxx_std_17)
  add_test(NAME r264_hitboxes_event8_expansion
    COMMAND slinkywinky_hitboxes_tests)
  # R263: owner-bound Weapons tick cache in Auto Weapon event25 dispatch.
  add_executable(slinkywinky_auto_weapon_cached_bridge_tests
    reference_compat/tests/test_auto_weapon_cached_bridge.cpp)
  target_link_libraries(slinkywinky_auto_weapon_cached_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_auto_weapon_cached_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_auto_weapon_cached_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r263_auto_weapon_cached_source_event25
    COMMAND slinkywinky_auto_weapon_cached_bridge_tests)
  # R262: original WeaponsModule.Cache tick semantics with owner fence.
  add_executable(slinkywinky_weapons_tick_cache_tests
    reference_compat/tests/test_weapons_tick_cache.cpp)
  target_include_directories(slinkywinky_weapons_tick_cache_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_weapons_tick_cache_tests PRIVATE cxx_std_17)
  add_test(NAME r262_weapons_source_tick_cache
    COMMAND slinkywinky_weapons_tick_cache_tests)
  # R261: source-derived Auto Weapon and Weapons event25/26 offline binding.
  add_executable(slinkywinky_auto_weapon_bridge_tests
    reference_compat/tests/test_auto_weapon_weapons_bridge.cpp)
  target_link_libraries(slinkywinky_auto_weapon_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_auto_weapon_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_auto_weapon_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r261_offline_auto_weapon_weapons_event25_event26
    COMMAND slinkywinky_auto_weapon_bridge_tests)
  # R260: source Weapons slot selection feeds read-only Auto Weapon.
  add_executable(slinkywinky_weapons_tests
    reference_compat/tests/test_weapons_controller.cpp)
  target_include_directories(slinkywinky_weapons_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_weapons_tests PRIVATE cxx_std_17)
  add_test(NAME r260_weapons_policy_auto_weapon_interop
    COMMAND slinkywinky_weapons_tests)
  # R259: source-derived Auto Weapon event25, read-only.
  add_executable(slinkywinky_auto_weapon_tests
    reference_compat/tests/test_auto_weapon_controller.cpp)
  target_include_directories(slinkywinky_auto_weapon_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_auto_weapon_tests PRIVATE cxx_std_17)
  add_test(NAME r259_auto_weapon_event25_delay
    COMMAND slinkywinky_auto_weapon_tests)
  # R257: recovered No Hurt Cam field restoration, offline only.
  add_executable(slinkywinky_no_hurt_cam_tests
    reference_compat/tests/test_no_hurt_cam_controller.cpp)
  target_include_directories(slinkywinky_no_hurt_cam_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_no_hurt_cam_tests PRIVATE cxx_std_17)
  add_test(NAME r257_no_hurt_cam_recovery_safety
    COMMAND slinkywinky_no_hurt_cam_tests)
  # R256: Ghost Hand source event8 + Reach shared query, offline only.
  add_executable(slinkywinky_ghost_hand_bridge_tests
    reference_compat/tests/test_ghost_hand_event_bridge.cpp)
  target_link_libraries(slinkywinky_ghost_hand_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_ghost_hand_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_ghost_hand_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r256_offline_ghost_hand_shared_reach_event8
    COMMAND slinkywinky_ghost_hand_bridge_tests)
  # R255: reconstructed Ghost Hand interaction predicate (offline-only).
  add_executable(slinkywinky_ghost_hand_tests
    reference_compat/tests/test_ghost_hand_controller.cpp)
  target_include_directories(slinkywinky_ghost_hand_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_ghost_hand_tests PRIVATE cxx_std_17)
  add_test(NAME r255_ghost_hand_source_filter
    COMMAND slinkywinky_ghost_hand_tests)
  # R254: Free Look source event13 bridge, tested offline on Win/Linux.
  add_executable(slinkywinky_free_look_bridge_tests
    reference_compat/tests/test_free_look_event_bridge.cpp)
  target_link_libraries(slinkywinky_free_look_bridge_tests PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_free_look_bridge_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_free_look_bridge_tests PRIVATE cxx_std_17)
  add_test(NAME r254_offline_free_look_event13_bridge
    COMMAND slinkywinky_free_look_bridge_tests)
  # R253: reconstructed Free Look camera lifecycle (offline-only proposals).
  add_executable(slinkywinky_free_look_tests
    reference_compat/tests/test_free_look_controller.cpp)
  target_include_directories(slinkywinky_free_look_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_free_look_tests PRIVATE cxx_std_17)
  add_test(NAME r253_offline_source_free_look_lifecycle
    COMMAND slinkywinky_free_look_tests)
  # R247 recovered Clutch click schedule, offline-only proposal and negative controls.
  add_executable(slinkywinky_clutch_click_gate_tests
    reference_compat/tests/test_clutch_click_gate.cpp)
  target_include_directories(slinkywinky_clutch_click_gate_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_clutch_click_gate_tests PRIVATE cxx_std_17)
  add_test(NAME r247_offline_clutch_click_source_gate
    COMMAND slinkywinky_clutch_click_gate_tests)
  # R190: completely isolated paired keyboard/mouse handoff and recovery
  # model. No OS hooks, no Minecraft input dispatch, no live ownership.
  add_executable(slinkywinky_menu_input_handoff_ledger_tests
    tests/test_menu_input_handoff_ledger.cpp)
  target_include_directories(slinkywinky_menu_input_handoff_ledger_tests
    PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_menu_input_handoff_ledger_tests
    PRIVATE cxx_std_17)
  target_link_libraries(slinkywinky_menu_input_handoff_ledger_tests
    PRIVATE Threads::Threads)
  add_test(NAME r190_paired_input_handoff_recovery_fixture
    COMMAND slinkywinky_menu_input_handoff_ledger_tests)
  # R183: pure C++ exact OS focus/refusal sequence, portable and input-free.
  add_executable(slinkywinky_original_focus_trace_tests
    tests/test_original_window_focus_trace.cpp)
  target_include_directories(slinkywinky_original_focus_trace_tests
    PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_original_focus_trace_tests
    PRIVATE cxx_std_17)
  add_test(NAME r183_exact_os_focus_tri_state_negative_controls
    COMMAND slinkywinky_original_focus_trace_tests)
  add_executable(slinkywinky_bridge_tests tests/test_bridge.cpp)
  target_link_libraries(slinkywinky_bridge_tests PRIVATE slinkywinky_bridge)
  add_test(NAME bridge_abi COMMAND slinkywinky_bridge_tests)
  add_executable(slinkywinky_hud_snapshot_tests tests/test_hud_snapshot.cpp)
  target_link_libraries(slinkywinky_hud_snapshot_tests PRIVATE slinkywinky_core)
  add_test(NAME hud_snapshot_mailbox COMMAND slinkywinky_hud_snapshot_tests)
  add_executable(slinkywinky_bitmap_font_tests tests/test_menu_bitmap_font.cpp)
  target_link_libraries(slinkywinky_bitmap_font_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_bitmap_font COMMAND slinkywinky_bitmap_font_tests)
  add_executable(slinkywinky_menu_render_tests tests/test_menu_render.cpp)
  target_link_libraries(slinkywinky_menu_render_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_render_lifecycle COMMAND slinkywinky_menu_render_tests)
  add_executable(slinkywinky_menu_navigation_tests tests/test_menu_navigation.cpp)
  target_link_libraries(slinkywinky_menu_navigation_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_navigation_ownership COMMAND slinkywinky_menu_navigation_tests)
  # R108: standalone synthetic event dispatcher; NOT a game input hook.
  add_executable(slinkywinky_menu_keyboard_router_tests tests/test_menu_keyboard_router.cpp)
  target_link_libraries(slinkywinky_menu_keyboard_router_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_keyboard_router_no_game_passthrough_fixture
    COMMAND slinkywinky_menu_keyboard_router_tests)
  add_executable(slinkywinky_menu_hit_tests tests/test_menu_hit_test.cpp)
  target_link_libraries(slinkywinky_menu_hit_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_hit_testing COMMAND slinkywinky_menu_hit_tests)
  # R511: the same immutable bounded-row geometry as GL11 source paint.
  add_executable(slinkywinky_r511_painted_rows_tests
    tests/test_r511_native_painted_rows.cpp)
  target_link_libraries(slinkywinky_r511_painted_rows_tests PRIVATE slinkywinky_core)
  add_test(NAME r511_native_original_gui_bounded_painted_rows
    COMMAND slinkywinky_r511_painted_rows_tests)
  # R515: original-disabled Sprint paints only the genuine Move row.
  add_executable(slinkywinky_r515_sprint_source_paint_tests
    tests/test_r515_native_sprint_source_paint.cpp)
  target_link_libraries(slinkywinky_r515_sprint_source_paint_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r515_native_original_gui_sprint_readonly_source_paint
    COMMAND slinkywinky_r515_sprint_source_paint_tests)
  # R516: one game-owner read-only mouse intent, never module action.
  add_executable(slinkywinky_r516_painted_input_tests
    tests/test_r516_native_painted_sprint_input.cpp)
  target_link_libraries(slinkywinky_r516_painted_input_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r516_native_original_sprint_painted_input_intent
    COMMAND slinkywinky_r516_painted_input_tests)
  # R517: actual original game-thread Sprint owner reviews an admitted
  # input-backed request, denies absent authenticated movement inputs.
  add_executable(slinkywinky_r517_owner_request_tests
    tests/test_r517_original_sprint_owner_request.cpp)
  target_link_libraries(slinkywinky_r517_owner_request_tests
    PRIVATE slinkywinky_core Threads::Threads)
  target_include_directories(slinkywinky_r517_owner_request_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r517_owner_request_tests PRIVATE cxx_std_17)
  add_test(NAME r517_original_sprint_request_real_owner_denial
    COMMAND slinkywinky_r517_owner_request_tests)
  # R521: owner-bound read-only java-sourced movement/key/item-use
  # receipt, no native Sprint enable or game-world writes.
  add_executable(slinkywinky_r521_sprint_input_tests
    tests/test_r521_original_sprint_read_only_input.cpp)
  target_link_libraries(slinkywinky_r521_sprint_input_tests
    PRIVATE slinkywinky_core Threads::Threads)
  target_include_directories(slinkywinky_r521_sprint_input_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r521_sprint_input_tests PRIVATE cxx_std_17)
  add_test(NAME r521_original_sprint_source_triple_no_actions
    COMMAND slinkywinky_r521_sprint_input_tests)
  # R522: current read-only Sprint inputs JOIN to actual pending
  # native owner request and prove continued denial, not activation.
  add_executable(slinkywinky_r522_source_control_join_tests
    tests/test_r522_original_sprint_source_control_join.cpp)
  target_link_libraries(slinkywinky_r522_source_control_join_tests
    PRIVATE slinkywinky_core Threads::Threads)
  target_include_directories(slinkywinky_r522_source_control_join_tests PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/include
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include)
  target_compile_features(slinkywinky_r522_source_control_join_tests PRIVATE cxx_std_17)
  add_test(NAME r522_original_sprint_source_control_join_denied
    COMMAND slinkywinky_r522_source_control_join_tests)
  add_executable(slinkywinky_menu_mouse_gesture_tests tests/test_menu_mouse_gesture.cpp)
  target_link_libraries(slinkywinky_menu_mouse_gesture_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_mouse_gesture_safety COMMAND slinkywinky_menu_mouse_gesture_tests)
  add_executable(slinkywinky_menu_tests tests/test_menu.cpp)
  target_link_libraries(slinkywinky_menu_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_catalog COMMAND slinkywinky_menu_tests)
  add_executable(slinkywinky_recovered_settings_tests tests/test_recovered_settings.cpp)
  target_link_libraries(slinkywinky_recovered_settings_tests PRIVATE slinkywinky_core)
  add_test(NAME native_decrypted_settings_readonly_catalog COMMAND slinkywinky_recovered_settings_tests)
  find_package(Python3 COMPONENTS Interpreter QUIET)
  if(Python3_Interpreter_FOUND)
    add_test(NAME native_source_gui_inventory_coverage
      COMMAND "${Python3_EXECUTABLE}" -u "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_gui_source_inventory.py")
    # R160: any premature live keyboard/mouse queue activation fails CI.
    add_test(NAME r160_no_unverified_live_input_hook
      COMMAND "${Python3_EXECUTABLE}" -u "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r119_live_input_guard.py")
    # R224: bounded TEMP-only original Forge player-tick / read-only JNI
    # Strafe receipts. CI tests fake receipts only; no Minecraft launch.
    add_test(NAME r224_real_world_strafe_receipt_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r224_in_world_strafe_receipt.py"
        --selftest)
    add_test(NAME r289_roster_native_receipt_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r289_roster_world_receipt.py"
        --selftest)
    # R212: validate the live Forge GUI receipt's exact lifecycle and
    # negative controls without launching game processes in normal CI.
    add_test(NAME r212_forge189_gui_receipt_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r212_forge_gui_input_receipt.py"
        --selftest)
    # R213: exact real PR2 JNI state receipt sanity, no DLL/game in CI.
    add_test(NAME r213_forge189_real_native_control_receipt_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r213_forge_gui_native_receipt.py"
        --selftest)
    # R214: real WGL GL11 menu + PR2 JNI source receipt negative controls.
    add_test(NAME r214_forge189_wgl_native_gui_receipt_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r214_forge_gl11_native_bridge_receipt.py"
        --selftest)
    # R215: source-painted GL11 Sprint mouse down/up + JNI ack receipts.
    add_test(NAME r215_forge189_source_mouse_pair_receipt_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r215_forge_source_mouse_receipt.py"
        --selftest)
    # R216: verify actual native GL11 source-switch pixels only after PR2
    # state acknowledgements, without starting Minecraft in normal CI.
    add_test(NAME r216_forge189_authoritative_switch_pixel_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r216_forge_authoritative_switch_pixels.py"
        --selftest)
    # R217: one startup navigation draw, then exactly one native GL11 menu
    # draw per admitted Minecraft-owned GuiScreen frame.
    add_test(NAME r217_forge189_single_pass_gl11_receipt_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r217_forge_one_pass_source_paint.py"
        --selftest)
    # R218: a held native source gesture must cancel with its Minecraft
    # GuiScreen Java press on focus loss or Escape/close.
    add_test(NAME r218_forge189_focus_and_close_cancel_negative_controls
      COMMAND "${Python3_EXECUTABLE}" -u
        "${CMAKE_CURRENT_SOURCE_DIR}/tests/r218_forge_focus_cancel_receipt.py"
        --selftest)
  endif()
  add_executable(slinkywinky_piercing_preview_tests tests/test_piercing_preview.cpp)
  target_link_libraries(slinkywinky_piercing_preview_tests PRIVATE slinkywinky_core)
  add_test(NAME native_piercing_preview_persistence COMMAND slinkywinky_piercing_preview_tests)
  add_executable(slinkywinky_menu_dropdown_popup_tests tests/test_menu_dropdown_popup.cpp)
  target_link_libraries(slinkywinky_menu_dropdown_popup_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_dropdown_popup_preview_safety
           COMMAND slinkywinky_menu_dropdown_popup_tests)
  add_executable(slinkywinky_menu_unload_modal_tests tests/test_menu_unload_modal.cpp)
  target_link_libraries(slinkywinky_menu_unload_modal_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_unload_confirmation_preview_safety
           COMMAND slinkywinky_menu_unload_modal_tests)
  add_executable(slinkywinky_recovered_boolean_preview_tests
    tests/test_recovered_boolean_preview.cpp)
  target_link_libraries(slinkywinky_recovered_boolean_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_boolean_preview_safety
    COMMAND slinkywinky_recovered_boolean_preview_tests)
  add_executable(slinkywinky_recovered_choice_preview_tests
    tests/test_recovered_choice_preview.cpp)
  target_link_libraries(slinkywinky_recovered_choice_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_choice_preview_safety
    COMMAND slinkywinky_recovered_choice_preview_tests)
  add_executable(slinkywinky_recovered_slider_preview_tests
    tests/test_recovered_slider_preview.cpp)
  target_link_libraries(slinkywinky_recovered_slider_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_slider_preview_safety
    COMMAND slinkywinky_recovered_slider_preview_tests)
  add_executable(slinkywinky_recovered_range_preview_tests
    tests/test_recovered_range_preview.cpp)
  target_link_libraries(slinkywinky_recovered_range_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_range_preview_safety
    COMMAND slinkywinky_recovered_range_preview_tests)
  add_executable(slinkywinky_recovered_multi_preview_tests
    tests/test_recovered_multi_preview.cpp)
  target_link_libraries(slinkywinky_recovered_multi_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_multiselect_preview_safety
    COMMAND slinkywinky_recovered_multi_preview_tests)
  add_executable(slinkywinky_menu_adaptive_scroll_tests
    tests/test_menu_adaptive_scroll.cpp)
  target_link_libraries(slinkywinky_menu_adaptive_scroll_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_narrow_menu_adaptive_scroll
    COMMAND slinkywinky_menu_adaptive_scroll_tests)
  add_executable(slinkywinky_recovered_color_preview_tests
    tests/test_recovered_color_preview.cpp)
  target_link_libraries(slinkywinky_recovered_color_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_color_preview_safety
    COMMAND slinkywinky_recovered_color_preview_tests)
  # R198: portable source-informed 6-digit hex, HSL, and eight-recent
  # color-picker state. Completely independent of Minecraft, WGL, JNI.
  add_executable(slinkywinky_color_popup_model_tests
    tests/test_menu_color_popup_preview.cpp)
  target_include_directories(slinkywinky_color_popup_model_tests
    PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_color_popup_model_tests
    PRIVATE cxx_std_17)
  add_test(NAME r198_native_color_popup_hex_hsl_recent_fixture
    COMMAND slinkywinky_color_popup_model_tests)
  add_executable(slinkywinky_recovered_text_preview_tests
    tests/test_recovered_text_preview.cpp)
  target_link_libraries(slinkywinky_recovered_text_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_text_preview_safety
    COMMAND slinkywinky_recovered_text_preview_tests)
  add_executable(slinkywinky_recovered_action_button_tests
    tests/test_recovered_action_buttons.cpp)
  target_link_libraries(slinkywinky_recovered_action_button_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_friend_action_button_isolation
    COMMAND slinkywinky_recovered_action_button_tests)
  add_executable(slinkywinky_recovered_bind_preview_tests
    tests/test_recovered_bind_preview.cpp)
  target_link_libraries(slinkywinky_recovered_bind_preview_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_keybind_preview_safety
    COMMAND slinkywinky_recovered_bind_preview_tests)
  add_executable(slinkywinky_recovered_profiles_interaction_tests
    tests/test_recovered_profiles_interaction.cpp)
  target_link_libraries(slinkywinky_recovered_profiles_interaction_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_profiles_create_and_actions
    COMMAND slinkywinky_recovered_profiles_interaction_tests)
  add_executable(slinkywinky_recovered_profile_tooltip_tests
    tests/test_recovered_profile_tooltips.cpp)
  target_link_libraries(slinkywinky_recovered_profile_tooltip_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_profile_tooltip_hover_isolation
    COMMAND slinkywinky_recovered_profile_tooltip_tests)
  add_executable(slinkywinky_recovered_aim_speed_alias_tests
    tests/test_recovered_aim_speed_alias.cpp)
  target_link_libraries(slinkywinky_recovered_aim_speed_alias_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_aim_speed_shared_settings
    COMMAND slinkywinky_recovered_aim_speed_alias_tests)
  add_executable(slinkywinky_recovered_numeric_tooltip_tests
    tests/test_recovered_numeric_tooltips.cpp)
  target_link_libraries(slinkywinky_recovered_numeric_tooltip_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_numeric_tooltips_hover
    COMMAND slinkywinky_recovered_numeric_tooltip_tests)
  add_executable(slinkywinky_recovered_numeric_drag_tests
    tests/test_recovered_numeric_drag.cpp)
  target_link_libraries(slinkywinky_recovered_numeric_drag_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_numeric_drag_transaction
    COMMAND slinkywinky_recovered_numeric_drag_tests)
  add_executable(slinkywinky_expander_geometry_tests
    tests/test_menu_expander_geometry.cpp)
  target_link_libraries(slinkywinky_expander_geometry_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_source_expander_full_text_hit
    COMMAND slinkywinky_expander_geometry_tests)
  add_executable(slinkywinky_vertical_settings_tests
    tests/test_menu_settings_vertical.cpp)
  target_link_libraries(slinkywinky_vertical_settings_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_gui_vertical_settings_css
    COMMAND slinkywinky_vertical_settings_tests)
  add_executable(slinkywinky_setting_layout_tests
    tests/test_menu_setting_layout.cpp)
  target_link_libraries(slinkywinky_setting_layout_tests PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_gui_setting_layout_css COMMAND slinkywinky_setting_layout_tests)
  add_executable(slinkywinky_control_motion_tests
    tests/test_menu_control_motion.cpp)
  target_link_libraries(slinkywinky_control_motion_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_gui_control_visual_motion
    COMMAND slinkywinky_control_motion_tests)
  add_executable(slinkywinky_visual_motion_tests
    tests/test_menu_visual_motion.cpp)
  target_link_libraries(slinkywinky_visual_motion_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_gui_tab_open_motion
    COMMAND slinkywinky_visual_motion_tests)
  add_executable(slinkywinky_sprint_model_tests
    tests/test_sprint_module.cpp)
  target_link_libraries(slinkywinky_sprint_model_tests PRIVATE slinkywinky_core)
  add_test(NAME native_sprint_intent_model_and_gui_profile
    COMMAND slinkywinky_sprint_model_tests)
  add_executable(slinkywinky_menu_source_boolean_tests
    tests/test_menu_source_boolean_binding.cpp)
  target_link_libraries(slinkywinky_menu_source_boolean_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_gui_boolean_to_profile
    COMMAND slinkywinky_menu_source_boolean_tests)
  add_executable(slinkywinky_menu_source_binding_tests
    tests/test_menu_source_profile_binding.cpp)
  target_link_libraries(slinkywinky_menu_source_binding_tests
    PRIVATE slinkywinky_core)
  add_test(NAME native_recovered_gui_to_native_profile
    COMMAND slinkywinky_menu_source_binding_tests)
  add_executable(slinkywinky_menu_profile_tests tests/test_menu_profile.cpp)
  target_link_libraries(slinkywinky_menu_profile_tests PRIVATE slinkywinky_core)
  add_test(NAME native_menu_profile_binding COMMAND slinkywinky_menu_profile_tests)
  add_executable(slinkywinky_hud_tests tests/test_hud.cpp)
  target_link_libraries(slinkywinky_hud_tests PRIVATE slinkywinky_core)
  add_test(NAME native_hud_model COMMAND slinkywinky_hud_tests)
  # R207: genuine runtime-active status only, never GUI preview toggles.
  add_executable(slinkywinky_module_arraylist_tests
    tests/test_module_arraylist.cpp)
  target_link_libraries(slinkywinky_module_arraylist_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r207_module_arraylist_runtime_state_only
    COMMAND slinkywinky_module_arraylist_tests)
  # R210: source-focused GUI request -> owner acknowledgement, never preview state.
  add_executable(slinkywinky_gui_module_control_tests
    tests/test_gui_module_control_handoff.cpp)
  target_link_libraries(slinkywinky_gui_module_control_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r210_gui_module_request_ack_owner_lifecycle
    COMMAND slinkywinky_gui_module_control_tests)
  # R263: every catalog row distinguishes source registration, implemented
  # owner request path, offline-only policy and inert preview.
  add_executable(slinkywinky_r263_module_capability_tests
    tests/test_r263_module_control_capabilities.cpp)
  target_link_libraries(slinkywinky_r263_module_capability_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r263_module_control_capabilities_67_66
    COMMAND slinkywinky_r263_module_capability_tests)
  # R413: always-on, merged-branch regression. The optional historical
  # R267 exact-PR2 integration test is NOT built in ordinary CI, so enforce
  # the immutable R211 native vector length and identity here as well.
  add_executable(slinkywinky_r413_combined_owner_abi_tests
    tests/test_r413_combined_owner_abi.cpp)
  target_link_libraries(slinkywinky_r413_combined_owner_abi_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r413_combined_owner_abi_tests
    PRIVATE cxx_std_17)
  add_test(NAME r413_combined_legacy_three_plus_three_abi
    COMMAND slinkywinky_r413_combined_owner_abi_tests)
  # R451: copy-only Java8 world Effects paint has no settings mutation
  # or native-owner ACK. Core source validation runs without Windows/Java.
  add_executable(slinkywinky_r451_world_effects_readonly_tests
    tests/test_r451_world_effects_readonly_paint.cpp)
  target_link_libraries(slinkywinky_r451_world_effects_readonly_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r451_world_effects_readonly_tests
    PRIVATE cxx_std_17)
  add_test(NAME r451_world_effects_readonly_source_paint
    COMMAND slinkywinky_r451_world_effects_readonly_tests)

  # R450: the Java8 JNI transport must snapshot four native modules
  # and both Anti Debuff settings under the SAME C++ owner read. Always-on
  # CTest does not depend on the JVM or Windows graphics.
  add_executable(slinkywinky_r450_atomic_owner_effects_tests
    tests/test_r450_atomic_expanded_owner_effects.cpp)
  target_include_directories(slinkywinky_r450_atomic_owner_effects_tests PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include")
  target_link_libraries(slinkywinky_r450_atomic_owner_effects_tests PRIVATE
    slinkywinky_core)
  target_compile_features(slinkywinky_r450_atomic_owner_effects_tests
    PRIVATE cxx_std_17)
  add_test(NAME r450_native_four_owner_effects_atomic_snapshot
    COMMAND slinkywinky_r450_atomic_owner_effects_tests)

  # R446: true four-state R390 native owner plus the three independent
  # offline policy owners share the SOURCE-FOCUSED C++ ClickGUI handoff.
  # Runs on every normal root CMake test build, not only the external PR2
  # source checkout. The legacy R413 three-state ABI remains unchanged.
  add_executable(slinkywinky_r446_expanded_gui_owner_tests
    tests/test_r446_expanded_gui_native_owner.cpp)
  target_include_directories(slinkywinky_r446_expanded_gui_owner_tests PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include")
  target_link_libraries(slinkywinky_r446_expanded_gui_owner_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r446_expanded_gui_owner_tests
    PRIVATE cxx_std_17)
  add_test(NAME r446_four_native_gui_plus_three_offline_owner
    COMMAND slinkywinky_r446_expanded_gui_owner_tests)
  set_tests_properties(r446_four_native_gui_plus_three_offline_owner
    PROPERTIES TIMEOUT 20)

  # R399: the exact source-painted GL11 switch state is derived from the
  # independently published native owner's four canonical module receipts.
  add_executable(slinkywinky_r399_native_menu_paint_tests
    tests/test_r399_native_menu_paint_receipt.cpp)
  target_link_libraries(slinkywinky_r399_native_menu_paint_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r399_four_native_switch_source_paint_receipt
    COMMAND slinkywinky_r399_native_menu_paint_tests)
  # R402: source-sequenced, whole-feed paint for 3 Move and 1 Visual
  # first-party native controls. No GUI profile writes or game input hooks.
  add_executable(slinkywinky_r402_multi_native_paint_tests
    tests/test_r402_multi_native_paint.cpp)
  target_link_libraries(slinkywinky_r402_multi_native_paint_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r402_four_native_switches_one_source_epoch
    COMMAND slinkywinky_r402_multi_native_paint_tests)
  # R265: render-neutral, versioned 67-row roster with source provenance,
  # preserving the actual three native-owner states and unknown slots.
  add_executable(slinkywinky_r265_runtime_roster_tests
    tests/test_r265_runtime_roster.cpp)
  target_link_libraries(slinkywinky_r265_runtime_roster_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r265_runtime_roster_tests
    PRIVATE cxx_std_17)
  add_test(NAME r265_runtime_roster_67_66_source_provenance
    COMMAND slinkywinky_r265_runtime_roster_tests)
  # R246: owner-thread copy-only bridge matching PR #2's real R211
  # request_module/control_states/generation contract. No game hooks.
  add_executable(slinkywinky_r246_owner_adapter_tests
    tests/test_r246_native_module_snapshot_adapter.cpp)
  target_link_libraries(slinkywinky_r246_owner_adapter_tests
    PRIVATE slinkywinky_core)
  add_test(NAME r246_native_three_module_owner_snapshot_and_gui_ack
    COMMAND slinkywinky_r246_owner_adapter_tests)
  # R247: optional exact-commit PR #2 source integration, not a mock.
  # Ordinary PR #1 builds remain independent of PR #2. No game is loaded.
  set(SLINKYWINKY_R247_PR2_ROOT "" CACHE PATH
      "Checked-out, exact pinned PR #2 source root for R247 integration")
  # R261: retain the historical known-good pin by default, but allow a
  # separately tested HEAD checkout to prove current PR2 API compatibility.
  set(SLINKYWINKY_R247_PR2_EXPECTED_SHA
      "7f457376058ad42e0a0e0323ed874d7e5b2ae03a" CACHE STRING
      "Expected exact PR2 commit SHA for optional native integration")
  if(NOT "${SLINKYWINKY_R247_PR2_ROOT}" STREQUAL "")
    if(NOT EXISTS
        "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include/slinkywinky/sprint_observation_preview.hpp"
        OR NOT EXISTS
        "${SLINKYWINKY_R247_PR2_ROOT}/include/slinkywinky/module_control_contract.hpp")
      message(FATAL_ERROR "R247 real PR2 source headers absent")
    endif()
    find_package(Git REQUIRED)
    execute_process(
      COMMAND "${GIT_EXECUTABLE}" -C "${SLINKYWINKY_R247_PR2_ROOT}"
              rev-parse HEAD
      RESULT_VARIABLE R247_GIT_EXIT
      OUTPUT_VARIABLE R247_PR2_HEAD
      OUTPUT_STRIP_TRAILING_WHITESPACE)
    if(NOT R247_GIT_EXIT EQUAL 0 OR
       NOT R247_PR2_HEAD STREQUAL SLINKYWINKY_R247_PR2_EXPECTED_SHA)
      message(FATAL_ERROR "R247 PR2 checkout does not match pinned source commit")
    endif()
    add_executable(slinkywinky_r247_real_native_module_test
      tests/test_r247_real_pr2_native_module_adapter.cpp)
    target_include_directories(slinkywinky_r247_real_native_module_test PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r247_real_native_module_test
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r247_real_native_module_test
      PRIVATE cxx_std_17)
    add_test(NAME r247_real_pr2_native_gui_owner_runtime_roundtrip
      COMMAND slinkywinky_r247_real_native_module_test)
    # R248: independently exercise all THREE actual PR2 R211 module
    # controls through source-focused PR1 GUI, state publication and
    # native offline decisions in one owner/session and world lifecycle.
    add_executable(slinkywinky_r248_real_three_module_test
      tests/test_r248_real_pr2_three_module_cycles.cpp)
    target_include_directories(slinkywinky_r248_real_three_module_test PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r248_real_three_module_test
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r248_real_three_module_test
      PRIVATE cxx_std_17)
    add_test(NAME r248_real_pr2_three_module_gui_world_lifecycle
      COMMAND slinkywinky_r248_real_three_module_test)
    # R249: actual PR2 manager with boundary-injected native failures,
    # including uncertain returns, throws and interrupted ACK.
    add_executable(slinkywinky_r249_native_failure_tests
      tests/test_r249_real_pr2_native_failure_boundaries.cpp)
    target_include_directories(slinkywinky_r249_native_failure_tests PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r249_native_failure_tests
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r249_native_failure_tests
      PRIVATE cxx_std_17)
    add_test(NAME r249_real_pr2_native_uncertain_acknowledgement_fence
      COMMAND slinkywinky_r249_native_failure_tests)
    # R250: a new PR2 native owner and new PR1 view/channel may resume
    # only after the quarantined owner's successful shutdown, with a
    # strictly newer world generation and source sequence.
    add_executable(slinkywinky_r250_native_recovery_test
      tests/test_r250_real_pr2_owner_recovery.cpp)
    target_include_directories(slinkywinky_r250_native_recovery_test PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r250_native_recovery_test
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r250_native_recovery_test
      PRIVATE cxx_std_17)
    add_test(NAME r250_real_pr2_quarantined_owner_recovery
      COMMAND slinkywinky_r250_native_recovery_test)
    # R252: signed-in-process witness contract (fixture only) must hold
    # across the actual PR2 native manager R250 recovery operation.
    add_executable(slinkywinky_r252_witnessed_recovery_tests
      tests/test_r252_real_pr2_jvm_witnessed_recovery.cpp)
    target_include_directories(slinkywinky_r252_witnessed_recovery_tests PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r252_witnessed_recovery_tests
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r252_witnessed_recovery_tests
      PRIVATE cxx_std_17)
    add_test(NAME r252_real_pr2_jvm_witnessed_native_recovery
      COMMAND slinkywinky_r252_witnessed_recovery_tests)
    # R254: compile original three independently-authored PR2 policies
    # from exact pinned source; compare all PR1 source state decisions.
    add_executable(slinkywinky_r254_pr2_module_parity_tests
      tests/test_r254_pinned_pr2_source_module_parity.cpp)
    target_include_directories(slinkywinky_r254_pr2_module_parity_tests PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r254_pr2_module_parity_tests
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r254_pr2_module_parity_tests
      PRIVATE cxx_std_17)
    add_test(NAME r254_real_pr2_three_module_policy_parity
      COMMAND slinkywinky_r254_pr2_module_parity_tests)
    add_executable(slinkywinky_r257_pr2_event8_parity_tests
      tests/test_r257_pinned_pr2_reach_event8_parity.cpp)
    target_include_directories(slinkywinky_r257_pr2_event8_parity_tests PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r257_pr2_event8_parity_tests
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r257_pr2_event8_parity_tests
      PRIVATE cxx_std_17)
    add_test(NAME r257_real_pr2_reach_event8_140_frame_parity
      COMMAND slinkywinky_r257_pr2_event8_parity_tests)
    # R266: PR2's actual three-module owner projected into the full
    # 67-descriptor GUI, with 63 unreported/descriptor-only rows preserved.
    add_executable(slinkywinky_r266_pr2_roster_tests
      tests/test_r266_current_pr2_full_roster.cpp)
    target_include_directories(slinkywinky_r266_pr2_roster_tests PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r266_pr2_roster_tests
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r266_pr2_roster_tests
      PRIVATE cxx_std_17)
    add_test(NAME r266_real_pr2_full_67_roster_source_provenance
      COMMAND slinkywinky_r266_pr2_roster_tests)
    # R267: actual PR2's R211 3-module native owner and PR1's three
    # independently reconstructed OFFLINE policies share one explicit
    # owner-authenticated source feed (not a Minecraft runtime).
    add_executable(slinkywinky_r267_pr2_six_owner_tests
      tests/test_r267_combined_six_module_owner.cpp)
    target_include_directories(slinkywinky_r267_pr2_six_owner_tests PRIVATE
      "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
      "${SLINKYWINKY_R247_PR2_ROOT}/include")
    target_link_libraries(slinkywinky_r267_pr2_six_owner_tests
      PRIVATE slinkywinky_core)
    target_compile_features(slinkywinky_r267_pr2_six_owner_tests
      PRIVATE cxx_std_17)
    add_test(NAME r267_real_pr2_combined_six_owner_provenance
      COMMAND slinkywinky_r267_pr2_six_owner_tests)
    if(WIN32)
      # R253 source-pinned actual native manager + kernel process HANDLE
      # witness. Driven only by separate explicitly-owned Java8 test JVMs.
      add_executable(slinkywinky_r253_windows_kernel_recovery_probe
        tests/r253_windows_kernel_process_recovery.cpp)
      target_include_directories(
        slinkywinky_r253_windows_kernel_recovery_probe PRIVATE
        "${SLINKYWINKY_R247_PR2_ROOT}/reference_compat/include"
        "${SLINKYWINKY_R247_PR2_ROOT}/include")
      target_link_libraries(
        slinkywinky_r253_windows_kernel_recovery_probe PRIVATE
        slinkywinky_core advapi32)
      target_compile_features(
        slinkywinky_r253_windows_kernel_recovery_probe PRIVATE cxx_std_17)
    endif()
  endif()
  # R254: three newly restored first-party module decision policies,
  # always built with PR1 alone, including source catalog and lifecycle.
  add_executable(slinkywinky_r254_source_module_tests
    tests/test_r254_recovered_source_module_policies.cpp)
  target_link_libraries(slinkywinky_r254_source_module_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r254_source_module_tests PRIVATE cxx_std_17)
  add_test(NAME r254_recovered_utility_movement_block_decision_owner
    COMMAND slinkywinky_r254_source_module_tests)
  # R255: source GUI controls for three additional offline policies,
  # through native-owner requests, source snapshots and real ACK.
  add_executable(slinkywinky_r255_offline_source_gui_tests
    tests/test_r255_source_gui_to_offline_module_owner.cpp)
  target_link_libraries(slinkywinky_r255_offline_source_gui_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r255_offline_source_gui_tests
    PRIVATE cxx_std_17)
  add_test(NAME r255_three_source_gui_offline_policy_owner_ack
    COMMAND slinkywinky_r255_offline_source_gui_tests)
  # R256: two more exact-original event-8 reach-query module policies.
  # C++17 first-party owner simulation only; no JVM callback installed.
  add_executable(slinkywinky_r256_entity_query_tests
    tests/test_r256_entity_query_policies.cpp)
  target_link_libraries(slinkywinky_r256_entity_query_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r256_entity_query_tests PRIVATE cxx_std_17)
  add_test(NAME r256_source_hitboxes_ghost_hand_reach_query_event8
    COMMAND slinkywinky_r256_entity_query_tests)
  # R257: existing first-party ReachController + R256 entity models
  # share one owner-authorized typed event-8 envelope and source snapshot.
  add_executable(slinkywinky_r257_event8_tests
    tests/test_r257_reach_hitboxes_ghost_hand_event8.cpp)
  target_link_libraries(slinkywinky_r257_event8_tests
    PRIVATE slinkywinky_core)
  target_compile_features(slinkywinky_r257_event8_tests PRIVATE cxx_std_17)
  add_test(NAME r257_reach_hitboxes_ghost_hand_shared_event8_owner
    COMMAND slinkywinky_r257_event8_tests)
  # R258: read-only Java8 source-sampled event-8 metadata intake. The
  # native fixture cannot infer missing Sprint/Reach/held-item flags.
  add_executable(slinkywinky_r258_readonly_event8_probe
    tests/test_r258_readonly_event8_observation.cpp)
  target_include_directories(slinkywinky_r258_readonly_event8_probe PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include")
  target_compile_features(slinkywinky_r258_readonly_event8_probe PRIVATE cxx_std_17)
  add_test(NAME r258_event8_readonly_observation_native_replay_fence
    COMMAND slinkywinky_r258_readonly_event8_probe)
  add_executable(slinkywinky_observation_tests tests/test_observation.cpp)
  target_link_libraries(slinkywinky_observation_tests PRIVATE slinkywinky_core)
  add_test(NAME observation_ledger COMMAND slinkywinky_observation_tests)
  add_executable(slinkywinky_core_tests tests/test_core.cpp)
  target_link_libraries(slinkywinky_core_tests PRIVATE slinkywinky_core)
  add_test(NAME core_state_models COMMAND slinkywinky_core_tests)
  foreach(unit runtime combat settings session stress)
    add_executable(slinkywinky_${unit}_tests tests/test_${unit}.cpp)
    target_link_libraries(slinkywinky_${unit}_tests PRIVATE slinkywinky_core)
    add_test(NAME ${unit}_models COMMAND slinkywinky_${unit}_tests)
  endforeach()
endif()

option(SLINKYWINKY_BUILD_JNI "Build optional JVM integration smoke bridge" OFF)
if(SLINKYWINKY_BUILD_JNI)
  find_package(JNI REQUIRED)
  add_library(slinkywinky_jni SHARED src/jni_bridge.cpp src/bridge.cpp
    reference_compat/src/sprint_observation_jni.cpp
    reference_compat/src/r536_no_hit_delay_jni.cpp
    reference_compat/src/clutch_world_observation_jni.cpp
    reference_compat/src/relationship_roster_jni.cpp
    reference_compat/src/esp_world_snapshot_jni.cpp
    reference_compat/src/source_runtime_preview_jni.cpp)
  # R436: standalone CI-only JNI bridge for the exact Minecraft runTick
  # WorldClient.updateEntities call boundary. No original DLL/hook loaded.
  if(BUILD_TESTING)
    add_library(slinkywinky_r436_phase SHARED
      reference_compat/src/r436_real_world_phase_jni.cpp)
    target_include_directories(slinkywinky_r436_phase PRIVATE
      ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include ${JNI_INCLUDE_DIRS})
    target_link_libraries(slinkywinky_r436_phase PRIVATE Threads::Threads)
    target_compile_features(slinkywinky_r436_phase PRIVATE cxx_std_17)
  endif()
  target_compile_definitions(slinkywinky_jni PRIVATE SLINKYWINKY_BRIDGE_BUILD)
  target_link_libraries(slinkywinky_jni PRIVATE slinkywinky_core)
  target_include_directories(slinkywinky_jni PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include
    ${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include ${JNI_INCLUDE_DIRS})
  if(BUILD_TESTING)
    find_package(Java COMPONENTS Runtime Development REQUIRED)
    # R382: recover actual Java8 Anti Debuff event-18 blindness and
    # nausea writes without claiming an authenticated live dispatcher.
    add_test(NAME r382_java8_anti_debuff_original_field_actions COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r382_anti_debuff_java8_field_actions.cmake)
    set_tests_properties(r382_java8_anti_debuff_original_field_actions PROPERTIES TIMEOUT 30)
    # R378: source-shaped pre-camera render START/END lifecycle, bounded
    # TEMP-only field action and wrong-owner/unpaired-render recovery.
    add_test(NAME r378_java8_no_hurt_cam_render_phase_source_lease COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r378_no_hurt_cam_render_phase.cmake)
    set_tests_properties(r378_java8_no_hurt_cam_render_phase_source_lease PROPERTIES TIMEOUT 30)
    # R374: actual Java8 field-port writes and original-value restoration,
    # with explicit pre-render owner permissions and no Minecraft process.
    add_test(NAME r374_java8_no_hurt_cam_owned_field_restoration COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r374_no_hurt_cam_fields.cmake)
    set_tests_properties(r374_java8_no_hurt_cam_owned_field_restoration PROPERTIES TIMEOUT 30)
    # R370: verify exact JNI e3 kind-specific release/position receipt invariants.
    add_test(NAME r370_java8_original_native_e3_receipt_contract COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r370_native_event3_receipt.cmake)
    set_tests_properties(r370_java8_original_native_e3_receipt_contract PROPERTIES TIMEOUT 30)
    # R369: exact original C02/C0B primitive combat category -> real native e3.
    add_test(NAME r369_java8_original_combat_packets_native_e3 COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r369_original_combat_packets_jni.cmake)
    set_tests_properties(r369_java8_original_combat_packets_native_e3 PROPERTIES TIMEOUT 40)
    # R368: original source NetHandler -> active NetworkManager weak identity.
    add_test(NAME r368_java8_original_network_manager_weak_identity COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r368_original_network_identity.cmake)
    set_tests_properties(r368_java8_original_network_manager_weak_identity PROPERTIES TIMEOUT 30)
    # R365: exact original ff/ip primitive copies through real Java8 JNI e3.
    add_test(NAME r365_java8_original_packet_primitive_native_e3 COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r365_original_packet_primitive_jni.cmake)
    set_tests_properties(r365_java8_original_packet_primitive_native_e3 PROPERTIES TIMEOUT 40)
    # R362: actual Java8 click-return source e15 -> native C++ e18.
    add_test(NAME r362_java8_native_original_click_e15_e18 COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r362_click_native_lag_jni.cmake)
    set_tests_properties(r362_java8_native_original_click_e15_e18 PROPERTIES TIMEOUT 40)
    # R362: one-shot actual click-return evidence, original combat clock.
    add_test(NAME r362_java8_original_click_return_handoff COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r362_source_click_fence.cmake)
    set_tests_properties(r362_java8_original_click_return_handoff PROPERTIES TIMEOUT 30)
    # R360: exact original 1.8.9 combat clock + one-shot e15 tick proxy.
    add_test(NAME r360_java8_original_combat_clock_oneshot_attack COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r360_original_combat_clock.cmake)
    set_tests_properties(r360_java8_original_combat_clock_oneshot_attack PROPERTIES TIMEOUT 30)
    # R358: original obfuscated evidence -> real Java8 JNI e18 source controller.
    add_test(NAME r358_java8_original_source_lag_jni_roundtrip COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r358_original_source_native_lag_jni.cmake)
    set_tests_properties(r358_java8_original_source_lag_jni_roundtrip PROPERTIES TIMEOUT 40)
    # R358: real original Java8 agent source-candidate evidence.
    add_test(NAME r358_java8_vanilla189_original_source_evidence COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r358_vanilla189_source_evidence.cmake)
    set_tests_properties(r358_java8_vanilla189_original_source_evidence PROPERTIES TIMEOUT 30)
    # R356: real native Lag Range e18/e3 source-position parity test.
    add_test(NAME r356_java8_native_lag_range_source_position COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r356_lag_range_source_position_jni.cmake)
    set_tests_properties(r356_java8_native_lag_range_source_position PROPERTIES TIMEOUT 40)
    # R355: original candidate 1.8.9 private-name and type parity.
    add_test(NAME r355_java8_source_mc189_private_field_mappings COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r355_source_mc189_field_mappings.cmake)
    set_tests_properties(r355_java8_source_mc189_private_field_mappings PROPERTIES TIMEOUT 30)
    # R354: read-only actual Forge attack event, bounded Java8 handoff.
    add_test(NAME r354_java8_forge_attack_event_fence COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r354_forge_attack_event_fence.cmake)
    set_tests_properties(r354_java8_forge_attack_event_fence PROPERTIES TIMEOUT 30)
    # R353: native Lag Range source e15 before e18 JNI, source-derived tick.
    add_test(NAME r353_java8_native_lag_range_attack_phase COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r353_lag_range_attack_jni.cmake)
    set_tests_properties(r353_java8_native_lag_range_attack_phase PROPERTIES TIMEOUT 40)
    # R349: source-pinned Backtrack eligibility, pure Java 8.
    add_test(NAME r349_java8_source_backtrack_reach_geometry COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r349_source_reach_evidence.cmake)
    set_tests_properties(r349_java8_source_backtrack_reach_geometry PROPERTIES TIMEOUT 30)
    # R348: in-world-shaped, native packet proposal telemetry with no I/O.
    add_test(NAME r348_java8_live_shaped_native_packet_telemetry COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r348_native_packet_telemetry_jni.cmake)
    set_tests_properties(r348_java8_live_shaped_native_packet_telemetry PROPERTIES TIMEOUT 40)
    # R347: original JNI e2/e3 source packet verdicts -> primitive FIFO.
    add_test(NAME r347_java8_native_packet_verdict_netty_fifo COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r347_native_packet_verdict_jni.cmake)
    set_tests_properties(r347_java8_native_packet_verdict_netty_fifo PROPERTIES TIMEOUT 40)
    # R346: cross-thread immutable JNI-to-Netty policy-candidate mailbox.
    add_test(NAME r346_java8_native_netty_policy_mailbox COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r346_source_policy_mailbox_jni.cmake)
    set_tests_properties(r346_java8_native_netty_policy_mailbox PROPERTIES TIMEOUT 40)
    # R343: 32 bounded nearby remote-player histories per real Java8/JNI tick.
    add_test(NAME r343_java8_remote_history_batch_jni COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r343_player_history_batch_jni.cmake)
    set_tests_properties(r343_java8_remote_history_batch_jni PROPERTIES TIMEOUT 40)
    # R342: client-applied remote serverPos history and native e6 ownership.
    add_test(NAME r342_java8_serverpos_historical_e6_jni COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r342_history_jni.cmake)
    set_tests_properties(r342_java8_serverpos_historical_e6_jni PROPERTIES TIMEOUT 40)
    # R341: Java8 -> JNI -> both source event6 geometry callbacks.
    add_test(NAME r341_java8_source_event6_native_boxes COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r341_source_box_jni.cmake)
    set_tests_properties(r341_java8_source_event6_native_boxes PROPERTIES TIMEOUT 40)
    # R339: bounded Netty event-loop queue -> actual client-thread JNI replay.
    add_test(NAME r339_java8_netty_packet_source_jni COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r339_source_packet_jni.cmake)
    set_tests_properties(r339_java8_netty_packet_source_jni PROPERTIES TIMEOUT 40)
    # R338: actual Java8/JNI Timer Range frame with world-render ownership.
    add_test(NAME r338_java8_world_render_source_jni COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r338_source_render_jni.cmake)
    set_tests_properties(r338_java8_world_render_source_jni PROPERTIES TIMEOUT 40)
    # R337: Java 8 world/player owner -> actual JNI source tick replay.
    add_test(NAME r337_java8_world_source_owner_jni COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r337_source_world_jni.cmake)
    set_tests_properties(r337_java8_world_source_owner_jni PROPERTIES TIMEOUT 40)
    # R335: Java8 -> real JNI -> four source-informed native controllers.
    add_test(NAME r335_java8_native_four_source_callbacks COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r335_source_runtime_jni.cmake)
    set_tests_properties(r335_java8_native_four_source_callbacks PROPERTIES TIMEOUT 40)
    # R301: Java8 R300 receipt -> real C++ Chest/Item/Player ESP controllers.
    add_test(NAME r301_java8_real_native_three_esp_controllers COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r301_esp_native_jni.cmake)
    set_tests_properties(r301_java8_real_native_three_esp_controllers
      PROPERTIES TIMEOUT 40)
    # R303: the R301 test now also verifies the real native Chest draw plan,
    # its camera-relative centers, stale world/replay and foreign thread fences.
    # R282: Java8 roster receipt -> real JNI -> R281 C++ event0 proposals.
    add_test(NAME r282_java8_native_antibot_roster_roundtrip COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r282_roster_native_jni.cmake)
    set_tests_properties(r282_java8_native_antibot_roster_roundtrip
      PROPERTIES TIMEOUT 40)
    # R239: Java8 -> JNI -> the existing R235 native source Clutch planner.
    # This is a read-only synthetic-world smoke, not Minecraft acceptance.
    add_test(NAME r239_java8_native_clutch_source_planner COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r239_clutch_native_observation.cmake)
    # R204: actual Java 8 -> first-party native read-only policy roundtrip.
    # This test never loads Minecraft or calls a game input setter.
    add_test(NAME r204_java8_native_sprint_observation_roundtrip COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r204_sprint_observation_jni.cmake)
    add_test(NAME jni_java_roundtrip COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -DLIBRARY_DIR=$<TARGET_FILE_DIR:slinkywinky_jni>
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_java_smoke.cmake)
    add_test(NAME r158_java8_retained_profile_receipt COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r158_receipt.cmake)
    add_test(NAME r160_java8_mouse_owner_no_game_hook COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r160_mouse_owner.cmake)
    add_test(NAME r161_java8_paired_input_rollback_no_game_hook COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r161_paired_input.cmake)
    add_test(NAME r165_java8_atomic_modal_and_rollback_fixture COMMAND ${CMAKE_COMMAND}
      -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
      -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
      -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r165_modal_pair.cmake)
  endif()
endif()

# Read-only native Windows/GDI preview. Never injects or reads Minecraft.
if(WIN32)
  # R67: isolated native WGL fixed-function draw adapter. No hook/injector.
  add_library(slinkywinky_menu_gl11 STATIC src/windows_menu_gl11.cpp
    src/windows_menu_system_font.cpp
    src/windows_menu_overlay_host.cpp src/windows_retained_menu_preview.cpp
    src/windows_gui_module_click_fixture.cpp)
  target_include_directories(slinkywinky_menu_gl11 PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_menu_gl11 PUBLIC cxx_std_17)
  target_link_libraries(slinkywinky_menu_gl11 PUBLIC slinkywinky_core opengl32 gdi32)
  if(BUILD_TESTING)
    # R104: no Minecraft JVM/OS input. Isolated foreground/epoch/refusal
    # contract cannot authorize gameplay event capture.
    add_executable(slinkywinky_menu_focus_fence_tests
      tests/test_windows_menu_focus_fence.cpp)
    target_include_directories(slinkywinky_menu_focus_fence_tests PRIVATE
      ${CMAKE_CURRENT_SOURCE_DIR}/include)
    target_compile_features(slinkywinky_menu_focus_fence_tests PRIVATE cxx_std_17)
    target_link_libraries(slinkywinky_menu_focus_fence_tests PRIVATE user32 opengl32)
    add_test(NAME native_menu_focus_loss_rearm_no_input
      COMMAND slinkywinky_menu_focus_fence_tests)
    add_executable(slinkywinky_gl11_state_tests tests/test_windows_menu_gl11.cpp)
    target_link_libraries(slinkywinky_gl11_state_tests PRIVATE
      slinkywinky_menu_gl11 opengl32 user32 gdi32)
    if(SLINKYWINKY_BUILD_JNI)
      target_link_libraries(slinkywinky_gl11_state_tests PRIVATE slinkywinky_jni)
      target_include_directories(slinkywinky_gl11_state_tests PRIVATE ${JNI_INCLUDE_DIRS})
      target_compile_definitions(slinkywinky_gl11_state_tests PRIVATE SW_R91_TEST_JNI_OVERLAY=1)
    endif()
    add_test(NAME isolated_wgl_menu_state_restore COMMAND slinkywinky_gl11_state_tests)
    # R448: actual owned WGL frame, source-indexed Effects widget hits
    # and paired mouse-release-to-native-owner ACK. No Minecraft hook/JVM.
    add_executable(slinkywinky_r448_anti_debuff_effects_wgl_tests
      tests/test_r448_native_anti_debuff_effects_wgl.cpp)
    target_include_directories(
      slinkywinky_r448_anti_debuff_effects_wgl_tests PRIVATE
      "${CMAKE_CURRENT_SOURCE_DIR}/reference_compat/include")
    target_link_libraries(
      slinkywinky_r448_anti_debuff_effects_wgl_tests PRIVATE
      slinkywinky_menu_gl11 opengl32 user32 gdi32)
    target_compile_features(
      slinkywinky_r448_anti_debuff_effects_wgl_tests PRIVATE cxx_std_17)
    add_test(NAME r448_real_wgl_anti_debuff_effects_paired_native_ack
      COMMAND slinkywinky_r448_anti_debuff_effects_wgl_tests)
    set_tests_properties(
      r448_real_wgl_anti_debuff_effects_paired_native_ack
      PROPERTIES TIMEOUT 25)

    add_executable(slinkywinky_retained_pointer_tests
      tests/test_windows_retained_pointer.cpp)
    target_link_libraries(slinkywinky_retained_pointer_tests PRIVATE
      slinkywinky_menu_gl11 opengl32 user32 gdi32)
    add_test(NAME native_retained_menu_source_mouse_transactions
      COMMAND slinkywinky_retained_pointer_tests)
      # R166: isolated Java8 JNI -> actual retained C++ WGL pointer
      # transaction. Separate DLL; never link it to production JNI/agent.
      if(SLINKYWINKY_BUILD_JNI)
        add_library(slinkywinky_r166_pointer_test_jni SHARED
          tests/r166_retained_pointer_jni.cpp)
        target_include_directories(slinkywinky_r166_pointer_test_jni
          PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include ${JNI_INCLUDE_DIRS})
        target_link_libraries(slinkywinky_r166_pointer_test_jni PRIVATE
          slinkywinky_menu_gl11 opengl32 gdi32 user32)
        set_target_properties(slinkywinky_r166_pointer_test_jni PROPERTIES
          RUNTIME_OUTPUT_DIRECTORY "${CMAKE_CURRENT_BINARY_DIR}/r166_disposable_only")
        add_test(NAME r166_java8_jni_to_retained_wgl_pointer_profile
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r166_pointer_jni.cmake)
        set_tests_properties(
          r166_java8_jni_to_retained_wgl_pointer_profile
          PROPERTIES TIMEOUT 40)
        add_test(NAME r167_java8_jni_recovered_slider_to_native_profile
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r167_slider_jni.cmake)
        set_tests_properties(
          r167_java8_jni_recovered_slider_to_native_profile
          PROPERTIES TIMEOUT 40)
        add_test(NAME r168_java8_jni_recovered_boolean_settings_paging
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r168_boolean_jni.cmake)
        set_tests_properties(
          r168_java8_jni_recovered_boolean_settings_paging
          PROPERTIES TIMEOUT 40)
        add_test(NAME r169_java8_jni_retained_dropdown_option_routing
          COMMAND ${CMAKE_COMMAND}
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
            -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r169_dropdown_jni.cmake)
        set_tests_properties(
          r169_java8_jni_retained_dropdown_option_routing
          PROPERTIES TIMEOUT 40)
          add_test(NAME r175_java8_original_retained_passive_hover
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r175_passive_hover.cmake)
          set_tests_properties(
            r175_java8_original_retained_passive_hover
            PROPERTIES TIMEOUT 40)
          # R177: real GL11 pixel readback in the exact source tooltip
          # region. Disposable WGL/JNI fixture, never a production hook.
          add_test(NAME r177_java8_jni_source_tooltip_pixel_proof
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r177_tooltip_pixels.cmake)
          set_tests_properties(
            r177_java8_jni_source_tooltip_pixel_proof
            PROPERTIES TIMEOUT 45)
          # R179: source-indexed actual native GL11 slider rectangle and
          # foreground hover-hit counters. Disposable JNI test DLL only.
          add_test(NAME r179_java8_jni_native_exact_source_geometry
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r179_source_target_jni.cmake)
          set_tests_properties(
            r179_java8_jni_native_exact_source_geometry
            PROPERTIES TIMEOUT 45)
          # R182: synthetic foreground transitions on the actual retained
          # WGL renderer. The test DLL is separate from the production agent.
          add_test(NAME r182_java8_jni_native_focus_cycle
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r182_focus_jni.cmake)
          set_tests_properties(r182_java8_jni_native_focus_cycle
            PROPERTIES TIMEOUT 45)
          # R183: refusal is a third status, not an inferred background.
          add_test(NAME r183_java8_jni_native_exact_os_focus
            COMMAND ${CMAKE_COMMAND}
              -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
              -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
              -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
              -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
              -DLIBRARY_PATH=$<TARGET_FILE:slinkywinky_r166_pointer_test_jni>
              -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r183_focus_jni.cmake)
          set_tests_properties(r183_java8_jni_native_exact_os_focus
            PROPERTIES TIMEOUT 45)
          # R177: the source-only Java 8 receipt requires the attach
          # agent JAR, not merely the standalone JNI-preview DLL.
          # The JNI-only workflow has no slinkywinky_loader target.
          if(SLINKYWINKY_BUILD_ATTACH)
            add_test(NAME r176_java8_original_retained_hover_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r176_hover_receipt.cmake)
            set_tests_properties(
              r176_java8_original_retained_hover_receipt
              PROPERTIES TIMEOUT 40)
            add_test(NAME r178_java8_original_slider_hover_dwell_schedule
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r178_hover_schedule.cmake)
            set_tests_properties(
              r178_java8_original_slider_hover_dwell_schedule
              PROPERTIES TIMEOUT 40)
            add_test(NAME r179_java8_original_native_source_target_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r179_source_receipt.cmake)
            set_tests_properties(
              r179_java8_original_native_source_target_receipt
              PROPERTIES TIMEOUT 40)
            add_test(NAME r182_java8_original_native_focus_cycle_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r182_focus_receipt.cmake)
            set_tests_properties(r182_java8_original_native_focus_cycle_receipt
              PROPERTIES TIMEOUT 40)
            add_test(NAME r183_java8_original_exact_window_focus_receipt
              COMMAND ${CMAKE_COMMAND}
                -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
                -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
                -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
                -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
                -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
                -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r183_focus_receipt.cmake)
            set_tests_properties(r183_java8_original_exact_window_focus_receipt
              PROPERTIES TIMEOUT 40)
          endif()
      endif()
    set_tests_properties(native_retained_menu_source_mouse_transactions
      PROPERTIES TIMEOUT 30)
    set_tests_properties(isolated_wgl_menu_state_restore PROPERTIES TIMEOUT 30)
  endif()
  add_library(slinkywinky_hud_ipc STATIC src/windows_hud_ipc.cpp)
  target_include_directories(slinkywinky_hud_ipc PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_hud_ipc PUBLIC cxx_std_17)
  target_link_libraries(slinkywinky_hud_ipc PUBLIC slinkywinky_core)
  if(SLINKYWINKY_BUILD_JNI)
    target_link_libraries(slinkywinky_jni PRIVATE slinkywinky_hud_ipc slinkywinky_menu_gl11 opengl32)
    # R214: separate, test-only Forge GUI bridge; DO NOT merge with the
    # real PR2 slinkywinky_jni.dll or load in the original injector.
    if(BUILD_TESTING)
      add_library(slinkywinky_r214_gui_overlay SHARED
        src/r214_forge_gui_overlay_jni.cpp)
      target_include_directories(slinkywinky_r214_gui_overlay PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/include ${JNI_INCLUDE_DIRS})
      target_compile_features(slinkywinky_r214_gui_overlay PRIVATE cxx_std_17)
      target_link_libraries(slinkywinky_r214_gui_overlay PRIVATE
        slinkywinky_menu_gl11 slinkywinky_core opengl32 gdi32 user32)
      # R405: independent, opt-in four-control source-rendered GUI bridge.
      # Never part of the production native loader / original injector.
      add_library(slinkywinky_r405_four_gui_overlay SHARED
        src/r405_four_native_gl11_jni.cpp)
      target_include_directories(slinkywinky_r405_four_gui_overlay PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/include ${JNI_INCLUDE_DIRS})
      target_compile_features(slinkywinky_r405_four_gui_overlay PRIVATE cxx_std_17)
      target_link_libraries(slinkywinky_r405_four_gui_overlay PRIVATE
        slinkywinky_menu_gl11 slinkywinky_core opengl32 gdi32 user32)
      # R406: disposable Win32 WGL context + actual Java8 JNI VM. Exercise
      # exported R405 functions, source-painted mouse, and 8 owner ACKs.
      # Never part of injected Minecraft or runtime release artifacts.
      add_executable(slinkywinky_r406_real_wgl_jni_tests
        tests/test_r406_native_four_wgl_jni.cpp)
      target_include_directories(slinkywinky_r406_real_wgl_jni_tests PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/include ${JNI_INCLUDE_DIRS})
      target_compile_features(slinkywinky_r406_real_wgl_jni_tests PRIVATE cxx_std_17)
      target_link_libraries(slinkywinky_r406_real_wgl_jni_tests PRIVATE
        slinkywinky_r405_four_gui_overlay opengl32 gdi32 user32)
      add_test(NAME r406_real_wgl_four_module_jni_roundtrip
        COMMAND slinkywinky_r406_real_wgl_jni_tests)
      set_tests_properties(r406_real_wgl_four_module_jni_roundtrip
        PROPERTIES TIMEOUT 60)
    endif()
  endif()
  if(BUILD_TESTING)
    add_executable(slinkywinky_hud_ipc_tests tests/test_windows_hud_ipc.cpp)
    target_link_libraries(slinkywinky_hud_ipc_tests PRIVATE slinkywinky_hud_ipc)
    add_test(NAME windows_cross_process_hud_ipc COMMAND slinkywinky_hud_ipc_tests)
  endif()
  option(SLINKYWINKY_BUILD_MENU_PREVIEW "Build standalone first-party menu preview" ON)
  if(SLINKYWINKY_BUILD_MENU_PREVIEW)
    add_executable(slinkywinky_menu_preview WIN32 examples/windows_menu_preview.cpp)
    target_link_libraries(slinkywinky_menu_preview PRIVATE slinkywinky_core user32 gdi32)
    target_include_directories(slinkywinky_menu_preview PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
    target_compile_features(slinkywinky_menu_preview PRIVATE cxx_std_17)
    # Standalone visual verification of the actual GL1.1 renderer, not Minecraft.
    add_executable(slinkywinky_gl11_menu_preview WIN32
      examples/windows_gl11_menu_preview.cpp)
    target_link_libraries(slinkywinky_gl11_menu_preview PRIVATE
      slinkywinky_menu_gl11 slinkywinky_core opengl32 user32 gdi32 comdlg32)
    target_include_directories(slinkywinky_gl11_menu_preview PRIVATE
      ${CMAKE_CURRENT_SOURCE_DIR}/include)
    target_compile_features(slinkywinky_gl11_menu_preview PRIVATE cxx_std_17)
  endif()
  option(SLINKYWINKY_BUILD_HUD_PREVIEW "Build standalone native HUD preview" ON)
  if(SLINKYWINKY_BUILD_HUD_PREVIEW)
    add_executable(slinkywinky_hud_preview WIN32 examples/windows_hud_preview.cpp)
    target_compile_features(slinkywinky_hud_preview PRIVATE cxx_std_17)
    target_link_libraries(slinkywinky_hud_preview PRIVATE slinkywinky_hud_ipc user32 gdi32)
    target_include_directories(slinkywinky_hud_preview PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  endif()
endif()

# Injectable Windows architecture: official Java 8 Attach API -> JVMTI native agent.
# Forge is optional test code only and is NOT a runtime dependency.
option(SLINKYWINKY_BUILD_ATTACH "Build the standalone JVM attach loader and agent" OFF)
if(SLINKYWINKY_BUILD_ATTACH)
  if(NOT WIN32)
    message(FATAL_ERROR "The standalone loader currently targets Windows x64")
  endif()
  find_package(JNI REQUIRED)
  find_package(Java REQUIRED COMPONENTS Runtime Development)
  get_filename_component(SW_JDK_BIN "${Java_JAVA_EXECUTABLE}" DIRECTORY)
  get_filename_component(SW_JDK_HOME "${SW_JDK_BIN}" DIRECTORY)
  set(SW_TOOLS_JAR "${SW_JDK_HOME}/lib/tools.jar")
  if(NOT EXISTS "${SW_TOOLS_JAR}")
    message(FATAL_ERROR "The standalone loader requires a full Java 8 JDK containing lib/tools.jar")
  endif()
  # R252: standalone disposable Java8 receipt parser, never packaged
  # with the production agent or the standalone preview artifact.
  add_executable(slinkywinky_r252_receipt_probe
    tests/r252_java_receipt_probe.cpp)
  target_include_directories(slinkywinky_r252_receipt_probe PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include")
  target_compile_features(slinkywinky_r252_receipt_probe PRIVATE cxx_std_17)
  # Pin the BSD-licensed ASM 5.2 dependency to a known SHA-256.
  set(SW_ASM_JAR "${CMAKE_CURRENT_BINARY_DIR}/thirdparty/asm-5.2.jar")
  set(SW_ASM_HASH "3e5ea0d7da2c5155ef4f470d9092d42de34e3f53db6589c7c07d6721adf4ba3e")
  if(NOT EXISTS "${SW_ASM_JAR}")
    file(MAKE_DIRECTORY "${CMAKE_CURRENT_BINARY_DIR}/thirdparty")
    file(DOWNLOAD "https://repo.maven.apache.org/maven2/org/ow2/asm/asm/5.2/asm-5.2.jar"
      "${SW_ASM_JAR}" EXPECTED_HASH "SHA256=${SW_ASM_HASH}"
      TLS_VERIFY ON STATUS SW_ASM_DL_STATUS)
    list(GET SW_ASM_DL_STATUS 0 SW_ASM_DL_CODE)
    if(NOT SW_ASM_DL_CODE EQUAL 0)
      message(FATAL_ERROR "Verified ASM 5.2 dependency unavailable: ${SW_ASM_DL_STATUS}")
    endif()
  endif()
  file(SHA256 "${SW_ASM_JAR}" SW_ASM_CURRENT_HASH)
  if(NOT SW_ASM_CURRENT_HASH STREQUAL SW_ASM_HASH)
    message(FATAL_ERROR "ASM 5.2 SHA-256 integrity check failed")
  endif()
  add_library(slinkywinky_agent SHARED src/agent_entry.cpp src/bridge.cpp)
  target_compile_features(slinkywinky_agent PRIVATE cxx_std_17)
  target_compile_definitions(slinkywinky_agent PRIVATE SLINKYWINKY_BRIDGE_BUILD)
  target_include_directories(slinkywinky_agent PRIVATE ${JNI_INCLUDE_DIRS} ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_link_libraries(slinkywinky_agent PRIVATE slinkywinky_core)
  set_target_properties(slinkywinky_agent PROPERTIES OUTPUT_NAME "slinkywinky_agent")

  # Source changes to Java helpers force the POST_BUILD staging commands to rerun.
  set_property(SOURCE src/windows_loader.cpp APPEND PROPERTY OBJECT_DEPENDS
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/ObservedState.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189SourceEvidence.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189CombatClock.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/SourceClickAttackFence.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189ClickExitWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189MousePollValueWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiMouseValueWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalTwoClassMouseTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaJumpTicks189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprint189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaNoJumpDelay189Trial.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189OutboundPacketSampler.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189OutboundPrimitiveQueue.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189OutboundEntryWeaver.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189ActiveNetworkBinding.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189LagPacketReceiptVerifier.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/SourcePacketReadOnlyQueue.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/SourceAttackTickFence.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/SourceRuntimePreview.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/R258Event8ReadOnlyObservation.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R258Event8ObservationSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/include/slinkywinky/r258_readonly_event8_observation.hpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r258_readonly_event8_observation.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r258_java8_readonly_event8_interop.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RendererLivePreflight.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RenderFrameGate.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RenderCallbackFence.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RendererFrameDiagnostic.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalInputFrameDiagnostic.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R241InputAttachAgent.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R241InputAttachTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R242InputAttachTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R243InputAttachTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R241InputAttachLauncher.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R242InputAttachLauncher.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r241_input_attach_restore_smoke.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r242_input_failure_restore_smoke.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r243_input_transformer_fault_smoke.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R251LeaseAgent.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R251LeaseTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R251LeaseLauncher.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r251_disposable_jvm_lease_attach.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/include/slinkywinky/jvm_witnessed_native_recovery.hpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r252_java_receipt_probe.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r251-lease-attach-agent.mf"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r241-input-attach-agent.mf"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RendererWglEvidence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalGuiScreenProbe.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaScreenOwnerPort.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprintMovementReader.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprintKeyReader.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaItemUseReader.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprintSourceHandoff.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalGuiLoadedClassPreflight.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalMouseLoadedPollingPreflight.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalMousePassiveCapture.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalMouseAdmissionSessionFence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiSubclassInstaller.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiMountedTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiNativeOwnerProbe.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGui189SubclassFactory.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiEventBridge.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiFramebufferMapper.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiWglFrameEvidence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalPointerArbitrationAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaClickCounter189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaMousePressCandidate189.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaNoHitDelay189FieldTrial.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1114OriginalVanillaNoHitDelayTrialSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1123NativeOriginalNoHitDelayRoundTripSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/ave.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/bdb.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/bew.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/axu.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTransaction.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RendererWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderHooks.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderCanary.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/NoHurtCamFieldActions.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/KeyboardQueueOwner.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/MouseQueueOwner.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/KeyboardPageRelay.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalKeyboardBridgeWeaver.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/attach/AttachMain.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R532OriginalMouseAttachPolicySmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/instrument-agent.mf"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/net/minecraft/launchwrapper/LaunchClassLoader.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/ClassLoaderSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/ObservationSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/NativeObservationSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/NativeHudIpcSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/Vanilla189MappingSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallsiteAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardInputCallsiteAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R260OutgoingAttackCallsiteAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallsiteAuditSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardInputCallsiteAuditSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R260OutgoingAttackCallsiteSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalInputOwnershipAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalInputOwnershipSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R162InputOrderLedger.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R162InputOrderLedgerSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R163InputControlGraph.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R163InputControlGraphSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineModalGate.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineInputCut.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineInputCutSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R171VanillaJarInputSurface.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R494VanillaGuiInputEdgeAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R497VanillaGuiMouseBranchAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R526OriginalMousePollingChainAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R171VanillaJarInputSurfaceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R194OriginalInputCallReachability.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R194OriginalInputCallReachabilitySmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R195PossibleInputDispatch.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R195PossibleInputDispatchSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R173OriginalGuiFieldAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardQueueOwnerSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardPageRelaySmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R112KeyboardTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R112KeyboardBridgeSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/org/lwjgl/input/Keyboard.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalKeyboardLoopWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R240OriginalInputEntryWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererWeaveSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalKeyboardLoopWeaveSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RendererLivePreflightSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RendererLivePreflightExactAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererFrameDiagnosticAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderFrameGateSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallbackFenceSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderPreweaveAdmissionSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RenderCallbackProbe.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallbackSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R65Fixture.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderAttachAgent.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderAttachLauncher.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/render-attach-agent.mf"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/render_attach_live_smoke.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r74_render_attach_smoke.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r74-render-attach-agent.mf"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/bfk.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R74RenderAttachAgent.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R74AttachLauncher.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R74RenderTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R76WglJvmSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R77WglRenderReceiver.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R77WglRenderTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R77WglAttachLauncher.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/r77_render_attach_wgl_smoke.py"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/windows_r76_wgl_jni.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/src/windows_wgl_frame_probe.cpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/include/slinkywinky/windows_wgl_frame_probe.hpp"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/HookAdmissionSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/ave.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/pk.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/pr.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/auh.java")
  # R76: disposable Java 8 JNI -> current-WGL validation only.
  # Deliberately built in testing mode; excluded from any runtime release.
  if(BUILD_TESTING)
    add_library(slinkywinky_r76_wgl_fixture SHARED
      src/windows_wgl_frame_probe.cpp tests/windows_r76_wgl_jni.cpp)
    target_include_directories(slinkywinky_r76_wgl_fixture PRIVATE
      ${CMAKE_CURRENT_SOURCE_DIR}/include ${JNI_INCLUDE_DIRS})
    target_compile_features(slinkywinky_r76_wgl_fixture PRIVATE cxx_std_17)
    target_link_libraries(slinkywinky_r76_wgl_fixture PRIVATE
      slinkywinky_menu_gl11 opengl32 gdi32 user32)
  endif()
  add_executable(slinkywinky_loader src/windows_loader.cpp)
  target_include_directories(slinkywinky_loader PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  if(SLINKYWINKY_BUILD_JNI)
    add_dependencies(slinkywinky_loader slinkywinky_jni)
  endif()
  target_compile_features(slinkywinky_loader PRIVATE cxx_std_17)
  add_dependencies(slinkywinky_loader slinkywinky_agent)
  if(BUILD_TESTING)
    add_dependencies(slinkywinky_loader slinkywinky_r76_wgl_fixture)
  endif()
  add_custom_command(TARGET slinkywinky_loader POST_BUILD
    COMMAND ${CMAKE_COMMAND} -E make_directory "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-classes"
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8 -cp "${SW_TOOLS_JAR}"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/attach/AttachMain.java"
    COMMAND ${CMAKE_COMMAND} -E make_directory "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/AttachTarget.java"
    # R533: source-owner action lease and independent Java8 negative tests.
    # Forge gameplay port compiles separately in real ForgeGradle 1.8.9.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R533NaturalJumpLease.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R533NaturalJumpLeaseSmoke.java"
    # R534: a real GuiScreen native module click must be paired with
    # a same-owner/same-generation acknowledgement before UI state changes.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R534JumpGuiRequestGate.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R534JumpGuiRequestGateSmoke.java"
    # R1119: isolated obfuscated-name ORIGINAL source-shaped No Hit Delay
    # transaction. Test classes are NEVER added to the released instrument
    # or attach helper JAR. A new dedicated directory prevents fixture ave
    # from shadowing any other source-shaped Minecraft test class.
    COMMAND ${CMAKE_COMMAND} -E make_directory
      "$<TARGET_FILE_DIR:slinkywinky_loader>/r1114-original-nohit-fixture"
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/r1114-original-nohit-fixture"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/ave.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/bdb.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/bew.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/r1083_original_cooldown/axu.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaNoHitDelay189FieldTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1114OriginalVanillaNoHitDelayTrialSmoke.java"
    # R536: compile independent native No Hit Delay owner and JNI smoke.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R536NoHitDelayNative.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R536NoHitDelayNativeSmoke.java"
    # R1124: compile a disposable fake obfuscated ave in a SEPARATE
    # class directory, but run the genuine independently linked R536
    # C++ JNI NoHitDelayController through the same actual Java8 JVM.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/r1114-original-nohit-fixture;$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/r1114-original-nohit-fixture"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1123NativeOriginalNoHitDelayRoundTripSmoke.java"
    # R537: compile a pure real-mouse source and native ACK game-field
    # transaction fence (Minecraft runtime remains outside CTest).
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R537ClickCooldownLease.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R537ClickCooldownLeaseSmoke.java"
    # R538: source GuiScreen JNI state request/ACK identity fence.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R538NoHitGuiRequestGate.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R538NoHitGuiRequestGateSmoke.java"
    # R539: one isolated TEMP/dummy game profile can host two different
    # native module owners with independent real Minecraft field actions.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R539UnifiedLocalProfile.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R539UnifiedLocalProfileSmoke.java"
    # R546-R547: third-module TEMP profile and pre-consumption lease.
     COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
       -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
       -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R546ThreeNativeProfile.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R547NoSlowSourceLease.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R546ThreeNativeProfileSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R547NoSlowSourceLeaseSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R556ThreeNativeMenuLease.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R556ThreeNativeMenuLeaseSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R569DormantNativeRowsSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R581TwoSourceReadOnlyLease.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R581TwoSourceReadOnlyLeaseSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R586WorldSourceTimeline.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R586WorldSourceTimelineSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R611WorldSourceCapacityStressSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R620NativeSprintSourceLease.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R620NativeSprintSourceLeaseSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R641FourthNativeSprintProfile.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R642OwnedSprintActions.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R642OwnedSprintActionsSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R646OptionalFourthNativeMenuSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/AntiDebuffFieldActions.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R665FifthNativeAntiDebuffProfile.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R666OwnedAntiDebuffSourceActions.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R666OwnedAntiDebuffSourceActionsSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R693AntiDebuffFailureQuarantineSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R695AntiDebuffTemporalStressSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R700EffectsReenableFenceSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/NoHurtCamFieldActions.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R704CrossModuleFieldOwnerSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R709EffectsStickyWorldLineageSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R710EffectsPrewriteValidationSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R712EffectsLongSessionStressSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R713CrossModuleOldWorldCleanupSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R714NativeEffectsAdmissionMatrixSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/NoHurtCamRenderLease.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R717NoHurtCamGuiAdmission.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R720NoHurtCamGuiAdmissionSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R721NoHurtCamGuiFieldTransactionSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R744NoHurtCamGuiReentryStressSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R751ChestEspGuiLease.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R758ChestEspGuiLeaseSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R760ChestEspGuiLifetimeStressSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R790R300CiWorldAdmission.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R795R300CiWorldAdmissionSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R880R300ItemCiAdmission.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R884R300ItemCiAdmissionSmoke.java"
       "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R674FifthNativeEffectsMenuLeaseSmoke.java"
     # R657: R622/R653 depend on SprintObservationProbe and MUST be
     # compiled with that JNI wrapper, not the earlier pure-Java8 batch.
     # R540: compile the full first-party SprintObservationProbe JNI
    # entrypoint and exercise BOTH genuine C++ modules in ONE Java8 JVM.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/SprintObservationProbe.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R622NativeSprintJniRealOwnerSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R653RealNativeSprintGamePortSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R677RealNativeAntiDebuffPortSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R694NativeAntiDebuffFaultQuarantineSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R701NativeEffectsReenableJniSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R711NativeEffectsWorldLineageJniSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R540TwoNativeOwnersOneJvmSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R554ThreeNativeOwnersOneJvmSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/R561FiveNativeModulesOneJvmSmoke.java"
    # R532: compile pure original-target policy tests against the EXACT
    # production AttachMain, not a copied policy or mocked launcher.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-classes;${SW_TOOLS_JAR}"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R532OriginalMouseAttachPolicySmoke.java"
    COMMAND ${CMAKE_COMMAND} -E make_directory "$<TARGET_FILE_DIR:slinkywinky_loader>/instrument-classes"
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8 -cp "${SW_ASM_JAR}"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/instrument-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/ObservedState.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189SourceEvidence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189CombatClock.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/SourceClickAttackFence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189ClickExitWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189MousePollValueWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiMouseValueWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalTwoClassMouseTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaJumpTicks189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprint189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaNoJumpDelay189Trial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189OutboundPacketSampler.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189OutboundPrimitiveQueue.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189OutboundEntryWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189ActiveNetworkBinding.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/Vanilla189LagPacketReceiptVerifier.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/SourcePacketReadOnlyQueue.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/SourceAttackTickFence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/SourceRuntimePreview.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/R258Event8ReadOnlyObservation.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RendererLivePreflight.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RenderFrameGate.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RenderCallbackFence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RendererFrameDiagnostic.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalInputFrameDiagnostic.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RendererWglEvidence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalGuiScreenProbe.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaScreenOwnerPort.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprintMovementReader.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprintKeyReader.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaItemUseReader.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaSprintSourceHandoff.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalGuiLoadedClassPreflight.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalMouseLoadedPollingPreflight.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalMousePassiveCapture.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalMouseAdmissionSessionFence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiSubclassInstaller.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiMountedTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiNativeOwnerProbe.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGui189SubclassFactory.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiEventBridge.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiFramebufferMapper.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiWglFrameEvidence.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalPointerArbitrationAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaClickCounter189Port.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaMousePressCandidate189.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalVanillaNoHitDelay189FieldTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTransaction.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RendererWeaver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderHooks.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderCanary.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/NoHurtCamFieldActions.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/KeyboardQueueOwner.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/MouseQueueOwner.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/KeyboardPageRelay.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/OriginalKeyboardBridgeWeaver.java"
    COMMAND ${CMAKE_COMMAND} -E chdir "$<TARGET_FILE_DIR:slinkywinky_loader>/instrument-classes"
      "${Java_JAR_EXECUTABLE}" xf "${SW_ASM_JAR}"
    COMMAND ${CMAKE_COMMAND} -E rm -rf
      "$<TARGET_FILE_DIR:slinkywinky_loader>/instrument-classes/META-INF"
    COMMAND ${CMAKE_COMMAND} -E copy_if_different
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/ASM-5.2-LICENSE.txt"
      "$<TARGET_FILE_DIR:slinkywinky_loader>/instrument-classes/ASM-5.2-LICENSE.txt"
    COMMAND "${Java_JAR_EXECUTABLE}" cfm
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/instrument-agent.mf"
      -C "$<TARGET_FILE_DIR:slinkywinky_loader>/instrument-classes" .
    # R240: isolate the real ASM method-entry weave in a disposable Java 8
    # fixture, which never attaches to or modifies the original game.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R240InputFixture.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R240PassiveInputSmoke.java"
    # R241: compile only disposable cross-process input Attach/restore tests.
    # These classes NEVER enter the production instrument agent JAR.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R241InputAttachAgent.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R241InputAttachTarget.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R242InputAttachTarget.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R243InputAttachTarget.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R251LeaseAgent.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R251LeaseTarget.java"
    # Offline tool only: exact Mojang SHA-1 before structural render lookup.
    # Keep audit code in its own JAR and out of the injected Java agent.
    COMMAND ${CMAKE_COMMAND} -E make_directory
      "$<TARGET_FILE_DIR:slinkywinky_loader>/render-audit-classes"
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/render-audit-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallsiteAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalNetworkEntryAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardInputCallsiteAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R260OutgoingAttackCallsiteAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalInputOwnershipAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R162InputOrderLedger.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R162InputOrderLedgerSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R163InputControlGraph.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R163InputControlGraphSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineModalGate.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineInputCut.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineInputCutSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R171VanillaJarInputSurface.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R494VanillaGuiInputEdgeAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R497VanillaGuiMouseBranchAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R526OriginalMousePollingChainAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R171VanillaJarInputSurfaceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R194OriginalInputCallReachability.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R194OriginalInputCallReachabilitySmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R195PossibleInputDispatch.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R195PossibleInputDispatchSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R173OriginalGuiFieldAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalKeyboardLoopWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R240OriginalInputEntryWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalKeyboardBridgeWeaveAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RendererLivePreflightExactAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererFrameDiagnosticAudit.java"
    COMMAND "${Java_JAR_EXECUTABLE}" cf
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_render_audit.jar"
      -C "$<TARGET_FILE_DIR:slinkywinky_loader>/render-audit-classes" .
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/net/minecraft/launchwrapper/LaunchClassLoader.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/ClassLoaderSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/ObservationSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R362SyntheticClickTarget.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1136OriginalNativeNoHitShadowBridgeSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1153OriginalMousePressCandidateSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1154OriginalMouseValueWeaverSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1172OriginalMouseEventConsistencySmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1181OriginalMouseReleaseOrderSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1199OriginalGuiMouseValueWeaverSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1208OriginalTwoClassSourceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1241OriginalNoJumpDelaySourceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1250OriginalCombinedMovementActionSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R1260OriginalHotkeyControllerSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/Vanilla189ClickExitWeaverSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/Vanilla189OutboundEntryWeaverSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R258Event8ObservationSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R259CombatMappingSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/NativeObservationSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R469OriginalNoHurtCamPortSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R486OriginalScreenOwnerSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R492OriginalGuiVirtualDispatchSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R493OriginalGuiFourCandidateSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R495OriginalGuiReceiptRetirementSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R498OriginalGuiCandidateGestureSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R499OriginalGuiCandidateOneShotSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R502OriginalGuiLoadedClassSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R527OriginalMouseLoadedPollingSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R528OriginalMousePassiveCaptureSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R529OriginalMouseSessionFenceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R530ActualJvmPremainAgent.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R530ActualJvmPassiveTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R531RealJvmOriginalShapePollingTrial.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R503OriginalGuiDefinitionSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R504OriginalGuiMountedTrialSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R505OriginalGuiEscapeOwnerSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R506OriginalGuiOwnerTickCandidateSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R507OriginalGuiDrawFrameBoundarySmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R508OriginalGuiDimensionsOwnerSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R509OriginalGuiWglFrameSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R510OriginalGuiGl11PaintSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R511OriginalGuiPaintedRowSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R512OriginalGuiPreviewSwitchSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R513OriginalGuiNativeOwnerSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R514OriginalGuiNativeOwnerGl11Smoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R515OriginalGuiNativeSprintRowSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R516OriginalGuiSprintInputIntentSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R517OriginalGuiSprintInputIntentSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R518OriginalVanillaMovementSourceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R519OriginalSprintKeySourceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R520OriginalItemUseSourceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R521OriginalSprintNativeTripleSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R523OriginalSprintSourceJoinSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R524OriginalGuiSprintInputIntentSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R525OriginalGuiCallbackWitnessSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R470OriginalNoHurtCamRenderTransactionSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R474OriginalRendererWeaveSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R476OriginalRenderCanarySmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R478OriginalRenderTrialSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/instrument/R482OriginalEightFrameSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/SourcePreloadedNativeSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/NativeHudIpcSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/Vanilla189MappingSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallsiteAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardInputCallsiteAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R260OutgoingAttackCallsiteAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallsiteAuditSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardInputCallsiteAuditSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R260OutgoingAttackCallsiteSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalInputOwnershipAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalInputOwnershipSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R162InputOrderLedger.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R162InputOrderLedgerSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R163InputControlGraph.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R163InputControlGraphSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineModalGate.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineInputCut.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R164OfflineInputCutSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R171VanillaJarInputSurface.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R494VanillaGuiInputEdgeAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R497VanillaGuiMouseBranchAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R526OriginalMousePollingChainAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R171VanillaJarInputSurfaceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R194OriginalInputCallReachability.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R194OriginalInputCallReachabilitySmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R195PossibleInputDispatch.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R195PossibleInputDispatchSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R173OriginalGuiFieldAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardQueueOwnerSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/KeyboardPageRelaySmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R112KeyboardTarget.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R112KeyboardBridgeSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/org/lwjgl/input/Keyboard.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalKeyboardLoopWeaveAudit.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R240OriginalInputEntryWeaveAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererWeaveSmoke.java"
    "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalKeyboardLoopWeaveSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RendererLivePreflightSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RendererLivePreflightExactAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/OriginalRendererFrameDiagnosticAudit.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderFrameGateSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallbackFenceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderPreweaveAdmissionSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/loader/java/dev/slinkywinky/instrument/RenderCallbackProbe.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderCallbackSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R65Fixture.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R74RenderAttachAgent.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R74RenderTarget.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R76WglJvmSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R209RetainedArrayListSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R77WglRenderReceiver.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R77WglRenderTarget.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R78WglEvidenceSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderAttachAgent.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/HookAdmissionSmoke.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/ave.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/bfk.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/pk.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/pr.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/auh.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/AttachTarget.java"
    # R66: test-only Java8 Attach launcher compiled using the full tools.jar.
    COMMAND "${Java_JAVAC_EXECUTABLE}" -source 8 -target 8
      -cp "${SW_TOOLS_JAR}"
      -d "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/RenderAttachLauncher.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R74AttachLauncher.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R77WglAttachLauncher.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R241InputAttachLauncher.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R242InputAttachLauncher.java"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/java/dev/slinkywinky/attach/R251LeaseLauncher.java"
    # The test-agent bundle is deliberately NOT shipped in package artifacts.
    COMMAND "${Java_JAR_EXECUTABLE}" cfm
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_r66_test_agent.jar"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/render-attach-agent.mf"
      -C "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes" .
    COMMAND "${Java_JAR_EXECUTABLE}" cfm
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_r74_test_agent.jar"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/r74-render-attach-agent.mf"
      -C "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes" .
    COMMAND "${Java_JAR_EXECUTABLE}" cfm
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_r241_test_agent.jar"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/r241-input-attach-agent.mf"
      -C "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes" .
    # R251: separate test-only Java8 Attach-agent JAR; not in production
    # agent nor in the allowlisted standalone preview package.
    COMMAND "${Java_JAR_EXECUTABLE}" cfm
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_r251_test_agent.jar"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/r251-lease-attach-agent.mf"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/r530-real-jvm-passive-agent.mf"
      -C "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes" .
    # R530: test-only -javaagent JAR for a real disposable Java8 JVM.
    # This never becomes a production agent/release artifact.
    COMMAND "${Java_JAR_EXECUTABLE}" cfm
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_r530_test_agent.jar"
      "${CMAKE_CURRENT_SOURCE_DIR}/tests/r530-real-jvm-passive-agent.mf"
      -C "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes" .
    COMMAND ${CMAKE_COMMAND} -E copy_if_different "$<TARGET_FILE:slinkywinky_agent>"
      "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_agent.dll"
    VERBATIM)
  if(BUILD_TESTING)
    # R1119 executes the actual standalone-agent Java 8 source class in an
    # isolated fake-obfuscated JVM. Never attaches to or launches Minecraft.
    add_test(NAME r1119_original_vanilla_nohit_dormant_field_trial
      COMMAND "${Java_JAVA_EXECUTABLE}" -cp
        "$<TARGET_FILE_DIR:slinkywinky_loader>/r1114-original-nohit-fixture"
        dev.slinkywinky.instrument.R1114OriginalVanillaNoHitDelayTrialSmoke)
    set_tests_properties(r1119_original_vanilla_nohit_dormant_field_trial
      PROPERTIES TIMEOUT 20)
    find_package(Python3 COMPONENTS Interpreter)
    if(Python3_Interpreter_FOUND)
      add_test(NAME native_agent_attach
        COMMAND "${Python3_EXECUTABLE}" -u "${CMAKE_CURRENT_SOURCE_DIR}/tests/attach_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(native_agent_attach PROPERTIES TIMEOUT 120)
      # R462: only a disposable Java 8 JVM with synthetic Lave; / s()V,
      # never the real game process or a second agent in a released binary.
      add_test(NAME r462_real_java8_native_jvmti_tick_attach
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r462_native_tick_attach_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(r462_real_java8_native_jvmti_tick_attach
        PROPERTIES TIMEOUT 100 SKIP_RETURN_CODE 77)
      # Java 8 HotSpot can refuse live-phase breakpoint capabilities.
      # Explicitly skipped, never counted as a positive tick proof.
      # R176: reject forged/duplicated source-JVM hover receipts.
      add_test(NAME r176_original_client_hover_marker_negatives
        COMMAND "${Python3_EXECUTABLE}" -B
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r176_original_hover_receipt.py")
      set_tests_properties(r176_original_client_hover_marker_negatives
        PROPERTIES TIMEOUT 25)
        # R178: original-game hover dwell must be exactly 60 source frames
        # and consistent with separately verified R176 foreground counts.
        add_test(NAME r178_original_client_slider_window_marker_negatives
          COMMAND "${Python3_EXECUTABLE}" -B
            "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r178_original_slider_window.py")
        set_tests_properties(r178_original_client_slider_window_marker_negatives
          PROPERTIES TIMEOUT 25)
        add_test(NAME r179_original_client_native_target_marker_negatives
          COMMAND "${Python3_EXECUTABLE}" -B
            "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r179_original_native_target.py")
        set_tests_properties(r179_original_client_native_target_marker_negatives
          PROPERTIES TIMEOUT 25)
        # R181: require repeated true original foreground samples for the
        # exact last-painted source slider, without admitting click delivery.
        add_test(NAME r181_original_client_foreground_source_hit_negatives
          COMMAND "${Python3_EXECUTABLE}" -B
            "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r181_original_foreground_source_hits.py")
        set_tests_properties(r181_original_client_foreground_source_hit_negatives
          PROPERTIES TIMEOUT 25)
        add_test(NAME r182_original_client_focus_cycle_marker_negatives
          COMMAND "${Python3_EXECUTABLE}" -B
            "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r182_original_focus_cycle.py")
        set_tests_properties(r182_original_client_focus_cycle_marker_negatives
          PROPERTIES TIMEOUT 25)
        add_test(NAME r183_original_exact_os_focus_marker_negatives
          COMMAND "${Python3_EXECUTABLE}" -B
            "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r183_original_window_focus.py")
        set_tests_properties(r183_original_exact_os_focus_marker_negatives
          PROPERTIES TIMEOUT 25)
        # R206: foreground observations and even exact cursor hover
        # may not silently promote R99 render receipts into live input.
        add_test(NAME r206_original_read_only_input_scope_negatives
          COMMAND "${Python3_EXECUTABLE}" -B
            "${CMAKE_CURRENT_SOURCE_DIR}/tests/test_r206_original_input_readiness.py")
        set_tests_properties(r206_original_read_only_input_scope_negatives
          PROPERTIES TIMEOUT 25)
      add_test(NAME r240_java8_original_input_entry_observation_fixture
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R240PassiveInputSmoke)
      set_tests_properties(r240_java8_original_input_entry_observation_fixture
        PROPERTIES TIMEOUT 25)
      # R241: real Java 8 Attach API and bytecode restoration in a disposable
      # cross-process input fixture, never in a Minecraft JVM.
      add_test(NAME r241_java8_cross_process_input_attach_restore
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r241_input_attach_restore_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(r241_java8_cross_process_input_attach_restore
        PROPERTIES TIMEOUT 120)
      # R242: real Attach negative controls and guaranteed restored bytes
      # after a foreign-thread input count, in disposable JVMs only.
      add_test(NAME r242_java8_input_failure_restore_negatives
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r242_input_failure_restore_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(r242_java8_input_failure_restore_negatives
        PROPERTIES TIMEOUT 120)
      # R243: exact PID, real Java8 Attach and fault-injected failure
      # boundaries; all targets are disposable JVMs, never Minecraft.
      add_test(NAME r243_java8_input_transformer_failure_boundaries
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r243_input_transformer_fault_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(r243_java8_input_transformer_failure_boundaries
        PROPERTIES TIMEOUT 120)
      # R258: real Java 8 mapped sampler -> native read-only event-8
      # metadata envelope. No source module may be evaluated from it.
      add_test(NAME r258_java8_mapped_event8_readonly_native_evidence
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r258_java8_readonly_event8_interop.py"
          "${Java_JAVA_EXECUTABLE}"
          "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          "$<TARGET_FILE:slinkywinky_r258_readonly_event8_probe>")
      set_tests_properties(r258_java8_mapped_event8_readonly_native_evidence
        PROPERTIES TIMEOUT 90)
      add_test(NAME r259_java8_obfuscated_readonly_reach_evidence
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.R259CombatMappingSmoke)
      set_tests_properties(r259_java8_obfuscated_readonly_reach_evidence
        PROPERTIES TIMEOUT 30)
      # R526: exact original-shaped LWJGL Mouse.next -> GuiScreen k
      # source-only ASM5 negative controls, never hardware input proof.
      add_test(NAME r526_java8_original_mouse_polling_chain_negative_controls
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_render_audit.jar;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.R526OriginalMousePollingChainAudit)
      set_tests_properties(
        r526_java8_original_mouse_polling_chain_negative_controls
        PROPERTIES TIMEOUT 30)
      # R497: actual Mouse state conditional reachability on generated ASM.
      add_test(NAME r497_java8_mouse_branch_cfg_negative_controls
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_render_audit.jar;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.R497VanillaGuiMouseBranchAudit)
      set_tests_properties(r497_java8_mouse_branch_cfg_negative_controls
        PROPERTIES TIMEOUT 30)
      # R494: static original-input callsite inventory, no hardware input.
      add_test(NAME r494_java8_gui_dispatch_source_negative_controls
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_render_audit.jar;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.R494VanillaGuiInputEdgeAudit)
      set_tests_properties(r494_java8_gui_dispatch_source_negative_controls
        PROPERTIES TIMEOUT 30)
      # R525: real callback-minted first-party GUI candidate witness
      # (isolated Java8 original-name fixture; no Minecraft launch).
      add_test(NAME r525_java8_original_gui_callback_witness
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R525OriginalGuiCallbackWitnessSmoke)
      set_tests_properties(r525_java8_original_gui_callback_witness
        PROPERTIES TIMEOUT 30)
      # R524: original GUI source-shaped R523 denial path. No JNI or
      # physical input; 27 independent original GUI paint/click cases.
      add_test(NAME r524_java8_original_gui_source_join_ok
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke)
      set_tests_properties(r524_java8_original_gui_source_join_ok PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_forged
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke forged)
      set_tests_properties(r524_java8_original_gui_source_join_forged PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_replay
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke replay)
      set_tests_properties(r524_java8_original_gui_source_join_replay PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_generation
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke generation)
      set_tests_properties(r524_java8_original_gui_source_join_generation PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_outside
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke outside)
      set_tests_properties(r524_java8_original_gui_source_join_outside PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_selected
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke selected)
      set_tests_properties(r524_java8_original_gui_source_join_selected PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_context
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke context)
      set_tests_properties(r524_java8_original_gui_source_join_context PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_legacy
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke legacy)
      set_tests_properties(r524_java8_original_gui_source_join_legacy PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_ownerack
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke ownerack)
      set_tests_properties(r524_java8_original_gui_source_join_ownerack PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_ownerdispatch
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke ownerdispatch)
      set_tests_properties(r524_java8_original_gui_source_join_ownerdispatch PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_owneractive
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke owneractive)
      set_tests_properties(r524_java8_original_gui_source_join_owneractive PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_ownerworld
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke ownerworld)
      set_tests_properties(r524_java8_original_gui_source_join_ownerworld PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_wrongid
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke wrongid)
      set_tests_properties(r524_java8_original_gui_source_join_wrongid PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_badbits
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke badbits)
      set_tests_properties(r524_java8_original_gui_source_join_badbits PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_badkey
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke badkey)
      set_tests_properties(r524_java8_original_gui_source_join_badkey PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_baditem
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke baditem)
      set_tests_properties(r524_java8_original_gui_source_join_baditem PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_physical
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke physical)
      set_tests_properties(r524_java8_original_gui_source_join_physical PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_permission
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke permission)
      set_tests_properties(r524_java8_original_gui_source_join_permission PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_nosource
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke nosource)
      set_tests_properties(r524_java8_original_gui_source_join_nosource PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_nodenial
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke nodenial)
      set_tests_properties(r524_java8_original_gui_source_join_nodenial PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_missing
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke missing)
      set_tests_properties(r524_java8_original_gui_source_join_missing PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_stale
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke stale)
      set_tests_properties(r524_java8_original_gui_source_join_stale PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_sourceworld
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke sourceworld)
      set_tests_properties(r524_java8_original_gui_source_join_sourceworld PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_nan
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke nan)
      set_tests_properties(r524_java8_original_gui_source_join_nan PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_range
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke range)
      set_tests_properties(r524_java8_original_gui_source_join_range PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_sourceboolean
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke sourceboolean)
      set_tests_properties(r524_java8_original_gui_source_join_sourceboolean PROPERTIES TIMEOUT 30)
      add_test(NAME r524_java8_original_gui_source_join_flip
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R524OriginalGuiSprintInputIntentSmoke flip)
      set_tests_properties(r524_java8_original_gui_source_join_flip PROPERTIES TIMEOUT 30)
      # R523 Java8 refusal receipt validation. No real game launch.
      add_test(NAME r523_java8_original_sprint_source_join_denied
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R523OriginalSprintSourceJoinSmoke)
      set_tests_properties(r523_java8_original_sprint_source_join_denied
        PROPERTIES TIMEOUT 30)
      # R521: native read-only source-triple protocol; fake transport
      # tests NEVER assert original game mutation or actual JNI success.
      add_test(NAME r521_java8_original_native_source_triple_ok
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke)
      set_tests_properties(r521_java8_original_native_source_triple_ok
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_replay
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke replay)
      set_tests_properties(r521_java8_original_native_source_triple_replay
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_foreign
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke foreign)
      set_tests_properties(r521_java8_original_native_source_triple_foreign
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_stale
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke stale)
      set_tests_properties(r521_java8_original_native_source_triple_stale
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_epoch
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke epoch)
      set_tests_properties(r521_java8_original_native_source_triple_epoch
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_nohandle
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke nohandle)
      set_tests_properties(r521_java8_original_native_source_triple_nohandle
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_active
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke active)
      set_tests_properties(r521_java8_original_native_source_triple_active
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_world
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke world)
      set_tests_properties(r521_java8_original_native_source_triple_world
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_nan
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke nan)
      set_tests_properties(r521_java8_original_native_source_triple_nan
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_storefail
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke storefail)
      set_tests_properties(r521_java8_original_native_source_triple_storefail
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_wrongbit
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke wrongbit)
      set_tests_properties(r521_java8_original_native_source_triple_wrongbit
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_wrongkey
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke wrongkey)
      set_tests_properties(r521_java8_original_native_source_triple_wrongkey
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_wrongitem
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke wrongitem)
      set_tests_properties(r521_java8_original_native_source_triple_wrongitem
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_permission
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke permission)
      set_tests_properties(r521_java8_original_native_source_triple_permission
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_physical
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke physical)
      set_tests_properties(r521_java8_original_native_source_triple_physical
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_unknown
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke unknown)
      set_tests_properties(r521_java8_original_native_source_triple_unknown
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_wrongtick
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke wrongtick)
      set_tests_properties(r521_java8_original_native_source_triple_wrongtick
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_wronggeneration
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke wronggeneration)
      set_tests_properties(r521_java8_original_native_source_triple_wronggeneration
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_missing
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke missing)
      set_tests_properties(r521_java8_original_native_source_triple_missing
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_exception
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke exception)
      set_tests_properties(r521_java8_original_native_source_triple_exception
        PROPERTIES TIMEOUT 30)
      add_test(NAME r521_java8_original_native_source_triple_retire
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R521OriginalSprintNativeTripleSmoke retire)
      set_tests_properties(r521_java8_original_native_source_triple_retire
        PROPERTIES TIMEOUT 30)
      # R520: read genuine original EntityPlayer wn.bS()Z item-use
      # state; no original game mutation or native Sprint activation.
      add_test(NAME r520_java8_original_item_use_source_ok
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke)
      set_tests_properties(r520_java8_original_item_use_source_ok
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_released
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke released)
      set_tests_properties(r520_java8_original_item_use_source_released
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_holding
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke holding)
      set_tests_properties(r520_java8_original_item_use_source_holding
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_world
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke world)
      set_tests_properties(r520_java8_original_item_use_source_world
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_player
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke player)
      set_tests_properties(r520_java8_original_item_use_source_player
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_thread
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke thread)
      set_tests_properties(r520_java8_original_item_use_source_thread
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_replay
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke replay)
      set_tests_properties(r520_java8_original_item_use_source_replay
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_epoch
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke epoch)
      set_tests_properties(r520_java8_original_item_use_source_epoch
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_replacement
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke replacement)
      set_tests_properties(r520_java8_original_item_use_source_replacement
        PROPERTIES TIMEOUT 30)
      add_test(NAME r520_java8_original_item_use_source_retire
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R520OriginalItemUseSourceSmoke retire)
      set_tests_properties(r520_java8_original_item_use_source_retire
        PROPERTIES TIMEOUT 30)
      # R519: exact original vanilla Sprint key binding READ only,
      # physical key and item-use provenance remain UNKNOWN.
      add_test(NAME r519_java8_original_sprint_key_source_ok
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke)
      set_tests_properties(r519_java8_original_sprint_key_source_ok
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_released
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke released)
      set_tests_properties(r519_java8_original_sprint_key_source_released
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_wronglabel
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke wronglabel)
      set_tests_properties(r519_java8_original_sprint_key_source_wronglabel
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_missing
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke missing)
      set_tests_properties(r519_java8_original_sprint_key_source_missing
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_rebind
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke rebind)
      set_tests_properties(r519_java8_original_sprint_key_source_rebind
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_world
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke world)
      set_tests_properties(r519_java8_original_sprint_key_source_world
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_player
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke player)
      set_tests_properties(r519_java8_original_sprint_key_source_player
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_thread
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke thread)
      set_tests_properties(r519_java8_original_sprint_key_source_thread
        PROPERTIES TIMEOUT 30)
      add_test(NAME r519_java8_original_sprint_key_source_replay
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R519OriginalSprintKeySourceSmoke replay)
      set_tests_properties(r519_java8_original_sprint_key_source_replay
        PROPERTIES TIMEOUT 30)
      # R518: exact original 1.8.9 player MovementInput forward/strafe
      # fields, with real owner-bound world/player and unknown key/item.
      add_test(NAME r518_java8_original_movement_source_ok
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R518OriginalVanillaMovementSourceSmoke)
      set_tests_properties(r518_java8_original_movement_source_ok
        PROPERTIES TIMEOUT 30)
      add_test(NAME r518_java8_original_movement_source_bounds
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R518OriginalVanillaMovementSourceSmoke bounds)
      set_tests_properties(r518_java8_original_movement_source_bounds
        PROPERTIES TIMEOUT 30)
      add_test(NAME r518_java8_original_movement_source_world
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R518OriginalVanillaMovementSourceSmoke world)
      set_tests_properties(r518_java8_original_movement_source_world
        PROPERTIES TIMEOUT 30)
      add_test(NAME r518_java8_original_movement_source_player
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R518OriginalVanillaMovementSourceSmoke player)
      set_tests_properties(r518_java8_original_movement_source_player
        PROPERTIES TIMEOUT 30)
      add_test(NAME r518_java8_original_movement_source_thread
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R518OriginalVanillaMovementSourceSmoke thread)
      set_tests_properties(r518_java8_original_movement_source_thread
        PROPERTIES TIMEOUT 30)
      add_test(NAME r518_java8_original_movement_source_missing
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R518OriginalVanillaMovementSourceSmoke missing)
      set_tests_properties(r518_java8_original_movement_source_missing
        PROPERTIES TIMEOUT 30)
      add_test(NAME r518_java8_original_movement_source_replay
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R518OriginalVanillaMovementSourceSmoke replay)
      set_tests_properties(r518_java8_original_movement_source_replay
        PROPERTIES TIMEOUT 30)
      # R517: authentic original Sprint module owner reviews the
      # admitted request; unsupported movement/key fields DENY activation.
      add_test(NAME r517_java8_original_gui_owner_request_ok
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke)
      set_tests_properties(r517_java8_original_gui_owner_request_ok PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_forged
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke forged)
      set_tests_properties(r517_java8_original_gui_owner_request_forged PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_replay
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke replay)
      set_tests_properties(r517_java8_original_gui_owner_request_replay PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_generation
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke generation)
      set_tests_properties(r517_java8_original_gui_owner_request_generation PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_outside
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke outside)
      set_tests_properties(r517_java8_original_gui_owner_request_outside PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_selected
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke selected)
      set_tests_properties(r517_java8_original_gui_owner_request_selected PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_context
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke context)
      set_tests_properties(r517_java8_original_gui_owner_request_context PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_ownerack
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke ownerack)
      set_tests_properties(r517_java8_original_gui_owner_request_ownerack PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_ownerdispatch
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke ownerdispatch)
      set_tests_properties(r517_java8_original_gui_owner_request_ownerdispatch PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_owneractive
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke owneractive)
      set_tests_properties(r517_java8_original_gui_owner_request_owneractive PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_ownerworld
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke ownerworld)
      set_tests_properties(r517_java8_original_gui_owner_request_ownerworld PROPERTIES TIMEOUT 30)
      add_test(NAME r517_java8_original_gui_owner_request_wrongid
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R517OriginalGuiSprintInputIntentSmoke wrongid)
      set_tests_properties(r517_java8_original_gui_owner_request_wrongid PROPERTIES TIMEOUT 30)
      # R516: native input proof is a one-shot intent, never ACK/gameplay.
      add_test(NAME r516_java8_original_gui_source_sprint_intent
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R516OriginalGuiSprintInputIntentSmoke)
      set_tests_properties(r516_java8_original_gui_source_sprint_intent PROPERTIES TIMEOUT 30)
      add_test(NAME r516_java8_original_gui_forged_intent
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R516OriginalGuiSprintInputIntentSmoke forged)
      set_tests_properties(r516_java8_original_gui_forged_intent PROPERTIES TIMEOUT 30)
      add_test(NAME r516_java8_original_gui_replayed_intent
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R516OriginalGuiSprintInputIntentSmoke replay)
      set_tests_properties(r516_java8_original_gui_replayed_intent PROPERTIES TIMEOUT 30)
      add_test(NAME r516_java8_original_gui_wrong_intent_world
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R516OriginalGuiSprintInputIntentSmoke generation)
      set_tests_properties(r516_java8_original_gui_wrong_intent_world PROPERTIES TIMEOUT 30)
      add_test(NAME r516_java8_original_gui_non_sprint_input
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R516OriginalGuiSprintInputIntentSmoke outside)
      set_tests_properties(r516_java8_original_gui_non_sprint_input PROPERTIES TIMEOUT 30)
      add_test(NAME r516_java8_original_gui_forged_native_owner
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R516OriginalGuiSprintInputIntentSmoke selected)
      set_tests_properties(r516_java8_original_gui_forged_native_owner PROPERTIES TIMEOUT 30)
      add_test(NAME r516_java8_original_gui_context_loss_after_intent
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R516OriginalGuiSprintInputIntentSmoke context)
      set_tests_properties(r516_java8_original_gui_context_loss_after_intent PROPERTIES TIMEOUT 30)
      # R515: same real Sprint native owner is painted ONLY on catalog
      # 25 Move-tab row; requests remain explicitly disabled.
      add_test(NAME r515_java8_original_gui_source_sprint_row
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R515OriginalGuiNativeSprintRowSmoke)
      set_tests_properties(r515_java8_original_gui_source_sprint_row PROPERTIES TIMEOUT 30)
      add_test(NAME r515_java8_original_gui_source_sprint_forged
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R515OriginalGuiNativeSprintRowSmoke spoof)
      set_tests_properties(r515_java8_original_gui_source_sprint_forged PROPERTIES TIMEOUT 30)
      add_test(NAME r515_java8_original_gui_source_sprint_replayed
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R515OriginalGuiNativeSprintRowSmoke replay)
      set_tests_properties(r515_java8_original_gui_source_sprint_replayed PROPERTIES TIMEOUT 30)
      add_test(NAME r515_java8_original_gui_source_sprint_wrong_row
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R515OriginalGuiNativeSprintRowSmoke row)
      set_tests_properties(r515_java8_original_gui_source_sprint_wrong_row PROPERTIES TIMEOUT 30)
      add_test(NAME r515_java8_original_gui_source_sprint_context
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R515OriginalGuiNativeSprintRowSmoke context)
      set_tests_properties(r515_java8_original_gui_source_sprint_context PROPERTIES TIMEOUT 30)
      add_test(NAME r515_java8_original_gui_source_sprint_selection
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R515OriginalGuiNativeSprintRowSmoke selected)
      set_tests_properties(r515_java8_original_gui_source_sprint_selection PROPERTIES TIMEOUT 30)
      # R514: original GuiScreen + genuine disabled native Sprint owner
      # on the very same GL11 frame, with read-only preview geometry.
      add_test(NAME r514_java8_original_gui_owner_gl11
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R514OriginalGuiNativeOwnerGl11Smoke)
      set_tests_properties(r514_java8_original_gui_owner_gl11 PROPERTIES TIMEOUT 30)
      add_test(NAME r514_java8_original_gui_forged_selection
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R514OriginalGuiNativeOwnerGl11Smoke forged)
      set_tests_properties(r514_java8_original_gui_forged_selection PROPERTIES TIMEOUT 30)
      add_test(NAME r514_java8_original_gui_replayed_epoch
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R514OriginalGuiNativeOwnerGl11Smoke stale)
      set_tests_properties(r514_java8_original_gui_replayed_epoch PROPERTIES TIMEOUT 30)
      add_test(NAME r514_java8_original_gui_missing_paint
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R514OriginalGuiNativeOwnerGl11Smoke missing)
      set_tests_properties(r514_java8_original_gui_missing_paint PROPERTIES TIMEOUT 30)
      add_test(NAME r514_java8_original_gui_context_change
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R514OriginalGuiNativeOwnerGl11Smoke context)
      set_tests_properties(r514_java8_original_gui_context_change PROPERTIES TIMEOUT 30)
      add_test(NAME r514_java8_original_gui_source_selection
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R514OriginalGuiNativeOwnerGl11Smoke selected)
      set_tests_properties(r514_java8_original_gui_source_selection PROPERTIES TIMEOUT 30)
      # R513: actual source owner tick -> existing native disabled
      # Sprint owner; fixture uses an injected fake JNI backend.
      add_test(NAME r513_java8_original_gui_native_owner
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R513OriginalGuiNativeOwnerSmoke)
      set_tests_properties(r513_java8_original_gui_native_owner PROPERTIES TIMEOUT 30)
      add_test(NAME r513_java8_original_gui_native_owner_enable_forgery
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R513OriginalGuiNativeOwnerSmoke selected)
      set_tests_properties(r513_java8_original_gui_native_owner_enable_forgery PROPERTIES TIMEOUT 30)
      add_test(NAME r513_java8_original_gui_native_owner_replay
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R513OriginalGuiNativeOwnerSmoke replay)
      set_tests_properties(r513_java8_original_gui_native_owner_replay PROPERTIES TIMEOUT 30)
      add_test(NAME r513_java8_original_gui_native_owner_unknown_screen
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R513OriginalGuiNativeOwnerSmoke gui)
      set_tests_properties(r513_java8_original_gui_native_owner_unknown_screen PROPERTIES TIMEOUT 30)
      add_test(NAME r513_java8_original_gui_native_owner_foreign_thread
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R513OriginalGuiNativeOwnerSmoke foreign)
      set_tests_properties(r513_java8_original_gui_native_owner_foreign_thread PROPERTIES TIMEOUT 30)
      add_test(NAME r513_java8_original_gui_native_owner_close_failure
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R513OriginalGuiNativeOwnerSmoke close)
      set_tests_properties(r513_java8_original_gui_native_owner_close_failure PROPERTIES TIMEOUT 30)
      # R512: native GL11 preview switch provenance never conveys
      # native-owner permissions; JNI is stubbed for Java8 acceptance.
      add_test(NAME r512_java8_original_gui_preview_switch
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R512OriginalGuiPreviewSwitchSmoke)
      set_tests_properties(r512_java8_original_gui_preview_switch
        PROPERTIES TIMEOUT 30)
      add_test(NAME r512_java8_original_gui_forged_authority
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R512OriginalGuiPreviewSwitchSmoke forged)
      set_tests_properties(r512_java8_original_gui_forged_authority
        PROPERTIES TIMEOUT 30)
      add_test(NAME r512_java8_original_gui_missing_paint
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R512OriginalGuiPreviewSwitchSmoke missing)
      set_tests_properties(r512_java8_original_gui_missing_paint
        PROPERTIES TIMEOUT 30)
      add_test(NAME r512_java8_original_gui_context_change
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R512OriginalGuiPreviewSwitchSmoke context)
      set_tests_properties(r512_java8_original_gui_context_change
        PROPERTIES TIMEOUT 30)
      # R511: original Minecraft first-party GUI draws one native
      # immutable bounded-row receipt; input match remains read-only.
      add_test(NAME r511_java8_original_gui_painted_rows
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R511OriginalGuiPaintedRowSmoke)
      set_tests_properties(r511_java8_original_gui_painted_rows
        PROPERTIES TIMEOUT 30)
      add_test(NAME r511_java8_original_gui_forged_row_refusal
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R511OriginalGuiPaintedRowSmoke forged)
      set_tests_properties(r511_java8_original_gui_forged_row_refusal
        PROPERTIES TIMEOUT 30)
      add_test(NAME r511_java8_original_gui_native_row_failure
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R511OriginalGuiPaintedRowSmoke missing)
      set_tests_properties(r511_java8_original_gui_native_row_failure
        PROPERTIES TIMEOUT 30)
      add_test(NAME r511_java8_original_gui_context_change
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R511OriginalGuiPaintedRowSmoke context)
      set_tests_properties(r511_java8_original_gui_context_change
        PROPERTIES TIMEOUT 30)
      # R510: source-owned GL11 preview paint: fake painter in Java 8
      # tests, actual R91 native GL11 function remains in C++ WGL CI.
      add_test(NAME r510_java8_original_gui_gl11_paint
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R510OriginalGuiGl11PaintSmoke)
      set_tests_properties(r510_java8_original_gui_gl11_paint
        PROPERTIES TIMEOUT 30)
      add_test(NAME r510_java8_original_gui_gl11_failure
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R510OriginalGuiGl11PaintSmoke failure)
      set_tests_properties(r510_java8_original_gui_gl11_failure
        PROPERTIES TIMEOUT 30)
      add_test(NAME r510_java8_original_gui_gl11_context
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R510OriginalGuiGl11PaintSmoke context)
      set_tests_properties(r510_java8_original_gui_gl11_context
        PROPERTIES TIMEOUT 30)
      # R509: opt-in original GuiScreen callback + passive WGL surface
      # matching; JNI stays off in fixture-only tests.
      add_test(NAME r509_java8_original_gui_wgl_readonly
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R509OriginalGuiWglFrameSmoke)
      set_tests_properties(r509_java8_original_gui_wgl_readonly
        PROPERTIES TIMEOUT 30)
      add_test(NAME r509_java8_original_gui_wgl_context_change
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R509OriginalGuiWglFrameSmoke change)
      set_tests_properties(r509_java8_original_gui_wgl_context_change
        PROPERTIES TIMEOUT 30)
      # R508: original axu.l/m scaled screen dimension and one-shot
      # pointer geometry admission before any native menu handoff.
      add_test(NAME r508_java8_original_gui_scaled_bounds
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R508OriginalGuiDimensionsOwnerSmoke)
      set_tests_properties(r508_java8_original_gui_scaled_bounds
        PROPERTIES TIMEOUT 30)
      # R507: first-party original GuiScreen draw-frame receipt
      # must precede both input edges before owner-tick intake.
      add_test(NAME r507_java8_original_gui_draw_frame
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R507OriginalGuiDrawFrameBoundarySmoke)
      set_tests_properties(r507_java8_original_gui_draw_frame
        PROPERTIES TIMEOUT 30)
      # R506: one-shot released GUI candidate is drained on the actual
      # admitted owner tick; no JNI, menu hit-test or module activation.
      add_test(NAME r506_java8_original_gui_tick_candidate
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R506OriginalGuiOwnerTickCandidateSmoke)
      set_tests_properties(r506_java8_original_gui_tick_candidate
        PROPERTIES TIMEOUT 30)
      add_test(NAME r506_java8_original_gui_tick_world_revoke
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R506OriginalGuiOwnerTickCandidateSmoke worldchange)
      set_tests_properties(r506_java8_original_gui_tick_world_revoke
        PROPERTIES TIMEOUT 30)
      # R505: source-verified first-party ESC closes only on owner game tick.
      add_test(NAME r505_java8_original_gui_escape_owner
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R505OriginalGuiEscapeOwnerSmoke)
      set_tests_properties(r505_java8_original_gui_escape_owner
        PROPERTIES TIMEOUT 30)
      # R504: owner-thread one-shot screen lifecycle and vanilla callbacks,
      # without original game modifications or JNI in the fixture.
      add_test(NAME r504_java8_original_gui_finite_mount_trial
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R504OriginalGuiMountedTrialSmoke)
      set_tests_properties(r504_java8_original_gui_finite_mount_trial
        PROPERTIES TIMEOUT 30)
      # R503: define first-party original-name GuiScreen in game loader,
      # with actual owner-thread virtual input dispatch and cleanup.
      add_test(NAME r503_java8_original_gui_loader_definition
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R503OriginalGuiDefinitionSmoke)
      set_tests_properties(r503_java8_original_gui_loader_definition
        PROPERTIES TIMEOUT 30)
      # R546/547 Java8 original source profile/lease negative controls.
       add_test(NAME r546_java8_three_module_temp_profile
         COMMAND "${Java_JAVA_EXECUTABLE}"
           -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
           dev.slinkywinky.R546ThreeNativeProfileSmoke)
       add_test(NAME r547_java8_no_slow_source_lease
         COMMAND "${Java_JAVA_EXECUTABLE}"
           -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
           dev.slinkywinky.R547NoSlowSourceLeaseSmoke)
       set_tests_properties(
         r546_java8_three_module_temp_profile
         r547_java8_no_slow_source_lease
         PROPERTIES TIMEOUT 30)
       # R556: combined source GUI spans two separate JNI owners and
      # three module rows; identity, native epoch and thread verified.
      add_test(NAME r556_java8_three_module_combined_gui_lease
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R556ThreeNativeMenuLeaseSmoke)
      set_tests_properties(r556_java8_three_module_combined_gui_lease
        PROPERTIES TIMEOUT 30)
      # R569: two additional C++ native states are read-only OFF in
      # the three-control GUI; no unverified game action is granted.
      add_test(NAME r569_java8_dormant_native_rows_refuse_activation
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R569DormantNativeRowsSmoke)
      set_tests_properties(r569_java8_dormant_native_rows_refuse_activation
        PROPERTIES TIMEOUT 30)
      # R581: source shape from actual Forge Renderer START/END and
      # PlayerTick.END is observed only. Original event18 unverified.
      add_test(NAME r581_java8_renderer_player_source_fence_readonly
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R581TwoSourceReadOnlyLeaseSmoke)
      set_tests_properties(r581_java8_renderer_player_source_fence_readonly
        PROPERTIES TIMEOUT 30)
      # R586: one bounded actual-game world, held-item, movement,
      # target-ray, jump and potion source sampler; strictly read-only.
      add_test(NAME r586_java8_bounded_world_module_source_timeline
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R586WorldSourceTimelineSmoke)
      set_tests_properties(r586_java8_bounded_world_module_source_timeline
        PROPERTIES TIMEOUT 30)
      # R611: enforce exactly 128 bounded source frames and identical
      # JVM counter digests across independent Java object identities.
      add_test(NAME r611_java8_bounded_world_source_128frame_stress
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R611WorldSourceCapacityStressSmoke)
      set_tests_properties(r611_java8_bounded_world_source_128frame_stress
        PROPERTIES TIMEOUT 30)
      # R620-R623: actual Java8 JNI-backed C++ Sprint source policy
      # tests independent of all three gameplay module owners.
      add_test(NAME r620_java8_native_sprint_source_identity_lease
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R620NativeSprintSourceLeaseSmoke)
      set_tests_properties(r620_java8_native_sprint_source_identity_lease
        PROPERTIES TIMEOUT 30)
      add_test(NAME r622_java8_real_cpp_sprint_readonly_jni_policy
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R622NativeSprintJniRealOwnerSmoke)
      set_tests_properties(r622_java8_real_cpp_sprint_readonly_jni_policy
        PROPERTIES TIMEOUT 45)
      # R641-R650: fourth native Sprint local field-action admission
      # remains explicitly OFF in the ordinary three-module profile.
      add_test(NAME r642_java8_fourth_native_sprint_gui_action_gate
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R642OwnedSprintActionsSmoke)
      set_tests_properties(r642_java8_fourth_native_sprint_gui_action_gate
        PROPERTIES TIMEOUT 30)
      # R646: three-native GUI default vs optional Sprint fourth source.
      add_test(NAME r646_java8_fourth_native_source_gui_lease
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R646OptionalFourthNativeMenuSmoke)
      set_tests_properties(r646_java8_fourth_native_source_gui_lease
        PROPERTIES TIMEOUT 30)
      # R653: real first-party Sprint C++ JNI proposal applies to exactly
      # one Java8 mock Port, without writing any actual Minecraft state.
      add_test(NAME r653_java8_real_cpp_sprint_native_game_port
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R653RealNativeSprintGamePortSmoke)
      set_tests_properties(r653_java8_real_cpp_sprint_native_game_port
        PROPERTIES TIMEOUT 45)
      # R666-R677: fifth original-source-surrogate native effects action.
      add_test(NAME r666_java8_fifth_native_effects_field_owner
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R666OwnedAntiDebuffSourceActionsSmoke)
      set_tests_properties(r666_java8_fifth_native_effects_field_owner
        PROPERTIES TIMEOUT 30)
      add_test(NAME r674_java8_fifth_native_effects_gui_lease
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R674FifthNativeEffectsMenuLeaseSmoke)
      set_tests_properties(r674_java8_fifth_native_effects_gui_lease
        PROPERTIES TIMEOUT 30)
      add_test(NAME r677_java8_real_cpp_native_effects_to_field_port
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R677RealNativeAntiDebuffPortSmoke)
      set_tests_properties(r677_java8_real_cpp_native_effects_to_field_port
        PROPERTIES TIMEOUT 45)
      # R693-R697: executable owner and genuine C++ JNI error gates.
      add_test(NAME r693_java8_effects_failure_quarantine
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R693AntiDebuffFailureQuarantineSmoke)
      set_tests_properties(r693_java8_effects_failure_quarantine
        PROPERTIES TIMEOUT 30)
      add_test(NAME r694_java8_real_cpp_effects_failure_quarantine
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R694NativeAntiDebuffFaultQuarantineSmoke)
      set_tests_properties(r694_java8_real_cpp_effects_failure_quarantine
        PROPERTIES TIMEOUT 45)
      add_test(NAME r695_java8_effects_temporal_stress
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R695AntiDebuffTemporalStressSmoke)
      set_tests_properties(r695_java8_effects_temporal_stress
        PROPERTIES TIMEOUT 30)
      # R698-R707: native effects re-enable and independent No Hurt Cam
      # field ownership. Original event18 remains unverified.
      add_test(NAME r700_java8_effects_reenable_replay_fence
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R700EffectsReenableFenceSmoke)
      set_tests_properties(r700_java8_effects_reenable_replay_fence
        PROPERTIES TIMEOUT 30)
      add_test(NAME r701_java8_real_cpp_effects_reenable_replay_fence
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R701NativeEffectsReenableJniSmoke)
      set_tests_properties(r701_java8_real_cpp_effects_reenable_replay_fence
        PROPERTIES TIMEOUT 45)
      add_test(NAME r704_java8_cross_module_field_owner
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R704CrossModuleFieldOwnerSmoke)
      set_tests_properties(r704_java8_cross_module_field_owner
        PROPERTIES TIMEOUT 30)
      # R708-R716: five Java8 identity and preflight suites, plus an
      # actual first-party C++ JNI two-world owner refusal.
      # Original event18 remains unverified.
      add_test(NAME r709_java8_effects_sticky_world_lineage
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R709EffectsStickyWorldLineageSmoke)
      set_tests_properties(r709_java8_effects_sticky_world_lineage
        PROPERTIES TIMEOUT 30)
      add_test(NAME r710_java8_effects_atomic_preflight
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R710EffectsPrewriteValidationSmoke)
      set_tests_properties(r710_java8_effects_atomic_preflight
        PROPERTIES TIMEOUT 30)
      add_test(NAME r711_java8_real_cpp_effects_world_lineage
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R711NativeEffectsWorldLineageJniSmoke)
      set_tests_properties(r711_java8_real_cpp_effects_world_lineage
        PROPERTIES TIMEOUT 45)
      add_test(NAME r712_java8_effects_long_session_stress
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R712EffectsLongSessionStressSmoke)
      set_tests_properties(r712_java8_effects_long_session_stress
        PROPERTIES TIMEOUT 30)
      add_test(NAME r713_java8_cross_module_old_world_cleanup
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R713CrossModuleOldWorldCleanupSmoke)
      set_tests_properties(r713_java8_cross_module_old_world_cleanup
        PROPERTIES TIMEOUT 30)
      add_test(NAME r714_java8_effects_nine_flag_admission
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R714NativeEffectsAdmissionMatrixSmoke)
      set_tests_properties(r714_java8_effects_nine_flag_admission
        PROPERTIES TIMEOUT 30)
      # R717-R727 separate sixth manual Forge original-field candidate.
      # Native sixth module is NOT registered; commercial renderer unverified.
      add_test(NAME r720_java8_genuine_gui_no_hurt_cam_admission
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R720NoHurtCamGuiAdmissionSmoke)
      set_tests_properties(r720_java8_genuine_gui_no_hurt_cam_admission
        PROPERTIES TIMEOUT 30)
      add_test(NAME r721_java8_gui_no_hurt_cam_field_transactions
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R721NoHurtCamGuiFieldTransactionSmoke)
      set_tests_properties(r721_java8_gui_no_hurt_cam_field_transactions
        PROPERTIES TIMEOUT 30)
      # R744: 1024 complete and 1024 interrupted GUI/render field leases.
      add_test(NAME r744_java8_gui_no_hurt_cam_reentry_stress
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R744NoHurtCamGuiReentryStressSmoke)
      set_tests_properties(r744_java8_gui_no_hurt_cam_reentry_stress
        PROPERTIES TIMEOUT 45)
      # R751-R765: independent read-only JNI Chest ESP diagnostic GUI.
      # No original ClickGUI or original event-0/render parity claim.
      add_test(NAME r758_java8_chest_esp_gui_native_gl_lease
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R758ChestEspGuiLeaseSmoke)
      set_tests_properties(r758_java8_chest_esp_gui_native_gl_lease
        PROPERTIES TIMEOUT 30)
      add_test(NAME r760_java8_chest_esp_gui_lifetime_stress
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R760ChestEspGuiLifetimeStressSmoke)
      set_tests_properties(r760_java8_chest_esp_gui_lifetime_stress
        PROPERTIES TIMEOUT 45)
      # R795: exact new CI-only native Chest world admission. Preserve
      # the preexisting R300 gate for every ordinary or historical profile.
      add_test(NAME r795_java8_exact_chest_ci_world_admission
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R795R300CiWorldAdmissionSmoke)
      set_tests_properties(r795_java8_exact_chest_ci_world_admission
        PROPERTIES TIMEOUT 30)
      # R884: exact distinct R861 native Item ESP singleplayer CI test
      # while every normal and historical R300 source gate remains intact.
      add_test(NAME r884_java8_exact_item_ci_world_admission
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R884R300ItemCiAdmissionSmoke)
      set_tests_properties(r884_java8_exact_item_ci_world_admission
        PROPERTIES TIMEOUT 30)
      # R540: actual first-party Java8/JNI and C++ native owner
      # selection, proposals, source generations and independent teardown.
      add_test(NAME r540_java8_two_real_native_owners_same_jvm
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R540TwoNativeOwnersOneJvmSmoke)
      set_tests_properties(r540_java8_two_real_native_owners_same_jvm
        PROPERTIES TIMEOUT 45)
      # R554: actual 3 native module selections, real C++ JNI,
      # separate owner epochs/disable and teardown; no Minecraft launch.
      add_test(NAME r554_java8_three_real_native_modules_same_jvm
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R554ThreeNativeOwnersOneJvmSmoke)
      set_tests_properties(r554_java8_three_real_native_modules_same_jvm
        PROPERTIES TIMEOUT 45)
      # R561: four first-party movement/effects modules plus a fifth
      # independent attack JNI owner in one real Java8 VM; no Minecraft.
      add_test(NAME r561_java8_five_native_module_policies_same_jvm
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R561FiveNativeModulesOneJvmSmoke)
      set_tests_properties(r561_java8_five_native_module_policies_same_jvm
        PROPERTIES TIMEOUT 45)
      # R539: shared 2-module source profile, strict independent
      # opt-in and canonical same-TEMP-parent admission.
      add_test(NAME r539_java8_two_native_modules_unified_profile
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R539UnifiedLocalProfileSmoke)
      set_tests_properties(r539_java8_two_native_modules_unified_profile
        PROPERTIES TIMEOUT 30)
      # R538: genuine vanilla GuiScreen No Hit Delay button ->
      # same native JNI module owner ACK, with stale/foreign refusal.
      add_test(NAME r538_java8_real_no_hit_gui_native_ack
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R538NoHitGuiRequestGateSmoke)
      set_tests_properties(r538_java8_real_no_hit_gui_native_ack
        PROPERTIES TIMEOUT 30)
      # R537: a real Forge mouse callback may authorize exactly one
      # JVM cooldown zero write after native source policy ACK.
      add_test(NAME r537_java8_real_click_native_action_owner_fence
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R537ClickCooldownLeaseSmoke)
      set_tests_properties(r537_java8_real_click_native_action_owner_fence
        PROPERTIES TIMEOUT 30)
      # R536: genuine Java8 -> independently owned native C++
      # No Hit Delay source-policy JNI; no game field or input writes.
      add_test(NAME r536_java8_native_no_hit_delay_source_policy
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R536NoHitDelayNativeSmoke)
      set_tests_properties(r536_java8_native_no_hit_delay_source_policy
        PROPERTIES TIMEOUT 35)
      # R1124: genuine C++ JNI owner + original obfuscated field Java8
      # transaction. The original ave/world/player and mouse are synthetic.
      # Never launches game, attaches to any PID, or changes game files.
      add_test(NAME r1124_java8_real_cpp_jni_fake_original_nohit_field
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/r1114-original-nohit-fixture;$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.instrument.R1123NativeOriginalNoHitDelayRoundTripSmoke)
      set_tests_properties(r1124_java8_real_cpp_jni_fake_original_nohit_field
        PROPERTIES TIMEOUT 35)
      # R1137: execute the exact original-client InstrumentationProbe JNI
      # shadow symbols into the real R536 native C++ NoHitDelayController.
      # Only a synthetic source, never a game or original mouse event.
      add_test(NAME r1137_java8_original_nohit_real_cpp_native_shadow
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1136OriginalNativeNoHitShadowBridgeSmoke
          "$<TARGET_FILE:slinkywinky_jni>")
      set_tests_properties(r1137_java8_original_nohit_real_cpp_native_shadow
        PROPERTIES TIMEOUT 35)
      # R1158: original queued-input correlation and exact ASM5 primitive
      # copying. Disposable source-only JVM, no LWJGL/game/JNI input.
      add_test(NAME r1158_java8_original_mouse_queue_candidate
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1153OriginalMousePressCandidateSmoke)
      set_tests_properties(r1158_java8_original_mouse_queue_candidate
        PROPERTIES TIMEOUT 20)
      add_test(NAME r1158_java8_original_mouse_value_asm5_weave
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1154OriginalMouseValueWeaverSmoke)
      set_tests_properties(r1158_java8_original_mouse_value_asm5_weave
        PROPERTIES TIMEOUT 20)
      # R1183: run 512 repeated-getter and 1,024 primary release
      # source-only sessions in the native Windows Java 8 CTest package.
      add_test(NAME r1183_java8_original_mouse_event_consistency
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1172OriginalMouseEventConsistencySmoke)
      set_tests_properties(r1183_java8_original_mouse_event_consistency
        PROPERTIES TIMEOUT 20)
      add_test(NAME r1183_java8_original_mouse_primary_release_fence
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1181OriginalMouseReleaseOrderSmoke)
      set_tests_properties(r1183_java8_original_mouse_primary_release_fence
        PROPERTIES TIMEOUT 20)
      # R1204: independently audit original axu.k() GUI value copies
      # in disposable Java8 bytes. NEVER mounts a live second input hook.
      add_test(NAME r1204_java8_original_gui_mouse_source_weave
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1199OriginalGuiMouseValueWeaverSmoke)
      set_tests_properties(r1204_java8_original_gui_mouse_source_weave
        PROPERTIES TIMEOUT 20)
      add_test(NAME r1210_java8_original_two_class_source
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1208OriginalTwoClassSourceSmoke)
      set_tests_properties(r1210_java8_original_two_class_source PROPERTIES TIMEOUT 20)
      # R1241: executable isolated Java8 original tick and inherited pr.bn write.
      add_test(NAME r1241_java8_original_no_jump_delay_action
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1241OriginalNoJumpDelaySourceSmoke)
      set_tests_properties(r1241_java8_original_no_jump_delay_action PROPERTIES TIMEOUT 30)
      # R1250: combined true original game tick ASM and two independent
      # source writes: inherited pr.bn and pk.d(Z)V with true readback.
      add_test(NAME r1250_java8_original_combined_jump_sprint
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1250OriginalCombinedMovementActionSmoke)
      set_tests_properties(r1250_java8_original_combined_jump_sprint PROPERTIES TIMEOUT 30)
      # R1260 real original game tick ASM and local F7/F9 per-module controls.
      add_test(NAME r1260_java8_original_hotkey_controller
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R1260OriginalHotkeyControllerSmoke)
      set_tests_properties(r1260_java8_original_hotkey_controller PROPERTIES TIMEOUT 30)
      # R534: real vanilla GuiScreen callback -> same JNI owner ACK
      # fencing; refuses synthetic/out-of-order/foreign GUI input.
      add_test(NAME r534_java8_natural_jump_gui_native_ack
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R534JumpGuiRequestGateSmoke)
      set_tests_properties(r534_java8_natural_jump_gui_native_ack
        PROPERTIES TIMEOUT 30)
      # R533: opt-in real-world No Jump Delay action admission fence.
      add_test(NAME r533_java8_natural_jump_action_owner_fence
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.R533NaturalJumpLeaseSmoke)
      set_tests_properties(r533_java8_natural_jump_action_owner_fence
        PROPERTIES TIMEOUT 30)
      # R532: validate production Java8 original mouse Attach option
      # without a PID lookup, VM.attach or native/game classes.
      add_test(NAME r532_java8_original_mouse_attach_policy
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;${SW_TOOLS_JAR}"
          dev.slinkywinky.attach.R532OriginalMouseAttachPolicySmoke)
      set_tests_properties(r532_java8_original_mouse_attach_policy
        PROPERTIES TIMEOUT 30)
      # R531: real Java8 JVM executes generated ave.s -> Mouse.next ->
      # axu.k, using the same read-only production R527/R528/R529 gates.
      add_test(NAME r531_java8_actual_vm_original_shape_chain
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-javaagent:$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_r530_test_agent.jar=R530_DISPOSABLE_PASSIVE_ONLY"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R531RealJvmOriginalShapePollingTrial)
      set_tests_properties(r531_java8_actual_vm_original_shape_chain
        PROPERTIES TIMEOUT 40
          ENVIRONMENT "SLINKYWINKY_R530_DISPOSABLE_FIXTURE=1;SLINKYWINKY_R531_DISPOSABLE_FIXTURE=1")
      # R530: genuine Java8 VM Instrumentation, disposable -javaagent.
      # Same production R528 passive capture + R529 admission fence.
      add_test(NAME r530_java8_actual_vm_passive_capture
        COMMAND "${Java_JAVA_EXECUTABLE}"
          "-javaagent:$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_r530_test_agent.jar=R530_DISPOSABLE_PASSIVE_ONLY"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R530ActualJvmPassiveTrial)
      set_tests_properties(r530_java8_actual_vm_passive_capture
        PROPERTIES TIMEOUT 40
          ENVIRONMENT "SLINKYWINKY_R530_DISPOSABLE_FIXTURE=1")
      # R529: complete passive owner identity checks before capture, after
      # confirmed observer removal, and after bytecode shape validation.
      add_test(NAME r529_java8_original_mouse_session_fence
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R529OriginalMouseSessionFenceSmoke)
      set_tests_properties(r529_java8_original_mouse_session_fence
        PROPERTIES TIMEOUT 30)
      # R528: opt-in R527 passive instrumentation lifecycle, including
      # duplicate callbacks, missing targets and uncertain observer removal.
      add_test(NAME r528_java8_original_mouse_passive_capture
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R528OriginalMousePassiveCaptureSmoke)
      set_tests_properties(r528_java8_original_mouse_passive_capture
        PROPERTIES TIMEOUT 30)
      # R527: source-to-runtime polling bytecode equivalence, synthetic
      # ASM-negative controls. Never reads a physical input event.
      add_test(NAME r527_java8_original_mouse_loaded_polling
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R527OriginalMouseLoadedPollingSmoke)
      set_tests_properties(r527_java8_original_mouse_loaded_polling
        PROPERTIES TIMEOUT 30)
      # R502: original axu classfile source/override ABI synthetic negatives.
      add_test(NAME r502_java8_original_guiscreen_loaded_source_shape
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R502OriginalGuiLoadedClassSmoke)
      set_tests_properties(r502_java8_original_guiscreen_loaded_source_shape
        PROPERTIES TIMEOUT 30)
      # R499: one-shot original candidate receipt, no native activation.
      add_test(NAME r499_java8_original_gui_candidate_one_shot
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R499OriginalGuiCandidateOneShotSmoke)
      set_tests_properties(r499_java8_original_gui_candidate_one_shot
        PROPERTIES TIMEOUT 30)
      # R498: candidate A/B press-release pairing without native actions.
      add_test(NAME r498_java8_original_gui_mouse_candidate_cycle
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R498OriginalGuiCandidateGestureSmoke)
      set_tests_properties(r498_java8_original_gui_mouse_candidate_cycle
        PROPERTIES TIMEOUT 30)
      # R495: no stale ThreadLocal GUI callback leases after owner retirement.
      add_test(NAME r495_java8_original_gui_receipt_retirement
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R495OriginalGuiReceiptRetirementSmoke)
      set_tests_properties(r495_java8_original_gui_receipt_retirement
        PROPERTIES TIMEOUT 30)
      # R493: exact original signature names with two mouse candidates.
      add_test(NAME r493_java8_original_gui_four_callback_shape
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R493OriginalGuiFourCandidateSmoke)
      set_tests_properties(r493_java8_original_gui_four_callback_shape
        PROPERTIES TIMEOUT 30)
      # R492: first-party axu subclass virtual dispatch, Java 8 fixture.
      add_test(NAME r492_java8_original_gui_virtual_callback_receipts
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R492OriginalGuiVirtualDispatchSmoke)
      set_tests_properties(r492_java8_original_gui_virtual_callback_receipts
        PROPERTIES TIMEOUT 30)
      # R486: dormant vanilla GuiScreen lifecycle on generated Java 8 classes.
      add_test(NAME r486_java8_original_vanilla_screen_owner
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R486OriginalScreenOwnerSmoke)
      set_tests_properties(r486_java8_original_vanilla_screen_owner
        PROPERTIES TIMEOUT 30)
      # R469: reversible real field Port exercised with isolated original-
      # name bytecode classes. Production original game is NEVER launched.
      add_test(NAME r469_original_no_hurt_cam_java8_port
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R469OriginalNoHurtCamPortSmoke)
      set_tests_properties(r469_original_no_hurt_cam_java8_port
        PROPERTIES TIMEOUT 30)
      add_test(NAME r470_original_no_hurt_cam_render_pair_java8
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R470OriginalNoHurtCamRenderTransactionSmoke)
      set_tests_properties(r470_original_no_hurt_cam_render_pair_java8
        PROPERTIES TIMEOUT 30)
      # R474: executable same ASM weave as pinned original Mojang bfk, but
      # JVM is disposable and never contains the actual Minecraft game.
      add_test(NAME r474_java8_original_renderer_exception_weave_action
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R474OriginalRendererWeaveSmoke)
      set_tests_properties(r474_java8_original_renderer_exception_weave_action
        PROPERTIES TIMEOUT 30)
      # R476: execute a read-only canary of the original-name Java 8 ASM
      # renderer shape; no game, JVM attach, JNI, input or field actions.
      add_test(NAME r476_java8_original_readonly_renderer_canary
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R476OriginalRenderCanarySmoke)
      set_tests_properties(r476_java8_original_readonly_renderer_canary
        PROPERTIES TIMEOUT 30)
      # R478: a separate explicit one-frame gameplay action, never run in
      # the real Minecraft JVM by CI. The disposable original-name JVM
      # fixture checks an actual MAX field write during the original body
      # and exact same-player restoration before bfk.a returns.
      add_test(NAME r478_java8_original_one_frame_field_action
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R478OriginalRenderTrialSmoke)
      set_tests_properties(r478_java8_original_one_frame_field_action
        PROPERTIES TIMEOUT 30)
      # R482: separate source-shaped 8-frame original render action,
      # early owner STOP, GUI transition and world replacement. It
      # cannot start the real original Minecraft JVM in CI.
      add_test(NAME r482_java8_original_eight_frame_field_action
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.instrument.R482OriginalEightFrameSmoke)
      set_tests_properties(r482_java8_original_eight_frame_field_action
        PROPERTIES TIMEOUT 30)
      # R260: zero-gameplay, synthetic bytecode path negatives.
      add_test(NAME r260_java8_outgoing_attack_callsite_negative_controls
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.R260OutgoingAttackCallsiteSmoke)
      set_tests_properties(r260_java8_outgoing_attack_callsite_negative_controls
        PROPERTIES TIMEOUT 30)
      # R251: actual Java 8 Attach to caller-owned disposable JVMs.
      # PID/start-time/challenge/generation, old-owner quiescence, replay,
      # foreign thread and uncertain-lease tests; NEVER Minecraft.
      add_test(NAME r251_java8_disposable_jvm_exclusive_attach_lease
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r251_disposable_jvm_lease_attach.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}"
          "$<TARGET_FILE:slinkywinky_r252_receipt_probe>")
      set_tests_properties(r251_java8_disposable_jvm_exclusive_attach_lease
        PROPERTIES TIMEOUT 180)
      add_test(NAME r162_java8_original_input_instruction_order_fixture
        COMMAND "${CMAKE_COMMAND}"
          -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
          -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
          -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r162_input_ledger.cmake")
      set_tests_properties(r162_java8_original_input_instruction_order_fixture
        PROPERTIES TIMEOUT 30)
      add_test(NAME r163_java8_original_input_control_flow_fixture
        COMMAND "${CMAKE_COMMAND}"
          -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
          -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
          -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r163_input_graph.cmake")
      set_tests_properties(r163_java8_original_input_control_flow_fixture
        PROPERTIES TIMEOUT 30)
      add_test(NAME r164_java8_whole_input_method_cut_fixture
        COMMAND "${CMAKE_COMMAND}"
          -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
          -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
          -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r164_input_cut.cmake")
      set_tests_properties(r164_java8_whole_input_method_cut_fixture
        PROPERTIES TIMEOUT 30)
        add_test(NAME r171_java8_whole_jar_input_surface_fixture
          COMMAND "${CMAKE_COMMAND}"
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
            -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r171_input_surface.cmake")
        set_tests_properties(r171_java8_whole_jar_input_surface_fixture
          PROPERTIES TIMEOUT 30)
        # R194: test-only declared-target transitive input graph, no JVM attach.
        add_test(NAME r194_java8_original_input_call_reachability_fixture
          COMMAND "${CMAKE_COMMAND}"
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
            -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r194_input_reachability.cmake")
        set_tests_properties(r194_java8_original_input_call_reachability_fixture
          PROPERTIES TIMEOUT 30)
        # R195: offline source-only possible virtual/interface dispatch.
        add_test(NAME r195_java8_possible_original_input_dispatch_fixture
          COMMAND "${CMAKE_COMMAND}"
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
            -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r195_possible_input_dispatch.cmake")
        set_tests_properties(r195_java8_possible_original_input_dispatch_fixture
          PROPERTIES TIMEOUT 30)
        # R172: Java 8 synthetic receipt test, no original process and
        # no GUI/mouse or input owner hook. Production JNI stays read-only.
        add_test(NAME r172_java8_original_window_pointer_receipt
          COMMAND "${CMAKE_COMMAND}"
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r172_window_pointer.cmake")
        set_tests_properties(r172_java8_original_window_pointer_receipt
          PROPERTIES TIMEOUT 30)
        add_test(NAME r173_java8_original_gui_presence_observer
          COMMAND "${CMAKE_COMMAND}"
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r173_gui_presence.cmake")
        set_tests_properties(r173_java8_original_gui_presence_observer
          PROPERTIES TIMEOUT 30)
        add_test(NAME r174_java8_original_input_overlap_risk
          COMMAND "${CMAKE_COMMAND}"
            -DJAVA_EXECUTABLE=${Java_JAVA_EXECUTABLE}
            -DJAVA_COMPILER=${Java_JAVAC_EXECUTABLE}
            -DBUILD_ARTIFACT_DIR=$<TARGET_FILE_DIR:slinkywinky_loader>
            -DPROJECT_ROOT=${CMAKE_CURRENT_SOURCE_DIR}
            -DBUILD_ROOT=${CMAKE_CURRENT_BINARY_DIR}
            -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r174_input_overlap.cmake")
        set_tests_properties(r174_java8_original_input_overlap_risk
          PROPERTIES TIMEOUT 30)
      add_test(NAME native_render_fixture_attach
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/render_attach_live_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(native_render_fixture_attach PROPERTIES TIMEOUT 70)
      # R74: generated original-name ave/bfk, disposable JVM only.
      add_test(NAME native_r74_obfuscated_render_attach
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r74_render_attach_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(native_r74_obfuscated_render_attach PROPERTIES TIMEOUT 80)
      # No PID, Minecraft, or hook. Java 8 runs on its own current WGL context.
      add_test(NAME native_r76_java8_wgl_context_admission
        COMMAND "${CMAKE_COMMAND}" -E env
          "SLINKYWINKY_R76_WGL_FIXTURE=1"
          "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_r76_wgl_fixture>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes"
          dev.slinkywinky.attach.R76WglJvmSmoke)
      set_tests_properties(native_r76_java8_wgl_context_admission PROPERTIES TIMEOUT 35)
      # R77: Java8 external Attach -> generated bfk.a callback -> JNI WGL ->
      # first-party menu render on the original Java owner -> exact restoration.
      add_test(NAME native_r77_attached_render_jni_wgl_menu
        COMMAND "${Python3_EXECUTABLE}" -u
          "${CMAKE_CURRENT_SOURCE_DIR}/tests/r77_render_attach_wgl_smoke.py"
          "$<TARGET_FILE:slinkywinky_loader>" "${SW_JDK_HOME}")
      set_tests_properties(native_r77_attached_render_jni_wgl_menu PROPERTIES TIMEOUT 90)
      add_test(NAME native_r78_passive_wgl_evidence
        COMMAND "${CMAKE_COMMAND}" -E env
          "SLINKYWINKY_R76_WGL_FIXTURE=1"
          "SLINKYWINKY_R78_WGL_FIXTURE=1"
          "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_r76_wgl_fixture>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.R78WglEvidenceSmoke
          "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_jni.dll")
      set_tests_properties(native_r78_passive_wgl_evidence PROPERTIES TIMEOUT 35)
      # R209: actual JNI retained native ArrayList paint on disposable WGL
      # with owner-only publication, world loss and stale-replay rejection.
      # No Minecraft, packet change, or physical game input.
      add_test(NAME r209_retained_jni_arraylist_owner_and_pixel
        COMMAND "${CMAKE_COMMAND}" -E env
          "SLINKYWINKY_R76_WGL_FIXTURE=1"
          "SLINKYWINKY_R78_WGL_FIXTURE=1"
          "${Java_JAVA_EXECUTABLE}"
          "-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_r76_wgl_fixture>"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.R209RetainedArrayListSmoke
          "$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_jni.dll")
      set_tests_properties(r209_retained_jni_arraylist_owner_and_pixel
        PROPERTIES TIMEOUT 35)
      # R79 pure Java 8 fence test: no JNI, GL, Minecraft or injected process.
      add_test(NAME native_r79_admission_before_wgl_and_drain
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.RenderCallbackFenceSmoke)
      set_tests_properties(native_r79_admission_before_wgl_and_drain PROPERTIES TIMEOUT 20)
      # R80: synthetic Java8 Instrumentation proxy, no game/native DLL needed.
      add_test(NAME native_r80_preweave_clean_release_and_uncertain_lockout
        COMMAND "${Java_JAVA_EXECUTABLE}"
          -cp "$<TARGET_FILE_DIR:slinkywinky_loader>/attach-test-classes;$<TARGET_FILE_DIR:slinkywinky_loader>/slinkywinky_instrument.jar"
          dev.slinkywinky.attach.RenderPreweaveAdmissionSmoke)
      set_tests_properties(native_r80_preweave_clean_release_and_uncertain_lockout
        PROPERTIES TIMEOUT 20)
    endif()
  endif()
endif()
