# Maintained independent Windows HUD/IPC and offline GDI preview
# target registrations, including the same Windows CTest gates.
# Scope: root CMake include inside if(WIN32); no live-game behavior.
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
    # Exercise the canonical offscreen GDI resource owner where hosted Windows
    # runners cannot expose an externally discoverable interactive HWND.
    add_executable(slinkywinky_preview_gdi_resource_tests
      tests/test_windows_preview_gdi_resources.cpp)
    target_compile_features(slinkywinky_preview_gdi_resource_tests PRIVATE cxx_std_17)
    target_include_directories(slinkywinky_preview_gdi_resource_tests PRIVATE
      ${CMAKE_CURRENT_SOURCE_DIR}/include)
    target_link_libraries(slinkywinky_preview_gdi_resource_tests PRIVATE
      user32 gdi32 psapi)
    add_test(NAME windows_standalone_gdi_resource_lifecycle
      COMMAND slinkywinky_preview_gdi_resource_tests)
  endif()
  option(SLINKYWINKY_BUILD_MENU_PREVIEW "Build standalone first-party menu preview" ON)
  if(SLINKYWINKY_BUILD_MENU_PREVIEW)
    slinkywinky_presentation_desktop_targets()
  endif()
  option(SLINKYWINKY_BUILD_HUD_PREVIEW "Build standalone native HUD preview" ON)
  if(SLINKYWINKY_BUILD_HUD_PREVIEW)
    add_executable(slinkywinky_hud_preview WIN32 examples/windows_hud_preview.cpp)
    target_compile_features(slinkywinky_hud_preview PRIVATE cxx_std_17)
    target_link_libraries(slinkywinky_hud_preview PRIVATE slinkywinky_hud_ipc user32 gdi32)
    target_include_directories(slinkywinky_hud_preview PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)
    if(BUILD_TESTING AND TARGET slinkywinky_standalone_operator_tests)
      # Executed Win32 HUD foreground admission/shutdown. Reuses the
      # accepted real-child-process tester, not another replay harness.
      add_test(NAME windows_standalone_hud_foreground_process_lifecycle
        COMMAND $<TARGET_FILE:slinkywinky_standalone_operator_tests>
          --hud $<TARGET_FILE:slinkywinky_hud_preview>)
      set_tests_properties(windows_standalone_hud_foreground_process_lifecycle
        PROPERTIES TIMEOUT 40)
    endif()
  endif()
