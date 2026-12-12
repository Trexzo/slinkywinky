# Canonical standalone C++ core, independent bridge and offline CLI targets.
# Included from root scope after project(); target names, compile flags and
# source lists are unchanged. This module is not original source parity.
add_library(slinkywinky_core STATIC src/core.cpp src/runtime.cpp src/combat.cpp src/movement.cpp src/settings.cpp src/session.cpp src/observation.cpp src/hud.cpp src/hud_snapshot.cpp src/module_arraylist.cpp src/gui_module_control_handoff.cpp src/menu.cpp src/menu_profile.cpp src/menu_prefs.cpp src/standalone_preview_application.cpp src/menu_preview_document.cpp src/menu_render.cpp src/menu_navigation.cpp src/menu_keyboard_router.cpp src/menu_hit_test.cpp src/menu_mouse_gesture.cpp src/menu_bitmap_font.cpp src/recovered_settings.cpp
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
