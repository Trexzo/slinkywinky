# Independent desktop presentation build responsibilities.
# Invoked from the root at the original registration positions. CMake target
# names, source paths, test names, platform conditions and declaration order
# are preserved. No game host or loader targets are declared here.

function(slinkywinky_add_presentation_test target source test_name)
  add_executable(${target} ${source})
  target_link_libraries(${target} PRIVATE slinkywinky_core)
  add_test(NAME ${test_name} COMMAND ${target})
endfunction()

function(slinkywinky_presentation_text_and_glyph_tests)
  add_executable(slinkywinky_r326_utf8_tests tests/test_menu_utf8.cpp)
  target_include_directories(slinkywinky_r326_utf8_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r326_utf8_tests PRIVATE cxx_std_17)
  add_test(NAME r326_utf8_scalar_and_display COMMAND slinkywinky_r326_utf8_tests)
  add_executable(slinkywinky_r325_glyph_metrics_tests tests/test_menu_glyph_metrics.cpp)
  target_include_directories(slinkywinky_r325_glyph_metrics_tests PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
  target_compile_features(slinkywinky_r325_glyph_metrics_tests PRIVATE cxx_std_17)
  add_test(NAME r325_glyph_metrics COMMAND slinkywinky_r325_glyph_metrics_tests)
endfunction()

function(slinkywinky_presentation_base_render_tests)
  slinkywinky_add_presentation_test(slinkywinky_bitmap_font_tests
    tests/test_menu_bitmap_font.cpp native_menu_bitmap_font)
  slinkywinky_add_presentation_test(slinkywinky_menu_render_tests
    tests/test_menu_render.cpp native_menu_render_lifecycle)
  slinkywinky_add_presentation_test(slinkywinky_menu_navigation_tests
    tests/test_menu_navigation.cpp native_menu_navigation_ownership)
  # R108: standalone synthetic event dispatcher; NOT a game input hook.
  slinkywinky_add_presentation_test(slinkywinky_menu_keyboard_router_tests
    tests/test_menu_keyboard_router.cpp native_menu_keyboard_router_no_game_passthrough_fixture)
  slinkywinky_add_presentation_test(slinkywinky_menu_hit_tests
    tests/test_menu_hit_test.cpp native_menu_hit_testing)
endfunction()

function(slinkywinky_presentation_mouse_and_catalog_tests)
  slinkywinky_add_presentation_test(slinkywinky_menu_mouse_gesture_tests
    tests/test_menu_mouse_gesture.cpp native_menu_mouse_gesture_safety)
  slinkywinky_add_presentation_test(slinkywinky_menu_tests
    tests/test_menu.cpp native_menu_catalog)
endfunction()

function(slinkywinky_presentation_local_control_tests)
  slinkywinky_add_presentation_test(slinkywinky_menu_dropdown_popup_tests
    tests/test_menu_dropdown_popup.cpp native_menu_dropdown_popup_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_menu_unload_modal_tests
    tests/test_menu_unload_modal.cpp native_menu_unload_confirmation_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_recovered_boolean_preview_tests
    tests/test_recovered_boolean_preview.cpp native_recovered_boolean_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_recovered_choice_preview_tests
    tests/test_recovered_choice_preview.cpp native_recovered_choice_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_recovered_slider_preview_tests
    tests/test_recovered_slider_preview.cpp native_recovered_slider_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_recovered_range_preview_tests
    tests/test_recovered_range_preview.cpp native_recovered_range_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_recovered_multi_preview_tests
    tests/test_recovered_multi_preview.cpp native_recovered_multiselect_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_menu_adaptive_scroll_tests
    tests/test_menu_adaptive_scroll.cpp native_narrow_menu_adaptive_scroll)
  slinkywinky_add_presentation_test(slinkywinky_recovered_color_preview_tests
    tests/test_recovered_color_preview.cpp native_recovered_color_preview_safety)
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
  slinkywinky_add_presentation_test(slinkywinky_recovered_text_preview_tests
    tests/test_recovered_text_preview.cpp native_recovered_text_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_recovered_action_button_tests
    tests/test_recovered_action_buttons.cpp native_recovered_friend_action_button_isolation)
  slinkywinky_add_presentation_test(slinkywinky_recovered_bind_preview_tests
    tests/test_recovered_bind_preview.cpp native_recovered_keybind_preview_safety)
  slinkywinky_add_presentation_test(slinkywinky_recovered_profiles_interaction_tests
    tests/test_recovered_profiles_interaction.cpp native_recovered_profiles_create_and_actions)
  slinkywinky_add_presentation_test(slinkywinky_recovered_profile_tooltip_tests
    tests/test_recovered_profile_tooltips.cpp native_recovered_profile_tooltip_hover_isolation)
endfunction()

function(slinkywinky_presentation_layout_and_motion_tests)
  slinkywinky_add_presentation_test(slinkywinky_recovered_numeric_tooltip_tests
    tests/test_recovered_numeric_tooltips.cpp native_recovered_numeric_tooltips_hover)
  slinkywinky_add_presentation_test(slinkywinky_recovered_numeric_drag_tests
    tests/test_recovered_numeric_drag.cpp native_recovered_numeric_drag_transaction)
  slinkywinky_add_presentation_test(slinkywinky_expander_geometry_tests
    tests/test_menu_expander_geometry.cpp native_source_expander_full_text_hit)
  slinkywinky_add_presentation_test(slinkywinky_vertical_settings_tests
    tests/test_menu_settings_vertical.cpp native_recovered_gui_vertical_settings_css)
  slinkywinky_add_presentation_test(slinkywinky_setting_layout_tests
    tests/test_menu_setting_layout.cpp native_recovered_gui_setting_layout_css)
  slinkywinky_add_presentation_test(slinkywinky_control_motion_tests
    tests/test_menu_control_motion.cpp native_recovered_gui_control_visual_motion)
  slinkywinky_add_presentation_test(slinkywinky_visual_motion_tests
    tests/test_menu_visual_motion.cpp native_recovered_gui_tab_open_motion)
endfunction()

function(slinkywinky_presentation_desktop_targets)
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
    if(BUILD_TESTING)
      # Actual independently launched Windows GDI/GL11 executables:
      # foreground-conditional operator controls, owned-window painting,
      # profile/appearance persistence, process shutdown and relaunch.
      add_executable(slinkywinky_standalone_operator_tests
        tests/test_windows_standalone_operator.cpp)
      target_compile_features(slinkywinky_standalone_operator_tests
        PRIVATE cxx_std_17)
      target_link_libraries(slinkywinky_standalone_operator_tests
        PRIVATE slinkywinky_core user32 gdi32)
      add_test(NAME windows_standalone_real_operator_process_lifecycle
        COMMAND $<TARGET_FILE:slinkywinky_standalone_operator_tests>
          $<TARGET_FILE:slinkywinky_menu_preview>
          $<TARGET_FILE:slinkywinky_gl11_menu_preview>)
      set_tests_properties(windows_standalone_real_operator_process_lifecycle
        PROPERTIES TIMEOUT 90)
    endif()
endfunction()

# Historical registrations preserved in their original root call position.
function(slinkywinky_presentation_persistence_regressions)
  slinkywinky_add_presentation_test(slinkywinky_preview_application_tests
    tests/test_standalone_preview_application.cpp standalone_preview_application_ownership)
  # Reuse the same executable for the independently scoped R1288 GUI ->
  # persisted profile -> HostSession packet owner integration regression.
  # Keep the existing large Windows Debug ownership suite unchanged.
  add_test(NAME r1288_standalone_velocity_gui_packet_owner
    COMMAND $<TARGET_FILE:slinkywinky_preview_application_tests> --velocity-ownership)
  slinkywinky_add_presentation_test(slinkywinky_r324_preview_document_tests
    tests/test_r324_preview_document.cpp r324_offline_preview_document)
  add_test(NAME r324_preview_document_cli
    COMMAND ${CMAKE_COMMAND}
      -DTOOL=$<TARGET_FILE:slinkywinky_preview_document>
      -DTEST_ROOT=${CMAKE_CURRENT_BINARY_DIR}
      -P ${CMAKE_CURRENT_SOURCE_DIR}/tests/run_r324_preview_document_cli.cmake)
  # R317: GUI-only preferences, bounded reads and atomic replacement.
  slinkywinky_add_presentation_test(slinkywinky_r317_preferences_tests
    tests/test_r317_preferences_persistence.cpp r317_gui_preferences_persistence)
endfunction()

# Historical registrations preserved in their original root call position.
function(slinkywinky_presentation_local_appearance_regressions)
  slinkywinky_add_presentation_test(slinkywinky_piercing_preview_tests
    tests/test_piercing_preview.cpp native_piercing_preview_persistence)
endfunction()

# Historical registrations preserved in their original root call position.
function(slinkywinky_presentation_appearance_alias_regression)
  slinkywinky_add_presentation_test(slinkywinky_recovered_aim_speed_alias_tests
    tests/test_recovered_aim_speed_alias.cpp native_recovered_aim_speed_shared_settings)
endfunction()

# Historical registrations preserved in their original root call position.
function(slinkywinky_presentation_local_model_and_hud_regressions)
  slinkywinky_add_presentation_test(slinkywinky_sprint_model_tests
    tests/test_sprint_module.cpp native_sprint_intent_model_and_gui_profile)
  slinkywinky_add_presentation_test(slinkywinky_menu_source_boolean_tests
    tests/test_menu_source_boolean_binding.cpp native_recovered_gui_boolean_to_profile)
  slinkywinky_add_presentation_test(slinkywinky_menu_source_binding_tests
    tests/test_menu_source_profile_binding.cpp native_recovered_gui_to_native_profile)
  slinkywinky_add_presentation_test(slinkywinky_menu_profile_tests
    tests/test_menu_profile.cpp native_menu_profile_binding)
  slinkywinky_add_presentation_test(slinkywinky_hud_tests
    tests/test_hud.cpp native_hud_model)
  # R207: genuine runtime-active status only, never GUI preview toggles.
  slinkywinky_add_presentation_test(slinkywinky_module_arraylist_tests
    tests/test_module_arraylist.cpp r207_module_arraylist_runtime_state_only)
endfunction()

# Historical registrations preserved in their original root call position.
function(slinkywinky_presentation_core_model_regressions)
  slinkywinky_add_presentation_test(slinkywinky_observation_tests
    tests/test_observation.cpp observation_ledger)
  slinkywinky_add_presentation_test(slinkywinky_core_tests
    tests/test_core.cpp core_state_models)
  foreach(unit runtime combat settings session stress)
    add_executable(slinkywinky_${unit}_tests tests/test_${unit}.cpp)
    target_link_libraries(slinkywinky_${unit}_tests PRIVATE slinkywinky_core)
    add_test(NAME ${unit}_models COMMAND slinkywinky_${unit}_tests)
  endforeach()
endfunction()
